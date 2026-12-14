package com.inventra.inventory;

import jakarta.persistence.*;

@Entity
@Table(name="categories")
@AttributeOverride(name="id", column=@Column(name="category_id"))
public class Category extends BaseEntity {
    @Column(name="category_name", length=80, nullable=false, unique=true)
    public String name;
    public String description;
}
