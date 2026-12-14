package lk.inventra.procurement.service;

import java.util.List;
import lk.inventra.procurement.api.ApiException;
import lk.inventra.procurement.api.ProcurementDtos.SupplierRequest;
import lk.inventra.procurement.api.ProcurementDtos.SupplierResponse;
import lk.inventra.procurement.model.Supplier;
import lk.inventra.procurement.repository.PurchaseRepository;
import lk.inventra.procurement.repository.SupplierRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class SupplierService {
    private final SupplierRepository suppliers;
    private final PurchaseRepository purchases;

    public SupplierService(SupplierRepository suppliers, PurchaseRepository purchases) {
        this.suppliers = suppliers;
        this.purchases = purchases;
    }

    public List<SupplierResponse> list() {
        return suppliers.findAll(Sort.by("id")).stream().map(SupplierResponse::from).toList();
    }

    public SupplierResponse get(Long id) {
        return SupplierResponse.from(find(id));
    }

    @Transactional
    public SupplierResponse create(SupplierRequest request) {
        Supplier supplier = new Supplier(request.supplierName().strip(), clean(request.contactPerson()),
                clean(request.phone()), clean(request.email()));
        return SupplierResponse.from(suppliers.save(supplier));
    }

    @Transactional
    public SupplierResponse update(Long id, SupplierRequest request) {
        Supplier supplier = find(id);
        supplier.update(request.supplierName().strip(), clean(request.contactPerson()),
                clean(request.phone()), clean(request.email()));
        return SupplierResponse.from(supplier);
    }

    @Transactional
    public void delete(Long id) {
        Supplier supplier = find(id);
        if (purchases.existsBySupplier_Id(id)) {
            throw linkedSupplier();
        }
        try {
            suppliers.delete(supplier);
            suppliers.flush();
        } catch (DataIntegrityViolationException exception) {
            throw linkedSupplier();
        }
    }

    Supplier find(Long id) {
        return suppliers.findById(id).orElseThrow(() ->
                new ApiException(HttpStatus.NOT_FOUND, "Supplier " + id + " was not found."));
    }

    private static ApiException linkedSupplier() {
        return new ApiException(HttpStatus.CONFLICT, "This supplier has purchase records and cannot be deleted.");
    }

    private static String clean(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }
}
