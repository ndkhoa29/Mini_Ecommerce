package com.example.mini_ecommerce.voucher.controller;

import com.example.mini_ecommerce.voucher.dto.VoucherDtos.CreateVoucherRequest;
import com.example.mini_ecommerce.voucher.dto.VoucherDtos.UpdateVoucherRequest;
import com.example.mini_ecommerce.voucher.dto.VoucherDtos.VoucherResponse;
import com.example.mini_ecommerce.voucher.service.VoucherService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/vouchers")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminVoucherController {

    private final VoucherService voucherService;

    @GetMapping
    public List<VoucherResponse> list() {
        return voucherService.listAll();
    }

    @GetMapping("/{id}")
    public VoucherResponse getById(@PathVariable Long id) {
        return voucherService.getById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VoucherResponse create(@Valid @RequestBody CreateVoucherRequest request) {
        return voucherService.create(request);
    }

    @PutMapping("/{id}")
    public VoucherResponse update(
            @PathVariable Long id,
            @Valid @RequestBody UpdateVoucherRequest request
    ) {
        return voucherService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deactivate(@PathVariable Long id) {
        voucherService.deactivate(id);
    }
}
