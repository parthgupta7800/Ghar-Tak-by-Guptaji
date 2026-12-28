package com.ghartak.dto;

import java.math.BigDecimal;
import java.util.List;

public class CartResponse {

    private Long cartId;
    private List<CartItemResponse> items;
    private BigDecimal totalItemsPrice;
    private Integer totalItems;

    public CartResponse(Long cartId, List<CartItemResponse> items,
            BigDecimal totalItemsPrice, Integer totalItems) {
        this.cartId = cartId;
        this.items = items;
        this.totalItemsPrice = totalItemsPrice;
        this.totalItems = totalItems;
    }

    public Long getCartId() { return cartId; }
    public List<CartItemResponse> getItems() { return items; }
    public BigDecimal getTotalItemsPrice() { return totalItemsPrice; }
    public Integer getTotalItems() { return totalItems; }
}