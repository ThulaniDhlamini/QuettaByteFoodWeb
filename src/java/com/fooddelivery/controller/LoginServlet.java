package com.fooddelivery.controller;

import com.fooddelivery.dao.UserDAO;
import com.fooddelivery.model.User;
import com.fooddelivery.util.PasswordUtil;
import com.fooddelivery.util.Roles;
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
import javax.servlet.http.HttpSession;

@WebServlet("/login")
public class LoginServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(LoginServlet.class.getName());
    private final UserDAO userDAO = new UserDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // Already signed in: go straight to the right home page.
        HttpSession session = request.getSession(false);
        if (session != null && session.getAttribute("userId") != null) {
            String home = Roles.homeFor((String) session.getAttribute("role"));
            if (home != null) {
                response.sendRedirect(request.getContextPath() + home);
                return;
            }
        }
        request.getRequestDispatcher("/WEB-INF/views/login.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String email = request.getParameter("email");
        String password = request.getParameter("password");

        if (email == null || password == null || email.trim().isEmpty() || password.isEmpty()) {
            fail(request, response, email, "Please enter your email and password.");
            return;
        }
        email = email.trim().toLowerCase(Locale.ROOT);

        try {
            User user = userDAO.findByEmail(email);
            if (user == null || !PasswordUtil.verifyPassword(password, user.getPasswordHash())) {
                fail(request, response, email, "Invalid email or password.");
                return;
            }
            String home = Roles.homeFor(user.getRole());
            if (home == null) {
                fail(request, response, email, "This account type is not supported.");
                return;
            }

            // Fresh session after login prevents session fixation.
            HttpSession oldSession = request.getSession(false);
            if (oldSession != null) {
                oldSession.invalidate();
            }
            HttpSession session = request.getSession(true);
            session.setAttribute("userId", user.getUserId());
            session.setAttribute("fullName", user.getFullName());
            session.setAttribute("email", user.getEmail());
            session.setAttribute("role", user.getRole());
            session.setMaxInactiveInterval(30 * 60);
            response.sendRedirect(request.getContextPath() + home);
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Login failed: database error", e);
            fail(request, response, email,
                    "We could not reach the database. Please try again in a moment.");
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Login failed: password check error", e);
            fail(request, response, email, "Something went wrong. Please try again.");
        }
    }

    private void fail(HttpServletRequest request, HttpServletResponse response,
            String email, String message) throws ServletException, IOException {
        request.setAttribute("error", message);
        request.setAttribute("emailValue", email == null ? "" : email);
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        request.getRequestDispatcher("/WEB-INF/views/login.jsp").forward(request, response);
    }
}
