package com.project.fashionstore.exceptions;

import com.project.fashionstore.enums.ErrorCode;
import com.project.fashionstore.responses.ResponseObject;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.security.SignatureException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import org.springframework.security.access.AccessDeniedException;

import java.sql.SQLException;
import java.text.MessageFormat;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice
@RequiredArgsConstructor
public class GlobalExceptionHandle extends ResponseEntityExceptionHandler {

    private final MessageSource messageSource;

    /**
     * Helper method để format message từ key và params
     */
    private String formatMessage(String messageKey, Object... params) {
        try {
            // Thử lấy message từ properties file
            String template = messageSource.getMessage(
                    messageKey,
                    null,
                    LocaleContextHolder.getLocale()
            );

            // Format với params nếu có
            if (params != null && params.length > 0) {
                return MessageFormat.format(template, params);
            }
            return template;

        } catch (Exception e) {
            // Fallback: nếu không tìm thấy key, trả về messageKey hoặc format trực tiếp
            if (params != null && params.length > 0) {
                return MessageFormat.format(messageKey, params);
            }
            return messageKey;
        }
    }

    /* ========================= APP EXCEPTION (BUSINESS ERROR) ========================= */
    @ExceptionHandler(AppException.class)
    public ResponseEntity<ResponseObject> handleAppException(AppException ex) {
        ErrorCode code = ex.getErrorCode();

        String message;
        if (ex.getMessageKey() != null && ex.getParams() != null && ex.getParams().length > 0) {
            message = formatMessage(ex.getMessageKey(), ex.getParams());
            log.warn("AppException: code={}, messageKey={}, params={}, formattedMessage={}",
                    code.getCode(), ex.getMessageKey(), ex.getParams(), message);
        }
        else if (ex.getMessageKey() != null) {
            message = formatMessage(ex.getMessageKey());
            log.warn("AppException: code={}, messageKey={}, formattedMessage={}",
                    code.getCode(), ex.getMessageKey(), message);
        }
        else {
            message = ex.getMessage();
            log.warn("AppException: code={}, message={}", code.getCode(), message);
        }

        return ResponseEntity
                .status(code.getStatusCode())
                .body(ResponseObject.error(
                        code.getStatusCode(),
                        message,
                        ex.getData()
                ));
    }

    /* ========================= JWT EXCEPTIONS ========================= */
    @ExceptionHandler(ExpiredJwtException.class)
    public ResponseEntity<ResponseObject> handleExpiredJwt(ExpiredJwtException ex) {
        log.warn("JWT expired: {}", ex.getMessage());
        String message = formatMessage("auth.error.token_expired");

        return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body(ResponseObject.error(
                        HttpStatus.UNAUTHORIZED,
                        message
                ));
    }

    @ExceptionHandler(MalformedJwtException.class)
    public ResponseEntity<ResponseObject> handleMalformedJwt(MalformedJwtException ex) {
        log.warn("Malformed JWT: {}", ex.getMessage());
        return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body(ResponseObject.error(
                        HttpStatus.UNAUTHORIZED,
                        "Token không đúng định dạng"
                ));
    }

    @ExceptionHandler(SignatureException.class)
    public ResponseEntity<ResponseObject> handleSignatureException(SignatureException ex) {
        log.warn("JWT signature invalid: {}", ex.getMessage());
        return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body(ResponseObject.error(
                        HttpStatus.UNAUTHORIZED,
                        "Token không hợp lệ"
                ));
    }

    /* ========================= AUTHENTICATION EXCEPTION ========================= */
    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ResponseObject> handleBadCredentials(BadCredentialsException ex) {
        log.warn("Bad credentials: {}", ex.getMessage());
        return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body(ResponseObject.error(
                        HttpStatus.UNAUTHORIZED,
                        "Tên đăng nhập hoặc mật khẩu không đúng"
                ));
    }

    /* ========================= VALIDATION ========================= */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            @NonNull MethodArgumentNotValidException ex,
            @NonNull HttpHeaders headers,
            @NonNull HttpStatusCode status,
            @NonNull WebRequest request) {

        Map<String, String> errors = new HashMap<>();
        for (FieldError f : ex.getBindingResult().getFieldErrors()) {
            errors.put(f.getField(), f.getDefaultMessage());
        }

        log.warn("Validation error: {}", errors);

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ResponseObject.error(
                        HttpStatus.BAD_REQUEST,
                        "Dữ liệu không hợp lệ",
                        errors
                ));
    }

    /* ========================= JSON ERROR ========================= */
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            @NonNull HttpMessageNotReadableException ex,
            @NonNull HttpHeaders headers,
            @NonNull HttpStatusCode status,
            @NonNull WebRequest request) {

        log.warn("Invalid JSON: {}", ex.getMessage());

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ResponseObject.error(
                        HttpStatus.BAD_REQUEST,
                        "JSON không đúng định dạng"
                ));
    }

    /* ========================= 404 NOT FOUND ========================= */
    @Override
    protected ResponseEntity<Object> handleNoHandlerFoundException(
            @NonNull NoHandlerFoundException ex,
            @NonNull HttpHeaders headers,
            @NonNull HttpStatusCode status,
            @NonNull WebRequest request) {

        log.warn("Endpoint not found: {}", ex.getRequestURL());

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(ResponseObject.error(
                        HttpStatus.NOT_FOUND,
                        "Không tìm thấy endpoint: " + ex.getRequestURL()
                ));
    }

    /* ========================= ACCESS DENIED ========================= */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ResponseObject> handleAccessDenied(AccessDeniedException ex) {
        log.warn("Access denied: {}", ex.getMessage());
        String message = formatMessage("auth.error.unauthorized");

        return ResponseEntity
                .status(HttpStatus.FORBIDDEN)
                .body(ResponseObject.error(
                        HttpStatus.FORBIDDEN,
                        message
                ));
    }

    /* ========================= SQL ERROR ========================= */
    @ExceptionHandler(SQLException.class)
    public ResponseEntity<ResponseObject> handleSQL(SQLException ex) {
        log.error("SQL Error: ", ex);

        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ResponseObject.error(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "Lỗi cơ sở dữ liệu"
                ));
    }

    /* ========================= RUNTIME ========================= */
    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<ResponseObject> handleRuntime(RuntimeException ex) {
        log.error("Runtime error:", ex);

        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ResponseObject.error(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "Lỗi hệ thống: " + ex.getMessage()
                ));
    }

    /* ========================= OTHER ERRORS ========================= */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ResponseObject> handleOther(Exception ex) {
        log.error("Unhandled exception:", ex);

        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ResponseObject.error(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "Lỗi không xác định: " + ex.getMessage()
                ));
    }
}