package com.inventra.sales.strategy;

import com.inventra.sales.model.Customer;

public class NoDiscountStrategy implements DiscountStrategy {

    @Override
    public double calculateDiscount(double subtotal, Customer customer) {
        return 0.0;
    }

    @Override
    public int getPointsToDeduct(Customer customer) {
        return 0;
    }

    @Override
    public String getStrategyName() {
        return "NO_DISCOUNT";
    }
}
