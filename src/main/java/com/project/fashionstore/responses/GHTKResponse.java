package com.project.fashionstore.responses;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@JsonIgnoreProperties(ignoreUnknown = true)

public class GHTKResponse {
    private boolean success;
    private String message;
    @JsonProperty("error_code")
    private String errorCode;
    @JsonProperty("log_id")
    private String logId;
    private GHTKErrorResponse error;
    private OrderGHTKrespone order;

}
