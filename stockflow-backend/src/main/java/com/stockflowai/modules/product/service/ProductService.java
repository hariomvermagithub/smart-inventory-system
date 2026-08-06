package com.stockflowai.modules.product.service;

import com.stockflowai.common.exception.BadRequestException;
import com.stockflowai.common.exception.ResourceNotFoundException;
import com.stockflowai.common.util.BarcodeUtils;
import com.stockflowai.modules.inventory.repository.InventoryRepository;
import com.stockflowai.modules.product.dto.ProductRequest;
import com.stockflowai.modules.product.dto.ProductResponse;
import com.stockflowai.modules.product.entity.Category;
import com.stockflowai.modules.product.entity.Product;
import com.stockflowai.modules.product.repository.CategoryRepository;
import com.stockflowai.modules.product.repository.ProductRepository;
import com.stockflowai.modules.supplier.entity.Supplier;
import com.stockflowai.modules.supplier.repository.SupplierRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final SupplierRepository supplierRepository;
    private final InventoryRepository inventoryRepository;

    @Transactional(readOnly = true)
    public Page<ProductResponse> getAllProducts(String query, Pageable pageable) {
        Page<Product> products;
        if (query != null && !query.trim().isEmpty()) {
            products = productRepository.searchProducts(query, pageable);
        } else {
            products = productRepository.findAll(pageable);
        }
        return products.map(this::mapToProductResponse);
    }

    @Transactional(readOnly = true)
    public ProductResponse getProductById(String id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", id));
        return mapToProductResponse(product);
    }

    @Transactional(readOnly = true)
    public ProductResponse getProductByBarcode(String barcode) {
        Product product = productRepository.findByBarcode(barcode)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "barcode", barcode));
        return mapToProductResponse(product);
    }

    @Transactional
    public ProductResponse createProduct(ProductRequest request) {
        if (productRepository.findBySku(request.getSku()).isPresent()) {
            throw new BadRequestException("Product with SKU already exists: " + request.getSku());
        }

        Category category = null;
        if (request.getCategoryId() != null) {
            category = categoryRepository.findById(request.getCategoryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Category", "id", request.getCategoryId()));
        }

        Supplier supplier = null;
        if (request.getSupplierId() != null) {
            supplier = supplierRepository.findById(request.getSupplierId())
                    .orElseThrow(() -> new ResourceNotFoundException("Supplier", "id", request.getSupplierId()));
        }

        String barcode = request.getBarcode();
        if (barcode == null || barcode.trim().isEmpty()) {
            barcode = request.getSku(); // fallback
        }

        // Generate QR Code & Barcode Base64
        String qrCodeBase64 = BarcodeUtils.generateQRCodeBase64(barcode, 200, 200);
        String barcodeBase64 = BarcodeUtils.generateBarcode128Base64(barcode, 250, 80);

        Product product = Product.builder()
                .name(request.getName())
                .sku(request.getSku())
                .barcode(barcode)
                .qrCode(qrCodeBase64)
                .purchasePrice(request.getPurchasePrice())
                .sellingPrice(request.getSellingPrice())
                .gstPercentage(request.getGstPercentage() != null ? request.getGstPercentage() : 18.0)
                .imageUrl(request.getImageUrl())
                .category(category)
                .supplier(supplier)
                .expiryDate(request.getExpiryDate())
                .build();

        Product savedProduct = productRepository.save(product);
        return mapToProductResponse(savedProduct);
    }

    @Transactional
    public ProductResponse updateProduct(String id, ProductRequest request) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", id));

        // Check SKU uniqueness if changed
        if (!product.getSku().equals(request.getSku()) && productRepository.findBySku(request.getSku()).isPresent()) {
            throw new BadRequestException("Product with SKU already exists: " + request.getSku());
        }

        Category category = null;
        if (request.getCategoryId() != null) {
            category = categoryRepository.findById(request.getCategoryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Category", "id", request.getCategoryId()));
        }

        Supplier supplier = null;
        if (request.getSupplierId() != null) {
            supplier = supplierRepository.findById(request.getSupplierId())
                    .orElseThrow(() -> new ResourceNotFoundException("Supplier", "id", request.getSupplierId()));
        }

        product.setName(request.getName());
        product.setSku(request.getSku());
        
        String barcode = request.getBarcode();
        if (barcode == null || barcode.trim().isEmpty()) {
            barcode = request.getSku();
        }
        
        if (!barcode.equals(product.getBarcode())) {
            product.setBarcode(barcode);
            product.setQrCode(BarcodeUtils.generateQRCodeBase64(barcode, 200, 200));
        }

        product.setPurchasePrice(request.getPurchasePrice());
        product.setSellingPrice(request.getSellingPrice());
        product.setGstPercentage(request.getGstPercentage() != null ? request.getGstPercentage() : 18.0);
        product.setImageUrl(request.getImageUrl());
        product.setCategory(category);
        product.setSupplier(supplier);
        product.setExpiryDate(request.getExpiryDate());

        Product updatedProduct = productRepository.save(product);
        return mapToProductResponse(updatedProduct);
    }

    @Transactional
    public void deleteProduct(String id) {
        if (!productRepository.existsById(id)) {
            throw new ResourceNotFoundException("Product", "id", id);
        }
        productRepository.deleteById(id);
    }

    private ProductResponse mapToProductResponse(Product product) {
        Integer totalStock = inventoryRepository.getTotalStockByProduct(product.getId());

        return ProductResponse.builder()
                .id(product.getId())
                .name(product.getName())
                .sku(product.getSku())
                .barcode(product.getBarcode())
                .qrCode(product.getQrCode())
                .purchasePrice(product.getPurchasePrice())
                .sellingPrice(product.getSellingPrice())
                .gstPercentage(product.getGstPercentage())
                .imageUrl(product.getImageUrl())
                .categoryName(product.getCategory() != null ? product.getCategory().getName() : null)
                .categoryId(product.getCategory() != null ? product.getCategory().getId() : null)
                .supplierName(product.getSupplier() != null ? product.getSupplier().getCompanyName() : null)
                .supplierId(product.getSupplier() != null ? product.getSupplier().getId() : null)
                .expiryDate(product.getExpiryDate())
                .totalStock(totalStock)
                .build();
    }
}
