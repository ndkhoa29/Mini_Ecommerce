package com.example.mini_ecommerce.payment.repository;

import com.example.mini_ecommerce.payment.entity.PaymentCallbackLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentCallbackLogRepository extends JpaRepository<PaymentCallbackLog, Long> {
}
