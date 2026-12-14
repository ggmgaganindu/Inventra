package com.inventra.inventory;

import jakarta.persistence.*;

@Entity
@Table(name="products")
@AttributeOverride(name="id", column=@Column(name="product_id"))
public class Product extends BaseEntity {
    @Column(nullable=false, unique=true)
    public String sku;
    public String productName;
    @ManyToOne(optional=false)
    @JoinColumn(name="category_id")
    public Category category;
    @Column(precision=10, scale=2, nullable=false)
    public java.math.BigDecimal costPrice;
    @Column(precision=10, scale=2, nullable=false)
    public java.math.BigDecimal sellingPrice;
    public java.time.Instant createdAt = java.time.Instant.now();
    public int stockQuantity;
    public int reorderLevel;
    public java.time.LocalDate expiryDate;
}
