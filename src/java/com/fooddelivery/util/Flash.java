package com.fooddelivery.util;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

/**
 * One-shot messages that survive a redirect. A servlet calls success()/error()
 * before redirecting; SecurityFilter moves the message onto the next GET request
 * where the page layout displays it once.
 */
public final class Flash {

    public static final String TYPE = "flashType";
    public static final String MESSAGE = "flashMessage";

    private Flash() {
    }

    public static void success(HttpServletRequest request, String message) {
        set(request, "success", message);
    }

    public static void error(HttpServletRequest request, String message) {
        set(request, "error", message);
    }

    private static void set(HttpServletRequest request, String type, String message) {
        HttpSession session = request.getSession(true);
        session.setAttribute(TYPE, type);
        session.setAttribute(MESSAGE, message);
    }

    /** Moves a pending message from the session to the request. Called by the filter. */
    public static void consume(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return;
        }
        Object message = session.getAttribute(MESSAGE);
        if (message != null) {
            request.setAttribute(TYPE, session.getAttribute(TYPE));
            request.setAttribute(MESSAGE, message);
            session.removeAttribute(TYPE);
            session.removeAttribute(MESSAGE);
        }
    }
}
