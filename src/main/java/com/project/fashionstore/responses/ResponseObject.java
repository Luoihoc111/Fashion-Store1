package com.project.fashionstore.responses;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;
import org.springframework.http.HttpStatus;

@Data
@Builder
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ResponseObject {

    @JsonProperty("message")
    private String message;

    @JsonProperty("status")
    private HttpStatus status;

    @JsonProperty("data")
    private Object data;

    // Constructor cũ để tương thích ngược
    public ResponseObject(String message, HttpStatus status, Object data) {
        this.message = message;
        this.status = status;
        this.data = data;
    }

    // ===== STATIC FACTORY METHODS =====

    /**
     * Trả về response thành công
     */
    public static ResponseObject success(Object data) {
        return ResponseObject.builder()
                .message("Success")
                .status(HttpStatus.OK)
                .data(data)
                .build();
    }

    /**
     * Trả về response thành công với message tùy chỉnh
     */
    public static ResponseObject success(String message, Object data) {
        return ResponseObject.builder()
                .message(message)
                .status(HttpStatus.OK)
                .data(data)
                .build();
    }

    /**
     * Trả về response created (201)
     */
    public static ResponseObject created(String message, Object data) {
        return ResponseObject.builder()
                .message(message)
                .status(HttpStatus.CREATED)
                .data(data)
                .build();
    }

    /**
     * Trả về response lỗi
     */
    public static ResponseObject error(HttpStatus status, String message) {
        return ResponseObject.builder()
                .message(message)
                .status(status)
                .data(null)
                .build();
    }

    /**
     * Trả về response lỗi có data
     */
    public static ResponseObject error(HttpStatus status, String message, Object data) {
        return ResponseObject.builder()
                .message(message)
                .status(status)
                .data(data)
                .build();
    }
}