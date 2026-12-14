package lk.inventra.procurement.service;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import lk.inventra.procurement.api.ApiException;
import lk.inventra.procurement.api.ProcurementDtos.PurchaseItemRequest;
import lk.inventra.procurement.api.ProcurementDtos.PurchaseRequest;
import lk.inventra.procurement.api.ProcurementDtos.PurchaseResponse;
import lk.inventra.procurement.integration.RetailServices;
import lk.inventra.procurement.integration.RetailServices.Product;
import lk.inventra.procurement.model.Purchase;
import lk.inventra.procurement.model.PurchaseItem;
import lk.inventra.procurement.repository.PurchaseItemRepository;
import lk.inventra.procurement.repository.PurchaseRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class PurchaseService {
    private static final Logger LOGGER = LoggerFactory.getLogger(PurchaseService.class);

    private final PurchaseRepository purchases;
    private final PurchaseItemRepository purchaseItems;
    private final SupplierService suppliers;
    private final RetailServices retail;
    private final TransactionTemplate transaction;

    public PurchaseService(PurchaseRepository purchases, PurchaseItemRepository purchaseItems,
                           SupplierService suppliers, RetailServices retail, TransactionTemplate transaction) {
        this.purchases = purchases;
        this.purchaseItems = purchaseItems;
        this.suppliers = suppliers;
        this.retail = retail;
        this.transaction = transaction;
    }

    public List<PurchaseResponse> list() {
        return purchases.findAllByOrderByPurchaseDateDescIdDesc().stream().map(PurchaseResponse::from).toList();
    }

    public Result create(PurchaseRequest request, String key) {
        if (key != null) {
            if (!key.matches("[A-Za-z0-9._-]{1,80}")) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Use 1–80 letters, digits, dots, underscores or hyphens for Idempotency-Key.");
            }
            PurchaseResponse existing = findByKey(key);
            if (existing != null) {
                return replay(existing, request);
            }
        }

        suppliers.get(request.supplierId());
        validateStock(request.items());

        PurchaseResponse created;
        try {
            created = transaction.execute(status -> createRecord(request, key));
        } catch (DataIntegrityViolationException exception) {
            PurchaseResponse existing = key == null ? null : findByKey(key);
            if (existing == null) {
                throw exception;
            }
            return replay(existing, request);
        }

        return new Result(restock(created), false);
    }

    private PurchaseResponse restock(PurchaseResponse created) {
        for (var item : created.items()) {
            // Save progress before each HTTP call. A timeout can occur after Inventory adds the stock.
            transaction.executeWithoutResult(status -> loadItem(item.id()).markApplying());
            try {
                retail.addStock(item.productId(), item.quantity());
            } catch (RuntimeException exception) {
                LOGGER.warn("Stock outcome requires review for purchase {} and product {}",
                        created.id(), item.productId(), exception);
                return transaction.execute(status -> {
                    Purchase purchase = load(created.id());
                    loadItem(item.id()).markUncertain();
                    purchase.requireReview();
                    return PurchaseResponse.from(purchase);
                });
            }
            transaction.executeWithoutResult(status -> loadItem(item.id()).markConfirmed());
        }

        return transaction.execute(status -> {
            Purchase purchase = load(created.id());
            purchase.markReceived();
            return PurchaseResponse.from(purchase);
        });
    }

    private PurchaseResponse createRecord(PurchaseRequest request, String key) {
        LocalDate date = request.purchaseDate() == null ? LocalDate.now() : request.purchaseDate();
        Purchase purchase = new Purchase(suppliers.find(request.supplierId()), date, key);
        request.items().forEach(item -> purchase.addItem(item.productId(), item.quantity(), item.unitCost()));
        if (purchase.getTotalCost().precision() > 19) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Purchase total exceeds the supported amount.");
        }
        return PurchaseResponse.from(purchases.saveAndFlush(purchase));
    }

    private void validateStock(List<PurchaseItemRequest> items) {
        if (items.stream().map(PurchaseItemRequest::productId).distinct().count() != items.size()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Each product can appear only once per purchase.");
        }
        Map<Long, Product> products = retail.products().stream()
                .collect(Collectors.toMap(Product::id, Function.identity()));
        for (PurchaseItemRequest item : items) {
            Product product = products.get(item.productId());
            if (product == null) {
                throw new ApiException(HttpStatus.NOT_FOUND, "Product " + item.productId() + " was not found.");
            }
            if ((long) product.stockQuantity() + item.quantity() > Integer.MAX_VALUE) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Stock quantity would exceed the supported limit.");
            }
        }
    }

    private Purchase load(Long id) {
        return purchases.findById(id).orElseThrow();
    }

    private PurchaseItem loadItem(Long id) {
        return purchaseItems.findById(id).orElseThrow();
    }

    private PurchaseResponse findByKey(String key) {
        return purchases.findByRequestKey(key).map(PurchaseResponse::from).orElse(null);
    }

    private Result replay(PurchaseResponse existing, PurchaseRequest request) {
        boolean same = Objects.equals(existing.supplierId(), request.supplierId())
                && (request.purchaseDate() == null || request.purchaseDate().equals(existing.purchaseDate()))
                && existing.items().size() == request.items().size();

        Map<Long, PurchaseItemRequest> requested = new HashMap<>();
        for (PurchaseItemRequest item : request.items()) {
            if (requested.put(item.productId(), item) != null) {
                same = false;
            }
        }
        for (var item : existing.items()) {
            PurchaseItemRequest match = requested.get(item.productId());
            if (match == null || match.quantity() != item.quantity()
                    || match.unitCost().compareTo(item.unitCost()) != 0) {
                same = false;
            }
        }
        if (!same) {
            throw new ApiException(HttpStatus.CONFLICT, "This Idempotency-Key was already used for a different purchase.");
        }
        return new Result(existing, true);
    }

    public record Result(PurchaseResponse purchase, boolean replayed) {}
}
