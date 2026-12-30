package com.example.mini_ecommerce.payment.repository;

import com.example.mini_ecommerce.payment.entity.Payment;
import com.example.mini_ecommerce.payment.entity.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByTxnRef(String txnRef);

    List<Payment> findAllByOrderIdOrderByCreatedAtDescIdDesc(Long orderId);

    Optional<Payment> findFirstByOrderIdAndStatus(Long orderId, PaymentStatus status);

    long countByOrderId(Long orderId);

    List<Payment> findAllByStatusOrderByUpdatedAtDesc(PaymentStatus status);
}
