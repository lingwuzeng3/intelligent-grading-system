package com.ruoyi.framework.web.exception;

import java.sql.SQLIntegrityConstraintViolationException;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.BindException;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.context.request.async.AsyncRequestTimeoutException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingPathVariableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import com.ruoyi.common.constant.HttpStatus;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.text.Convert;
import com.ruoyi.common.exception.DemoModeException;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.exception.base.BaseException;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.common.utils.html.EscapeUtil;

/**
 * 全局异常处理器
 * 
 * @author ruoyi
 */
@RestControllerAdvice
public class GlobalExceptionHandler
{
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * 权限校验异常
     */
    @ExceptionHandler(AccessDeniedException.class)
    public AjaxResult handleAccessDeniedException(AccessDeniedException e, HttpServletRequest request)
    {
        String requestURI = request.getRequestURI();
        log.error("请求地址'{}',权限校验失败'{}'", requestURI, e.getMessage());
        return AjaxResult.error(HttpStatus.FORBIDDEN, "没有权限，请联系管理员授权");
    }

    /**
     * 请求方式不支持
     */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public AjaxResult handleHttpRequestMethodNotSupported(HttpRequestMethodNotSupportedException e,
            HttpServletRequest request)
    {
        String requestURI = request.getRequestURI();
        log.error("请求地址'{}',不支持'{}'请求", requestURI, e.getMethod());
        return AjaxResult.error(e.getMessage());
    }

    /**
     * Spring 6 会将未匹配到 Controller 的请求交给静态资源处理器。
     * 这属于 404，不应被兜底处理器包装成“系统内部错误”。
     */
    @ExceptionHandler(NoResourceFoundException.class)
    public AjaxResult handleNoResourceFoundException(NoResourceFoundException e, HttpServletRequest request)
    {
        String requestURI = request.getRequestURI();
        log.warn("请求地址'{}'不存在或接口尚未注册", requestURI);
        return AjaxResult.error(HttpStatus.NOT_FOUND, "请求的接口不存在或服务尚未更新");
    }

    /**
     * 业务异常
     */
    @ExceptionHandler(ServiceException.class)
    public AjaxResult handleServiceException(ServiceException e, HttpServletRequest request)
    {
        log.error(e.getMessage(), e);
        Integer code = e.getCode();
        return StringUtils.isNotNull(code) ? AjaxResult.error(code, e.getMessage()) : AjaxResult.error(e.getMessage());
    }

    /**
     * 用户登录、验证码等基础业务异常
     * 这类异常本身已经带有明确提示，前端应直接展示给用户
     */
    @ExceptionHandler(BaseException.class)
    public AjaxResult handleBaseException(BaseException e, HttpServletRequest request)
    {
        String requestURI = request.getRequestURI();
        log.warn("请求地址'{}',发生业务异常: {}", requestURI, e.getMessage());
        return AjaxResult.error(e.getMessage());
    }

    /**
     * 请求路径中缺少必需的路径变量
     */
    @ExceptionHandler(MissingPathVariableException.class)
    public AjaxResult handleMissingPathVariableException(MissingPathVariableException e, HttpServletRequest request)
    {
        String requestURI = request.getRequestURI();
        log.error("请求路径中缺少必需的路径变量'{}',发生系统异常.", requestURI, e);
        return AjaxResult.error(String.format("请求路径中缺少必需的路径变量[%s]", e.getVariableName()));
    }

    /**
     * 请求参数类型不匹配
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public AjaxResult handleMethodArgumentTypeMismatchException(MethodArgumentTypeMismatchException e, HttpServletRequest request)
    {
        String requestURI = request.getRequestURI();
        String value = Convert.toStr(e.getValue());
        if (StringUtils.isNotEmpty(value))
        {
            value = EscapeUtil.clean(value);
        }
        log.error("请求参数类型不匹配'{}',发生系统异常.", requestURI, e);
        return AjaxResult.error(String.format("请求参数类型不匹配，参数[%s]要求类型为：'%s'，但输入值为：'%s'", e.getName(), e.getRequiredType().getName(), value));
    }

    /**
     * 拦截未知的运行时异常
     */
    @ExceptionHandler(RuntimeException.class)
    public AjaxResult handleRuntimeException(RuntimeException e, HttpServletRequest request)
    {
        String requestURI = request.getRequestURI();
        log.error("请求地址'{}',发生未知异常.", requestURI, e);
        // Excel导出异常：返回更详细的错误信息便于排查
        String message = e.getMessage();
        if (StringUtils.isNotEmpty(message) && message.contains("Excel导出失败"))
        {
            return AjaxResult.error(message);
        }
        return AjaxResult.error("系统内部错误，请联系管理员");
    }

    /**
     * 异步请求超时（视频/图片流式代理等 StreamingResponseBody 场景）。
     * 此时响应 Content-Type 可能已是 video/mp4，若按 AjaxResult 返回会因无对应转换器
     * 再次抛 HttpMessageNotWritableException，这里显式以 JSON 返回 503 避免二次异常。
     */
    @ExceptionHandler(AsyncRequestTimeoutException.class)
    public ResponseEntity<String> handleAsyncRequestTimeoutException(AsyncRequestTimeoutException e)
    {
        log.warn("异步请求超时: {}", e.getMessage());
        return ResponseEntity.status(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE)
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"code\":503,\"msg\":\"请求超时，请重试\",\"data\":null}");
    }

    /**
     * 系统异常
     */
    @ExceptionHandler(Exception.class)
    public AjaxResult handleException(Exception e, HttpServletRequest request)
    {
        String requestURI = request.getRequestURI();
        log.error("请求地址'{}',发生系统异常.", requestURI, e);
        // Excel导出异常：返回更详细的错误信息便于排查
        String message = e.getMessage();
        if (StringUtils.isNotEmpty(message) && message.contains("Excel导出失败"))
        {
            return AjaxResult.error(message);
        }
        return AjaxResult.error("系统内部错误，请联系管理员");
    }

    /**
     * 自定义验证异常
     */
    @ExceptionHandler(BindException.class)
    public AjaxResult handleBindException(BindException e)
    {
        log.error(e.getMessage(), e);
        String message = e.getAllErrors().get(0).getDefaultMessage();
        return AjaxResult.error(message);
    }

    /**
     * 自定义验证异常
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Object handleMethodArgumentNotValidException(MethodArgumentNotValidException e)
    {
        log.error(e.getMessage(), e);
        String message = e.getBindingResult().getFieldError().getDefaultMessage();
        return AjaxResult.error(message);
    }

    /**
     * 数据库数据完整性异常（字段超长、非空约束等）
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public AjaxResult handleDataIntegrityViolationException(DataIntegrityViolationException e, HttpServletRequest request)
    {
        String requestURI = request.getRequestURI();
        log.error("请求地址'{}',数据完整性校验失败.", requestURI, e);
        Throwable cause = e.getCause();
        if (cause instanceof SQLIntegrityConstraintViolationException)
        {
            String msg = cause.getMessage();
            if (msg != null && msg.contains("Data too long"))
            {
                return AjaxResult.error("输入内容过长，请检查后重试");
            }
            if (msg != null && msg.contains("cannot be null"))
            {
                return AjaxResult.error("存在必填字段未填写，请检查后重试");
            }
        }
        return AjaxResult.error("数据校验失败，请检查输入内容");
    }

    /**
     * 唯一键冲突异常（重复单号、重复编码等）
     */
    @ExceptionHandler(DuplicateKeyException.class)
    public AjaxResult handleDuplicateKeyException(DuplicateKeyException e, HttpServletRequest request)
    {
        String requestURI = request.getRequestURI();
        log.error("请求地址'{}',唯一键冲突.", requestURI, e);
        String msg = e.getCause() != null ? e.getCause().getMessage() : e.getMessage();
        if (msg != null)
        {
            if (msg.contains("uk_bill_no") || msg.contains("bill_no"))
            {
                return AjaxResult.error("单号已存在，请勿重复提交");
            }
            if (msg.contains("uk_enterprise_code") || msg.contains("enterprise_code"))
            {
                return AjaxResult.error("企业编码已存在，请勿重复创建");
            }
            if (msg.contains("uk_product_code") || msg.contains("product_code"))
            {
                return AjaxResult.error("产品编码已存在，请勿重复创建");
            }
        }
        return AjaxResult.error("数据已存在，请勿重复操作");
    }

    /**
     * 演示模式异常
     */
    @ExceptionHandler(DemoModeException.class)
    public AjaxResult handleDemoModeException(DemoModeException e)
    {
        return AjaxResult.error("演示模式，不允许操作");
    }
}
