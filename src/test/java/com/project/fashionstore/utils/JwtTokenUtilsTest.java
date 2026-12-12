package com.project.fashionstore.utils;

import com.project.fashionstore.entity.Role;
import com.project.fashionstore.entity.User;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.security.SignatureException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;

class JwtTokenUtilsTest {

    // Base64 of >= 32 bytes for HS256
    private static final String TEST_SECRET = "dGhpc2lzYXRlc3RzZWNyZXRrZXlmb3Jqd3R0b2tlbnRlc3Rpbmc1MTI=";
    private JwtTokenUtils jwtTokenUtils;

    @BeforeEach
    void setUp() {
        jwtTokenUtils = new JwtTokenUtils();
        ReflectionTestUtils.setField(jwtTokenUtils, "secretKey", TEST_SECRET);
        ReflectionTestUtils.setField(jwtTokenUtils, "expiration", 3600);
    }

    @ParameterizedTest
    @CsvSource({
            "USER, ROLE_USER",
            "ROLE_ADMIN, ROLE_ADMIN",
            "STAFF, ROLE_STAFF"
    })
    void generateToken_nhieuVaiTroKhacNhau_chuanHoaPrefixRoleVaTrichXuatDung(String inputRole, String expectedRole) throws Exception {
        // Arrange
        User user = User.builder()
                .id(13L)
                .phoneNumber("0378253676")
                .password("encoded-pass")
                .active(true)
                .role(Role.builder().id(1L).name(inputRole).build())
                .build();

        // Act
        String token = jwtTokenUtils.generateToken(user);

        // Assert
        assertNotNull(token);
        assertEquals(3, token.split("\\.").length);
        assertEquals("0378253676", jwtTokenUtils.extractPhoneNumber(token));
        assertEquals(13L, jwtTokenUtils.extractUserId(token));
        assertEquals(expectedRole, jwtTokenUtils.extractRole(token));
    }

    @Test
    void isTokenExpired_tokenConHan_traVeFalse() throws Exception {
        // Arrange
        User user = createSampleUser("0900000001", "USER");
        String token = jwtTokenUtils.generateToken(user);

        // Act
        boolean expired = jwtTokenUtils.isTokenExpired(token);

        // Assert
        assertFalse(expired);
    }

    @Test
    void isTokenExpired_tokenHetHan_nemExpiredJwtException() throws Exception {
        // Arrange: boundary expiration in the past
        ReflectionTestUtils.setField(jwtTokenUtils, "expiration", -10);
        User user = createSampleUser("0900000001", "USER");
        String expiredToken = jwtTokenUtils.generateToken(user);

        // Act & Assert
        assertThrows(ExpiredJwtException.class, () -> jwtTokenUtils.isTokenExpired(expiredToken));
    }

    @Test
    void extractPhoneNumber_tokenBiSuaChuKy_nemSignatureException() throws Exception {
        // Arrange
        User user = createSampleUser("0900000001", "USER");
        String token = jwtTokenUtils.generateToken(user);
        String[] parts = token.split("\\.");
        String tamperedSig = parts[2].charAt(0) == 'a' ? "b" + parts[2].substring(1) : "a" + parts[2].substring(1);
        String tamperedToken = parts[0] + "." + parts[1] + "." + tamperedSig;

        // Act & Assert
        assertThrows(SignatureException.class, () -> jwtTokenUtils.extractPhoneNumber(tamperedToken));
    }

    @Test
    void validateToken_dungUserVaConHan_traVeTrue() throws Exception {
        // Arrange
        User user = createSampleUser("0378253676", "USER");
        String token = jwtTokenUtils.generateToken(user);

        // Act
        boolean isValid = jwtTokenUtils.validateToken(token, user);

        // Assert
        assertTrue(isValid);
    }

    @Test
    void validateToken_saiUserHoacTokenHong_traVeFalse() throws Exception {
        // Arrange
        User owner = createSampleUser("0378253676", "USER");
        User otherUser = createSampleUser("0999999999", "USER");
        String token = jwtTokenUtils.generateToken(owner);

        // Act
        boolean wrongUserResult = jwtTokenUtils.validateToken(token, otherUser);
        boolean malformedResult = jwtTokenUtils.validateToken("not.a.valid.jwt", owner);

        // Assert
        assertFalse(wrongUserResult);
        assertFalse(malformedResult);
    }

    private User createSampleUser(String phone, String roleName) {
        return User.builder()
                .id(1L)
                .phoneNumber(phone)
                .password("secret")
                .active(true)
                .role(Role.builder().id(1L).name(roleName).build())
                .build();
    }
}
