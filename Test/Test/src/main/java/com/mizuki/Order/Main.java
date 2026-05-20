package com.mizuki.Order;


public class Main {
    public static void main(String[] args) {

        PriceCalculator price =
                new CouponDecorator(
                        new VipDecorator(
                                new BasePrice()
                        )
                );

        System.out.println(price.calc());
    }
}