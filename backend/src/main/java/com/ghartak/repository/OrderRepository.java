package com.ghartak.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ghartak.entity.Order;

public interface OrderRepository extends JpaRepository<Order, Long> {

    List<Order> findByUserIdOrderByOrderDateDesc(Long userId);
}