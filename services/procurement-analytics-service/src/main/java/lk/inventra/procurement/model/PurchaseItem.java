package lk.inventra.procurement.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "purchase_items")
public class PurchaseItem extends BaseEntity {
    public enum StockStatus { PENDING, APPLYING, CONFIRMED, UNCERTAIN }

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "purchase_id", nullable = false)
    private Purchase purchase;

    @Column(nullable = false)
    private Long productId;

    @Column(nullable = false)
    private int quantity;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal unitCost;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private StockStatus stockStatus;

    protected PurchaseItem() {}

    PurchaseItem(Purchase purchase, Long productId, int quantity, BigDecimal unitCost) {
        this.purchase = purchase;
        this.productId = productId;
        this.quantity = quantity;
        this.unitCost = unitCost;
        this.stockStatus = StockStatus.PENDING;
    }

    public void markApplying() { stockStatus = StockStatus.APPLYING; }
    public void markConfirmed() { stockStatus = StockStatus.CONFIRMED; }
    public void markUncertain() { stockStatus = StockStatus.UNCERTAIN; }
    public Long getProductId() { return productId; }
    public int getQuantity() { return quantity; }
    public BigDecimal getUnitCost() { return unitCost; }
    public StockStatus getStockStatus() { return stockStatus; }
}
