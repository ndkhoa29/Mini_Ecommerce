package com.example.mini_ecommerce.inventory.controller;

import com.example.mini_ecommerce.common.web.PageResponse;
import com.example.mini_ecommerce.inventory.dto.InventoryDtos.LowStockVariantResponse;
import com.example.mini_ecommerce.inventory.dto.InventoryDtos.StockMovementResponse;
import com.example.mini_ecommerce.inventory.dto.InventoryDtos.StockReceiptRequest;
import com.example.mini_ecommerce.inventory.service.InventoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminInventoryController {

    private final InventoryService inventoryService;

    @PostMapping("/variants/{id}/stock-receipts")
    @ResponseStatus(HttpStatus.CREATED)
    public StockMovementResponse receiveStock(
            @PathVariable Long id,
            @Valid @RequestBody StockReceiptRequest request
    ) {
        return inventoryService.receiveStock(id, request);
    }

    @GetMapping("/variants/{id}/movements")
    public PageResponse<StockMovementResponse> listMovements(
            @PathVariable Long id,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return inventoryService.listMovements(id, pageable);
    }

    @GetMapping("/inventory/low-stock")
    public List<LowStockVariantResponse> listLowStock(
            @RequestParam(defaultValue = "5") int threshold
    ) {
        return inventoryService.listLowStock(threshold);
    }
}
