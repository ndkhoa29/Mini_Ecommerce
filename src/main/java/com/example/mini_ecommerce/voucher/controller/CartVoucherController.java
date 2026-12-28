package com.example.mini_ecommerce.voucher.controller;

import com.example.mini_ecommerce.auth.security.CurrentUser;
import com.example.mini_ecommerce.voucher.dto.VoucherDtos.PreviewVoucherRequest;
import com.example.mini_ecommerce.voucher.dto.VoucherDtos.VoucherPreviewResponse;
import com.example.mini_ecommerce.voucher.service.VoucherService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/cart/voucher")
@RequiredArgsConstructor
public class CartVoucherController {

    private final VoucherService voucherService;

    @PostMapping("/preview")
    public VoucherPreviewResponse preview(@Valid @RequestBody PreviewVoucherRequest request) {
        return voucherService.previewForCart(CurrentUser.id(), request.code());
    }
}
