package com.fooddelivery.controller;

import com.fooddelivery.dao.UserDAO;
import com.fooddelivery.model.User;
import com.fooddelivery.util.Flash;
import com.fooddelivery.util.PasswordUtil;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/** Lists accounts by role and lets an admin create driver and shop-owner accounts. */
@WebServlet(urlPatterns = {"/admin/users", "/admin/customers"})
public class AdminUsersServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(AdminUsersServlet.class.getName());
    private final UserDAO userDAO = new UserDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String role = request.getParameter("role");
        if (role == null && request.getServletPath().equals("/admin/customers")) {
            role = "CUSTOMER";
        }
        if (role != null && !role.matches("CUSTOMER|SHOP_OWNER|DRIVER|ADMIN")) {
            role = null;
        }
        try {
            request.setAttribute("users", userDAO.listUsers(role));
            request.setAttribute("roleFilter", role == null ? "" : role);
            request.getRequestDispatcher("/WEB-INF/views/admin/admin-users.jsp").forward(request, response);
        } catch (SQLException e) {
            throw new ServletException("Unable to load users.", e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String back = request.getContextPath() + "/admin/users";
        String name = trim(request.getParameter("fullName"));
        String email = trim(request.getParameter("email"));
        String phone = trim(request.getParameter("phone"));
        String role = request.getParameter("role");
        String password = request.getParameter("password");

        String problem = null;
        if (name == null || name.isEmpty() || name.length() > 100) {
            problem = "Enter the person's full name.";
        } else if (email == null || email.length() > 150 || !email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            problem = "Enter a valid email address.";
        } else if (!"DRIVER".equals(role) && !"SHOP_OWNER".equals(role)) {
            problem = "Choose Driver or Shop owner.";
        } else if (password == null || password.length() < 12 || password.length() > 128) {
            problem = "The temporary password must be 12 to 128 characters.";
        } else if (phone != null && !phone.isEmpty() && !phone.matches("^[+0-9 ()\\-]{7,20}$")) {
            problem = "Enter a valid phone number, or leave it empty.";
        }
        if (problem != null) {
            Flash.error(request, problem);
            response.sendRedirect(back);
            return;
        }
        try {
            User user = new User();
            user.setFullName(name);
            user.setEmail(email.toLowerCase(Locale.ROOT));
            user.setPhone(phone == null || phone.isEmpty() ? null : phone);
            user.setPasswordHash(PasswordUtil.hashPassword(password));
            if (userDAO.createUser(user, role)) {
                Flash.success(request, "Account created for " + name
                        + ". Share the temporary password with them securely.");
            } else {
                Flash.error(request, "An account with that email already exists.");
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Could not create account", e);
            Flash.error(request, "The account could not be created because of a system problem.");
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Could not hash password", e);
            Flash.error(request, "The account could not be created. Please try again.");
        }
        response.sendRedirect(back);
    }

    private static String trim(String value) {
        return value == null ? null : value.trim();
    }
}
