package lk.inventra.procurement.integration;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface RetailServices {
    List<Product> products();
    List<Sale> sales();
    void addStock(long productId, int quantity);

    record Product(long id, String productName, BigDecimal costPrice, BigDecimal sellingPrice,
                   int stockQuantity, int reorderLevel) {}

    record Sale(LocalDate date, BigDecimal total, List<SaleLine> items) {}

    record SaleLine(long productId, int quantity, BigDecimal unitCost) {}
}
