package com.fooddelivery.controller;

import com.fooddelivery.dao.MessageDAO;
import com.fooddelivery.dao.MessageDAO.OrderParticipants;
import com.fooddelivery.dao.NotificationDAO;
import com.fooddelivery.util.Flash;
import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayList;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * Messaging. One shared conversation per order between the customer, the shop owner
 * and the assigned driver. /messages lists conversations, /messages?orderId=N opens one.
 */
@WebServlet("/messages")
public class MessagesServlet extends HttpServlet {

    private static final int MAX_LENGTH = 1000;
    private final MessageDAO dao = new MessageDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        long userId = userId(request);
        request.setAttribute("area", NotificationsServlet.areaFor((String) request.getSession().getAttribute("role")));
        try {
            String orderText = request.getParameter("orderId");
            if (orderText == null || orderText.trim().isEmpty()) {
                request.setAttribute("conversations", dao.getConversations(userId));
                request.getRequestDispatcher("/WEB-INF/views/common/messages.jsp").forward(request, response);
                return;
            }
            long orderId = Long.parseLong(orderText.trim());
            OrderParticipants participants = dao.findParticipants(orderId);
            if (participants == null || !participants.includes(userId)) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND, "Conversation not found.");
                return;
            }
            new NotificationDAO().markLinkRead(userId, "/messages?orderId=" + orderId);
            request.setAttribute("participants", participants);
            request.setAttribute("thread", dao.getThread(orderId));
            request.setAttribute("me", userId);
            request.getRequestDispatcher("/WEB-INF/views/common/chat.jsp").forward(request, response);
        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid order number.");
        } catch (SQLException e) {
            throw new ServletException("Unable to load messages.", e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        long userId = userId(request);
        String context = request.getContextPath();
        try {
            long orderId = Long.parseLong(request.getParameter("orderId"));
            String body = request.getParameter("body");
            body = body == null ? "" : body.trim();
            OrderParticipants participants = dao.findParticipants(orderId);
            if (participants == null || !participants.includes(userId)) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND, "Conversation not found.");
                return;
            }
            if (body.isEmpty()) {
                Flash.error(request, "Type a message first.");
            } else if (body.length() > MAX_LENGTH) {
                Flash.error(request, "Messages can be up to " + MAX_LENGTH + " characters.");
            } else {
                dao.post(orderId, userId, body);
                String name = (String) request.getSession().getAttribute("fullName");
                NotificationDAO.messagePosted(orderId, userId, name == null ? "Someone" : name, body);
            }
            response.sendRedirect(context + "/messages?orderId=" + orderId + "#end");
        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid order number.");
        } catch (SQLException e) {
            throw new ServletException("Unable to send the message.", e);
        }
    }

    private static long userId(HttpServletRequest request) {
        return ((Number) request.getSession().getAttribute("userId")).longValue();
    }
}
