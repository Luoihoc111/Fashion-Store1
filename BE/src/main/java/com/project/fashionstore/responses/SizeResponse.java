package com.project.fashionstore.responses;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.project.fashionstore.entity.SizeProduct;
import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class SizeResponse {

    @JsonProperty("id")
    private Long id;

    @JsonProperty("name")
    private String name;

    @JsonProperty("color")
    private String color;

    @JsonProperty("total")
    private Long total;

    public static SizeResponse fromSize(SizeProduct sizeProduct) {
        return SizeResponse.builder()
                .id(sizeProduct.getId())
                .name(sizeProduct.getSizeName())
                .color(sizeProduct.getColor())
                .total(sizeProduct.getTotal())
                .build();
    }
}