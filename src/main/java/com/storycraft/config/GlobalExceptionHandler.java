package com.storycraft.config;

import com.storycraft.common.Result;
import lombok.extern.slf4j.Slf4j;
import org.apache.catalina.connector.ClientAbortException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import javax.servlet.http.HttpServletRequest;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.stream.Collectors;

/**
 * 全局异常处理器
 * 统一捕获并处理系统中的各种异常，返回详细的错误信息
 *
 * @author szzj
 * @date 2025/10/10
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 处理客户端中止异常（Broken pipe）
     *
     * 当客户端在下载大文件（如视频）时主动中止连接时，会抛出此异常
     * 此时响应已经开始发送，不应该试图返回新的 Result 对象，否则会导致：
     * "No converter for Result with preset Content-Type 'video/mp4'" 错误
     *
     * 因此这里直接返回 null，让 Tomcat 处理断开的连接
     */
    @ExceptionHandler(ClientAbortException.class)
    public void handleClientAbortException(ClientAbortException ex, HttpServletRequest request) {
        // 只记录调试信息，不返回任何响应体
        log.debug("客户端中止连接 - 请求路径: {}, 原因: {}",
                request.getRequestURI(), ex.getMessage());
        // 不返回任何响应，让 Tomcat 自动处理
    }

    /**
     * 处理参数校验异常 (Spring Validation)
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Result<String>> handleValidationException(MethodArgumentNotValidException ex, HttpServletRequest request) {
        log.error("参数校验异常: {}, 请求路径: {}", ex.getMessage(), request.getRequestURI());

        String errorMessage = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining("; "));

        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Result.fail(400, "参数校验失败: " + errorMessage));
    }

    /**
     * 处理绑定异常
     */
    @ExceptionHandler(BindException.class)
    public ResponseEntity<Result<String>> handleBindException(BindException ex, HttpServletRequest request) {
        log.error("参数绑定异常: {}, 请求路径: {}", ex.getMessage(), request.getRequestURI());

        String errorMessage = ex.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining("; "));

        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Result.fail(400, "参数绑定失败: " + errorMessage));
    }

    /**
     * 处理参数类型不匹配异常
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Result<String>> handleTypeMismatchException(MethodArgumentTypeMismatchException ex, HttpServletRequest request) {
        log.error("参数类型不匹配异常: {}, 请求路径: {}", ex.getMessage(), request.getRequestURI());

        String message = String.format("参数 '%s' 类型错误，期望类型: %s",
                ex.getName(),
                ex.getRequiredType() != null ? ex.getRequiredType().getSimpleName() : "未知");

        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Result.fail(400, message));
    }

    /**
     * 处理空指针异常
     */
    @ExceptionHandler(NullPointerException.class)
    public ResponseEntity<Result<String>> handleNullPointerException(NullPointerException ex, HttpServletRequest request) {
        log.error("空指针异常, 请求路径: {}", request.getRequestURI(), ex);

        String detailMessage = getDetailMessage(ex);

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Result.fail(500, "空指针异常: " + detailMessage));
    }

    /**
     * 处理非法参数异常
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Result<String>> handleIllegalArgumentException(IllegalArgumentException ex, HttpServletRequest request) {
        log.error("非法参数异常: {}, 请求路径: {}", ex.getMessage(), request.getRequestURI(), ex);

        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Result.fail(400, "非法参数: " + ex.getMessage()));
    }

    /**
     * 处理非法状态异常
     */
    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Result<String>> handleIllegalStateException(IllegalStateException ex, HttpServletRequest request) {
        log.error("非法状态异常: {}, 请求路径: {}", ex.getMessage(), request.getRequestURI(), ex);

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Result.fail(500, "非法状态: " + ex.getMessage()));
    }

    /**
     * 处理运行时异常
     */
    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<Result<String>> handleRuntimeException(RuntimeException ex, HttpServletRequest request) {
        log.error("运行时异常, 请求路径: {}", request.getRequestURI(), ex);

        String detailMessage = getDetailMessage(ex);

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Result.fail(500, "运行时异常: " + detailMessage));
    }

    /**
     * 处理所有未捕获的异常 (兜底处理)
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Result<String>> handleException(Exception ex, HttpServletRequest request) {
        log.error("系统异常, 请求路径: {}", request.getRequestURI(), ex);

        String detailMessage = getDetailMessage(ex);

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Result.fail(500, "系统异常: " + detailMessage));
    }

    /**
     * 获取异常详细信息（包括堆栈跟踪的前几行）
     */
    private String getDetailMessage(Exception ex) {
        StringBuilder sb = new StringBuilder();

        // 添加异常消息
        if (ex.getMessage() != null) {
            sb.append(ex.getMessage());
        } else {
            sb.append(ex.getClass().getSimpleName());
        }

        // 添加异常发生位置（堆栈跟踪的第一行）
        StackTraceElement[] stackTrace = ex.getStackTrace();
        if (stackTrace != null && stackTrace.length > 0) {
            StackTraceElement firstElement = stackTrace[0];
            sb.append(" at ")
              .append(firstElement.getClassName())
              .append(".")
              .append(firstElement.getMethodName())
              .append("(")
              .append(firstElement.getFileName())
              .append(":")
              .append(firstElement.getLineNumber())
              .append(")");
        }

        // 如果需要完整堆栈信息，取消以下注释
        // sb.append("\n完整堆栈信息:\n").append(getFullStackTrace(ex));

        return sb.toString();
    }

    /**
     * 获取完整的堆栈跟踪信息（可选，用于调试）
     */
    @SuppressWarnings("unused")
    private String getFullStackTrace(Exception ex) {
        StringWriter sw = new StringWriter();
        PrintWriter pw = new PrintWriter(sw);
        ex.printStackTrace(pw);
        return sw.toString();
    }
}
