package com.inventra.sales.client;

import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

@Component
public class InventoryClient {

    private static final String INVENTORY_BASE_URL = "http://INVENTORY-SERVICE/api/inventory/products";
    private final RestTemplate restTemplate;

    public InventoryClient(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public record ProductInfo(Long id, String name, Double price, Integer stock) {}

    @SuppressWarnings("unchecked")
    public ProductInfo getProduct(Long productId) {
        try {
            Map<String, Object> response = restTemplate.getForObject(
                    INVENTORY_BASE_URL + "/" + productId,
                    Map.class
            );
            if (response == null) {
                throw new InsufficientStockException("Product not found in inventory: " + productId);
            }
            String name = response.get("name") != null
                    ? String.valueOf(response.get("name"))
                    : (response.get("productName") != null ? String.valueOf(response.get("productName")) : "Product #" + productId);

            Double price = null;
            Object rawPrice = response.get("price") != null ? response.get("price") : response.get("unitPrice");
            if (rawPrice instanceof Number num) {
                price = num.doubleValue();
            }

            Integer stock = null;
            Object rawStock = response.get("stock") != null
                    ? response.get("stock")
                    : (response.get("quantity") != null ? response.get("quantity") : response.get("stockQuantity"));
            if (rawStock instanceof Number num) {
                stock = num.intValue();
            }

            return new ProductInfo(productId, name, price, stock);
        } catch (HttpClientErrorException ex) {
            throw new InsufficientStockException("Inventory rejected product lookup for ID " + productId + ": " + ex.getStatusCode());
        } catch (RestClientException ex) {
            throw new InsufficientStockException("Unable to reach INVENTORY-SERVICE for product ID " + productId + ": " + ex.getMessage());
        }
    }

    public void adjustStock(Long productId, int delta) {
        try {
            String url = INVENTORY_BASE_URL + "/" + productId + "/adjust-stock?delta=" + delta;
            restTemplate.exchange(url, HttpMethod.PUT, null, Void.class);
        } catch (HttpClientErrorException ex) {
            throw new InsufficientStockException("Insufficient stock or invalid adjustment for product ID " + productId);
        } catch (RestClientException ex) {
            throw new InsufficientStockException("Failed to adjust stock in INVENTORY-SERVICE for product ID " + productId + ": " + ex.getMessage());
        }
    }
}
