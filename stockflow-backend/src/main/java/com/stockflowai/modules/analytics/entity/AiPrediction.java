package com.stockflowai.modules.analytics.entity;

import com.stockflowai.modules.product.entity.Product;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "ai_predictions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AiPrediction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @NotNull
    @Column(nullable = false)
    private Double predictedDemand;

    @NotNull
    @Column(nullable = false)
    private Double confidenceScore;

    @NotBlank
    @Column(nullable = false)
    private String forecastPeriod;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;
}
