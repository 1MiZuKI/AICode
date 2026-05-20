package com.mizuki.Order;

class VipDecorator extends PriceDecorator {
    public VipDecorator(PriceCalculator calculator) {
        super(calculator);
    }

    public double calc() {
        return calculator.calc() * 0.8;
    }
}