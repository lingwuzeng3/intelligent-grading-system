package com.ruoyi.grading.ocr.impl;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.TimeZone;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.security.MessageDigest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruoyi.grading.ocr.OcrClient;

/**
 * 腾讯云 OCR 客户端（TC3-HMAC-SHA256 签名，纯 HTTP，无 SDK）
 *
 * 手写体识别用 HandwritingOCR，印刷体识别用 GeneralBasicOCR。
 * 未配置密钥（ocr.tencent.secret-id / secret-key）时所有方法安全返回空串，不阻塞业务流程。
 *
 * @author swz
 * @date 2026-10-27
 */
@Component
public class TencentOcrClient implements OcrClient
{
    private static final Logger log = LoggerFactory.getLogger(TencentOcrClient.class);

    private static final String HOST = "ocr.tencentcloudapi.com";
    private static final String SERVICE = "ocr";
    private static final String VERSION = "2018-11-19";
    private static final String CT = "application/json; charset=utf-8";

    @Value("${ocr.tencent.secret-id:}")
    private String secretId;

    @Value("${ocr.tencent.secret-key:}")
    private String secretKey;

    @Value("${ocr.tencent.region:ap-shanghai}")
    private String region;

    @Override
    public boolean isAvailable()
    {
        return secretId != null && !secretId.isEmpty() && secretKey != null && !secretKey.isEmpty();
    }

    @Override
    public String recognizeHandwriting(byte[] imageBytes)
    {
        return call("HandwritingOCR", imageBytes);
    }

    @Override
    public String recognizeGeneral(byte[] imageBytes)
    {
        return call("GeneralBasicOCR", imageBytes);
    }

    @Override
    public List<String> recognizeGeneralLines(byte[] imageBytes)
    {
        return parseDetectedLines(requestJson("GeneralBasicOCR", imageBytes));
    }

    /**
     * 调用腾讯云 OCR，返回识别文本（多段拼接）。
     * 未配置密钥或调用失败时返回空串。
     */
    private String call(String action, byte[] imageBytes)
    {
        return parseDetectedText(requestJson(action, imageBytes));
    }

    /**
     * 发送 OCR 请求，返回原始响应 JSON；未配置密钥或失败时返回空串。
     */
    private String requestJson(String action, byte[] imageBytes)
    {
        if (!isAvailable())
        {
            log.warn("腾讯云OCR未配置密钥(ocr.tencent.secret-id/secret-key)，跳过{}", action);
            return "";
        }
        if (imageBytes == null || imageBytes.length == 0)
        {
            return "";
        }
        try
        {
            String payload = "{\"ImageBase64\":\"" + Base64.getEncoder().encodeToString(imageBytes) + "\"}";
            return post(action, payload);
        }
        catch (Exception e)
        {
            log.error("腾讯云OCR({})调用失败: {}", action, e.getMessage());
            return "";
        }
    }

    /** 发送签名请求，返回响应 JSON 字符串 */
    private String post(String action, String payload) throws Exception
    {
        long ts = System.currentTimeMillis() / 1000;
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
        sdf.setTimeZone(TimeZone.getTimeZone("UTC"));
        String date = sdf.format(new Date(ts * 1000));
        String credentialScope = date + "/" + SERVICE + "/tc3_request";

        String canonicalHeaders = "content-type:" + CT + "\nhost:" + HOST + "\n";
        String signedHeaders = "content-type;host";
        String hashedPayload = sha256Hex(payload);
        String canonicalRequest = "POST\n/\n\n" + canonicalHeaders + "\n" + signedHeaders + "\n" + hashedPayload;
        String stringToSign = "TC3-HMAC-SHA256\n" + ts + "\n" + credentialScope + "\n" + sha256Hex(canonicalRequest);

        byte[] secretDate = hmac256(("TC3" + secretKey).getBytes(StandardCharsets.UTF_8), date);
        byte[] secretService = hmac256(secretDate, SERVICE);
        byte[] secretSigning = hmac256(secretService, "tc3_request");
        String signature = bytesToHex(hmac256(secretSigning, stringToSign));

        String authorization = "TC3-HMAC-SHA256 Credential=" + secretId + "/" + credentialScope
                + ", SignedHeaders=" + signedHeaders + ", Signature=" + signature;

        URL url = new URL("https://" + HOST + "/");
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(30000);
        conn.setDoOutput(true);
        conn.setRequestProperty("Authorization", authorization);
        conn.setRequestProperty("Content-Type", CT);
        conn.setRequestProperty("Host", HOST);
        conn.setRequestProperty("X-TC-Action", action);
        conn.setRequestProperty("X-TC-Version", VERSION);
        conn.setRequestProperty("X-TC-Timestamp", String.valueOf(ts));
        conn.setRequestProperty("X-TC-Region", region);

        try (OutputStream os = conn.getOutputStream())
        {
            os.write(payload.getBytes(StandardCharsets.UTF_8));
        }
        int code = conn.getResponseCode();
        InputStream in = code >= 400 ? conn.getErrorStream() : conn.getInputStream();
        if (in == null)
        {
            in = conn.getInputStream();
        }
        StringBuilder sb = new StringBuilder();
        byte[] buf = new byte[4096];
        int n;
        while ((n = in.read(buf)) != -1)
        {
            sb.append(new String(buf, 0, n, StandardCharsets.UTF_8));
        }
        in.close();
        conn.disconnect();
        return sb.toString();
    }

    /** 解析响应里的 TextDetections[].DetectedText 拼接（单行场景使用） */
    private String parseDetectedText(String response)
    {
        StringBuilder sb = new StringBuilder();
        for (String line : parseDetectedLines(response))
        {
            sb.append(line);
        }
        return sb.toString();
    }

    /** 解析响应里的 TextDetections[].DetectedText，按行返回 */
    private List<String> parseDetectedLines(String response)
    {
        List<String> lines = new ArrayList<>();
        if (response == null || response.isEmpty())
        {
            return lines;
        }
        try
        {
            JsonNode root = new ObjectMapper().readTree(response);
            JsonNode dets = root.path("Response").path("TextDetections");
            if (dets.isArray())
            {
                for (JsonNode d : dets)
                {
                    String t = d.path("DetectedText").asText();
                    if (t != null && !t.isEmpty())
                    {
                        lines.add(t);
                    }
                }
            }
        }
        catch (Exception e)
        {
            log.warn("解析腾讯云OCR响应失败: {}", e.getMessage());
        }
        return lines;
    }

    private static String sha256Hex(String data) throws Exception
    {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        return bytesToHex(md.digest(data.getBytes(StandardCharsets.UTF_8)));
    }

    private static byte[] hmac256(byte[] key, String data) throws Exception
    {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(key, "HmacSHA256"));
        return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
    }

    private static String bytesToHex(byte[] bytes)
    {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes)
        {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    public String getSecretId()
    {
        return secretId;
    }

    public String getSecretKey()
    {
        return secretKey;
    }

    public String getRegion()
    {
        return region;
    }
}
