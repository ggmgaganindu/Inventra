package lk.inventra.procurement.integration;

import java.time.LocalDate;
import lk.inventra.procurement.report.ProfitMarginOptimizationReport;
import lk.inventra.procurement.report.ReportWindow;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class HttpRetailServicesTest {
    @Test
    void readsTeamSalesAndInventoryPayloadsAndSendsPositiveStockDelta() {
        RestTemplate direct = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(direct).build();
        var retail = new HttpRetailServices(new RestTemplate(), direct, "INVENTORY-SERVICE", "SALES-SERVICE",
                "http://inventory.example", "http://sales.example");
        server.expect(requestTo("http://sales.example/api/sales")).andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        [{"id":10,"saleDate":"2026-12-11T14:20:00","totalAmount":4750,
                          "items":[{"productId":1,"quantity":2,"unitPrice":2500}]}]
                        """, MediaType.APPLICATION_JSON));
        server.expect(requestTo("http://inventory.example/api/inventory/products")).andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        [{"id":1,"productName":"Wireless Mouse","costPrice":1500,"sellingPrice":2500,
                          "stockQuantity":8,"reorderLevel":10,"sku":"PRD-101","category":{"id":3}}]
                        """, MediaType.APPLICATION_JSON));
        server.expect(requestTo("http://inventory.example/api/inventory/products/1/adjust-stock?delta=5"))
                .andExpect(method(HttpMethod.PUT)).andRespond(withSuccess());

        var report = new ProfitMarginOptimizationReport(retail).generateReport(
                new ReportWindow(LocalDate.of(2026, 12, 11), LocalDate.of(2026, 12, 11)));
        assertThat(report.salesUsingCurrentCost()).isEqualTo(1);
        assertThat(report.grossProfit()).isEqualByComparingTo("1750.00");
        assertThat(report.marginPercent()).isEqualByComparingTo("36.84");
        retail.addStock(1, 5);
        server.verify();
    }
}
