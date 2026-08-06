package com.stockflowai.modules.alert.entity;

import com.stockflowai.modules.product.entity.Product;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "alerts")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Alert {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AlertType type; // LOW_STOCK, EXPIRY_WARNING, HIGH_DEMAND, PAYMENT_MISMATCH

    @NotBlank
    @Column(nullable = false)
    private String message;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id")
    private Product product;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private Severity severity = Severity.INFO; // INFO, WARNING, CRITICAL

    @Builder.Default
    private boolean isRead = false;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;

    public enum AlertType {
        LOW_STOCK,
        EXPIRY_WARNING,
        HIGH_DEMAND,
        PAYMENT_MISMATCH
    }

    public enum Severity {
        INFO,
        WARNING,
        CRITICAL
    }
}
