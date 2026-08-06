package com.stockflowai.modules.billing.service;

import com.stockflowai.common.exception.BadRequestException;
import com.stockflowai.common.exception.ResourceNotFoundException;
import com.stockflowai.modules.billing.dto.BillItemRequest;
import com.stockflowai.modules.billing.dto.BillRequest;
import com.stockflowai.modules.billing.dto.BillResponse;
import com.stockflowai.modules.billing.entity.Invoice;
import com.stockflowai.modules.billing.entity.InvoiceItem;
import com.stockflowai.modules.billing.entity.Payment;
import com.stockflowai.modules.billing.entity.Sale;
import com.stockflowai.modules.billing.repository.InvoiceItemRepository;
import com.stockflowai.modules.billing.repository.InvoiceRepository;
import com.stockflowai.modules.billing.repository.PaymentRepository;
import com.stockflowai.modules.billing.repository.SaleRepository;
import com.stockflowai.modules.inventory.entity.Inventory;
import com.stockflowai.modules.inventory.entity.StockHistory;
import com.stockflowai.modules.inventory.repository.InventoryRepository;
import com.stockflowai.modules.inventory.repository.StockHistoryRepository;
import com.stockflowai.modules.product.entity.Product;
import com.stockflowai.modules.product.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class BillingService {

    private final SaleRepository saleRepository;
    private final InvoiceRepository invoiceRepository;
    private final InvoiceItemRepository invoiceItemRepository;
    private final PaymentRepository paymentRepository;
    private final ProductRepository productRepository;
    private final InventoryRepository inventoryRepository;
    private final StockHistoryRepository stockHistoryRepository;
    private final PdfGenerationService pdfGenerationService;
    private final RabbitTemplate rabbitTemplate;

    @Transactional
    public BillResponse checkout(BillRequest request) {
        String cashierId = SecurityContextHolder.getContext().getAuthentication() != null ?
                SecurityContextHolder.getContext().getAuthentication().getName() : "SYSTEM";

        String invoiceNumber = "INV-" + System.currentTimeMillis();

        double totalAmount = 0.0;
        double totalGstAmount = 0.0;
        double discount = request.getDiscount() != null ? request.getDiscount() : 0.0;

        List<InvoiceItem> invoiceItems = new ArrayList<>();
        List<Inventory> inventoryUpdates = new ArrayList<>();
        List<StockHistory> historyLogs = new ArrayList<>();

        // Validate items and verify stocks first
        for (BillItemRequest itemReq : request.getItems()) {
            Product product = productRepository.findById(itemReq.getProductId())
                    .orElseThrow(() -> new ResourceNotFoundException("Product", "id", itemReq.getProductId()));

            Inventory inventory = inventoryRepository.findByProductIdAndWarehouseId(product.getId(), itemReq.getWarehouseId())
                    .orElseThrow(() -> new BadRequestException(String.format("Product %s not tracked in warehouse %d", product.getName(), itemReq.getWarehouseId())));

            if (inventory.getQuantity() < itemReq.getQuantity()) {
                throw new BadRequestException(String.format("Insufficient stock for product %s. Available: %d, Requested: %d", 
                        product.getName(), inventory.getQuantity(), itemReq.getQuantity()));
            }

            // Deduct quantities
            int previousQty = inventory.getQuantity();
            int newQty = previousQty - itemReq.getQuantity();
            inventory.setQuantity(newQty);
            inventoryUpdates.add(inventory);

            // Calculate calculations
            double itemTotalUnitCost = product.getSellingPrice() * itemReq.getQuantity();
            double itemGstAmount = (itemTotalUnitCost * product.getGstPercentage()) / 100.0;
            double itemTotalCost = itemTotalUnitCost + itemGstAmount;

            totalAmount += itemTotalUnitCost;
            totalGstAmount += itemGstAmount;

            InvoiceItem invoiceItem = InvoiceItem.builder()
                    .product(product)
                    .quantity(itemReq.getQuantity())
                    .unitPrice(product.getSellingPrice())
                    .gstPercentage(product.getGstPercentage())
                    .gstAmount(itemGstAmount)
                    .totalAmount(itemTotalCost)
                    .build();

            invoiceItems.add(invoiceItem);

            // Audit history
            StockHistory history = StockHistory.builder()
                    .product(product)
                    .previousQty(previousQty)
                    .newQty(newQty)
                    .changeType(StockHistory.ChangeType.SALE)
                    .changedBy(cashierId)
                    .notes("Sale Transaction: " + invoiceNumber)
                    .build();
            historyLogs.add(history);
        }

        // Apply global discount
        double finalAmount = (totalAmount + totalGstAmount) - discount;
        if (finalAmount < 0.0) {
            finalAmount = 0.0;
        }

        // Save inventory changes & histories
        inventoryRepository.saveAll(inventoryUpdates);
        stockHistoryRepository.saveAll(historyLogs);

        // Build Sale
        Sale sale = Sale.builder()
                .invoiceNumber(invoiceNumber)
                .totalAmount(finalAmount)
                .gstAmount(totalGstAmount)
                .discount(discount)
                .paymentMethod(request.getPaymentMethod())
                .cashierId(cashierId)
                .build();
        Sale savedSale = saleRepository.save(sale);

        // Map sale reference back onto items and save lines
        for (InvoiceItem item : invoiceItems) {
            item.setSale(savedSale);
        }
        List<InvoiceItem> savedItems = invoiceItemRepository.saveAll(invoiceItems);

        // Build Payment
        Payment payment = Payment.builder()
                .sale(savedSale)
                .status(Payment.PaymentStatus.COMPLETED)
                .amount(finalAmount)
                .transactionId(request.getTransactionId() != null ? request.getTransactionId() : UUID.randomUUID().toString())
                .build();
        paymentRepository.save(payment);

        // Compile PDF Invoice
        String pdfPath = null;
        try {
            pdfPath = pdfGenerationService.generateInvoicePdf(savedSale, savedItems);
        } catch (IOException e) {
            log.error("Failed to write invoice PDF file locally", e);
        }

        // Build Invoice
        Invoice invoice = Invoice.builder()
                .sale(savedSale)
                .pdfPath(pdfPath)
                .emailSent(false)
                .build();
        invoiceRepository.save(invoice);

        // Publish Billing events to RabbitMQ for analytics engine to pick up
        try {
            rabbitTemplate.convertAndSend("billing.events", savedSale.getId());
        } catch (Exception e) {
            log.error("Failed to broadcast billing checkout message to queue", e);
        }

        return mapToBillResponse(savedSale, savedItems, pdfPath);
    }

    private BillResponse mapToBillResponse(Sale sale, List<InvoiceItem> items, String pdfPath) {
        List<BillResponse.LineItemResponse> lineItems = items.stream()
                .map(item -> BillResponse.LineItemResponse.builder()
                        .productName(item.getProduct().getName())
                        .sku(item.getProduct().getSku())
                        .quantity(item.getQuantity())
                        .unitPrice(item.getUnitPrice())
                        .gstPercentage(item.getGstPercentage())
                        .gstAmount(item.getGstAmount())
                        .totalAmount(item.getTotalAmount())
                        .build())
                .collect(Collectors.toList());

        return BillResponse.builder()
                .saleId(sale.getId())
                .invoiceNumber(sale.getInvoiceNumber())
                .totalAmount(sale.getTotalAmount())
                .gstAmount(sale.getGstAmount())
                .discount(sale.getDiscount())
                .paymentMethod(sale.getPaymentMethod())
                .pdfUrl(pdfPath)
                .createdAt(sale.getCreatedAt())
                .items(lineItems)
                .build();
    }
}
