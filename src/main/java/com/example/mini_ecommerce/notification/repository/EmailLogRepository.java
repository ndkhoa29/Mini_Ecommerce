package com.example.mini_ecommerce.notification.repository;

import com.example.mini_ecommerce.notification.entity.EmailLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EmailLogRepository extends JpaRepository<EmailLog, Long> {

    List<EmailLog> findAllByOrderIdOrderByCreatedAtDesc(Long orderId);
}
