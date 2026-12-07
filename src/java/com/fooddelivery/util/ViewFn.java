package com.fooddelivery.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Formatting helpers exposed to JSP pages as EL functions (see WEB-INF/tlds/qbf.tld). */
public final class ViewFn {

    private ViewFn() {
    }

    /** 12.5 becomes "R 12.50". */
    public static String money(Object value) {
        BigDecimal amount;
        if (value == null) {
            amount = BigDecimal.ZERO;
        } else if (value instanceof BigDecimal) {
            amount = (BigDecimal) value;
        } else {
            amount = new BigDecimal(value.toString());
        }
        return "R " + amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    /** Timestamp/Date as "11 Nov 2026, 14:05". */
    public static String dateTime(Object value) {
        if (!(value instanceof Date)) {
            return "Date unavailable";
        }
        return new SimpleDateFormat("d MMM yyyy, HH:mm", Locale.ENGLISH).format((Date) value);
    }

    /** OUT_FOR_DELIVERY becomes "Out for delivery". */
    public static String statusLabel(String status) {
        if (status == null || status.isEmpty()) {
            return "Unknown";
        }
        String text = status.replace('_', ' ').toLowerCase(Locale.ENGLISH);
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    /** OUT_FOR_DELIVERY becomes "out-for-delivery" (a CSS class suffix). */
    public static String statusClass(String status) {
        return status == null ? "unknown" : status.toLowerCase(Locale.ENGLISH).replace('_', '-');
    }

    /** First letter of a name, upper-cased, for avatar circles. */
    public static String initial(String name) {
        if (name == null || name.trim().isEmpty()) {
            return "?";
        }
        return name.trim().substring(0, 1).toUpperCase(Locale.ROOT);
    }

    /** Returns the URL only if it is an https:// address, otherwise an empty string. */
    public static String safeImage(String url) {
        return url != null && url.startsWith("https://") ? url : "";
    }

    /** "street, suburb, city" style join that skips empty parts. */
    public static String address(String a, String b, String c) {
        StringBuilder sb = new StringBuilder();
        for (String part : new String[]{a, b, c}) {
            if (part != null && !part.trim().isEmpty()) {
                if (sb.length() > 0) {
                    sb.append(", ");
                }
                sb.append(part.trim());
            }
        }
        return sb.toString();
    }
}
