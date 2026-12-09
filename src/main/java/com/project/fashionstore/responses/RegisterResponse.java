package com.project.fashionstore.responses;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.project.fashionstore.entity.User;
import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class RegisterResponse {
    @JsonProperty("message")
    private String message;

    @JsonProperty("user")
    private UserResponse user;
}
