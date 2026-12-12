package com.project.fashionstore.services.impl;

import com.project.fashionstore.dtos.UserDTO;
import com.project.fashionstore.entity.Role;
import com.project.fashionstore.entity.User;
import com.project.fashionstore.enums.ErrorCode;
import com.project.fashionstore.exceptions.AppException;
import com.project.fashionstore.repositories.RoleRepository;
import com.project.fashionstore.repositories.UserRepository;
import com.project.fashionstore.utils.JwtTokenUtils;
import com.project.fashionstore.utils.LocalizationUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private RoleRepository roleRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtTokenUtils jwtTokenUtil;
    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private LocalizationUtils localizationUtils;

    private UserServiceImpl userService;

    @BeforeEach
    void setUp() {
        lenient().when(localizationUtils.getMessage(anyString())).thenAnswer(inv -> inv.getArgument(0));
        userService = new UserServiceImpl(
                userRepository,
                roleRepository,
                passwordEncoder,
                jwtTokenUtil,
                authenticationManager,
                localizationUtils
        );
    }

    @Test
    void createUser_nguoiDungDauTien_ganRoleAdminVaLuuDungMotLan() {
        // Arrange
        UserDTO dto = UserDTO.builder()
                .fullName("Admin User")
                .phoneNumber("0900000001")
                .password("123456")
                .retypePassword("123456")
                .address("Hà Nội")
                .build();
        Role adminRole = Role.builder().id(1L).name("ADMIN").build();

        when(userRepository.existsByPhoneNumber("0900000001")).thenReturn(false);
        when(userRepository.count()).thenReturn(0L);
        when(roleRepository.findByName("ADMIN")).thenReturn(Optional.of(adminRole));
        when(passwordEncoder.encode("123456")).thenReturn("$2a$10$encoded");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(1L);
            return u;
        });

        // Act
        User created = userService.createUser(dto);

        // Assert
        assertEquals(1L, created.getId());
        assertEquals("ADMIN", created.getRole().getName());
        assertEquals("$2a$10$encoded", created.getPassword());
        assertTrue(created.getActive());
        verify(userRepository, times(1)).save(any(User.class));
    }

    @Test
    void createUser_daCoNguoiDung_ganRoleUser() {
        // Arrange
        UserDTO dto = UserDTO.builder()
                .fullName("Normal User")
                .phoneNumber("0900000002")
                .password("123456")
                .retypePassword("123456")
                .build();
        Role userRole = Role.builder().id(2L).name("USER").build();

        when(userRepository.existsByPhoneNumber("0900000002")).thenReturn(false);
        when(userRepository.count()).thenReturn(5L);
        when(roleRepository.findByName("USER")).thenReturn(Optional.of(userRole));
        when(passwordEncoder.encode("123456")).thenReturn("hashed");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        // Act
        User created = userService.createUser(dto);

        // Assert
        assertEquals("USER", created.getRole().getName());
        verify(roleRepository, times(1)).findByName("USER");
        verify(userRepository, times(1)).save(any(User.class));
    }

    @Test
    void createUser_soDienThoaiDaTonTai_nemAppExceptionVaKhongLuu() {
        // Arrange
        UserDTO dto = UserDTO.builder()
                .fullName("Duplicate User")
                .phoneNumber("0378253676")
                .password("123456")
                .retypePassword("123456")
                .build();
        when(userRepository.existsByPhoneNumber("0378253676")).thenReturn(true);

        // Act & Assert
        AppException ex = assertThrows(AppException.class, () -> userService.createUser(dto));
        assertEquals(ErrorCode.USER_EXISTED, ex.getErrorCode());
        verify(userRepository, never()).save(any());
    }

    @Test
    void login_taiKhoanHopLe_traVeJwtToken() throws Exception {
        // Arrange
        Role role = Role.builder().id(2L).name("USER").build();
        User user = User.builder()
                .id(13L)
                .phoneNumber("0378253676")
                .password("$2a$10$hash")
                .active(true)
                .role(role)
                .build();

        when(userRepository.findByPhoneNumber("0378253676")).thenReturn(Optional.of(user));
        when(jwtTokenUtil.generateToken(user)).thenReturn("jwt.token.value");

        // Act
        String token = userService.login("0378253676", "123456");

        // Assert
        assertEquals("jwt.token.value", token);
        verify(authenticationManager, times(1)).authenticate(any(UsernamePasswordAuthenticationToken.class));
        verify(jwtTokenUtil, times(1)).generateToken(user);
    }

    @Test
    void login_taiKhoanBiKhoa_nemUserBlockedVaKhongXacThuc() throws Exception {
        // Arrange
        User blockedUser = User.builder()
                .id(15L)
                .phoneNumber("0900000009")
                .password("hash")
                .active(false)
                .build();
        when(userRepository.findByPhoneNumber("0900000009")).thenReturn(Optional.of(blockedUser));

        // Act & Assert
        AppException ex = assertThrows(AppException.class, () -> userService.login("0900000009", "123456"));
        assertEquals(ErrorCode.USER_BLOCKED, ex.getErrorCode());
        verify(authenticationManager, never()).authenticate(any());
        verify(jwtTokenUtil, never()).generateToken(any());
    }

    @Test
    void login_khongTimThaySoDienThoai_nemUnauthorized() {
        // Arrange
        when(userRepository.findByPhoneNumber("0911111111")).thenReturn(Optional.empty());

        // Act & Assert
        AppException ex = assertThrows(AppException.class, () -> userService.login("0911111111", "123456"));
        assertEquals(ErrorCode.UNAUTHORIZED, ex.getErrorCode());
        verify(authenticationManager, never()).authenticate(any());
    }

    @ParameterizedTest
    @CsvSource({
            "123456, true",
            "wrongpass, false"
    })
    void verifyPassword_kiemTraMatKhau_traVeKetQuaTuongUng(String rawPassword, boolean expected) {
        // Arrange
        User user = User.builder().id(1L).phoneNumber("0378253676").password("encoded").build();
        when(userRepository.findByPhoneNumber("0378253676")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(rawPassword, "encoded")).thenReturn(expected);

        // Act
        boolean actual = userService.verifyPassword("0378253676", rawPassword);

        // Assert
        assertEquals(expected, actual);
    }
}
