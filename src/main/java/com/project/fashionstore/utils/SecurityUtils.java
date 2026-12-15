package com.project.fashionstore.utils;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public class SecurityUtils {

    // Kiem tra nhanh user dang dang nhap co quyen ADMIN hay khong
    public static boolean isAdmin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        // Neu chua dang nhap hoac la khach vang lai (anonymousUser) thi tra ve false
        if (authentication == null ||
                authentication.getAuthorities() == null ||
                authentication.getPrincipal().equals("anonymousUser")) {
            return false;
        }

        // Duyet danh sach quyen xem co ADMIN hoac ROLE_ADMIN khong
        return authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ADMIN") ||
                        a.getAuthority().equals("ROLE_ADMIN"));
    }
}
