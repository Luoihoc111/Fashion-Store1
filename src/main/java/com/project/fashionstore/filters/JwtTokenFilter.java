package com.project.fashionstore.filters;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.project.fashionstore.repositories.TokenRepository;
import com.project.fashionstore.utils.JwtTokenUtils;
import com.project.fashionstore.entity.User;
import com.project.fashionstore.enums.ErrorCode;
import com.project.fashionstore.responses.ResponseObject;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class JwtTokenFilter extends OncePerRequestFilter {

    @Value("${api.prefix}")
    private String apiPrefix;

    private final JwtTokenUtils jwtTokenUtil;
    private final UserDetailsService userDetailsService;
    private final ObjectMapper objectMapper;
    private final TokenRepository tokenRepository;

    // Mọi request đi vào Backend đều phải đi qua hàm doFilterInternal tại
    // JwtTokenFilter.java trước khi chạm tới Controller:
    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain) throws ServletException, IOException {

        String requestURI = request.getRequestURI();
        String authHeader = request.getHeader("Authorization");

        log.debug("========================================");
        log.debug("🔍 REQUEST URI: {}", requestURI);
        log.debug("🔍 METHOD: {}", request.getMethod());
        log.debug("🔍 AUTH HEADER: {}", authHeader != null ? "Bearer ***" : "null");

        try {
            // Ham isBypassToken se xem URL nay co can xac thuc k k thi cho qua (goi isBypassToken() o JwtTokenFilter.java dong 131)
            // Giu danh sach nhung url k can dang nhap (/users/login, /users/register, /products/public, /categories/public, /cart/public, /payment/public...)
            if (isBypassToken(request)) {
                log.debug("✅ BYPASSED - No auth needed for: {}", requestURI);
                filterChain.doFilter(request, response);
                return;
            }
            // neu token null hoac ko bat dau bang Bearer (chua login) day xuong WebSecurityConfig -> API tra loi 401
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                log.debug("❌ Missing or invalid Authorization header");
                filterChain.doFilter(request, response);
                return;
            }
            // cat bo 7 ki tu dau la "Bearer " de lay ra dung chuoi JWT
            final String token = authHeader.substring(7);
            log.debug("🔑 Processing JWT token");
            // Dung secretKey de giai ma JWT va rut phoneNumber (goi extractPhoneNumber() o JwtTokenUtils.java dong 94)
            final String phoneNumber = jwtTokenUtil.extractPhoneNumber(token);
            log.debug("📱 Extracted phone: {}", phoneNumber);

            if (phoneNumber != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                // rut thong tin user tu database
                User userDetails = (User) userDetailsService.loadUserByUsername(phoneNumber);
                log.debug("👤 User loaded: {}", userDetails.getUsername());
                log.debug("🔐 User authorities: {}", userDetails.getAuthorities());

                // ktra token con han k va ktra signature JWT (goi validateToken() o JwtTokenUtils.java dong 109)
                if (jwtTokenUtil.validateToken(token, userDetails)) {
                    boolean isTokenValid = tokenRepository.findByToken(token)
                            .map(t -> !t.isExpired() && !t.isRevoked()) // ktra token con song trong bang tokens k
                            .orElse(false);

                    if (!isTokenValid) {
                        // Token khong co trong DB hoac da bi dang xuat -> goi sendErrorResponse() o JwtTokenFilter.java dong 150
                        sendErrorResponse(response, ErrorCode.UNAUTHENTICATED,
                                "Token không hợp lệ hoặc đã bị đăng xuất");
                        return;
                    }
                    // Nếu mọi thứ hợp lệ, tạo đối tượng UsernamePasswordAuthenticationToken mang theo userDetails
                    // và userDetails.getAuthorities() (toàn bộ ROLE_... và Permission như PRODUCT_CREATE, ROLE_MANAGE),
                    // rồi cất vào SecurityContextHolder.getContext().setAuthentication(...) — "đóng dấu ĐÃ XÁC MINH" cho request hiện tại.
                    UsernamePasswordAuthenticationToken authenticationToken = new UsernamePasswordAuthenticationToken(
                            userDetails,
                            null,
                            userDetails.getAuthorities());

                    authenticationToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

                    SecurityContextHolder.getContext().setAuthentication(authenticationToken);

                    log.info("✅ User authenticated: {} with roles: {}",
                            phoneNumber, userDetails.getAuthorities());
                } else {
                    log.warn("❌ Token validation failed for user: {}", phoneNumber);
                    // Token sai/het han -> tra loi JSON 401 (goi sendErrorResponse() o JwtTokenFilter.java dong 150)
                    sendErrorResponse(response, ErrorCode.UNAUTHENTICATED, "Token không hợp lệ hoặc đã hết hạn");
                    return;
                }
            }

        } catch (Exception e) {
            log.error("❌ JWT Filter Exception: {}", e.getMessage(), e);
            // Loi giai ma token -> tra JSON 401 (goi sendErrorResponse() o JwtTokenFilter.java dong 150)
            sendErrorResponse(response, ErrorCode.UNAUTHENTICATED, "Lỗi xác thực: " + e.getMessage());
            return;
        }

        // Sau khi đã đóng dấu xong (hoặc bắt ngoại lệ nếu token lỗi/giả mạo),
        // request đi tiếp vào Controller để xử lý nghiệp vụ và kiểm tra @PreAuthorize.
        log.debug("========================================");
        filterChain.doFilter(request, response);
    }

    // Danh sach cac duong dan URL duoc bo qua khong can kiem tra JWT
    private boolean isBypassToken(@NonNull HttpServletRequest request) {
        final String requestPath = request.getServletPath();

        List<String> bypassPaths = Arrays.asList(
                String.format("%s/users/register", apiPrefix),
                String.format("%s/users/login", apiPrefix),
                String.format("%s/users/refreshToken", apiPrefix),
                String.format("%s/payment/public", apiPrefix),
                String.format("%s/products/public", apiPrefix),
                String.format("%s/categories/public", apiPrefix),
                String.format("%s/cart/public", apiPrefix),
                "/actuator/health",
                "/api-docs",
                "/swagger-ui",
                "/v3/api-docs");

        return bypassPaths.stream().anyMatch(requestPath::contains);
    }

    private void sendErrorResponse(HttpServletResponse response, ErrorCode errorCode, String message)
            throws IOException {

        ResponseObject responseObject = ResponseObject.error(
                errorCode.getStatusCode(),
                message);

        response.setStatus(errorCode.getStatusCode().value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(objectMapper.writeValueAsString(responseObject));
    }
}