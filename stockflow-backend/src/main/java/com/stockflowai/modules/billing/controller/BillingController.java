package com.stockflowai.modules.billing.controller;

import com.stockflowai.common.dto.ApiResponse;
import com.stockflowai.common.exception.ResourceNotFoundException;
import com.stockflowai.modules.billing.dto.BillRequest;
import com.stockflowai.modules.billing.dto.BillResponse;
import com.stockflowai.modules.billing.entity.Invoice;
import com.stockflowai.modules.billing.entity.Sale;
import com.stockflowai.modules.billing.repository.InvoiceRepository;
import com.stockflowai.modules.billing.repository.SaleRepository;
import com.stockflowai.modules.billing.service.BillingService;
import com.stockflowai.modules.product.dto.ProductResponse;
import com.stockflowai.modules.product.service.ProductService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.io.File;

@RestController
@RequestMapping("/api/billing")
@RequiredArgsConstructor
@Slf4j
public class BillingController {

    private final BillingService billingService;
    private final ProductService productService;
    private final SaleRepository saleRepository;
    private final InvoiceRepository invoiceRepository;

    @PostMapping({"/create", "/checkout"})
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'CASHIER')")
    public ResponseEntity<ApiResponse<BillResponse>> createBill(@Valid @RequestBody BillRequest request) {
        BillResponse billResponse = billingService.checkout(request);
        return ResponseEntity.ok(ApiResponse.success("Checkout transaction completed successfully", billResponse));
    }

    @GetMapping("/scan/{barcode}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'CASHIER')")
    public ResponseEntity<ApiResponse<ProductResponse>> scanProduct(@PathVariable String barcode) {
        ProductResponse response = productService.getProductByBarcode(barcode);
        return ResponseEntity.ok(ApiResponse.success("Scanned barcode successfully mapped", response));
    }

    /**
     * Streams the generated PDF invoice file for download.
     * The frontend calls this endpoint using the invoiceNumber from the checkout response.
     */
    @GetMapping("/invoice/pdf/{invoiceNumber}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'CASHIER')")
    public ResponseEntity<Resource> downloadInvoicePdf(@PathVariable String invoiceNumber) {
        Sale sale = saleRepository.findByInvoiceNumber(invoiceNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice", "invoiceNumber", invoiceNumber));

        Invoice invoice = invoiceRepository.findBySaleId(sale.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Invoice PDF", "saleId", sale.getId()));

        if (invoice.getPdfPath() == null) {
            throw new ResourceNotFoundException("Invoice PDF file", "invoiceNumber", invoiceNumber);
        }

        File pdfFile = new File(invoice.getPdfPath());
        if (!pdfFile.exists()) {
            log.error("PDF file not found on disk: {}", invoice.getPdfPath());
            throw new ResourceNotFoundException("Invoice PDF file", "path", invoice.getPdfPath());
        }

        Resource resource = new FileSystemResource(pdfFile);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + invoiceNumber + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(resource);
    }
}
