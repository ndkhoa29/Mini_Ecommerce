package com.example.mini_ecommerce.inventory.service;

import com.example.mini_ecommerce.catalog.entity.ProductVariant;
import com.example.mini_ecommerce.catalog.service.ProductService;
import com.example.mini_ecommerce.common.exception.BusinessException;
import com.example.mini_ecommerce.common.exception.ErrorCode;
import com.example.mini_ecommerce.common.web.PageResponse;
import com.example.mini_ecommerce.inventory.dto.InventoryDtos.LowStockVariantResponse;
import com.example.mini_ecommerce.inventory.dto.InventoryDtos.StockMovementResponse;
import com.example.mini_ecommerce.inventory.dto.InventoryDtos.StockReceiptRequest;
import com.example.mini_ecommerce.inventory.entity.StockMovement;
import com.example.mini_ecommerce.inventory.entity.StockMovementType;
import com.example.mini_ecommerce.inventory.repository.StockMovementRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class InventoryService {

    private static final int MAX_PAGE_SIZE = 100;

    private final StockMovementRepository stockMovementRepository;
    private final ProductService productService;
    private final Clock clock;

    @Transactional
    public StockMovementResponse receiveStock(Long variantId, StockReceiptRequest request) {
        ProductVariant variant = productService.getVariantEntityById(variantId);
        int qty = request.quantity();
        int newOnHand = variant.getStockOnHand() + qty;
        variant.setStockOnHand(newOnHand);

        StockMovement movement = stockMovementRepository.save(new StockMovement(
                variant.getId(),
                null,
                StockMovementType.RECEIPT,
                qty,
                newOnHand,
                variant.getStockReserved(),
                normalizeNote(request.note()),
                Instant.now(clock)
        ));
        return StockMovementResponse.from(movement);
    }

    @Transactional(readOnly = true)
    public PageResponse<StockMovementResponse> listMovements(Long variantId, Pageable pageable) {
        productService.getVariantEntityById(variantId);
        int safeSize = Math.min(Math.max(pageable.getPageSize(), 1), MAX_PAGE_SIZE);
        Pageable safePageable = PageRequest.of(pageable.getPageNumber(), safeSize);

        Page<StockMovementResponse> page = stockMovementRepository
                .findAllByVariantIdOrderByCreatedAtDescIdDesc(variantId, safePageable)
                .map(StockMovementResponse::from);
        return PageResponse.from(page);
    }

    @Transactional(readOnly = true)
    public List<LowStockVariantResponse> listLowStock(int threshold) {
        if (threshold < 0) {
            throw new BusinessException(ErrorCode.REQ_001, "Ngưỡng cảnh báo phải >= 0");
        }
        return productService.findLowStockVariants(threshold).stream()
                .map(LowStockVariantResponse::from)
                .toList();
    }

    // Giữ hàng cho đơn khi checkout (tăng stock_reserved)
    @Transactional
    public void reserve(Long variantId, Long orderId, int quantity) {
        validatePositiveQuantity(quantity);
        ProductVariant variant = productService.getVariantEntityById(variantId);
        if (!variant.isActive()) {
            throw new BusinessException(ErrorCode.INV_001, "Biến thể đã ngừng bán: " + variant.getSku());
        }
        if (variant.getAvailableStock() < quantity) {
            throw new BusinessException(ErrorCode.INV_001,
                    "Không đủ hàng cho SKU " + variant.getSku() + " (còn " + variant.getAvailableStock() + ")");
        }

        int newReserved = variant.getStockReserved() + quantity;
        variant.setStockReserved(newReserved);

        stockMovementRepository.save(new StockMovement(
                variant.getId(),
                orderId,
                StockMovementType.RESERVE,
                quantity,
                variant.getStockOnHand(),
                newReserved,
                "Giữ hàng cho đơn",
                Instant.now(clock)
        ));
    }

    //Nhả hàng khi đơn bị hủy hoặc hết hạn (giảm stock_reserved).
     
    @Transactional
    public void release(Long variantId, Long orderId, int quantity) {
        validatePositiveQuantity(quantity);
        ProductVariant variant = productService.getVariantEntityById(variantId);
        int newReserved = variant.getStockReserved() - quantity;
        if (newReserved < 0) {
            throw new IllegalStateException("stock_reserved không thể âm cho variant id=" + variantId);
        }
        variant.setStockReserved(newReserved);

        stockMovementRepository.save(new StockMovement(
                variant.getId(),
                orderId,
                StockMovementType.RELEASE,
                -quantity,
                variant.getStockOnHand(),
                newReserved,
                "Nhả hàng từ đơn hủy/hết hạn",
                Instant.now(clock)
        ));
    }

    // Chốt bán thật khi thanh toán thành công (giảm cả stock_on_hand và stock_reserved)
    @Transactional
    public void commit(Long variantId, Long orderId, int quantity) {
        validatePositiveQuantity(quantity);
        ProductVariant variant = productService.getVariantEntityById(variantId);
        int newReserved = variant.getStockReserved() - quantity;
        int newOnHand = variant.getStockOnHand() - quantity;
        if (newReserved < 0 || newOnHand < 0) {
            throw new IllegalStateException("Tồn kho không hợp lệ khi commit variant id=" + variantId);
        }
        variant.setStockReserved(newReserved);
        variant.setStockOnHand(newOnHand);

        stockMovementRepository.save(new StockMovement(
                variant.getId(),
                orderId,
                StockMovementType.COMMIT,
                -quantity,
                newOnHand,
                newReserved,
                "Xuất kho khi thanh toán thành công",
                Instant.now(clock)
        ));
    }

    private void validatePositiveQuantity(int quantity) {
        if (quantity <= 0) {
            throw new BusinessException(ErrorCode.REQ_001, "Số lượng phải lớn hơn 0");
        }
    }

    private String normalizeNote(String note) {
        return note != null && !note.isBlank() ? note.trim() : null;
    }
}
