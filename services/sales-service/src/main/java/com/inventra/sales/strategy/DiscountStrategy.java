package com.inventra.sales.strategy;

import com.inventra.sales.model.Customer;

public interface DiscountStrategy {
    double calculateDiscount(double subtotal, Customer customer);
    int getPointsToDeduct(Customer customer);
    String getStrategyName();
}
