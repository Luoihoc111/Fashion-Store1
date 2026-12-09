package com.project.fashionstore.dtos;


import jakarta.validation.constraints.Min;
import lombok.*;

@Data
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ProductSizeDTO {
//    @JsonProperty("size_name")
    private String sizeName;

    private String color;

    @Min(value = 0, message = "Quantity must be greater than or equal to 0")
//    @JsonProperty("quantity")
    private Long quantity;
}