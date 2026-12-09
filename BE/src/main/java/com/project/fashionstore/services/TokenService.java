package com.project.fashionstore.services;

import com.project.fashionstore.entity.Token;
import com.project.fashionstore.entity.User;
import org.springframework.stereotype.Service;

@Service

public interface TokenService {
    Token addToken(User user, String token, boolean isMobileDevice);
    Token refreshToken(String refreshToken, User user) throws Exception;
}
