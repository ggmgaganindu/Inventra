package com.inventra.inventory;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:inventory;MODE=MySQL",
    "spring.jpa.hibernate.ddl-auto=none", "eureka.client.enabled=false"
})
@AutoConfigureMockMvc
class InventoryTest {
    @Autowired MockMvc api;
    @Autowired Products products;
    @Autowired Categories categories;
    @Autowired Notifications notifications;
    Category dairy;

    @BeforeEach
    void setup() {
        notifications.deleteAll();
        products.deleteAll();
        categories.deleteAll();
        dairy = new Category();
        dairy.name = "Dairy";
        dairy = categories.save(dairy);
    }

    Product seed(int days) {
        Product item = new Product();
        item.category = dairy;
        item.costPrice = java.math.BigDecimal.ONE;
        item.sellingPrice = java.math.BigDecimal.TEN;
        item.sku = "MILK-" + days;
        item.productName = "Milk";
        item.stockQuantity = 5;
        item.reorderLevel = 2;
        item.expiryDate = LocalDate.now().plusDays(days);
        return products.save(item);
    }

    @Test
    void thresholdCreatesUnreadAlertThatCanBeCleared() throws Exception {
        api.perform(put("/api/inventory/products/{id}/adjust-stock", seed(3).id).param("delta","-3"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.stockQuantity").value(2));
        api.perform(get("/api/inventory/notifications/unread"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].alertType").value("LOW_STOCK"));
        api.perform(patch("/api/inventory/notifications/{id}/read", notifications.findAll().get(0).id))
                .andExpect(status().isOk());
        api.perform(get("/api/inventory/notifications/unread")).andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void oversellLeavesStockAndAlertsUntouched() throws Exception {
        Long id = seed(2).id;
        api.perform(put("/api/inventory/products/{id}/adjust-stock", id).param("delta","-999"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("Insufficient stock"));
        assertEquals(5, products.findById(id).orElseThrow().stockQuantity);
        assertEquals(0, notifications.count());
    }

    @Test
    void expiryIncludesTodayThroughDaySevenOnly() throws Exception {
        seed(-1);
        seed(0);
        seed(7);
        seed(8);
        api.perform(get("/api/inventory/products/expiring-soon"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].sku").value("MILK-0"))
                .andExpect(jsonPath("$[1].sku").value("MILK-7"));
    }
}
