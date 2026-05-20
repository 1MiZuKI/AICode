package com.mizuki.Order;

class CouponDecorator extends PriceDecorator {
    public CouponDecorator(PriceCalculator calculator) {
        super(calculator);
    }

    public double calc() {
        return calculator.calc() - 20;
    }
}