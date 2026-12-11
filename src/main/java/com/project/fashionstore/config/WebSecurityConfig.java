package com.project.fashionstore.config;

import com.project.fashionstore.exceptions.CustomAccessDeniedHandler;
import com.project.fashionstore.exceptions.CustomAuthenticationEntryPoint;
import com.project.fashionstore.filters.JwtTokenFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

@Configuration
@EnableWebSecurity // La chan bao ve web(khoa het moi API tru khi dc cho )phep
@EnableMethodSecurity // Cho phep dung @PreAuthorize de phan quyen chi tiet trong controller
@RequiredArgsConstructor // tu dong sin ra contructor nhan vao cac thanh phan
public class WebSecurityConfig {

        private final JwtTokenFilter jwtTokenFilter;// Dung de ktra JWT
        private final CustomAccessDeniedHandler customAccessDeniedHandler; // Tra ve 403 neu dang nhap k du quyen
        private final CustomAuthenticationEntryPoint customAuthenticationEntryPoint;// 401 neu ch dang nhap

        @Value("${api.prefix}")
        private String apiPrefix;

        @Bean
        public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
                http
                                .csrf(AbstractHttpConfigurer::disable)// Tắt cơ chế CSRF truyền thống dùng cho web
                                                                      // server-side cookie, vì app mình dùng REST API +
                                                                      // JWT Token.
                                .cors(cors -> cors.configurationSource(corsConfigurationSource()))// Cho phep FE goi APi
                                                                                                  // k bi chan
                                .sessionManagement(session -> session
                                                .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                                // Stateless Server không lưu "ai đang đăng nhập" trong RAM nữa. Mọi request gửi
                                // lên đều tự lo thân, phải tự cầm theo "thẻ chứng minh" là JWT
                                .authorizeHttpRequests(requests -> {
                                        requests
                                                        .requestMatchers(
                                                                        String.format("%s/users/register", apiPrefix),
                                                                        String.format("%s/users/login", apiPrefix),
                                                                        "/actuator/health")
                                                        .permitAll()
                                                        // Ai dang nhap cx goi dc

                                                        .requestMatchers(
                                                                        String.format("%s/*/public/**", apiPrefix))
                                                        .permitAll()
                                                        // Vi du xem anh sp binh luan cong khai

                                                        .requestMatchers(
                                                                        String.format("%s/*/user/**", apiPrefix))
                                                        .hasAnyRole("USER", "MEMBER", "ADMIN")
                                                        // Can dang nhap

                                                        .requestMatchers(
                                                                        String.format("%s/*/admin/**", apiPrefix))
                                                        .authenticated()
                                                        // Phai la admin

                                                        .anyRequest().authenticated();
                                })

                                .addFilterBefore(jwtTokenFilter, UsernamePasswordAuthenticationFilter.class)
                                // chèn bộ lọc A (jwtTokenFilter(chan request danbg nhap = form)) vào đứng ngay
                                // Truoc bộ lọc B (UsernamePasswordAuthenticationFilter) trong chuỗi kiểm tra
                                .exceptionHandling(exception -> exception
                                                .authenticationEntryPoint(customAuthenticationEntryPoint)
                                                .accessDeniedHandler(customAccessDeniedHandler));

                return http.build();
        }

        @Bean
        public CorsConfigurationSource corsConfigurationSource() {
                CorsConfiguration configuration = new CorsConfiguration();
                configuration.setAllowedOrigins(List.of("*"));
                configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
                configuration.setAllowedHeaders(Arrays.asList("Authorization", "Content-Type", "x-auth-token"));
                configuration.setExposedHeaders(List.of("x-auth-token"));
                UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
                source.registerCorsConfiguration("/**", configuration);
                return source;
        }

        @Bean
        public LocaleResolver localeResolver() {
                AcceptHeaderLocaleResolver localeResolver = new AcceptHeaderLocaleResolver();
                localeResolver.setDefaultLocale(new Locale("vi", "VN"));
                return localeResolver;
        }
}
