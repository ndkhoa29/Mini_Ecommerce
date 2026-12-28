package com.example.mini_ecommerce.cart.service;

import com.example.mini_ecommerce.cart.dto.CartDtos.AddCartItemRequest;
import com.example.mini_ecommerce.cart.dto.CartDtos.CartItemResponse;
import com.example.mini_ecommerce.cart.dto.CartDtos.CartResponse;
import com.example.mini_ecommerce.cart.dto.CartDtos.UpdateCartItemRequest;
import com.example.mini_ecommerce.cart.entity.Cart;
import com.example.mini_ecommerce.cart.entity.CartItem;
import com.example.mini_ecommerce.cart.repository.CartItemRepository;
import com.example.mini_ecommerce.cart.repository.CartRepository;
import com.example.mini_ecommerce.catalog.entity.ProductVariant;
import com.example.mini_ecommerce.catalog.service.ProductService;
import com.example.mini_ecommerce.common.exception.BusinessException;
import com.example.mini_ecommerce.common.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductService productService;

    @Transactional(readOnly = true)
    public CartResponse getCart(Long userId) {
        Cart cart = cartRepository.findByUserId(userId).orElse(null);
        if (cart == null) {
            return new CartResponse(null, List.of(), 0L);
        }
        return buildCartResponse(cart);
    }

    @Transactional
    public CartResponse addItem(Long userId, AddCartItemRequest request) {
        ProductVariant variant = productService.getVariantEntityById(request.variantId());
        if (!variant.isActive()) {
            throw new BusinessException(ErrorCode.PRD_001, "Biến thể không còn bán: " + variant.getSku());
        }

        Cart cart = cartRepository.findByUserId(userId)
                .orElseGet(() -> cartRepository.save(new Cart(userId)));

        CartItem item = cartItemRepository.findByCartIdAndVariantId(cart.getId(), variant.getId())
                .orElse(null);

        if (item == null) {
            cartItemRepository.save(new CartItem(cart, variant.getId(), request.quantity()));
        } else {
            // Thêm cùng variant thì cộng dồn số lượng
            item.setQuantity(item.getQuantity() + request.quantity());
        }

        return buildCartResponse(cart);
    }

    @Transactional
    public CartResponse updateItem(Long userId, Long itemId, UpdateCartItemRequest request) {
        // Chỉ cho phép sửa item thuộc giỏ của chính user
        CartItem item = cartItemRepository.findByIdAndCartUserId(itemId, userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.CRT_002, "Không tìm thấy sản phẩm trong giỏ hàng"));
        item.setQuantity(request.quantity());
        return buildCartResponse(item.getCart());
    }

    @Transactional
    public CartResponse removeItem(Long userId, Long itemId) {
        CartItem item = cartItemRepository.findByIdAndCartUserId(itemId, userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.CRT_002, "Không tìm thấy sản phẩm trong giỏ hàng"));
        Cart cart = item.getCart();
        cartItemRepository.delete(item);
        return buildCartResponse(cart);
    }

    @Transactional
    public void clearCart(Long userId) {
        cartRepository.findByUserId(userId)
                .ifPresent(cart -> cartItemRepository.deleteAllByCartId(cart.getId()));
    }

    private CartResponse buildCartResponse(Cart cart) {
        List<CartItem> items = cartItemRepository.findAllByCartIdOrderByIdAsc(cart.getId());
        if (items.isEmpty()) {
            return new CartResponse(cart.getId(), List.of(), 0L);
        }

        // Tải theo lô variant + product để tránh N+1 query
        List<Long> variantIds = items.stream().map(CartItem::getVariantId).toList();
        Map<Long, ProductVariant> variantMap = productService.getVariantsByIds(variantIds).stream()
                .collect(Collectors.toMap(ProductVariant::getId, Function.identity()));

        long subtotal = 0L;
        List<CartItemResponse> itemResponses = new ArrayList<>(items.size());
        for (CartItem item : items) {
            ProductVariant v = variantMap.get(item.getVariantId());
            if (v == null) {
                continue;
            }
            long lineTotal = v.getPrice() * item.getQuantity();
            subtotal += lineTotal;
            itemResponses.add(new CartItemResponse(
                    item.getId(),
                    v.getId(),
                    v.getProduct().getId(),
                    v.getProduct().getCategory().getId(),
                    v.getProduct().getName(),
                    v.getSku(),
                    v.getAttributes(),
                    v.getPrice(),
                    item.getQuantity(),
                    lineTotal,
                    v.getAvailableStock(),
                    v.isActive()
            ));
        }

        return new CartResponse(cart.getId(), itemResponses, subtotal);
    }
}
