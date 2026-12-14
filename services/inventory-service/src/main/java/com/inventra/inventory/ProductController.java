package com.inventra.inventory;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.math.BigDecimal;
import java.time.LocalDate;
import static org.springframework.http.HttpStatus.*;

@RestController
@RequestMapping("/api/inventory/products")
class ProductController {
    private final Products products;
    private final Categories categories;
    private final InventoryService inventory;

    ProductController(Products products, Categories categories, InventoryService inventory) {
        this.products = products;
        this.categories = categories;
        this.inventory = inventory;
    }

    record Input(@NotBlank @Size(max=50) String sku, @NotBlank @Size(max=120) String productName,
                 @NotNull @Positive Long categoryId,
                 @NotNull @PositiveOrZero @Digits(integer=8,fraction=2) BigDecimal costPrice,
                 @NotNull @PositiveOrZero @Digits(integer=8,fraction=2) BigDecimal sellingPrice,
                 @NotNull @PositiveOrZero Integer stockQuantity,
                 @NotNull @PositiveOrZero Integer reorderLevel, LocalDate expiryDate) {}

    @GetMapping
    List<Product> list() { return products.findAll(); }

    @GetMapping("/{id}")
    Product get(@PathVariable Long id) {
        return products.findById(id).orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
    }

    @GetMapping("/search")
    List<Product> search(@RequestParam String q) {
        return products.findByProductNameContainingIgnoreCaseOrSkuContainingIgnoreCase(q, q);
    }

    @GetMapping("/expiring-soon")
    List<Product> expiring() {
        LocalDate today = LocalDate.now();
        return products.findByExpiryDateBetweenOrderByExpiryDateAsc(today, today.plusDays(7));
    }
    @GetMapping("/low-stock")
    List<Product> lowStock() {
        return products.findLowStock();
    }

    @PostMapping @ResponseStatus(CREATED)
    Product create(@Valid @RequestBody Input input) { return save(new Product(), input); }

    @PutMapping("/{id}") @Transactional
    Product update(@PathVariable Long id, @Valid @RequestBody Input input) {
        Product product = products.lockById(id).orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
        return save(product, input);
    }

    private Product save(Product product, Input input) {
        product.category = categories.findById(input.categoryId())
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
        product.sku = input.sku().strip();
        product.productName = input.productName().strip();
        product.costPrice = input.costPrice();
        product.sellingPrice = input.sellingPrice();
        product.stockQuantity = input.stockQuantity();
        product.reorderLevel = input.reorderLevel();
        product.expiryDate = input.expiryDate();
        return products.save(product);
    }

    @DeleteMapping("/{id}") @ResponseStatus(NO_CONTENT)
    void delete(@PathVariable Long id) { products.delete(get(id)); }

    @PutMapping("/{id}/adjust-stock")
    Product adjust(@PathVariable Long id, @RequestParam int delta) {
        return inventory.adjustStock(id, delta);
    }
}
