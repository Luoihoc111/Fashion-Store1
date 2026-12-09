package com.project.fashionstore.responses;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class GHTKErrorResponse {
    private String code;
    @JsonProperty("partner_id")
    private String partnerId;
    @JsonProperty("ghtk_label")
    private String ghtkLabel;
    private String created;
    private int status;
}
