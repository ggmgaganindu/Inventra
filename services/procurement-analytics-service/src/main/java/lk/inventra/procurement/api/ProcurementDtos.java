package lk.inventra.procurement.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import lk.inventra.procurement.model.Purchase;
import lk.inventra.procurement.model.PurchaseItem;
import lk.inventra.procurement.model.Supplier;

public final class ProcurementDtos {
    private ProcurementDtos() {}

    public record SupplierRequest(
            @NotBlank @Size(max = 120) String supplierName,
            @Size(max = 100) String contactPerson,
            @Size(max = 30) String phone,
            @Email @Size(max = 160) String email) {}

    public record SupplierResponse(Long id, String supplierName, String contactPerson,
                                   String phone, String email) {
        public static SupplierResponse from(Supplier supplier) {
            return new SupplierResponse(supplier.getId(), supplier.getSupplierName(),
                    supplier.getContactPerson(), supplier.getPhone(), supplier.getEmail());
        }
    }

    public record PurchaseRequest(
            @NotNull @Positive Long supplierId,
            @PastOrPresent LocalDate purchaseDate,
            @NotNull @Size(min = 1, max = 100) List<@NotNull @Valid PurchaseItemRequest> items) {}

    public record PurchaseItemRequest(
            @NotNull @Positive Long productId,
            @NotNull @Positive Integer quantity,
            @NotNull @PositiveOrZero @Digits(integer = 8, fraction = 2) BigDecimal unitCost) {}

    public record PurchaseResponse(Long id, Long supplierId, String supplierName,
                                   LocalDate purchaseDate, BigDecimal totalCost, Purchase.Status status,
                                   List<PurchaseItemResponse> items) {
        public static PurchaseResponse from(Purchase purchase) {
            Supplier supplier = purchase.getSupplier();
            return new PurchaseResponse(purchase.getId(), supplier.getId(), supplier.getSupplierName(),
                    purchase.getPurchaseDate(), purchase.getTotalCost(), purchase.getStatus(),
                    purchase.getItems().stream().map(PurchaseItemResponse::from).toList());
        }
    }

    public record PurchaseItemResponse(Long id, Long productId, int quantity, BigDecimal unitCost,
                                       PurchaseItem.StockStatus stockStatus) {
        private static PurchaseItemResponse from(PurchaseItem item) {
            return new PurchaseItemResponse(item.getId(), item.getProductId(), item.getQuantity(),
                    item.getUnitCost(), item.getStockStatus());
        }
    }
}
