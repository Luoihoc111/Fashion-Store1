package com.project.fashionstore.dtos;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UserAddressDTO {
    @NotBlank(message = "Tên người nhận không được để trống")
    @Size(max = 100, message = "Tên người nhận tối đa 100 ký tự")
    @JsonProperty("recipient_name")
    private String recipientName;

    @NotBlank(message = "Số điện thoại không được để trống")
    @Size(min = 9, max = 20, message = "Số điện thoại không hợp lệ")
    @JsonProperty("phone_number")
    private String phoneNumber;

    @NotBlank(message = "Địa chỉ cụ thể không được để trống")
    @Size(max = 255, message = "Địa chỉ tối đa 255 ký tự")
    @JsonProperty("address_detail")
    private String addressDetail;

    @Size(max = 50, message = "Loại địa chỉ tối đa 50 ký tự")
    @JsonProperty("address_type")
    private String addressType;

    @JsonProperty("is_default")
    private Boolean isDefault;
}
