package com.ghartak.service;

import com.ghartak.dto.*;
import com.ghartak.entity.*;
import com.ghartak.repository.*;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@Transactional
public class CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;

    public CartService(
            CartRepository cartRepository,
            CartItemRepository cartItemRepository,
            UserRepository userRepository,
            ProductRepository productRepository) {

        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.userRepository = userRepository;
        this.productRepository = productRepository;
    }

    private User getLoggedInUser() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        String email = authentication.getName();

        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
    }

    private Cart getOrCreateCart(User user) {

        return cartRepository.findByUserId(user.getId())
                .orElseGet(() -> {
                    Cart cart = new Cart();
                    cart.setUser(user);
                    return cartRepository.save(cart);
                });
    }

    // Add product to cart
    public CartResponse addToCart(CartItemRequest request) {

        User user = getLoggedInUser();
        Cart cart = getOrCreateCart(user);

        Product product = productRepository.findById(request.getProductId())
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));

        if (!Boolean.TRUE.equals(product.getActive())) {
            throw new IllegalArgumentException("Product is unavailable");
        }

        if (request.getQuantity() > product.getStock()) {
            throw new IllegalArgumentException("Insufficient stock");
        }

        CartItem item = cartItemRepository
                .findByCartIdAndProductId(cart.getId(), product.getId())
                .orElse(null);

        int newQuantity = request.getQuantity();

        if (item != null) {
            newQuantity += item.getQuantity();
        } else {
            item = new CartItem();
            item.setCart(cart);
            item.setProduct(product);
        }

        if (newQuantity > product.getStock()) {
            throw new IllegalArgumentException("Requested quantity exceeds available stock");
        }

        item.setQuantity(newQuantity);
        cartItemRepository.save(item);

        return getCartResponse(cart);
    }

    // View cart
    @Transactional(readOnly = true)
    public CartResponse getCart() {

        User user = getLoggedInUser();
        Cart cart = getOrCreateCart(user);

        return getCartResponse(cart);
    }

    // Update cart item quantity
    public CartResponse updateQuantity(Long itemId, Integer quantity) {

        if (quantity == null || quantity < 1) {
            throw new IllegalArgumentException("Quantity must be at least 1");
        }

        User user = getLoggedInUser();
        Cart cart = getOrCreateCart(user);

        CartItem item = cartItemRepository.findById(itemId)
                .filter(cartItem -> cartItem.getCart().getId().equals(cart.getId()))
                .orElseThrow(() -> new IllegalArgumentException("Cart item not found"));

        if (quantity > item.getProduct().getStock()) {
            throw new IllegalArgumentException("Insufficient stock");
        }

        item.setQuantity(quantity);
        cartItemRepository.save(item);

        return getCartResponse(cart);
    }

    // Remove one item
    public CartResponse removeItem(Long itemId) {

        User user = getLoggedInUser();
        Cart cart = getOrCreateCart(user);

        CartItem item = cartItemRepository.findById(itemId)
                .filter(cartItem -> cartItem.getCart().getId().equals(cart.getId()))
                .orElseThrow(() -> new IllegalArgumentException("Cart item not found"));

        cartItemRepository.delete(item);

        return getCartResponse(cart);
    }

    // Clear cart
    public void clearCart() {

        User user = getLoggedInUser();
        Cart cart = getOrCreateCart(user);

        cartItemRepository.deleteAll(cart.getItems());
        cart.getItems().clear();
        cartRepository.save(cart);
    }

    // Convert cart entity into response DTO
    private CartResponse getCartResponse(Cart cart) {

        List<CartItemResponse> items = cart.getItems().stream()
                .map(item -> {

                    Product product = item.getProduct();

                    BigDecimal subtotal = product.getPrice()
                            .multiply(BigDecimal.valueOf(item.getQuantity()));

                    return new CartItemResponse(
                            item.getId(),
                            product.getId(),
                            product.getName(),
                            product.getImageUrl(),
                            product.getPrice(),
                            item.getQuantity(),
                            subtotal
                    );
                })
                .toList();

        BigDecimal total = items.stream()
                .map(CartItemResponse::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        int totalItems = items.stream()
                .mapToInt(CartItemResponse::getQuantity)
                .sum();

        return new CartResponse(
                cart.getId(),
                items,
                total,
                totalItems
        );
    }
}