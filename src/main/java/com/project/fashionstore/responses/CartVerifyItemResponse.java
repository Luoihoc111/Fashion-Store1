package com.project.fashionstore.responses;

import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CartVerifyItemResponse {

    private Long productId;
    private String name;
    private String thumbnail;

    private Long sizeId;
    private String size;
    private String color;

    private int quantity;
    private Long validQuantity;
    private Long availableStock;

    private Double price;
    private Double subtotal;

    private Boolean available;
    private String message;

}
