package com.project.fashionstore.responses;

import lombok.*;
import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CartVerifyResponse {

    private List<CartVerifyItemResponse> items;

    private Double total;
}
