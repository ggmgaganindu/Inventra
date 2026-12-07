package com.inventra.sales.service;

import com.inventra.sales.model.Customer;
import com.inventra.sales.model.Sale;
import com.inventra.sales.repository.CustomerRepository;
import com.inventra.sales.repository.SaleRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SalesAndCustomerServiceTest {

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private SaleRepository saleRepository;

    @InjectMocks
    private CustomerService customerService;

    @InjectMocks
    private SaleService saleService;

    @Test
    void createCustomerDefaultsLoyaltyPointsToZero() {
        Customer customer = new Customer();
        customer.setName("Nimal Perera");
        customer.setPhone("0771234567");

        when(customerRepository.save(any(Customer.class))).thenAnswer(inv -> inv.getArgument(0));

        Customer saved = customerService.createCustomer(customer);
        assertEquals(0, saved.getLoyaltyPoints());
    }

    @Test
    void createSaleAppliesLoyaltyDiscountAndAwardsPoints() {
        Customer customer = new Customer();
        customer.setId(1L);
        customer.setName("Nimal Perera");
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
        when(customerRepository.save(any(Customer.class))).thenAnswer(inv -> inv.getArgument(0));
        when(saleRepository.save(any(Sale.class))).thenAnswer(inv -> inv.getArgument(0));

        Sale result = saleService.createSale(request);

        assertEquals(5000.0, result.getSubtotal());
        assertEquals(250.0, result.getDiscountAmount());
        assertEquals(4750.0, result.getTotalAmount());
        assertEquals(495, customer.getLoyaltyPoints());
    }

    @Test
    void getSalesSummaryReturnsTotals() {
        when(saleRepository.count()).thenReturn(3L);
        when(saleRepository.sumTotalRevenue()).thenReturn(14250.0);

        Map<String, Object> summary = saleService.getSalesSummary();

        assertEquals(3L, summary.get("totalSales"));
        assertEquals(14250.0, summary.get("totalRevenue"));
    }
}
