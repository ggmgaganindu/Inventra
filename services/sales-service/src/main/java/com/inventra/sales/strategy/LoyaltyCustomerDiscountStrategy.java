package com.inventra.sales.strategy;

import com.inventra.sales.model.Customer;

public class LoyaltyCustomerDiscountStrategy implements DiscountStrategy {

    private static final double DISCOUNT_RATE = 0.05;
    private static final int REQUIRED_POINTS = 100;

    @Override
    public double calculateDiscount(double subtotal, Customer customer) {
        if (customer != null && customer.getLoyaltyPoints() != null && customer.getLoyaltyPoints() >= REQUIRED_POINTS) {
            return Math.round(subtotal * DISCOUNT_RATE * 100.0) / 100.0;
        }
        return 0.0;
    }

    @Override
    public int getPointsToDeduct(Customer customer) {
        if (customer != null && customer.getLoyaltyPoints() != null && customer.getLoyaltyPoints() >= REQUIRED_POINTS) {
            return REQUIRED_POINTS;
        }
        return 0;
    }

    @Override
    public String getStrategyName() {
        return "LOYALTY_5_PERCENT";
    }
}
