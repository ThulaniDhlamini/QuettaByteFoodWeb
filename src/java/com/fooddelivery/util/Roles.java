package com.fooddelivery.util;

/** Role names and where each role lands after signing in. */
public final class Roles {

    public static final String CUSTOMER = "CUSTOMER";
    public static final String SHOP_OWNER = "SHOP_OWNER";
    public static final String DRIVER = "DRIVER";
    public static final String ADMIN = "ADMIN";

    private Roles() {
    }

    /** Home page path (without context path) for a role, or null if unknown. */
    public static String homeFor(String role) {
        if (CUSTOMER.equals(role)) {
            return "/customer/dashboard";
        }
        if (SHOP_OWNER.equals(role)) {
            return "/shop/dashboard";
        }
        if (DRIVER.equals(role)) {
            return "/driver/dashboard";
        }
        if (ADMIN.equals(role)) {
            return "/admin/dashboard";
        }
        return null;
    }
}
