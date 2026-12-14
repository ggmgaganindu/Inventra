package com.inventra.inventory;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import java.time.LocalDate;
import java.util.*;
interface Categories extends JpaRepository<Category, Long> {}
interface Products extends JpaRepository<Product, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Product p where p.id = ?1")
    Optional<Product> lockById(Long id);
    List<Product> findByProductNameContainingIgnoreCaseOrSkuContainingIgnoreCase(String name, String sku);
    List<Product> findByExpiryDateBetweenOrderByExpiryDateAsc(LocalDate start, LocalDate end);
    @Query("select p from Product p where p.stockQuantity <= p.reorderLevel order by p.stockQuantity asc")
    List<Product> findLowStock();
}
interface Notifications extends JpaRepository<Notification, Long> {
    List<Notification> findByIsReadFalseOrderByCreatedAtDesc();
}
