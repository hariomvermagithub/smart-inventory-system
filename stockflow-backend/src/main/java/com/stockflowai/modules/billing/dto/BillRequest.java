package com.stockflowai.modules.billing.dto;

import com.stockflowai.modules.billing.entity.Sale;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class BillRequest {
    @NotEmpty(message = "Cart must contain at least one item")
    @Valid
    private List<BillItemRequest> items;

    private Double discount;

    @NotNull(message = "Payment method is required")
    private Sale.PaymentMethod paymentMethod;

    private String transactionId;
}
