package com.project.fashionstore.responses;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.project.fashionstore.entity.UserAddress;
import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UserAddressResponse {
    private Long id;

    @JsonProperty("recipient_name")
    private String recipientName;

    @JsonProperty("phone_number")
    private String phoneNumber;

    @JsonProperty("address_detail")
    private String addressDetail;

    @JsonProperty("address_type")
    private String addressType;

    @JsonProperty("is_default")
    private Boolean isDefault;

    public static UserAddressResponse from(UserAddress address) {
        return UserAddressResponse.builder()
                .id(address.getId())
                .recipientName(address.getRecipientName())
                .phoneNumber(address.getPhoneNumber())
                .addressDetail(address.getAddressDetail())
                .addressType(address.getAddressType())
                .isDefault(Boolean.TRUE.equals(address.getIsDefault()))
                .build();
    }
}
