package com.project.fashionstore.utils;

import com.project.fashionstore.entity.User;
import com.project.fashionstore.enums.ErrorCode;
import com.project.fashionstore.exceptions.AppException;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import java.security.Key;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

@Component
@RequiredArgsConstructor
@Slf4j
public class JwtTokenUtils {

    @Value("${jwt.expiration}")
    private int expiration;

    @Value("${jwt.secretKey}")
    private String secretKey;

    public String generateToken(User user) throws Exception {
        // user la 1 java object entity
        // tao 1 map chua cac thong tin dinh nghua
        Map<String, Object> claims = new HashMap<>();
        claims.put("phoneNumber", user.getPhoneNumber());// Luu sdt vo token
        claims.put("userId", user.getId());// luu id vao token

        String roleName = user.getRole().getName();
        if (!roleName.startsWith("ROLE_")) {
            roleName = "ROLE_" + roleName;
        }
        claims.put("roles", roleName);// Luu quyen vao token

        try {
            String token = Jwts.builder()
                    .setClaims(claims)// Toan bo dl tren vao payload
                    .setSubject(user.getPhoneNumber())// dat dinh danh chinh (subject) la sdt
                    .setIssuedAt(new Date(System.currentTimeMillis())) // thoi gin tao tokemn
                    .setExpiration(new Date(System.currentTimeMillis() + expiration * 1000L))// thoi gian het han
                    .signWith(getSignInKey(), SignatureAlgorithm.HS256)// Nén tất cả lại thành 1 chuỗi String hoàn chỉnh
                                                                       // (gồm 3 phần Header.Payload.Signature)
                    .compact();

            log.debug("Generated JWT token for user: {}", user.getPhoneNumber());
            return token;

        } catch (Exception e) {
            log.error("Cannot create JWT token for user: {}", user.getPhoneNumber(), e);
            throw new AppException(ErrorCode.INTERNAL_ERROR, "Không thể tạo JWT token: " + e.getMessage());
        }
    }

    // Chuyen chuoi secretKey dang Base64 trong application.yml thanh khoa bi mat de ky JWT
    private Key getSignInKey() {
        byte[] keyBytes = Decoders.BASE64.decode(secretKey);
        return Keys.hmacShaKeyFor(keyBytes);
    }

    // Dung khoa bi mat kiem tra chu ky JWT; hop le thi mo phan Payload (Claims) tra ve
    private Claims extractAllClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(getSignInKey()) // Goi ham getSignInKey() o JwtTokenUtils.java (dong 67)
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    // Ham dung chung de rut 1 thong tin bat ky tu trong Claims (theo ham truyen vao)
    public <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        final Claims claims = this.extractAllClaims(token); // Goi ham extractAllClaims() o JwtTokenUtils.java (dong 73)
        return claimsResolver.apply(claims);
    }

    // Kiem tra xem token da qua thoi diem het han (exp) hay chua
    public boolean isTokenExpired(String token) {
        Date expirationDate = this.extractClaim(token, Claims::getExpiration); // Goi ham extractClaim() o JwtTokenUtils.java (dong 82)
        return expirationDate.before(new Date());
    }

    // Rut so dien thoai chu the tu truong "sub" trong Payload cua JWT
    public String extractPhoneNumber(String token) {
        return extractClaim(token, Claims::getSubject); // Goi ham extractClaim() o JwtTokenUtils.java (dong 82)
    }

    // Rut ten vai tro (roles) duoc luu trong Payload cua JWT
    public String extractRole(String token) {
        return extractClaim(token, claims -> claims.get("roles", String.class)); // Goi ham extractClaim() o JwtTokenUtils.java (dong 82)
    }

    // Rut userId duoc luu trong Payload cua JWT
    public Long extractUserId(String token) {
        return extractClaim(token, claims -> claims.get("userId", Long.class)); // Goi ham extractClaim() o JwtTokenUtils.java (dong 82)
    }

    // Xac minh token co dung la cua userDetails va con han su dung khong
    public boolean validateToken(String token, UserDetails userDetails) {
        try {
            String phoneNumber = extractPhoneNumber(token); // Goi ham extractPhoneNumber() o JwtTokenUtils.java (dong 94)
            boolean isValid = (phoneNumber.equals(userDetails.getUsername())) && !isTokenExpired(token); // Goi ham isTokenExpired() o JwtTokenUtils.java (dong 88)

            if (!isValid) {
                log.warn("Token validation failed for user: {}", phoneNumber);
            }

            return isValid;

        } catch (Exception e) {
            log.error("Error validating token", e);
            return false;
        }
    }
}