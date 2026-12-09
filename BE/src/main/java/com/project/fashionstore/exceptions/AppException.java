package com.project.fashionstore.exceptions;

import com.project.fashionstore.enums.ErrorCode;
import lombok.Getter;

@Getter
public class AppException extends RuntimeException {

    private final ErrorCode errorCode;
    private final String messageKey;
    private final Object[] params;
    private final Object data;

    public AppException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
        this.messageKey = null;
        this.params = null;
        this.data = null;
    }

    public AppException(ErrorCode errorCode, String customMessage) {
        super(customMessage);
        this.errorCode = errorCode;
        this.messageKey = customMessage;
        this.params = null;
        this.data = null;
    }

    public AppException(ErrorCode errorCode, String customMessage, Object data) {
        super(customMessage);
        this.errorCode = errorCode;
        this.messageKey = customMessage;
        this.params = null;
        this.data = data;
    }

    public AppException(ErrorCode errorCode, String messageKey, Object... params) {
        super(messageKey);
        this.errorCode = errorCode;
        this.messageKey = messageKey;
        this.params = params;
        this.data = null;
    }

    public static AppException withData(ErrorCode errorCode, String messageKey, Object data, Object... params) {
        AppException ex = new AppException(errorCode, messageKey, params);
        return new AppException(errorCode, messageKey, data, params);
    }

    private AppException(ErrorCode errorCode, String messageKey, Object data, Object[] params) {
        super(messageKey);
        this.errorCode = errorCode;
        this.messageKey = messageKey;
        this.params = params;
        this.data = data;
    }

}