package com.fooddelivery.controller;

import com.fooddelivery.dao.UserDAO;
import com.fooddelivery.model.User;
import com.fooddelivery.util.Flash;
import com.fooddelivery.util.PasswordUtil;
import java.io.IOException;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/** Personal details and password for the signed-in shop owner. */
@WebServlet("/shop/profile")
public class ProfileServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(ProfileServlet.class.getName());
    private final UserDAO userDAO = new UserDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            User user = userDAO.findById(userId(request));
            if (user == null) {
                response.sendRedirect(request.getContextPath() + "/login");
                return;
            }
            user.setPasswordHash(null);
            request.setAttribute("profile", user);
            request.getRequestDispatcher("/WEB-INF/views/shop/profile.jsp").forward(request, response);
        } catch (SQLException e) {
            throw new ServletException("Unable to load profile.", e);
        }
    }

    /** action = details (default) or password. */
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        long userId = userId(request);
        try {
            if ("password".equals(request.getParameter("action"))) {
                changePassword(request, userId);
            } else {
                saveDetails(request, userId);
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Profile update failed", e);
            Flash.error(request, "We could not save your changes right now. Please try again.");
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Password update failed", e);
            Flash.error(request, "Something went wrong. Please try again.");
        }
        response.sendRedirect(request.getContextPath() + "/shop/profile");
    }

    private void saveDetails(HttpServletRequest request, long userId) throws SQLException {
        String name = trim(request.getParameter("fullName"));
        String phone = trim(request.getParameter("phone"));
        if (name == null || name.isEmpty() || name.length() > 100) {
            Flash.error(request, "Please enter your full name.");
        } else if (phone != null && !phone.isEmpty() && !phone.matches("^[+0-9 ()\\-]{7,20}$")) {
            Flash.error(request, "Please enter a valid phone number, or leave it empty.");
        } else if (userDAO.updateProfile(userId, name, phone == null || phone.isEmpty() ? null : phone)) {
            request.getSession().setAttribute("fullName", name);
            Flash.success(request, "Your details were saved.");
        } else {
            Flash.error(request, "Your account could not be found.");
        }
    }

    private void changePassword(HttpServletRequest request, long userId) throws Exception {
        String current = request.getParameter("currentPassword");
        String next = request.getParameter("newPassword");
        String confirm = request.getParameter("confirmPassword");
        User user = userDAO.findById(userId);
        if (user == null || current == null || !PasswordUtil.verifyPassword(current, user.getPasswordHash())) {
            Flash.error(request, "Your current password is not correct.");
        } else if (next == null || next.length() < 12 || next.length() > 128) {
            Flash.error(request, "Your new password must be between 12 and 128 characters.");
        } else if (!next.equals(confirm)) {
            Flash.error(request, "The new passwords do not match.");
        } else if (userDAO.updatePasswordHash(userId, PasswordUtil.hashPassword(next))) {
            Flash.success(request, "Your password was changed.");
        } else {
            Flash.error(request, "Your account could not be found.");
        }
    }

    private long userId(HttpServletRequest request) {
        return ((Number) request.getSession().getAttribute("userId")).longValue();
    }

    private static String trim(String value) {
        return value == null ? null : value.trim();
    }
}
