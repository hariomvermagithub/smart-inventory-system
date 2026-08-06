package com.stockflowai.modules.supplier.dto;

import lombok.*;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SupplierResponse {
    private Long id;
    private String companyName;
    private String contactPerson;
    private String email;
    private String phone;
    private String address;
    private Double rating;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
