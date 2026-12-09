package com.project.fashionstore.responses;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.project.fashionstore.entity.OrderDetail;
import com.project.fashionstore.entity.Product;
import com.project.fashionstore.utils.ImageUrlBuilder;
import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class OrderDetailResponse {

    @JsonProperty("id")
    private Long id;

    @JsonProperty("order_id")
    private Long orderId;

    @JsonProperty("product_id")
    private Long productId;

    @JsonProperty("product_name")
    private String productName;

    @JsonProperty("product_thumbnail")
    private String productThumbnail;

    @JsonProperty("price")
    private Double price;

    @JsonProperty("sale_price")
    private Double salePrice;

    @JsonProperty("number_of_products")
    private int numberOfProducts;

    @JsonProperty("total_money")
    private Double totalMoney;

    @JsonProperty("raw_total")
    private Double rawTotal;

    @JsonProperty("size_id")
    private Long sizeId;

    @JsonProperty("size_name")
    private String sizeName;

    @JsonProperty("color")
    private String color;

    @JsonProperty("coupon_code")
    private String couponCode;

    @JsonProperty("coupon_discount")
    private Double couponDiscount;

    public static OrderDetailResponse fromOrderDetail(OrderDetail orderDetail) {
        OrderDetailResponseBuilder builder = OrderDetailResponse.builder()
                .id(orderDetail.getId())
                .numberOfProducts(orderDetail.getNumberOfProducts())
                .totalMoney(orderDetail.getTotalMoney());

        if (orderDetail.getProduct() != null) {
            Product product = orderDetail.getProduct();

            builder.productId(product.getId());
            builder.productName(product.getName());
            builder.productThumbnail(ImageUrlBuilder.buildUrl(product.getThumbnail()));

            double sellingPrice = (product.getOriginalPrice() != null)
                    ? product.getOriginalPrice()
                    : product.getPrice();

            builder.price(sellingPrice);

            builder.rawTotal(sellingPrice * orderDetail.getNumberOfProducts());

        } else {
            builder.productId(null);
            builder.productName("Sản phẩm đã xóa");
            builder.price(0.0);
            builder.rawTotal(0.0);
            builder.productThumbnail(null);
        }
        if (orderDetail.getCoupon() != null && Boolean.FALSE.equals(orderDetail.getCoupon().getApplyToAll())) {
            builder.couponCode(orderDetail.getCoupon().getCode());
            builder.couponDiscount(orderDetail.getCoupon().getDiscountAmount());
        } else {
            builder.couponCode(null);
            builder.couponDiscount(null);
        }

        if (orderDetail.getOrder() != null) {
            builder.orderId(orderDetail.getOrder().getId());
        }

        if (orderDetail.getSizeProduct() != null) {
            builder.sizeId(orderDetail.getSizeProduct().getId());
            builder.sizeName(orderDetail.getSizeProduct().getSizeName());
            builder.color(orderDetail.getSizeProduct().getColor());
        }

        return builder.build();
    }
}