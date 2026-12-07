package com.fooddelivery.controller;

import com.fooddelivery.dao.UserDAO;
import com.fooddelivery.model.User;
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

@WebServlet("/register")
public class RegisterServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(RegisterServlet.class.getName());
    private final UserDAO userDAO = new UserDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.getRequestDispatcher("/WEB-INF/views/register.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String name = trim(request.getParameter("fullName"));
        String email = trim(request.getParameter("email"));
        String phone = trim(request.getParameter("phone"));
        String password = request.getParameter("password");
        String confirm = request.getParameter("confirmPassword");

        request.setAttribute("nameValue", name == null ? "" : name);
        request.setAttribute("emailValue", email == null ? "" : email);
        request.setAttribute("phoneValue", phone == null ? "" : phone);

        String problem = null;
        if (name == null || name.isEmpty() || name.length() > 100) {
            problem = "Please enter your full name.";
        } else if (email == null || email.length() > 150
                || !email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            problem = "Please enter a valid email address.";
        } else if (phone != null && !phone.isEmpty() && !phone.matches("^[+0-9 ()\\-]{7,20}$")) {
            problem = "Please enter a valid phone number, or leave it empty.";
        } else if (password == null || password.length() < 12 || password.length() > 128) {
            problem = "Your password must be between 12 and 128 characters.";
        } else if (!password.equals(confirm)) {
            problem = "The two passwords do not match.";
        }
        if (problem != null) {
            fail(request, response, problem, HttpServletResponse.SC_BAD_REQUEST);
            return;
        }

        email = email.toLowerCase(Locale.ROOT);
        User user = new User();
        user.setFullName(name);
        user.setEmail(email);
        user.setPhone(phone == null || phone.isEmpty() ? null : phone);
        try {
            if (userDAO.emailExists(email)) {
                fail(request, response, "An account with this email already exists. Try signing in.",
                        HttpServletResponse.SC_CONFLICT);
                return;
            }
            user.setPasswordHash(PasswordUtil.hashPassword(password));
            if (userDAO.registerCustomer(user)) {
                response.sendRedirect(request.getContextPath() + "/login?registered=1");
            } else {
                fail(request, response, "An account with this email already exists. Try signing in.",
                        HttpServletResponse.SC_CONFLICT);
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Registration failed: database error", e);
            fail(request, response, "We could not create your account right now. Please try again.",
                    HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Registration failed: password hashing error", e);
            fail(request, response, "Something went wrong. Please try again.",
                    HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }

    private void fail(HttpServletRequest request, HttpServletResponse response,
            String message, int status) throws ServletException, IOException {
        request.setAttribute("error", message);
        response.setStatus(status);
        request.getRequestDispatcher("/WEB-INF/views/register.jsp").forward(request, response);
    }

    private static String trim(String value) {
        return value == null ? null : value.trim();
    }
}
