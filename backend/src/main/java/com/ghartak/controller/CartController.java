
package com.ghartak.controller;

import com.ghartak.dto.CartItemRequest;
import com.ghartak.dto.CartResponse;
import com.ghartak.service.CartService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/cart")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    // View cart
    @GetMapping
    public ResponseEntity<CartResponse> getCart() {
        return ResponseEntity.ok(cartService.getCart());
    }

    // Add product to cart
    @PostMapping("/items")
    public ResponseEntity<CartResponse> addToCart(
            @Valid @RequestBody CartItemRequest request) {

        return ResponseEntity.ok(cartService.addToCart(request));
    }

    // Update item quantity
    @PutMapping("/items/{itemId}")
    public ResponseEntity<CartResponse> updateQuantity(
            @PathVariable Long itemId,
            @RequestParam Integer quantity) {

        return ResponseEntity.ok(
                cartService.updateQuantity(itemId, quantity)
        );
    }

    // Remove an item
    @DeleteMapping("/items/{itemId}")
    public ResponseEntity<CartResponse> removeItem(
            @PathVariable Long itemId) {

        return ResponseEntity.ok(cartService.removeItem(itemId));
    }

    // Clear entire cart
    @DeleteMapping("/clear")
    public ResponseEntity<Map<String, String>> clearCart() {

        cartService.clearCart();

        return ResponseEntity.ok(
                Map.of("message", "Cart cleared successfully")
        );
    }
}
