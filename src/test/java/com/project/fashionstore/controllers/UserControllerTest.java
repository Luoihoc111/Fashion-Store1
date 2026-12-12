package com.project.fashionstore.controllers;

import com.project.fashionstore.entity.Role;
import com.project.fashionstore.entity.User;
import com.project.fashionstore.exceptions.GlobalExceptionHandle;
import com.project.fashionstore.services.UserAddressService;
import com.project.fashionstore.services.UserService;
import com.project.fashionstore.services.impl.TokenServiceImpl;
import com.project.fashionstore.utils.JwtTokenUtils;
import com.project.fashionstore.utils.LocalizationUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.support.StaticMessageSource;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class UserControllerTest {

    @Mock
    private UserService userService;
    @Mock
    private UserAddressService userAddressService;
    @Mock
    private LocalizationUtils localizationUtils;
    @Mock
    private JwtTokenUtils jwtTokenUtils;
    @Mock
    private UserDetailsService userDetailsService;
    @Mock
    private TokenServiceImpl tokenService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        lenient().when(localizationUtils.getMessage(anyString())).thenAnswer(inv -> inv.getArgument(0));
        UserController controller = new UserController(
                userService,
                userAddressService,
                localizationUtils,
                jwtTokenUtils,
                userDetailsService,
                tokenService
        );
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandle(new StaticMessageSource()))
                .addPlaceholderValue("api.prefix", "/api/v1")
                .build();
    }

    @Test
    void createUser_matKhauNhapLaiKhongKhop_traVe400BadRequestVaKhongGoiService() throws Exception {
        // Arrange
        String payload = """
                {
                  "fullname": "Nguyen Van A",
                  "phone_number": "0378253676",
                  "password": "password123",
                  "retype_password": "password456"
                }
                """;

        // Act & Assert
        mockMvc.perform(post("/api/v1/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("user.register.password_not_match"));

        verify(userService, never()).createUser(any());
    }

    @Test
    void createUser_duLieuHopLe_traVe200OkVaThongTinUser() throws Exception {
        // Arrange
        Role role = Role.builder().id(2L).name("USER").build();
        User saved = User.builder()
                .id(13L)
                .fullName("Nguyen Van A")
                .phoneNumber("0378253676")
                .active(true)
                .role(role)
                .build();
        when(userService.createUser(any())).thenReturn(saved);

        String payload = """
                {
                  "fullname": "Nguyen Van A",
                  "phone_number": "0378253676",
                  "password": "password123",
                  "retype_password": "password123"
                }
                """;

        // Act & Assert
        mockMvc.perform(post("/api/v1/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("user.register.success"))
                .andExpect(jsonPath("$.user.id").value(13));

        verify(userService, times(1)).createUser(any());
    }

    @Test
    void login_thongTinHopLe_traVe200OkVaLuuToken() throws Exception {
        // Arrange
        Role role = Role.builder().id(2L).name("USER").build();
        User user = User.builder()
                .id(13L)
                .fullName("Đoàn Tiến Đạt")
                .phoneNumber("0378253676")
                .address("Hà Nội")
                .active(true)
                .role(role)
                .build();

        when(userService.login("0378253676", "123456")).thenReturn("jwt.abc.xyz");
        when(jwtTokenUtils.extractPhoneNumber("jwt.abc.xyz")).thenReturn("0378253676");
        when(userDetailsService.loadUserByUsername("0378253676")).thenReturn(user);

        String payload = """
                {
                  "phone_number": "0378253676",
                  "password": "123456"
                }
                """;

        // Act & Assert
        mockMvc.perform(post("/api/v1/users/login")
                        .header("User-Agent", "Mozilla/5.0")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("jwt.abc.xyz"))
                .andExpect(jsonPath("$.user_id").value(13))
                .andExpect(jsonPath("$.phone_number").value("0378253676"));

        verify(tokenService, times(1)).addToken(user, "jwt.abc.xyz", false);
    }
}
