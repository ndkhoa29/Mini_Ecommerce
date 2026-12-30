package com.example.mini_ecommerce.order.controller;

import com.example.mini_ecommerce.common.web.PageResponse;
import com.example.mini_ecommerce.order.dto.OrderDtos.OrderDetailResponse;
import com.example.mini_ecommerce.order.dto.OrderDtos.OrderSummaryResponse;
import com.example.mini_ecommerce.order.dto.OrderDtos.UpdateOrderStatusRequest;
import com.example.mini_ecommerce.order.entity.OrderStatus;
import com.example.mini_ecommerce.order.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/orders")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminOrderController {

    private final OrderService orderService;

    @GetMapping
    public PageResponse<OrderSummaryResponse> list(
            @RequestParam(required = false) OrderStatus status,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return orderService.listOrdersAdmin(status, pageable);
    }

    @PatchMapping("/{id}/status")
    public OrderDetailResponse updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateOrderStatusRequest request
    ) {
        return orderService.updateStatusAdmin(id, request.status());
    }
}
