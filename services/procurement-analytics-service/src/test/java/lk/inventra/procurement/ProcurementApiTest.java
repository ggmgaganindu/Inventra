package lk.inventra.procurement;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import lk.inventra.procurement.api.ApiException;
import lk.inventra.procurement.integration.RetailServices;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("demo")
@Import(ProcurementApiTest.StockFailureConfiguration.class)
class ProcurementApiTest {
    private static final String BASE = "/api/procurement";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private ControlledRetailServices retail;

    @Test
    void createsUpdatesReadsAndDeletesSupplier() throws Exception {
        long id = createSupplier("Lifecycle Supplier");
        mvc.perform(put(BASE + "/suppliers/" + id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"supplierName\":\"Updated Supplier\",\"email\":\"supply@example.org\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.supplierName").value("Updated Supplier"));
        mvc.perform(get(BASE + "/suppliers/" + id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("supply@example.org"));
        mvc.perform(delete(BASE + "/suppliers/" + id)).andExpect(status().isNoContent());
        mvc.perform(get(BASE + "/suppliers/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void reportsMissingSupplier() throws Exception {
        mvc.perform(get(BASE + "/suppliers/999999")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Supplier 999999 was not found."));
    }

    @Test
    void rejectsInvalidSupplierAndPurchaseItems() throws Exception {
        mvc.perform(post(BASE + "/suppliers").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"supplierName\":\" \",\"email\":\"bad-email\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.supplierName").exists())
                .andExpect(jsonPath("$.errors.email").exists());

        mvc.perform(post(BASE + "/purchases").contentType(MediaType.APPLICATION_JSON)
                        .content(purchase(createSupplier("Validation Supplier"), 1, 0)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors['items[0].quantity']").exists());
    }

    @Test
    void rejectsFractionalStockWithoutRoundingItDown() throws Exception {
        long id = createSupplier("Fractional quantity");
        int before = stock(1);
        String body = """
                {"supplierId":%d,"items":[{"productId":1,"quantity":1.7,"unitCost":20.00}]}
                """.formatted(id);
        mvc.perform(post(BASE + "/purchases").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
        assertThat(stock(1)).isEqualTo(before);
    }

    @Test
    void totalsAllItemsAndRestocksEachProduct() throws Exception {
        long id = createSupplier("Mixed order");
        int first = stock(1);
        int second = stock(2);
        String body = """
                {"supplierId":%d,"items":[
                  {"productId":1,"quantity":2,"unitCost":45.10},
                  {"productId":2,"quantity":3,"unitCost":10.35}
                ]}
                """.formatted(id);
        mvc.perform(post(BASE + "/purchases").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalCost").value(121.25))
                .andExpect(jsonPath("$.status").value("RECEIVED"))
                .andExpect(jsonPath("$.items[0].stockStatus").value("CONFIRMED"))
                .andExpect(jsonPath("$.items[1].stockStatus").value("CONFIRMED"));
        assertThat(stock(1)).isEqualTo(first + 2);
        assertThat(stock(2)).isEqualTo(second + 3);
    }

    @Test
    void rejectsDuplicateProductsBeforeCreatingPurchase() throws Exception {
        long id = createSupplier("Duplicate Line Supplier");
        String body = """
                {"supplierId":%d,"items":[
                  {"productId":1,"quantity":1,"unitCost":100.00},
                  {"productId":1,"quantity":2,"unitCost":100.00}
                ]}
                """.formatted(id);
        mvc.perform(post(BASE + "/purchases").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Each product can appear only once per purchase."));
    }

    @Test
    void receivesPurchaseOnceAndPreservesItsSupplier() throws Exception {
        long id = createSupplier("Restock Supplier");
        int before = stock(1);
        String request = purchase(id, 1, 5);
        mvc.perform(post(BASE + "/purchases").header("Idempotency-Key", "stock-test")
                        .contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.totalCost").value(500.00))
                .andExpect(jsonPath("$.status").value("RECEIVED"))
                .andExpect(jsonPath("$.items[0].stockStatus").value("CONFIRMED"));
        mvc.perform(post(BASE + "/purchases").header("Idempotency-Key", "stock-test")
                        .contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("RECEIVED"));
        mvc.perform(post(BASE + "/purchases").header("Idempotency-Key", "stock-test")
                        .contentType(MediaType.APPLICATION_JSON).content(purchase(id, 1, 6)))
                .andExpect(status().isConflict());
        assertThat(stock(1)).isEqualTo(before + 5);
        mvc.perform(get(BASE + "/purchases")).andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.supplierId == %s)]", id).isNotEmpty());
        mvc.perform(delete(BASE + "/suppliers/" + id)).andExpect(status().isConflict());
    }

    @Test
    void preservesUncertainRestockWithoutSendingTheUpdateAgain() throws Exception {
        long id = createSupplier("Review Supplier");
        String request = purchase(id, 2, 7);
        for (int attempt = 0; attempt < 2; attempt++) {
            mvc.perform(post(BASE + "/purchases").header("Idempotency-Key", "review-test")
                            .contentType(MediaType.APPLICATION_JSON).content(request))
                    .andExpect(status().isAccepted())
                    .andExpect(jsonPath("$.status").value("RESTOCK_REVIEW"))
                    .andExpect(jsonPath("$.items[0].stockStatus").value("UNCERTAIN"));
        }
        assertThat(retail.failedAdjustments.get()).isEqualTo(1);
    }

    @Test
    void returnsAllReportsAndValidatesDateRanges() throws Exception {
        mvc.perform(get(BASE + "/reports/daily-sales")).andExpect(status().isOk())
                .andExpect(jsonPath("$.days.length()").value(7)).andExpect(jsonPath("$.revenue").value(8250));
        mvc.perform(get(BASE + "/reports/profit-margin")).andExpect(status().isOk())
                .andExpect(jsonPath("$.grossProfit").value(3050))
                .andExpect(jsonPath("$.marginPercent").value(36.97));
        mvc.perform(get(BASE + "/reports/inventory-valuation")).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalProducts").value(2));
        mvc.perform(get(BASE + "/reports/dashboard-summary")).andExpect(status().isOk())
                .andExpect(jsonPath("$.salesCount").value(2)).andExpect(jsonPath("$.totalProducts").value(2));
        mvc.perform(get(BASE + "/reports/daily-sales").param("from", "2026-12-03").param("to", "2026-12-02"))
                .andExpect(status().isBadRequest());
    }

    private long createSupplier(String name) throws Exception {
        String response = mvc.perform(post(BASE + "/suppliers").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"supplierName\":\"" + name + "\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(response).required("id").asLong();
    }

    private int stock(long id) {
        return retail.products().stream().filter(product -> product.id() == id)
                .findFirst().orElseThrow().stockQuantity();
    }

    private static String purchase(long supplierId, long productId, int quantity) {
        return """
                {"supplierId":%d,"items":[{"productId":%d,"quantity":%d,"unitCost":100.00}]}
                """.formatted(supplierId, productId, quantity);
    }

    @TestConfiguration
    static class StockFailureConfiguration {
        @Bean
        @Primary
        ControlledRetailServices controlledRetailServices(@Qualifier("demoRetailServices") RetailServices demo) {
            return new ControlledRetailServices(demo);
        }
    }

    static class ControlledRetailServices implements RetailServices {
        private final RetailServices delegate;
        private final AtomicInteger failedAdjustments = new AtomicInteger();

        ControlledRetailServices(RetailServices delegate) {
            this.delegate = delegate;
        }

        @Override
        public List<Product> products() { return delegate.products(); }

        @Override
        public List<Sale> sales() { return delegate.sales(); }

        @Override
        public void addStock(long productId, int quantity) {
            if (productId == 2 && quantity == 7) {
                failedAdjustments.incrementAndGet();
                throw new ApiException(HttpStatus.BAD_GATEWAY, "Inventory read timeout");
            }
            delegate.addStock(productId, quantity);
        }
    }
}
