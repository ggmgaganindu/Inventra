package lk.inventra.procurement.integration;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.ConcurrentSkipListMap;
import lk.inventra.procurement.api.ApiException;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
@Profile("demo")
class DemoRetailServices implements RetailServices {
    private final ConcurrentSkipListMap<Long, Product> products = new ConcurrentSkipListMap<>();

    DemoRetailServices() {
        products.put(1L, new Product(1, "Wireless Mouse", new BigDecimal("1500.00"),
                new BigDecimal("2500.00"), 8, 10));
        products.put(2L, new Product(2, "USB Keyboard", new BigDecimal("2200.00"),
                new BigDecimal("3500.00"), 15, 5));
    }

    @Override
    public List<Product> products() {
        return List.copyOf(products.values());
    }

    @Override
    public List<Sale> sales() {
        LocalDate today = LocalDate.now();
        return List.of(new Sale(today, new BigDecimal("4750.00"),
                        List.of(new SaleLine(1, 2, new BigDecimal("1500.00")))),
                new Sale(today.minusDays(1), new BigDecimal("3500.00"),
                        List.of(new SaleLine(2, 1, new BigDecimal("2200.00")))));
    }

    @Override
    public void addStock(long productId, int quantity) {
        products.compute(productId, (id, product) -> {
            if (product == null) {
                throw new ApiException(HttpStatus.NOT_FOUND, "Product " + id + " was not found.");
            }
            return new Product(id, product.productName(), product.costPrice(), product.sellingPrice(),
                    Math.addExact(product.stockQuantity(), quantity), product.reorderLevel());
        });
    }
}
