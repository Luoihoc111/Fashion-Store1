package com.project.fashionstore.responses;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;

import java.util.Date;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class LoginResponse {
    @JsonProperty("message")
    private String message;

    @JsonProperty("token")
    private String token;

    @JsonProperty("user_name")
    private String nameuser;

    @JsonProperty("user_id")
    private Long userid;

    @JsonProperty("phone_number")
    private String phonenumber;

    @JsonProperty("address")
    private String address;


    @JsonProperty("date")
    private Date dateOfBirth;
}
