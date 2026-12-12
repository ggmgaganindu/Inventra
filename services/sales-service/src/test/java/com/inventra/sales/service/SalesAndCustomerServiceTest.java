package com.inventra.sales.service;

import com.inventra.sales.client.InsufficientStockException;
import com.inventra.sales.client.InventoryClient;
import com.inventra.sales.model.Customer;
import com.inventra.sales.model.Sale;
import com.inventra.sales.repository.CustomerRepository;
import com.inventra.sales.repository.SaleRepository;
import com.inventra.sales.strategy.LoyaltyCustomerDiscountStrategy;
import com.inventra.sales.strategy.NoDiscountStrategy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SalesAndCustomerServiceTest {

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private SaleRepository saleRepository;

    @Mock
    private InventoryClient inventoryClient;

    @InjectMocks
    private CustomerService customerService;

    @InjectMocks
    private SaleService saleService;

    @Test
    void createCustomerDefaultsLoyaltyPointsToZero() {
        Customer customer = new Customer();
        customer.setFullName("Nimal Perera");
        customer.setPhone("0771234567");

        when(customerRepository.save(any(Customer.class))).thenAnswer(inv -> inv.getArgument(0));

        Customer saved = customerService.createCustomer(customer);
        assertEquals("Nimal Perera", saved.getFullName());
        assertEquals(0, saved.getLoyaltyPoints());
    }

    @Test
    void discountStrategiesApplyPolymorphicRules() {
        Customer regular = new Customer();
        regular.setLoyaltyPoints(50);

        Customer loyal = new Customer();
        loyal.setLoyaltyPoints(120);

        assertEquals(0.0, new NoDiscountStrategy().calculateDiscount(5000.0, regular));
        assertEquals(250.0, new LoyaltyCustomerDiscountStrategy().calculateDiscount(5000.0, loyal));
        assertEquals(100, new LoyaltyCustomerDiscountStrategy().getPointsToDeduct(loyal));
    }

    @Test
    void createSaleDeductsStockAppliesLoyaltyDiscountAndAwardsPoints() {
        Customer customer = new Customer();
        customer.setId(1L);
        customer.setFullName("Nimal Perera");
        customer.setLoyaltyPoints(120);

        SaleService.SaleItemRequest item = new SaleService.SaleItemRequest();
        item.setProductId(101L);
        item.setProductName("Wireless Mouse");
        item.setQuantity(2);
        item.setUnitPrice(2500.0);

        SaleService.SaleRequest request = new SaleService.SaleRequest();
        request.setCustomerId(1L);
        request.setPaymentMethod("CARD");
        request.setRedeemPoints(true);
        request.setItems(List.of(item));

        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(inventoryClient.getProduct(101L)).thenReturn(new InventoryClient.ProductInfo(101L, "Wireless Mouse", 2500.0, 10));
        when(customerRepository.save(any(Customer.class))).thenAnswer(inv -> inv.getArgument(0));
        when(saleRepository.save(any(Sale.class))).thenAnswer(inv -> inv.getArgument(0));

        Sale result = saleService.createSale(request);

        verify(inventoryClient).adjustStock(101L, -2);
        assertEquals(5000.0, result.getSubtotal());
        assertEquals(250.0, result.getDiscountAmount());
        assertEquals(4750.0, result.getTotalAmount());
        assertEquals(495, customer.getLoyaltyPoints());
    }

    @Test
    void createSaleThrowsWhenInventoryStockInsufficient() {
        SaleService.SaleItemRequest item = new SaleService.SaleItemRequest();
        item.setProductId(101L);
        item.setQuantity(50);
        item.setUnitPrice(2500.0);

        SaleService.SaleRequest request = new SaleService.SaleRequest();
        request.setPaymentMethod("CASH");
        request.setItems(List.of(item));

        when(inventoryClient.getProduct(101L)).thenReturn(new InventoryClient.ProductInfo(101L, "Wireless Mouse", 2500.0, 5));

        assertThrows(InsufficientStockException.class, () -> saleService.createSale(request));
        verify(saleRepository, never()).save(any());
    }

    @Test
    void getSaleReceiptReturnsFormattedTotals() {
        Sale sale = new Sale();
        sale.setId(7L);
        sale.setSaleDate(LocalDateTime.now());
        sale.setPaymentMethod("CARD");
        sale.setSubtotal(5000.0);
        sale.setDiscountAmount(250.0);
        sale.setTotalAmount(4750.0);
        sale.setItems(List.of());

        when(saleRepository.findById(7L)).thenReturn(Optional.of(sale));

        Map<String, Object> receipt = saleService.getSaleReceipt(7L);
        assertEquals("INV-SALE-7", receipt.get("receiptNumber"));
        assertEquals(4750.0, receipt.get("totalAmount"));
    }
}
