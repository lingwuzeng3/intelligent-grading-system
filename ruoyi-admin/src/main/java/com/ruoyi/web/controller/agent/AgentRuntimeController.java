package com.ruoyi.web.controller.agent;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;
import com.alibaba.fastjson2.JSON;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.system.domain.SysConfig;
import com.ruoyi.common.utils.http.HttpHelper;
import com.ruoyi.system.service.ISysConfigService;
import com.ruoyi.web.service.agent.AgentRuntimeManager;
import com.ruoyi.web.service.agent.AgentRuntimeStatus;

import java.util.List;

/**
 * 智能体运行时代理控制器。
 */
@RestController
@RequestMapping("/system/agentRuntime")
public class AgentRuntimeController
{
    private static final String CONFIG_KEY = "ims.agent.enabled";

    private final ISysConfigService configService;
    private final AgentRuntimeManager runtimeManager;
    private final RestTemplate restTemplate;

    public AgentRuntimeController(ISysConfigService configService, AgentRuntimeManager runtimeManager)
    {
        this.configService = configService;
        this.runtimeManager = runtimeManager;
        this.restTemplate = new RestTemplate();
    }

    @GetMapping("/health")
    public ResponseEntity<String> health(HttpServletRequest request,
            @RequestHeader(value = "Authorization", required = false) String authorization)
    {
        AgentRuntimeStatus status = prepareRuntime();
        if (!status.isEnabled())
        {
            return json(HttpStatus.SERVICE_UNAVAILABLE, AjaxResult.error("AI助手已关闭", status));
        }
        if (!status.isHealthy())
        {
            return json(HttpStatus.SERVICE_UNAVAILABLE, AjaxResult.error("AI助手启动失败", status));
        }
        return proxy(request, "GET", null, authorization);
    }

    @PostMapping("/agent/chat")
    public ResponseEntity<String> chat(HttpServletRequest request,
            @RequestBody(required = false) byte[] bodyBytes,
            @RequestHeader(value = "Authorization", required = false) String authorization)
    {
        AgentRuntimeStatus status = prepareRuntime();
        if (!status.isEnabled())
        {
            return json(HttpStatus.SERVICE_UNAVAILABLE, AjaxResult.error("AI助手已关闭", status));
        }
        if (!status.isHealthy())
        {
            return json(HttpStatus.SERVICE_UNAVAILABLE, AjaxResult.error("AI助手尚未就绪", status));
        }
        String body = bodyBytes == null ? "" : new String(bodyBytes, StandardCharsets.UTF_8);
        if (body.isBlank())
        {
            body = HttpHelper.getBodyString(request);
        }
        return proxy(request, "POST", body, authorization);
    }

    /**
     * 专用图片上传接口。
     * multipart/form-data 请求会被 Spring 的 MultipartResolver 拦截并消耗输入流，
     * 导致 @RequestBody byte[] 拿不到原始 body。因此需要单独接收 MultipartFile，
     * 再用 MultiValueMap 重新组装 multipart 请求转发给 Python Agent。
     */
    @PostMapping("/agent/images/upload")
    public ResponseEntity<byte[]> uploadImage(
            @RequestParam("file") MultipartFile file,
            @RequestHeader(value = "Authorization", required = false) String authorization)
    {
        AgentRuntimeStatus status = prepareRuntime();
        if (!status.isEnabled())
        {
            return byteJson(HttpStatus.SERVICE_UNAVAILABLE, AjaxResult.error("AI助手已关闭", status));
        }
        if (!status.isHealthy())
        {
            return byteJson(HttpStatus.SERVICE_UNAVAILABLE, AjaxResult.error("AI助手尚未就绪", status));
        }
        return proxyMultipart(file, authorization);
    }

    /**
     * 专用视频上传接口。
     * 与图片上传同理：multipart/form-data 请求会被 Spring 的 MultipartResolver 拦截并消耗输入流，
     * 导致通用代理的 @RequestBody byte[] 拿不到原始 body，必须单独接收 MultipartFile 再重组转发。
     */
    @PostMapping("/agent/videos/upload")
    public ResponseEntity<byte[]> uploadVideo(
            @RequestParam("file") MultipartFile file,
            @RequestHeader(value = "Authorization", required = false) String authorization)
    {
        AgentRuntimeStatus status = prepareRuntime();
        if (!status.isEnabled())
        {
            return byteJson(HttpStatus.SERVICE_UNAVAILABLE, AjaxResult.error("AI助手已关闭", status));
        }
        if (!status.isHealthy())
        {
            return byteJson(HttpStatus.SERVICE_UNAVAILABLE, AjaxResult.error("AI助手尚未就绪", status));
        }
        return proxyMultipart(file, authorization, "/agent/videos/upload");
    }

    /**
     * 转发智能体的扩展接口，包括预测、农场、天气、告警和图片等能力。
     */
    @RequestMapping(value = "/agent/**", method = {
            RequestMethod.GET, RequestMethod.POST, RequestMethod.DELETE })
    public ResponseEntity<byte[]> proxyAgentApi(HttpServletRequest request,
            @RequestBody(required = false) byte[] body,
            @RequestHeader(value = "Authorization", required = false) String authorization)
    {
        AgentRuntimeStatus status = prepareRuntime();
        if (!status.isEnabled())
        {
            return byteJson(HttpStatus.SERVICE_UNAVAILABLE, AjaxResult.error("AI助手已关闭", status));
        }
        if (!status.isHealthy())
        {
            return byteJson(HttpStatus.SERVICE_UNAVAILABLE, AjaxResult.error("AI助手尚未就绪", status));
        }
        return proxyBytes(request, body, authorization);
    }

    /**
     * 静态媒体（图片/视频）流式代理。
     *
     * 图片和视频属于大体积二进制资源，不能像 JSON 一样整体缓存到 byte[] 再返回，
     * 否则视频播放（依赖 HTTP Range / 206 Partial Content / 渐进式加载）会失败。
     * 因此这里用 HttpURLConnection 连接上游并透传关键响应头，再以
     * StreamingResponseBody 边读边写，实现真正的流式传输与进度条拖动。
     */
    @GetMapping(value = { "/agent/images/static/**", "/agent/videos/static/**" })
    public ResponseEntity<StreamingResponseBody> streamStaticMedia(HttpServletRequest request,
            @RequestHeader(value = "Authorization", required = false) String authorization)
    {
        AgentRuntimeStatus status = prepareRuntime();
        if (!status.isEnabled())
        {
            return streamJson(HttpStatus.SERVICE_UNAVAILABLE, "AI助手已关闭");
        }
        if (!status.isHealthy())
        {
            return streamJson(HttpStatus.SERVICE_UNAVAILABLE, "AI助手尚未就绪");
        }

        String upstream = runtimeManager.getBaseUrl() + proxyPath(request);
        String range = request.getHeader(HttpHeaders.RANGE);
        try
        {
            HttpURLConnection conn = (HttpURLConnection) URI.create(upstream).toURL().openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(0); // 流式读取，不设超时，避免大文件/慢速传输被截断
            conn.setInstanceFollowRedirects(true);
            if (authorization != null && !authorization.isBlank())
            {
                conn.setRequestProperty(HttpHeaders.AUTHORIZATION, authorization);
            }
            // 转发 Range 头，支持视频 206 分段加载与拖动进度条
            if (range != null && !range.isBlank())
            {
                conn.setRequestProperty(HttpHeaders.RANGE, range);
            }
            conn.connect();

            int statusCode = conn.getResponseCode();
            HttpHeaders respHeaders = new HttpHeaders();
            String contentType = conn.getContentType();
            if (contentType != null)
            {
                try
                {
                    respHeaders.setContentType(MediaType.parseMediaType(contentType));
                }
                catch (Exception ignore)
                {
                    // 无法解析的 Content-Type 直接忽略，交由浏览器探测
                }
            }
            String acceptRanges = conn.getHeaderField(HttpHeaders.ACCEPT_RANGES);
            if (acceptRanges != null)
            {
                respHeaders.set(HttpHeaders.ACCEPT_RANGES, acceptRanges);
            }
            String contentRange = conn.getHeaderField(HttpHeaders.CONTENT_RANGE);
            if (contentRange != null)
            {
                respHeaders.set(HttpHeaders.CONTENT_RANGE, contentRange);
            }
            long contentLength = conn.getContentLengthLong();
            if (contentLength >= 0)
            {
                respHeaders.setContentLength(contentLength);
            }

            InputStream in = (statusCode >= 400) ? conn.getErrorStream() : conn.getInputStream();
            if (in == null)
            {
                in = conn.getInputStream();
            }
            final InputStream upstreamStream = in;

            StreamingResponseBody body = out ->
            {
                try (InputStream s = upstreamStream)
                {
                    byte[] buf = new byte[65536];
                    int n;
                    while ((n = s.read(buf)) != -1)
                    {
                        out.write(buf, 0, n);
                        out.flush();
                    }
                }
            };
            return ResponseEntity.status(statusCode).headers(respHeaders).body(body);
        }
        catch (Exception e)
        {
            return streamJson(HttpStatus.BAD_GATEWAY, "代理媒体资源失败: " + e.getMessage());
        }
    }

    private ResponseEntity<StreamingResponseBody> streamJson(HttpStatus status, String message)
    {
        String json = "{\"code\":" + status.value() + ",\"msg\":\"" + (message == null ? "" : message) + "\",\"data\":null}";
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        StreamingResponseBody body = out ->
        {
            out.write(bytes);
            out.flush();
        };
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setContentLength(bytes.length);
        return ResponseEntity.status(status).headers(headers).body(body);
    }

    /**
     * 切换智能体开关（前端按钮调用，同步更新系统参数）。
     */
    @PutMapping("/toggle")
    public AjaxResult toggle(@RequestBody(required = false) String body)
    {
        boolean enabled = true;
        if (body != null && !body.isBlank())
        {
            try
            {
                com.alibaba.fastjson2.JSONObject json = JSON.parseObject(body);
                if (json != null && json.containsKey("enabled"))
                {
                    enabled = json.getBooleanValue("enabled");
                }
            }
            catch (Exception e)
            {
                enabled = !"0".equals(body.trim()) && !"false".equalsIgnoreCase(body.trim());
            }
        }
        String newValue = enabled ? "1" : "0";
        SysConfig query = new SysConfig();
        query.setConfigKey(CONFIG_KEY);
        List<SysConfig> list = configService.selectConfigList(query);
        if (list == null || list.isEmpty())
        {
            return AjaxResult.error("未找到智能体配置项 ims.agent.enabled");
        }
        SysConfig config = list.get(0);
        config.setConfigValue(newValue);
        configService.updateConfig(config);
        AgentRuntimeStatus status = runtimeManager.syncWithConfigValue(newValue);
        AjaxResult result = AjaxResult.success(enabled ? "AI助手已启动" : "AI助手已关闭");
        result.put(AjaxResult.DATA_TAG, status);
        return result;
    }

    private AgentRuntimeStatus prepareRuntime()
    {
        String configValue;
        try
        {
            configValue = configService.selectConfigByKey(CONFIG_KEY);
        }
        catch (Exception e)
        {
            // Redis/数据库临时不可用时按启用处理，避免健康检查被基础设施抖动拖垮
            configValue = "1";
        }
        if (!AgentRuntimeManager.isEnabledValue(configValue))
        {
            return runtimeManager.syncWithConfigValue("0");
        }
        return runtimeManager.ensureRunning();
    }

    private ResponseEntity<String> proxy(HttpServletRequest request, String method, String body, String authorization)
    {
        try
        {
            String path = proxyPath(request);
            HttpHeaders headers = new HttpHeaders();
            if (authorization != null && !authorization.isBlank())
            {
                headers.set(HttpHeaders.AUTHORIZATION, authorization);
            }
            HttpMethod httpMethod = HttpMethod.GET;
            HttpEntity<String> entity = new HttpEntity<>(headers);
            if ("POST".equalsIgnoreCase(method))
            {
                headers.setContentType(MediaType.APPLICATION_JSON);
                httpMethod = HttpMethod.POST;
                entity = new HttpEntity<>(body == null ? "" : body, headers);
            }
            ResponseEntity<String> response = restTemplate.exchange(
                    URI.create(runtimeManager.getBaseUrl() + path),
                    httpMethod,
                    entity,
                    String.class);
            MediaType contentType = response.getHeaders().getContentType();
            if (contentType == null)
            {
                contentType = MediaType.APPLICATION_JSON;
            }
            return ResponseEntity.status(response.getStatusCode())
                    .contentType(contentType)
                    .body(response.getBody());
        }
        catch (HttpStatusCodeException e)
        {
            MediaType contentType = e.getResponseHeaders() != null ? e.getResponseHeaders().getContentType() : null;
            if (contentType == null)
            {
                contentType = MediaType.APPLICATION_JSON;
            }
            return ResponseEntity.status(e.getStatusCode())
                    .contentType(contentType)
                    .body(e.getResponseBodyAsString());
        }
        catch (ResourceAccessException e)
        {
            return json(HttpStatus.SERVICE_UNAVAILABLE, AjaxResult.error("代理AI助手失败: " + e.getMessage()));
        }
    }

    private ResponseEntity<byte[]> proxyMultipart(MultipartFile file, String authorization)
    {
        return proxyMultipart(file, authorization, "/agent/images/upload");
    }

    private ResponseEntity<byte[]> proxyMultipart(MultipartFile file, String authorization, String upstreamPath)
    {
        try
        {
            HttpHeaders headers = new HttpHeaders();
            if (authorization != null && !authorization.isBlank())
            {
                headers.set(HttpHeaders.AUTHORIZATION, authorization);
            }
            headers.setContentType(MediaType.MULTIPART_FORM_DATA);

            // 用 ByteArrayResource 包装文件字节，重写 getFilename 让 RestTemplate 生成正确的 Content-Disposition
            final String filename = file.getOriginalFilename();
            ByteArrayResource fileResource = new ByteArrayResource(file.getBytes())
            {
                @Override
                public String getFilename()
                {
                    return filename != null ? filename : "upload.jpg";
                }
            };
            HttpHeaders partHeaders = new HttpHeaders();
            partHeaders.setContentType(MediaType.APPLICATION_OCTET_STREAM);
            HttpEntity<ByteArrayResource> partEntity = new HttpEntity<>(fileResource, partHeaders);

            MultiValueMap<String, Object> multipartBody = new LinkedMultiValueMap<>();
            multipartBody.add("file", partEntity);

            HttpEntity<MultiValueMap<String, Object>> entity = new HttpEntity<>(multipartBody, headers);
            ResponseEntity<byte[]> response = restTemplate.exchange(
                    URI.create(runtimeManager.getBaseUrl() + upstreamPath),
                    HttpMethod.POST,
                    entity,
                    byte[].class);
            MediaType contentType = response.getHeaders().getContentType();
            return ResponseEntity.status(response.getStatusCode())
                    .contentType(contentType == null ? MediaType.APPLICATION_JSON : contentType)
                    .body(response.getBody());
        }
        catch (HttpStatusCodeException e)
        {
            MediaType contentType = e.getResponseHeaders() == null ? null : e.getResponseHeaders().getContentType();
            return ResponseEntity.status(e.getStatusCode())
                    .contentType(contentType == null ? MediaType.APPLICATION_JSON : contentType)
                    .body(e.getResponseBodyAsByteArray());
        }
        catch (ResourceAccessException e)
        {
            return byteJson(HttpStatus.SERVICE_UNAVAILABLE, AjaxResult.error("代理AI助手失败: " + e.getMessage()));
        }
        catch (IOException e)
        {
            return byteJson(HttpStatus.INTERNAL_SERVER_ERROR, AjaxResult.error("读取上传文件失败: " + e.getMessage()));
        }
    }

    private ResponseEntity<byte[]> proxyBytes(HttpServletRequest request, byte[] body, String authorization)
    {
        try
        {
            HttpHeaders headers = new HttpHeaders();
            if (authorization != null && !authorization.isBlank())
            {
                headers.set(HttpHeaders.AUTHORIZATION, authorization);
            }
            if (request.getContentType() != null)
            {
                headers.set(HttpHeaders.CONTENT_TYPE, request.getContentType());
            }
            // 转发 Range 头，支持视频流式播放（206 Partial Content / 拖动进度条）
            String range = request.getHeader(HttpHeaders.RANGE);
            if (range != null && !range.isBlank())
            {
                headers.set(HttpHeaders.RANGE, range);
            }
            HttpMethod method = HttpMethod.valueOf(request.getMethod());
            HttpEntity<byte[]> entity = new HttpEntity<>(body == null ? new byte[0] : body, headers);
            ResponseEntity<byte[]> response = restTemplate.exchange(
                    URI.create(runtimeManager.getBaseUrl() + proxyPath(request)),
                    method,
                    entity,
                    byte[].class);
            // 透传关键响应头（Content-Type / Accept-Ranges / Content-Range / Content-Length）
            HttpHeaders respHeaders = new HttpHeaders();
            MediaType contentType = response.getHeaders().getContentType();
            if (contentType != null)
            {
                respHeaders.setContentType(contentType);
            }
            String acceptRanges = response.getHeaders().getFirst(HttpHeaders.ACCEPT_RANGES);
            if (acceptRanges != null)
            {
                respHeaders.set(HttpHeaders.ACCEPT_RANGES, acceptRanges);
            }
            String contentRange = response.getHeaders().getFirst(HttpHeaders.CONTENT_RANGE);
            if (contentRange != null)
            {
                respHeaders.set(HttpHeaders.CONTENT_RANGE, contentRange);
            }
            long contentLength = response.getHeaders().getContentLength();
            if (contentLength >= 0)
            {
                respHeaders.setContentLength(contentLength);
            }
            return ResponseEntity.status(response.getStatusCode())
                    .headers(respHeaders)
                    .body(response.getBody());
        }
        catch (HttpStatusCodeException e)
        {
            MediaType contentType = e.getResponseHeaders() == null ? null : e.getResponseHeaders().getContentType();
            return ResponseEntity.status(e.getStatusCode())
                    .contentType(contentType == null ? MediaType.APPLICATION_JSON : contentType)
                    .body(e.getResponseBodyAsByteArray());
        }
        catch (ResourceAccessException e)
        {
            return byteJson(HttpStatus.SERVICE_UNAVAILABLE, AjaxResult.error("代理AI助手失败: " + e.getMessage()));
        }
    }

    private String proxyPath(HttpServletRequest request)
    {
        String path = request.getRequestURI().replaceFirst("^/system/agentRuntime", "");
        String query = request.getQueryString();
        return query == null || query.isBlank() ? path : path + "?" + query;
    }

    private ResponseEntity<String> json(HttpStatus status, AjaxResult body)
    {
        return ResponseEntity.status(status)
                .contentType(MediaType.APPLICATION_JSON)
                .body(JSON.toJSONString(body));
    }

    private ResponseEntity<byte[]> byteJson(HttpStatus status, AjaxResult body)
    {
        return ResponseEntity.status(status)
                .contentType(MediaType.APPLICATION_JSON)
                .body(JSON.toJSONString(body).getBytes(StandardCharsets.UTF_8));
    }
}
