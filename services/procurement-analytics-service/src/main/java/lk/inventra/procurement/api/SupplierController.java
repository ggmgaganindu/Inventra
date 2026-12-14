package lk.inventra.procurement.api;

import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import lk.inventra.procurement.api.ProcurementDtos.SupplierRequest;
import lk.inventra.procurement.api.ProcurementDtos.SupplierResponse;
import lk.inventra.procurement.service.SupplierService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/procurement/suppliers")
public class SupplierController {
    private final SupplierService suppliers;

    public SupplierController(SupplierService suppliers) {
        this.suppliers = suppliers;
    }

    @GetMapping
    public List<SupplierResponse> list() {
        return suppliers.list();
    }

    @GetMapping("/{id}")
    public SupplierResponse get(@PathVariable Long id) {
        return suppliers.get(id);
    }

    @PostMapping
    public ResponseEntity<SupplierResponse> create(@Valid @RequestBody SupplierRequest request) {
        SupplierResponse supplier = suppliers.create(request);
        return ResponseEntity.created(URI.create("/api/procurement/suppliers/" + supplier.id())).body(supplier);
    }

    @PutMapping("/{id}")
    public SupplierResponse update(@PathVariable Long id, @Valid @RequestBody SupplierRequest request) {
        return suppliers.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        suppliers.delete(id);
    }
}
