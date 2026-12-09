package com.project.fashionstore.responses;

import com.project.fashionstore.dtos.CouponItemDTO;
import lombok.*;
import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CouponAvailableResponse {
    private List<CouponItemDTO> valid;
    private List<CouponItemDTO> invalid;
}
