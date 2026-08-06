package com.stockflowai.modules.analytics.repository;

import com.stockflowai.modules.analytics.entity.AiPrediction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AiPredictionRepository extends JpaRepository<AiPrediction, Long> {
    List<AiPrediction> findByProductIdOrderByCreatedAtDesc(String productId);
}
