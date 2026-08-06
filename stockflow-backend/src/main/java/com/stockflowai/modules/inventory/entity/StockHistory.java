package com.stockflowai.modules.inventory.entity;

import com.stockflowai.modules.product.entity.Product;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "stock_history")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StockHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @NotNull
    private Integer previousQty;

    @NotNull
    private Integer newQty;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ChangeType changeType; // SALE, RESTOCK, ADJUSTMENT, EXPIRED, RETURN

    private String changedBy; // User ID or username

    private String notes;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime timestamp;

    public enum ChangeType {
        SALE,
        RESTOCK,
        ADJUSTMENT,
        EXPIRED,
        RETURN
    }
}
