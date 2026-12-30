package com.example.mini_ecommerce.order.controller;

import com.example.mini_ecommerce.auth.security.CurrentUser;
import com.example.mini_ecommerce.common.web.PageResponse;
import com.example.mini_ecommerce.order.dto.OrderDtos.CheckoutRequest;
import com.example.mini_ecommerce.order.dto.OrderDtos.OrderDetailResponse;
import com.example.mini_ecommerce.order.dto.OrderDtos.OrderSummaryResponse;
import com.example.mini_ecommerce.order.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderDetailResponse checkout(@Valid @RequestBody CheckoutRequest request) {
        return orderService.checkout(CurrentUser.id(), request);
    }

    @GetMapping
    public PageResponse<OrderSummaryResponse> listMyOrders(@PageableDefault(size = 20) Pageable pageable) {
        return orderService.listMyOrders(CurrentUser.id(), pageable);
    }

    @GetMapping("/{id}")
    public OrderDetailResponse getMyOrder(@PathVariable Long id) {
        return orderService.getMyOrder(CurrentUser.id(), id);
    }

    @PostMapping("/{id}/cancel")
    public OrderDetailResponse cancelMyOrder(@PathVariable Long id) {
        return orderService.cancelMyOrder(CurrentUser.id(), id);
    }
}
