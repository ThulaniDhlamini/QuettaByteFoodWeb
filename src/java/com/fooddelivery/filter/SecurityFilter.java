package com.fooddelivery.filter;

import com.fooddelivery.dao.NotificationDAO;
import com.fooddelivery.util.CartItem;
import com.fooddelivery.util.Csrf;
import com.fooddelivery.util.Flash;
import java.io.IOException;
import java.util.Map;
import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

/**
 * Applies to every request: UTF-8 request encoding, basic security headers,
 * no caching of dynamic pages, and CSRF validation for every POST.
 */
@WebFilter(urlPatterns = "/*")
public class SecurityFilter implements Filter {

    @Override
    public void init(FilterConfig filterConfig) {
    }

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;

        request.setCharacterEncoding("UTF-8");
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("X-Frame-Options", "SAMEORIGIN");
        response.setHeader("Referrer-Policy", "strict-origin-when-cross-origin");

        String path = request.getRequestURI().substring(request.getContextPath().length());
        boolean isStatic = path.startsWith("/assets/");
        if (!isStatic) {
            response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate");
            response.setHeader("Pragma", "no-cache");
        }

        if ("POST".equalsIgnoreCase(request.getMethod()) && !Csrf.isValid(request)) {
            boolean signedIn = request.getSession(false) != null
                    && request.getSession(false).getAttribute("userId") != null;
            if (!signedIn) {
                // Expired or missing session: send people back to a fresh form.
                String target = path.equals("/register") ? "/register" : "/login";
                response.sendRedirect(request.getContextPath() + target + "?expired=1");
                return;
            }
            response.sendError(HttpServletResponse.SC_FORBIDDEN,
                    "Your session expired or the form was invalid. "
                    + "Go back, refresh the page and try again.");
            return;
        }
        if (!isStatic) {
            Csrf.token(request); // makes ${sessionScope.csrfToken} available to every form
        }
        if (!isStatic && "GET".equalsIgnoreCase(request.getMethod())) {
            Flash.consume(request);
            request.setAttribute("cartCount", countCartUnits(request.getSession(false)));
            HttpSession current = request.getSession(false);
            if (current != null && current.getAttribute("userId") instanceof Number) {
                request.setAttribute("unreadCount",
                        NotificationDAO.countUnread(((Number) current.getAttribute("userId")).longValue()));
            }
        }
        chain.doFilter(req, res);
    }

    /** Total number of units in the session's shopping cart (for the header badge). */
    private int countCartUnits(HttpSession session) {
        if (session == null) {
            return 0;
        }
        Object cart = session.getAttribute("cart");
        if (!(cart instanceof Map)) {
            return 0;
        }
        int units = 0;
        for (Object value : ((Map<?, ?>) cart).values()) {
            if (value instanceof CartItem) {
                units += ((CartItem) value).getQuantity();
            }
        }
        return units;
    }

    @Override
    public void destroy() {
    }
}
