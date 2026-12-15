package lk.inventra.procurement.api;

import jakarta.validation.Valid;
import java.util.List;
import lk.inventra.procurement.api.ProcurementDtos.PurchaseRequest;
import lk.inventra.procurement.api.ProcurementDtos.PurchaseResponse;
import lk.inventra.procurement.model.Purchase;
import lk.inventra.procurement.service.PurchaseService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/procurement/purchases")
public class PurchaseController {
    private final PurchaseService purchases;

    public PurchaseController(PurchaseService purchases) {
        this.purchases = purchases;
    }

    @GetMapping
    public List<PurchaseResponse> list() {
        return purchases.list();
    }

    @PostMapping
    public ResponseEntity<PurchaseResponse> create(@Valid @RequestBody PurchaseRequest request,
            @RequestHeader(value = "Idempotency-Key", required = false) String key) {
        PurchaseService.Result result = purchases.create(request, key);
        if (result.purchase().status() != Purchase.Status.RECEIVED) {
            return ResponseEntity.accepted().body(result.purchase());
        }
        return ResponseEntity.status(result.replayed() ? HttpStatus.OK : HttpStatus.CREATED)
                .body(result.purchase());
    }
}
