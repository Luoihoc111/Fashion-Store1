package com.project.fashionstore.utils;

import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;

import java.util.Locale;

@RequiredArgsConstructor
@Component
public class LocalizationUtils {

    private final MessageSource messageSource;

    // Lay cau thong bao da ngon ngu (vi/en) trong file messages_*.properties theo messageKey
    public String getMessage(String messageKey, Object... params) {
        Locale locale = LocaleContextHolder.getLocale();
        try {
            return messageSource.getMessage(messageKey, params, locale);
        } catch (Exception e) {
            // QUAN TRỌNG: Nếu không tìm thấy key, trả về chính key đó để không bị lỗi 500
            return messageKey;
        }
    }
}