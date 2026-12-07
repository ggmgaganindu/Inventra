package com.inventra.sales.service;

import com.inventra.sales.model.Customer;
import com.inventra.sales.model.Sale;
import com.inventra.sales.model.SaleItem;
import com.inventra.sales.repository.CustomerRepository;
import com.inventra.sales.repository.SaleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class SaleService {

    private final SaleRepository saleRepository;
    private final CustomerRepository customerRepository;

    public SaleService(SaleRepository saleRepository, CustomerRepository customerRepository) {
        this.saleRepository = saleRepository;
        this.customerRepository = customerRepository;
    }

    public List<Sale> getAllSales() {
        return saleRepository.findAll();
    }

    public Sale getSaleById(Long id) {
        return saleRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Sale not found with id: " + id));
    }

    public List<Sale> getSalesByCustomerId(Long customerId) {
        return saleRepository.findByCustomerId(customerId);
    }

    public Map<String, Object> getSalesSummary() {
        Map<String, Object> summary = new HashMap<>();
        summary.put("totalSales", saleRepository.count());
        summary.put("totalRevenue", saleRepository.sumTotalRevenue());
        return summary;
    }

    @Transactional
    public Sale createSale(SaleRequest request) {
        if (request.getItems() == null || request.getItems().isEmpty()) {
            throw new RuntimeException("Sale must contain at least one item");
        }

        Sale sale = new Sale();
        sale.setPaymentMethod(request.getPaymentMethod() != null ? request.getPaymentMethod() : "CASH");
        sale.setSaleDate(LocalDateTime.now());

        Customer customer = null;
        if (request.getCustomerId() != null) {
            customer = customerRepository.findById(request.getCustomerId())
                    .orElseThrow(() -> new RuntimeException("Customer not found with id: " + request.getCustomerId()));
            sale.setCustomer(customer);
        }

        double subtotal = 0.0;
        List<SaleItem> saleItems = new ArrayList<>();

        for (SaleItemRequest itemReq : request.getItems()) {
            double itemSubtotal = itemReq.getUnitPrice() * itemReq.getQuantity();
            subtotal += itemSubtotal;

            SaleItem item = new SaleItem();
            item.setSale(sale);
            item.setProductId(itemReq.getProductId());
            item.setProductName(itemReq.getProductName());
            item.setQuantity(itemReq.getQuantity());
            item.setUnitPrice(itemReq.getUnitPrice());
            item.setSubtotal(Math.round(itemSubtotal * 100.0) / 100.0);
            saleItems.add(item);
        }

        subtotal = Math.round(subtotal * 100.0) / 100.0;
        sale.setItems(saleItems);
        sale.setSubtotal(subtotal);

        double discountAmount = 0.0;
        if (customer != null && customer.getLoyaltyPoints() >= 100 && !Boolean.FALSE.equals(request.getRedeemPoints())) {
            discountAmount = Math.round(subtotal * 0.05 * 100.0) / 100.0;
            customer.setLoyaltyPoints(customer.getLoyaltyPoints() - 100);
        }

        double totalAmount = Math.round((subtotal - discountAmount) * 100.0) / 100.0;
        sale.setDiscountAmount(discountAmount);
        sale.setTotalAmount(totalAmount);

        if (customer != null) {
            int earnedPoints = (int) (totalAmount / 10);
            customer.setLoyaltyPoints(customer.getLoyaltyPoints() + earnedPoints);
            customerRepository.save(customer);
        }

        return saleRepository.save(sale);
    }

    public static class SaleRequest {
        private Long customerId;
        private String paymentMethod;
        private Boolean redeemPoints;
        private List<SaleItemRequest> items;

        public Long getCustomerId() {
            return customerId;
        }

        public void setCustomerId(Long customerId) {
            this.customerId = customerId;
        }

        public String getPaymentMethod() {
            return paymentMethod;
        }

        public void setPaymentMethod(String paymentMethod) {
            this.paymentMethod = paymentMethod;
        }

        public Boolean getRedeemPoints() {
            return redeemPoints;
        }

        public void setRedeemPoints(Boolean redeemPoints) {
            this.redeemPoints = redeemPoints;
        }

        public List<SaleItemRequest> getItems() {
            return items;
        }

        public void setItems(List<SaleItemRequest> items) {
            this.items = items;
        }
    }

    public static class SaleItemRequest {
        private Long productId;
        private String productName;
        private Integer quantity;
        private Double unitPrice;

        public Long getProductId() {
            return productId;
        }

        public void setProductId(Long productId) {
            this.productId = productId;
        }

        public String getProductName() {
            return productName;
        }

        public void setProductName(String productName) {
            this.productName = productName;
        }

        public Integer getQuantity() {
            return quantity;
        }

        public void setQuantity(Integer quantity) {
            this.quantity = quantity;
        }

        public Double getUnitPrice() {
            return unitPrice;
        }

        public void setUnitPrice(Double unitPrice) {
            this.unitPrice = unitPrice;
        }
    }
}


