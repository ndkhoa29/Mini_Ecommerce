package com.example.mini_ecommerce.payment.controller;

import com.example.mini_ecommerce.payment.dto.PaymentDtos.MarkRefundedRequest;
import com.example.mini_ecommerce.payment.dto.PaymentDtos.PaymentResponse;
import com.example.mini_ecommerce.payment.entity.PaymentStatus;
import com.example.mini_ecommerce.payment.service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/payments")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminPaymentController {

    private final PaymentService paymentService;

    @GetMapping
    public List<PaymentResponse> list(@RequestParam(required = false) PaymentStatus status) {
        return paymentService.listByStatusAdmin(status);
    }

    @PostMapping("/{id}/mark-refunded")
    public PaymentResponse markRefunded(
            @PathVariable Long id,
            @Valid @RequestBody(required = false) MarkRefundedRequest request
    ) {
        String note = request != null ? request.note() : null;
        return paymentService.markRefundedAdmin(id, note);
    }
}
