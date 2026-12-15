package com.project.fashionstore.config;

import com.project.fashionstore.repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
@RequiredArgsConstructor
@Slf4j
public class SecurityConfig {

    private final UserRepository userRepository;

    // Bean cung cap cach load thong tin User tu DB theo so dien thoai cho Spring Security
    @Bean
    public UserDetailsService userDetailsService() {
        log.info("Load UserDetailsService");
        return phone -> userRepository.findByPhoneNumber(phone)
                .orElseThrow(() -> new UsernameNotFoundException(
                        "User not found with phone: " + phone));
    }

    // Bean ma hoa mat khau bang thuat toan BCrypt (bam 1 chieu, khong dich nguoc duoc)
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // Ket noi UserDetailsService va PasswordEncoder de kiem tra dang nhap khi goi authenticate()
    @Bean
    public AuthenticationProvider authenticationProvider() {
        log.info("Authentication Provider initialized");
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService()); // Goi userDetailsService() o SecurityConfig.java (dong 26)
        provider.setPasswordEncoder(passwordEncoder()); // Goi passwordEncoder() o SecurityConfig.java (dong 34)
        return provider;
    }

    // Bean quan ly xac thuc chinh, duoc UserServiceImpl goi khi login
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        log.info("Authentication Manager initialized");
        return config.getAuthenticationManager();
    }
}
