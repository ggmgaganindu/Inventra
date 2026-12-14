package lk.inventra.procurement.integration;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lk.inventra.procurement.api.ApiException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

@Component
@Profile("!demo")
class HttpRetailServices implements RetailServices {
    private final Endpoint inventory;
    private final Endpoint sales;

    HttpRetailServices(@Qualifier("discoveryRestTemplate") RestTemplate discovery,
                       @Qualifier("directRestTemplate") RestTemplate direct,
                       @Value("${inventra.services.inventory-id}") String inventoryId,
                       @Value("${inventra.services.sales-id}") String salesId,
                       @Value("${inventra.services.inventory-url}") String inventoryUrl,
                       @Value("${inventra.services.sales-url}") String salesUrl) {
        inventory = endpoint(discovery, direct, inventoryId, inventoryUrl);
        sales = endpoint(discovery, direct, salesId, salesUrl);
    }

    @Override
    public List<Product> products() {
        Set<Long> ids = new HashSet<>();
        return Arrays.stream(inventory.get("/api/inventory/products", ProductJson[].class, "Inventory"))
                .map(row -> {
                    if (row == null || row.id() == null || row.id() <= 0 || !ids.add(row.id())
                            || row.productName() == null || row.stockQuantity() == null
                            || row.reorderLevel() == null || !nonNegative(row.costPrice())
                            || !nonNegative(row.sellingPrice()) || row.stockQuantity() < 0 || row.reorderLevel() < 0) {
                        throw invalid("Inventory");
                    }
                    return new Product(row.id(), row.productName(), row.costPrice(), row.sellingPrice(),
                            row.stockQuantity(), row.reorderLevel());
                }).toList();
    }

    @Override
    public List<Sale> sales() {
        return Arrays.stream(sales.get("/api/sales", SaleJson[].class, "Sales")).map(HttpRetailServices::toSale).toList();
    }

    @Override
    public void addStock(long productId, int quantity) {
        try {
            inventory.client().put(inventory.baseUrl() + "/api/inventory/products/{id}/adjust-stock?delta={delta}",
                    null, productId, quantity);
        } catch (RestClientException exception) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Inventory could not confirm the stock adjustment.", exception);
        }
    }

    private static Sale toSale(SaleJson row) {
        if (row == null || row.saleDate() == null || !nonNegative(row.totalAmount())) {
            throw invalid("Sales");
        }
        try {
            LocalDate date = LocalDate.parse(row.saleDate().substring(0, 10));
            List<SaleLine> lines = row.items() == null ? List.of()
                    : row.items().stream().map(HttpRetailServices::toSaleLine).toList();
            return new Sale(date, row.totalAmount(), lines);
        } catch (java.time.DateTimeException | IndexOutOfBoundsException exception) {
            throw invalid("Sales");
        }
    }

    private static SaleLine toSaleLine(SaleLineJson row) {
        if (row == null || row.productId() == null || row.productId() <= 0
                || row.quantity() == null || row.quantity() <= 0
                || (row.unitCost() != null && !nonNegative(row.unitCost()))) {
            throw invalid("Sales");
        }
        return new SaleLine(row.productId(), row.quantity(), row.unitCost());
    }

    private static boolean nonNegative(BigDecimal value) {
        return value != null && value.signum() >= 0;
    }

    private static ApiException invalid(String service) {
        return new ApiException(HttpStatus.BAD_GATEWAY, service + " returned an invalid or incomplete response.");
    }

    private static Endpoint endpoint(RestTemplate discovery, RestTemplate direct, String id, String url) {
        return url.isBlank() ? new Endpoint(discovery, "http://" + id)
                : new Endpoint(direct, url.strip().replaceFirst("/+$", ""));
    }

    private record Endpoint(RestTemplate client, String baseUrl) {
        private <T> T get(String path, Class<T> type, String name) {
            try {
                T data = client.getForObject(baseUrl + path, type);
                if (data == null) {
                    throw invalid(name);
                }
                return data;
            } catch (RestClientException exception) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "Unable to read data from " + name + ".", exception);
            }
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record ProductJson(@JsonAlias("productId") Long id, String productName, BigDecimal costPrice,
                               BigDecimal sellingPrice, Integer stockQuantity, Integer reorderLevel) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record SaleJson(String saleDate, BigDecimal totalAmount, List<SaleLineJson> items) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record SaleLineJson(Long productId, Integer quantity, @JsonAlias("costPrice") BigDecimal unitCost) {}
}
