package com.fooddelivery.filter;

import com.fooddelivery.util.Roles;
import java.io.IOException;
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
 * Central role check: /customer/*, /shop/*, /driver/* and /admin/* require a
 * signed-in user with the matching role. Signed-out users are sent to the
 * login page; users with the wrong role get a 403.
 */
@WebFilter(urlPatterns = {"/customer/*", "/shop/*", "/driver/*", "/admin/*", "/notifications", "/messages"})
public class AuthFilter implements Filter {

    @Override
    public void init(FilterConfig filterConfig) {
    }

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;

        HttpSession session = request.getSession(false);
        String role = session == null ? null : (String) session.getAttribute("role");
        if (session == null || session.getAttribute("userId") == null || role == null) {
            response.sendRedirect(request.getContextPath() + "/login?expired=1");
            return;
        }

        String path = request.getRequestURI().substring(request.getContextPath().length());
        String required = null;
        if (path.startsWith("/customer/")) {
            required = Roles.CUSTOMER;
        } else if (path.startsWith("/shop/")) {
            required = Roles.SHOP_OWNER;
        } else if (path.startsWith("/driver/")) {
            required = Roles.DRIVER;
        } else if (path.startsWith("/admin/")) {
            required = Roles.ADMIN;
        }
        if (required != null && !required.equals(role)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN,
                    "Your account does not have access to this page.");
            return;
        }
        chain.doFilter(req, res);
    }

    @Override
    public void destroy() {
    }
}
