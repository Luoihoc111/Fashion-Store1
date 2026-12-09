package com.project.fashionstore.dtos;

import lombok.*;

import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CartVerifyRequest {

    private List<CartItemDTO> items;

}
