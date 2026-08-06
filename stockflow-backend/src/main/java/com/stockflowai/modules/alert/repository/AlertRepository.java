package com.stockflowai.modules.alert.repository;

import com.stockflowai.modules.alert.entity.Alert;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AlertRepository extends JpaRepository<Alert, Long> {
    List<Alert> findByIsReadFalseOrderByCreatedAtDesc();
    
    List<Alert> findByProductIdOrderByCreatedAtDesc(String productId);
}
