package com.inventra.inventory;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;

@Service
public class InventoryService {
    private final Products products;
    private final Notifications notifications;

    InventoryService(Products products, Notifications notifications) {
        this.products = products;
        this.notifications = notifications;
    }

    @Transactional
    public Product adjustStock(Long id, int delta) {
        Product product = products.lockById(id).orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
        long result = (long) product.stockQuantity + delta;
        if (result < 0) throw new InsufficientStockException();
        if (result > Integer.MAX_VALUE) throw new ResponseStatusException(BAD_REQUEST);
        product.stockQuantity = (int) result;
        if (delta < 0 && result <= product.reorderLevel) {
            Notification alert = new Notification();
            alert.productId = id;
            alert.alertType = "LOW_STOCK";
            alert.message = product.sku + " has " + result + " units left";
            notifications.save(alert);
        }
        return product;
    }
}

class InsufficientStockException extends RuntimeException {}
