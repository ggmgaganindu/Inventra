package com.inventra.sales.service;

import com.inventra.sales.client.InsufficientStockException;
import com.inventra.sales.client.InventoryClient;
import com.inventra.sales.model.Customer;
import com.inventra.sales.model.Sale;
import com.inventra.sales.model.SaleItem;
import com.inventra.sales.repository.CustomerRepository;
import com.inventra.sales.repository.SaleRepository;
import com.inventra.sales.strategy.DiscountStrategy;
import com.inventra.sales.strategy.LoyaltyCustomerDiscountStrategy;
import com.inventra.sales.strategy.NoDiscountStrategy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class SaleService {

    private final SaleRepository saleRepository;
    private final CustomerRepository customerRepository;
    private final InventoryClient inventoryClient;

    public SaleService(SaleRepository saleRepository,
                       CustomerRepository customerRepository,
                       InventoryClient inventoryClient) {
        this.saleRepository = saleRepository;
        this.customerRepository = customerRepository;
        this.inventoryClient = inventoryClient;
    }

    public List<Sale> getAllSales() {
        return saleRepository.findAll();
    }

    public Sale getSaleById(Long id) {
        return saleRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Sale not found with id: " + id));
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

    public Map<String, Object> getSaleReceipt(Long saleId) {
        Sale sale = getSaleById(saleId);
        Map<String, Object> receipt = new LinkedHashMap<>();
        receipt.put("receiptNumber", "INV-SALE-" + sale.getId());
        receipt.put("saleId", sale.getId());
        receipt.put("saleDate", sale.getSaleDate());
        receipt.put("customerName", sale.getCustomer() != null ? sale.getCustomer().getFullName() : "Walk-in Customer");
        receipt.put("customerPhone", sale.getCustomer() != null ? sale.getCustomer().getPhone() : "N/A");
        receipt.put("paymentMethod", sale.getPaymentMethod());
        receipt.put("items", sale.getItems());
        receipt.put("subtotal", sale.getSubtotal());
        receipt.put("discountAmount", sale.getDiscountAmount());
        receipt.put("totalAmount", sale.getTotalAmount());
        receipt.put("remainingLoyaltyPoints", sale.getCustomer() != null ? sale.getCustomer().getLoyaltyPoints() : 0);
        return receipt;
    }

    public DiscountStrategy resolveDiscountStrategy(Customer customer, Boolean redeemPoints) {
        if (customer != null
                && customer.getLoyaltyPoints() != null
                && customer.getLoyaltyPoints() >= 100
                && !Boolean.FALSE.equals(redeemPoints)) {
            return new LoyaltyCustomerDiscountStrategy();
        }
        return new NoDiscountStrategy();
    }

    @Transactional
    public Sale createSale(SaleRequest request) {
        if (request == null || request.getItems() == null || request.getItems().isEmpty()) {
            throw new IllegalArgumentException("Sale must contain at least one item");
        }

        Sale sale = new Sale();
        sale.setSaleDate(LocalDateTime.now());
        sale.setPaymentMethod(request.getPaymentMethod() != null ? request.getPaymentMethod() : "CASH");

        Customer customer = null;
        if (request.getCustomerId() != null) {
            customer = customerRepository.findById(request.getCustomerId())
                    .orElseThrow(() -> new IllegalArgumentException("Customer not found with id: " + request.getCustomerId()));
            sale.setCustomer(customer);
        }

        double subtotal = 0.0;
        List<SaleItem> saleItems = new ArrayList<>();

        for (SaleItemRequest itemReq : request.getItems()) {
            if (itemReq.getProductId() == null || itemReq.getQuantity() == null || itemReq.getQuantity() <= 0) {
                throw new IllegalArgumentException("Each sale item must have a valid productId and positive quantity");
            }

            InventoryClient.ProductInfo productInfo = inventoryClient.getProduct(itemReq.getProductId());
            if (productInfo != null && productInfo.stock() != null && productInfo.stock() < itemReq.getQuantity()) {
                throw new InsufficientStockException("Insufficient stock for product ID: " + itemReq.getProductId());
            }

            // Deduct stock synchronously via INVENTORY-SERVICE (throws InsufficientStockException on 400 -> triggers rollback)
            inventoryClient.adjustStock(itemReq.getProductId(), -itemReq.getQuantity());

            double resolvedUnitPrice = itemReq.getUnitPrice() != null
                    ? itemReq.getUnitPrice()
                    : (productInfo != null && productInfo.price() != null ? productInfo.price() : 0.0);

            String resolvedProductName = (itemReq.getProductName() != null && !itemReq.getProductName().isBlank())
                    ? itemReq.getProductName()
                    : (productInfo != null && productInfo.name() != null ? productInfo.name() : "Product #" + itemReq.getProductId());

            double itemSubtotal = resolvedUnitPrice * itemReq.getQuantity();
            subtotal += itemSubtotal;

            SaleItem item = new SaleItem();
            item.setSale(sale);
            item.setProductId(itemReq.getProductId());
            item.setProductName(resolvedProductName);
            item.setQuantity(itemReq.getQuantity());
            item.setUnitPrice(resolvedUnitPrice);
            item.setSubtotal(Math.round(itemSubtotal * 100.0) / 100.0);
            saleItems.add(item);
        }

        subtotal = Math.round(subtotal * 100.0) / 100.0;
        sale.setItems(saleItems);
        sale.setSubtotal(subtotal);

        DiscountStrategy discountStrategy = resolveDiscountStrategy(customer, request.getRedeemPoints());
        double discountAmount = discountStrategy.calculateDiscount(subtotal, customer);
        int deductedPoints = discountStrategy.getPointsToDeduct(customer);

        if (customer != null && deductedPoints > 0) {
            customer.setLoyaltyPoints(customer.getLoyaltyPoints() - deductedPoints);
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
