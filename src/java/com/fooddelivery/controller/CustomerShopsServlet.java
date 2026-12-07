package com.fooddelivery.controller;

import com.fooddelivery.dao.ShopDAO;
import com.fooddelivery.model.Shop;
import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet("/customer/shops")
public class CustomerShopsServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(CustomerShopsServlet.class.getName());
    private final ShopDAO shopDAO = new ShopDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String query = request.getParameter("q");
        query = query == null ? "" : query.trim();
        List<Shop> shops = new ArrayList<Shop>();
        try {
            for (Shop shop : shopDAO.getAvailableShops()) {
                if (query.isEmpty() || matches(shop, query)) {
                    shops.add(shop);
                }
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Could not load shops", e);
            request.setAttribute("error",
                    "We could not load the shops right now. Please try again in a moment.");
        }
        request.setAttribute("shops", shops);
        request.setAttribute("query", query);
        request.getRequestDispatcher("/WEB-INF/views/customer/shops.jsp").forward(request, response);
    }

    private boolean matches(Shop shop, String query) {
        String needle = query.toLowerCase(Locale.ROOT);
        return contains(shop.getShopName(), needle) || contains(shop.getDescription(), needle)
                || contains(shop.getSuburb(), needle) || contains(shop.getCity(), needle);
    }

    private boolean contains(String value, String needle) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(needle);
    }
}
