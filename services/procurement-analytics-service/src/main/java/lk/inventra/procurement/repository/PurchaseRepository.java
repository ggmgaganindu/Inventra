package lk.inventra.procurement.repository;

import java.util.List;
import java.util.Optional;
import lk.inventra.procurement.model.Purchase;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PurchaseRepository extends JpaRepository<Purchase, Long> {
    boolean existsBySupplier_Id(Long supplierId);

    @EntityGraph(attributePaths = {"supplier", "items"})
    List<Purchase> findAllByOrderByPurchaseDateDescIdDesc();

    @EntityGraph(attributePaths = {"supplier", "items"})
    Optional<Purchase> findByRequestKey(String requestKey);
}
