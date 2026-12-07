package com.fooddelivery.controller;

import com.fooddelivery.dao.ProductDAO;
import com.fooddelivery.dao.ShopDAO;
import com.fooddelivery.model.Product;
import com.fooddelivery.model.Shop;
import com.fooddelivery.util.Flash;
import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet("/customer/menu")
public class ShopMenuServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(ShopMenuServlet.class.getName());

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        int shopId;
        try {
            shopId = Integer.parseInt(request.getParameter("shopId"));
        } catch (NumberFormatException e) {
            shopId = -1;
        }
        if (shopId <= 0) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid shop.");
            return;
        }
        try {
            Shop shop = new ShopDAO().findAvailableShop(shopId);
            if (shop == null) {
                Flash.error(request, "That shop is closed or no longer available.");
                response.sendRedirect(request.getContextPath() + "/customer/shops");
                return;
            }
            List<Product> products = new ProductDAO().getProductsByShop(shopId);
            request.setAttribute("shop", shop);
            request.setAttribute("products", products);
            request.getRequestDispatcher("/WEB-INF/views/customer/menu.jsp").forward(request, response);
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Unable to load shop menu", e);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "We could not load this menu. Please try again.");
        }
    }
}
