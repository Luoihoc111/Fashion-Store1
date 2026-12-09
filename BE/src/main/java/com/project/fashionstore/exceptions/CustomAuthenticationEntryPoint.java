package com.project.fashionstore.exceptions;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.project.fashionstore.responses.ResponseObject;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * Xử lý khi user chưa đăng nhập mà cố truy cập resource cần authentication
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class CustomAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final ObjectMapper objectMapper;

    @Override
    public void commence(HttpServletRequest request,
                         HttpServletResponse response,
                         AuthenticationException authException) throws IOException {

        log.warn("❌ Unauthenticated access attempt to: {} - {}",
                request.getRequestURI(), authException.getMessage());

        // Tạo response với ResponseObject
        ResponseObject responseObject = ResponseObject.error(
                HttpStatus.UNAUTHORIZED,
                "Bạn chưa đăng nhập. Vui lòng đăng nhập để tiếp tục."
        );

        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(objectMapper.writeValueAsString(responseObject));
    }
}