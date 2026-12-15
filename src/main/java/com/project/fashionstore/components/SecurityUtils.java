package com.project.fashionstore.components;
import com.project.fashionstore.entity.User;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component // Bean dung lay thong tin User dang dang nhap tu SecurityContextHolder
public class SecurityUtils {

    // Lay doi tuong User da duoc JwtTokenFilter xac thuc o request hien tai
    public User getLoggedInUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof User) {
            return (User) authentication.getPrincipal();
        }
        return null;
    }
}
