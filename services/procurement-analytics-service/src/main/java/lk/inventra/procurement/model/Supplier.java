package lk.inventra.procurement.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "suppliers")
public class Supplier extends BaseEntity {
    @Column(nullable = false, length = 120)
    private String supplierName;

    @Column(length = 100)
    private String contactPerson;

    @Column(length = 30)
    private String phone;

    @Column(length = 160)
    private String email;

    protected Supplier() {}

    public Supplier(String supplierName, String contactPerson, String phone, String email) {
        update(supplierName, contactPerson, phone, email);
    }

    public void update(String supplierName, String contactPerson, String phone, String email) {
        this.supplierName = supplierName;
        this.contactPerson = contactPerson;
        this.phone = phone;
        this.email = email;
    }

    public String getSupplierName() { return supplierName; }
    public String getContactPerson() { return contactPerson; }
    public String getPhone() { return phone; }
    public String getEmail() { return email; }
}
