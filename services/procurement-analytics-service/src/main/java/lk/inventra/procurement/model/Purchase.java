package lk.inventra.procurement.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "purchases")
public class Purchase extends BaseEntity {
    public enum Status { RESTOCKING, RECEIVED, RESTOCK_REVIEW }

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "supplier_id", nullable = false)
    private Supplier supplier;

    @Column(nullable = false)
    private LocalDate purchaseDate;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal totalCost;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Status status;

    @Column(unique = true, length = 80)
    private String requestKey;

    @OneToMany(mappedBy = "purchase", cascade = CascadeType.ALL)
    @OrderBy("id")
    private List<PurchaseItem> items = new ArrayList<>();

    protected Purchase() {}

    public Purchase(Supplier supplier, LocalDate purchaseDate, String requestKey) {
        this.supplier = supplier;
        this.purchaseDate = purchaseDate;
        this.requestKey = requestKey;
        this.status = Status.RESTOCKING;
        this.totalCost = BigDecimal.ZERO.setScale(2);
    }

    public void addItem(Long productId, int quantity, BigDecimal unitCost) {
        items.add(new PurchaseItem(this, productId, quantity, unitCost));
        totalCost = totalCost.add(unitCost.multiply(BigDecimal.valueOf(quantity)));
    }

    public void markReceived() { status = Status.RECEIVED; }
    public void requireReview() { status = Status.RESTOCK_REVIEW; }
    public Supplier getSupplier() { return supplier; }
    public LocalDate getPurchaseDate() { return purchaseDate; }
    public BigDecimal getTotalCost() { return totalCost; }
    public Status getStatus() { return status; }
    public List<PurchaseItem> getItems() { return List.copyOf(items); }
}
