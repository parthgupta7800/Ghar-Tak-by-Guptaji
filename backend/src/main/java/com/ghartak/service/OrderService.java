package com.ghartak.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ghartak.dto.PlaceOrderRequest;
import com.ghartak.entity.Cart;
import com.ghartak.entity.CartItem;
import com.ghartak.entity.Order;
import com.ghartak.entity.OrderItem;
import com.ghartak.entity.Product;
import com.ghartak.entity.User;
import com.ghartak.repository.CartRepository;
import com.ghartak.repository.OrderRepository;
import com.ghartak.repository.ProductRepository;
import com.ghartak.repository.UserRepository;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final CartRepository cartRepository;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;

    @Value("${app.order.minimum-value:150}")
    private BigDecimal minimumOrderValue;

    @Value("${app.order.delivery-fee:30}")
    private BigDecimal deliveryFee;

    @Value("${app.order.free-delivery-threshold:500}")
    private BigDecimal freeDeliveryThreshold;

    public OrderService(
            OrderRepository orderRepository,
            CartRepository cartRepository,
            UserRepository userRepository,
            ProductRepository productRepository) {
        this.orderRepository = orderRepository;
        this.cartRepository = cartRepository;
        this.userRepository = userRepository;
        this.productRepository = productRepository;
    }

    private User getLoggedInUser() {
        String email = org.springframework.security.core.context.SecurityContextHolder
                .getContext().getAuthentication().getName();

        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
    }

    @Transactional
    public Order placeOrder(PlaceOrderRequest request) {

        User user = getLoggedInUser();

        Cart cart = cartRepository.findByUserId(user.getId())
                .orElseThrow(() -> new RuntimeException("Cart is empty"));

        if (cart.getItems().isEmpty()) {
            throw new IllegalArgumentException("Your cart is empty");
        }

        BigDecimal totalAmount = BigDecimal.ZERO;

        for (CartItem cartItem : cart.getItems()) {
            Product product = productRepository.findById(cartItem.getProduct().getId())
                    .orElseThrow(() -> new IllegalArgumentException("Product not found"));

            if (!Boolean.TRUE.equals(product.getActive()))  {
                throw new IllegalArgumentException(product.getName() + " is unavailable");
            }

            if (product.getStock() < cartItem.getQuantity()) {
                throw new IllegalArgumentException(
                        "Insufficient stock for " + product.getName());
            }

            BigDecimal subtotal = product.getPrice()
                    .multiply(BigDecimal.valueOf(cartItem.getQuantity()));

            totalAmount = totalAmount.add(subtotal);
        }

        if (totalAmount.compareTo(minimumOrderValue) < 0) {
            throw new IllegalArgumentException(
                    "Minimum order value is ₹" + minimumOrderValue
                            + ". Your cart total is ₹" + totalAmount);
        }

        BigDecimal actualDeliveryFee = totalAmount.compareTo(freeDeliveryThreshold) >= 0
                ? BigDecimal.ZERO
                : deliveryFee;

        Order order = new Order();
        order.setUser(user);
        order.setDeliveryAddress(request.getDeliveryAddress().trim());
        order.setPaymentMethod(request.getPaymentMethod());
        order.setTotalAmount(totalAmount);
        order.setDeliveryFee(actualDeliveryFee);
        order.setFinalAmount(totalAmount.add(actualDeliveryFee));

        List<OrderItem> orderItems = new ArrayList<>();

        for (CartItem cartItem : cart.getItems()) {

            Product product = productRepository.findById(cartItem.getProduct().getId())
                    .orElseThrow(() -> new IllegalArgumentException("Product not found"));

            OrderItem orderItem = new OrderItem();
            orderItem.setOrder(order);
            orderItem.setProduct(product);
            orderItem.setProductName(product.getName());
            orderItem.setImageUrl(product.getImageUrl());
            orderItem.setPrice(product.getPrice());
            orderItem.setQuantity(cartItem.getQuantity());
            orderItem.setSubtotal(
                    product.getPrice().multiply(
                            BigDecimal.valueOf(cartItem.getQuantity())));

            orderItems.add(orderItem);

            product.setStock(product.getStock() - cartItem.getQuantity());
            productRepository.save(product);
        }

        order.setItems(orderItems);

        Order savedOrder = orderRepository.save(order);

        cart.getItems().clear();
        cartRepository.save(cart);

        return savedOrder;
    }
}