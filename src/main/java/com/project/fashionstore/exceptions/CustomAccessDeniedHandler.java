package com.project.fashionstore.exceptions;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.project.fashionstore.responses.ResponseObject;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * Xử lý khi user đã login nhưng không có quyền truy cập resource
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class CustomAccessDeniedHandler implements AccessDeniedHandler {

    private final ObjectMapper objectMapper;

    @Override
    public void handle(HttpServletRequest request,
                       HttpServletResponse response,
                       AccessDeniedException accessDeniedException) throws IOException {

        log.warn("❌ Access denied for user to: {} - {}",
                request.getRequestURI(), accessDeniedException.getMessage());

        // Tạo response với ResponseObject
        ResponseObject responseObject = ResponseObject.error(
                HttpStatus.FORBIDDEN,
                "Bạn không có quyền truy cập tài nguyên này."
        );

        response.setStatus(HttpStatus.FORBIDDEN.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(objectMapper.writeValueAsString(responseObject));
    }
}