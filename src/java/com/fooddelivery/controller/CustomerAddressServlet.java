package com.fooddelivery.controller;

import com.fooddelivery.dao.AddressDAO;
import com.fooddelivery.model.Address;
import com.fooddelivery.util.Flash;
import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet("/customer/addresses")
public class CustomerAddressServlet extends HttpServlet {

    private final AddressDAO addressDAO = new AddressDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            long userId = ((Number) request.getSession().getAttribute("userId")).longValue();
            List<Address> addresses = addressDAO.getAddressesByUser(userId);
            request.setAttribute("addresses", addresses);
            request.setAttribute("returnTo", "checkout".equals(request.getParameter("returnTo")) ? "checkout" : "");
            request.getRequestDispatcher("/WEB-INF/views/customer/addresses.jsp").forward(request, response);
        } catch (SQLException e) {
            throw new ServletException("Unable to load customer addresses.", e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String context = request.getContextPath();
        long userId = ((Number) request.getSession().getAttribute("userId")).longValue();
        try {
            if ("delete".equals(request.getParameter("action"))) {
                int result = addressDAO.deleteAddress(Long.parseLong(request.getParameter("addressId")), userId);
                if (result == AddressDAO.DELETED) {
                    Flash.success(request, "Address removed.");
                } else if (result == AddressDAO.IN_USE) {
                    Flash.error(request, "That address is part of a past order, so it cannot be deleted.");
                } else {
                    Flash.error(request, "Address not found.");
                }
                response.sendRedirect(context + "/customer/addresses");
                return;
            }

            String label = clean(request.getParameter("addressLabel"));
            String street = clean(request.getParameter("streetAddress"));
            String suburb = clean(request.getParameter("suburb"));
            String city = clean(request.getParameter("city"));
            String postal = clean(request.getParameter("postalCode"));
            String instructions = clean(request.getParameter("deliveryInstructions"));

            String problem = null;
            if (street == null || city == null) {
                problem = "Street address and city are required.";
            } else if (tooLong(label, 50) || tooLong(street, 255) || tooLong(suburb, 100)
                    || tooLong(city, 100) || tooLong(postal, 15) || tooLong(instructions, 500)) {
                problem = "One of the fields is too long. Please shorten it and try again.";
            }
            if (problem != null) {
                request.setAttribute("error", problem);
                doGet(request, response); // re-shows the form; submitted values stay in ${param}
                return;
            }

            Address address = new Address();
            address.setUserId(userId);
            address.setAddressLabel(label == null ? "Delivery address" : label);
            address.setStreetAddress(street);
            address.setSuburb(suburb);
            address.setCity(city);
            address.setPostalCode(postal);
            address.setDeliveryInstructions(instructions);
            long addressId = addressDAO.addAddress(address,
                    parseCoordinate(request.getParameter("latitude"), 90),
                    parseCoordinate(request.getParameter("longitude"), 180));

            if ("checkout".equals(request.getParameter("returnTo"))) {
                request.getSession().setAttribute("selectedCheckoutAddressId", addressId);
                Flash.success(request, "Address saved and selected for this order.");
                response.sendRedirect(context + "/customer/checkout");
                return;
            }
            Flash.success(request, "Delivery address saved.");
            response.sendRedirect(context + "/customer/addresses");
        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid address.");
        } catch (SQLException e) {
            throw new ServletException("Unable to save customer address.", e);
        }
    }

    /** Returns the number if it is a valid coordinate within +/-limit, otherwise null. */
    static Double parseCoordinate(String text, double limit) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        try {
            double value = Double.parseDouble(text.trim());
            return Math.abs(value) <= limit ? value : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String clean(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static boolean tooLong(String value, int max) {
        return value != null && value.length() > max;
    }
}
