package com.example.mini_ecommerce.payment.controller;

import com.example.mini_ecommerce.auth.security.CurrentUser;
import com.example.mini_ecommerce.payment.dto.PaymentDtos.CallbackResponse;
import com.example.mini_ecommerce.payment.dto.PaymentDtos.InitiatePaymentResponse;
import com.example.mini_ecommerce.payment.dto.PaymentDtos.PaymentResponse;
import com.example.mini_ecommerce.payment.service.PaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/orders/{id}/pay")
    @ResponseStatus(HttpStatus.CREATED)
    public InitiatePaymentResponse initiatePayment(@PathVariable Long id) {
        return paymentService.initiatePayment(CurrentUser.id(), id);
    }

    @GetMapping("/orders/{id}/payments")
    public List<PaymentResponse> listOrderPayments(@PathVariable Long id) {
        return paymentService.listOrderPayments(CurrentUser.id(), id);
    }

    @GetMapping("/payments/mock/callback")
    public CallbackResponse mockCallback(@RequestParam Map<String, String> params) {
        return paymentService.handleCallback(params);
    }
}
