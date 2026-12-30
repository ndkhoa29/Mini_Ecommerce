package com.example.mini_ecommerce.order.service;

import com.example.mini_ecommerce.cart.dto.CartDtos.CartItemResponse;
import com.example.mini_ecommerce.cart.dto.CartDtos.CartResponse;
import com.example.mini_ecommerce.cart.service.CartService;
import com.example.mini_ecommerce.common.exception.BusinessException;
import com.example.mini_ecommerce.common.exception.ErrorCode;
import com.example.mini_ecommerce.common.web.PageResponse;
import com.example.mini_ecommerce.inventory.service.InventoryService;
import com.example.mini_ecommerce.notification.event.OrderEvent;
import com.example.mini_ecommerce.notification.event.OrderEvent.EventType;
import com.example.mini_ecommerce.order.dto.OrderDtos.CheckoutRequest;
import com.example.mini_ecommerce.order.dto.OrderDtos.OrderDetailResponse;
import com.example.mini_ecommerce.order.dto.OrderDtos.OrderSummaryResponse;
import com.example.mini_ecommerce.order.entity.Order;
import com.example.mini_ecommerce.order.entity.OrderItem;
import com.example.mini_ecommerce.order.entity.OrderStatus;
import com.example.mini_ecommerce.order.repository.OrderItemRepository;
import com.example.mini_ecommerce.order.repository.OrderRepository;
import com.example.mini_ecommerce.order.util.OrderCodeGenerator;
import com.example.mini_ecommerce.voucher.service.DiscountCalculator.DiscountLine;
import com.example.mini_ecommerce.voucher.service.VoucherService;
import com.example.mini_ecommerce.voucher.service.VoucherService.AppliedVoucher;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Slf4j
@Service
public class OrderService {

    private static final int MAX_PAGE_SIZE = 100;
    private static final int MAX_ORDER_CODE_ATTEMPTS = 5;

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final CartService cartService;
    private final InventoryService inventoryService;
    private final VoucherService voucherService;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;
    private final TransactionTemplate transactionTemplate;
    private final Duration reservationTtl;
    private final int maxRetry;

    public OrderService(
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            CartService cartService,
            InventoryService inventoryService,
            VoucherService voucherService,
            ApplicationEventPublisher eventPublisher,
            Clock clock,
            PlatformTransactionManager transactionManager,
            @Value("${shop.reservation-ttl-minutes:15}") long reservationTtlMinutes,
            @Value("${shop.checkout-max-retry:3}") int maxRetry
    ) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.cartService = cartService;
        this.inventoryService = inventoryService;
        this.voucherService = voucherService;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
        this.reservationTtl = Duration.ofMinutes(reservationTtlMinutes);
        this.maxRetry = Math.max(1, maxRetry);
    }

    // Checkout có retry khi va chạm optimistic lock (@Version) trên tồn kho hoặc voucher
    public OrderDetailResponse checkout(Long userId, CheckoutRequest request) {
        for (int attempt = 1; attempt <= maxRetry; attempt++) {
            try {
                return transactionTemplate.execute(status -> checkoutOnce(userId, request));
            } catch (OptimisticLockingFailureException ex) {
                log.warn("Optimistic lock conflict during checkout (userId={}, attempt={}/{})",
                        userId, attempt, maxRetry);
                if (attempt == maxRetry) {
                    throw new BusinessException(
                            ErrorCode.INV_002,
                            "Tồn kho đang bận hoặc hết hàng, vui lòng thử lại"
                    );
                }
                sleepBackoff(attempt);
            }
        }
        throw new BusinessException(ErrorCode.INV_002, "Tồn kho đang bận hoặc hết hàng, vui lòng thử lại");
    }

    private OrderDetailResponse checkoutOnce(Long userId, CheckoutRequest request) {
        CartResponse cart = cartService.getCart(userId);
        if (cart.items().isEmpty()) {
            throw new BusinessException(ErrorCode.CRT_001, "Giỏ hàng trống");
        }

        // Sắp xếp theo variantId để thứ tự cập nhật tồn kho luôn nhất quán
        List<CartItemResponse> sortedItems = cart.items().stream()
                .sorted(Comparator.comparing(CartItemResponse::variantId))
                .toList();

        Instant now = Instant.now(clock);
        long subtotal = 0L;
        List<DiscountLine> discountLines = new ArrayList<>(sortedItems.size());
        for (CartItemResponse item : sortedItems) {
            if (!item.active()) {
                throw new BusinessException(ErrorCode.INV_001, "Biến thể đã ngừng bán: " + item.sku());
            }
            subtotal += item.unitPrice() * item.quantity();
            discountLines.add(new DiscountLine(item.categoryId(), item.unitPrice(), item.quantity()));
        }

        String orderCode = generateUniqueOrderCode(now);
        Order order = orderRepository.save(new Order(
                orderCode,
                userId,
                subtotal,
                0L,
                subtotal,
                null,
                request.shippingName().trim(),
                request.shippingPhone().trim(),
                request.shippingAddress().trim(),
                now.plus(reservationTtl),
                now
        ));

        // Giữ hàng và lưu bản chụp thông tin sản phẩm tại thời điểm đặt
        List<OrderItem> orderItems = new ArrayList<>(sortedItems.size());
        for (CartItemResponse item : sortedItems) {
            inventoryService.reserve(item.variantId(), order.getId(), item.quantity());
            orderItems.add(new OrderItem(
                    order,
                    item.variantId(),
                    item.productName(),
                    item.sku(),
                    item.unitPrice(),
                    item.quantity()
            ));
        }
        List<OrderItem> savedItems = orderItemRepository.saveAll(orderItems);

        // Áp voucher nếu có trong cùng transaction với việc giữ hàng
        if (StringUtils.hasText(request.voucherCode())) {
            AppliedVoucher applied = voucherService.applyAndRedeem(
                    request.voucherCode(), userId, order.getId(), discountLines);
            order.setVoucherId(applied.voucherId());
            order.setDiscountAmount(applied.discountAmount());
            order.setTotalAmount(subtotal - applied.discountAmount());
        }

        // Đơn 0 đồng (voucher giảm hết) bỏ qua cổng thanh toán và chốt luôn PAID
        if (order.getTotalAmount() == 0L) {
            transitionStatus(order, OrderStatus.PAID, now);
            order.setReservedUntil(null);
            for (OrderItem item : savedItems) {
                inventoryService.commit(item.getVariantId(), order.getId(), item.getQuantity());
            }
        }

        cartService.clearCart(userId);
        publishOrderEvent(EventType.ORDER_CREATED, order);
        if (order.getStatus() == OrderStatus.PAID) {
            publishOrderEvent(EventType.ORDER_PAID, order);
        }
        return OrderDetailResponse.from(order, savedItems);
    }

    @Transactional(readOnly = true)
    public PageResponse<OrderSummaryResponse> listMyOrders(Long userId, Pageable pageable) {
        Pageable safePageable = sanitizePageable(pageable);
        Page<OrderSummaryResponse> page = orderRepository
                .findAllByUserIdOrderByCreatedAtDesc(userId, safePageable)
                .map(OrderSummaryResponse::from);
        return PageResponse.from(page);
    }

    @Transactional(readOnly = true)
    public OrderDetailResponse getMyOrder(Long userId, Long orderId) {
        Order order = orderRepository.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ORD_001, "Không tìm thấy đơn hàng id=" + orderId));
        List<OrderItem> items = orderItemRepository.findAllByOrderIdOrderByIdAsc(order.getId());
        return OrderDetailResponse.from(order, items);
    }

    @Transactional
    public OrderDetailResponse cancelMyOrder(Long userId, Long orderId) {
        Order order = orderRepository.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ORD_001, "Không tìm thấy đơn hàng id=" + orderId));
        if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            throw new BusinessException(ErrorCode.ORD_003,
                    "Chỉ có thể hủy đơn khi đang chờ thanh toán (hiện tại: " + order.getStatus() + ")");
        }

        Instant now = Instant.now(clock);
        transitionStatus(order, OrderStatus.CANCELLED, now);
        List<OrderItem> items = orderItemRepository.findAllByOrderIdOrderByIdAsc(order.getId());
        releaseStockAndVoucher(order, items);
        publishOrderEvent(EventType.ORDER_CANCELLED, order);
        log.info("Order cancelled by user (orderCode={}, userId={}, at={})", order.getOrderCode(), userId, now);
        return OrderDetailResponse.from(order, items);
    }

    @Transactional(readOnly = true)
    public PageResponse<OrderSummaryResponse> listOrdersAdmin(OrderStatus status, Pageable pageable) {
        Pageable safePageable = sanitizePageable(pageable);
        Page<Order> page = (status != null)
                ? orderRepository.findAllByStatusOrderByCreatedAtDesc(status, safePageable)
                : orderRepository.findAllByOrderByCreatedAtDesc(safePageable);
        return PageResponse.from(page.map(OrderSummaryResponse::from));
    }

    @Transactional
    public OrderDetailResponse updateStatusAdmin(Long orderId, OrderStatus targetStatus) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ORD_001, "Không tìm thấy đơn hàng id=" + orderId));
        OrderStatus previousStatus = order.getStatus();
        Instant now = Instant.now(clock);
        transitionStatus(order, targetStatus, now);

        List<OrderItem> items = orderItemRepository.findAllByOrderIdOrderByIdAsc(order.getId());
        if (targetStatus == OrderStatus.CANCELLED && previousStatus == OrderStatus.PENDING_PAYMENT) {
            releaseStockAndVoucher(order, items);
        }
        if (targetStatus == OrderStatus.SHIPPED) {
            publishOrderEvent(EventType.ORDER_SHIPPED, order);
        } else if (targetStatus == OrderStatus.CANCELLED) {
            publishOrderEvent(EventType.ORDER_CANCELLED, order);
        }

        log.info("Order status changed by ADMIN (orderCode={}, {} -> {}, at={})",
                order.getOrderCode(), previousStatus, targetStatus, now);
        return OrderDetailResponse.from(order, items);
    }

    @Transactional(readOnly = true)
    public List<Long> findExpiredPendingOrderIds(Instant now) {
        return orderRepository.findAllByStatusAndReservedUntilBefore(OrderStatus.PENDING_PAYMENT, now)
                .stream()
                .map(Order::getId)
                .toList();
    }

    // Xử lý hết hạn cho từng đơn trong transaction riêng
    public void expireOrder(Long orderId) {
        transactionTemplate.executeWithoutResult(status -> {
            Order order = orderRepository.findById(orderId).orElse(null);
            if (order == null || order.getStatus() != OrderStatus.PENDING_PAYMENT) {
                return;
            }
            Instant now = Instant.now(clock);
            if (order.getReservedUntil() == null || !order.getReservedUntil().isBefore(now)) {
                return;
            }
            transitionStatus(order, OrderStatus.EXPIRED, now);
            List<OrderItem> items = orderItemRepository.findAllByOrderIdOrderByIdAsc(order.getId());
            releaseStockAndVoucher(order, items);
            publishOrderEvent(EventType.ORDER_EXPIRED, order);
            log.info("Order expired by job (orderCode={}, at={})", order.getOrderCode(), now);
        });
    }

    @Transactional(readOnly = true)
    public Order getOrderEntityForUser(Long userId, Long orderId) {
        return orderRepository.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ORD_001, "Không tìm thấy đơn hàng id=" + orderId));
    }

    @Transactional(readOnly = true)
    public Order getOrderEntityById(Long orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ORD_001, "Không tìm thấy đơn hàng id=" + orderId));
    }

    // Chốt đơn PAID và xuất kho thật khi thanh toán thành công
    @Transactional
    public void markOrderPaid(Long orderId) {
        Order order = getOrderEntityById(orderId);
        Instant now = Instant.now(clock);
        transitionStatus(order, OrderStatus.PAID, now);
        order.setReservedUntil(null);

        List<OrderItem> items = orderItemRepository.findAllByOrderIdOrderByIdAsc(order.getId());
        for (OrderItem item : items) {
            inventoryService.commit(item.getVariantId(), order.getId(), item.getQuantity());
        }
        publishOrderEvent(EventType.ORDER_PAID, order);
        log.info("Order marked PAID (orderCode={}, at={})", order.getOrderCode(), now);
    }

    // Xử lý callback thanh toán thành công đến sau khi đơn đã EXPIRED
    // Trả true nếu còn đủ hàng để khôi phục đơn về PAID, false nếu hết hàng (cần NEEDS_REFUND)
    @Transactional
    public boolean tryRestoreExpiredOrderToPaid(Long orderId) {
        Order order = getOrderEntityById(orderId);
        if (order.getStatus() != OrderStatus.EXPIRED) {
            return false;
        }
        List<OrderItem> items = orderItemRepository.findAllByOrderIdOrderByIdAsc(order.getId());
        try {
            for (OrderItem item : items) {
                inventoryService.reserve(item.getVariantId(), order.getId(), item.getQuantity());
                inventoryService.commit(item.getVariantId(), order.getId(), item.getQuantity());
            }
        } catch (BusinessException ex) {
            log.warn("Cannot restore expired order {} due to stock: {}", order.getOrderCode(), ex.getMessage());
            return false;
        }

        Instant now = Instant.now(clock);
        order.setStatus(OrderStatus.PAID);
        order.setReservedUntil(null);
        order.setUpdatedAt(now);
        publishOrderEvent(EventType.ORDER_PAID, order);
        log.info("Restored expired order to PAID after late callback (orderCode={}, at={})",
                order.getOrderCode(), now);
        return true;
    }

    private void releaseStockAndVoucher(Order order, List<OrderItem> items) {
        for (OrderItem item : items) {
            inventoryService.release(item.getVariantId(), order.getId(), item.getQuantity());
        }
        voucherService.releaseRedemption(order.getVoucherId(), order.getId());
        order.setReservedUntil(null);
    }

    private void transitionStatus(Order order, OrderStatus target, Instant now) {
        OrderStatus current = order.getStatus();
        if (!current.canTransitionTo(target)) {
            throw new BusinessException(ErrorCode.ORD_003,
                    "Không thể chuyển trạng thái đơn từ " + current + " sang " + target);
        }
        order.setStatus(target);
        order.setUpdatedAt(now);
    }

    private String generateUniqueOrderCode(Instant now) {
        for (int i = 0; i < MAX_ORDER_CODE_ATTEMPTS; i++) {
            String code = OrderCodeGenerator.generate(now);
            if (!orderRepository.existsByOrderCode(code)) {
                return code;
            }
        }
        throw new BusinessException(ErrorCode.SYS_001, "Không thể sinh mã đơn hàng duy nhất");
    }

    private Pageable sanitizePageable(Pageable pageable) {
        int safeSize = Math.min(Math.max(pageable.getPageSize(), 1), MAX_PAGE_SIZE);
        return PageRequest.of(pageable.getPageNumber(), safeSize);
    }

    private void publishOrderEvent(EventType type, Order order) {
        eventPublisher.publishEvent(new OrderEvent(
                type,
                order.getId(),
                order.getOrderCode(),
                order.getUserId(),
                order.getTotalAmount()
        ));
    }

    private void sleepBackoff(int attempt) {
        try {
            Thread.sleep(30L * attempt);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }
}
