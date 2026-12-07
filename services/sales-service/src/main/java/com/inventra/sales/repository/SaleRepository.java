package com.inventra.sales.repository;

import com.inventra.sales.model.Sale;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SaleRepository extends JpaRepository<Sale, Long> {
    List<Sale> findByCustomerId(Long customerId);

    @Query("SELECT COALESCE(SUM(s.totalAmount), 0.0) FROM Sale s")
    Double sumTotalRevenue();
}
