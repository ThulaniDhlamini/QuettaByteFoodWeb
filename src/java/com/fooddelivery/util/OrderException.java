package com.fooddelivery.util;

/**
 * A business-rule failure whose message is safe to show to the customer
 * (for example "Insufficient stock for Burger"). Database errors are
 * deliberately NOT wrapped in this type so their details never reach a page.
 */
public class OrderException extends Exception {

    private static final long serialVersionUID = 1L;

    public OrderException(String message) {
        super(message);
    }
}
