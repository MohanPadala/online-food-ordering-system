package com.foodapp.servlet;

import com.foodapp.dao.CartDao;
import com.foodapp.dao.OrderDao;
import com.foodapp.model.CartItem;
import com.foodapp.model.Order;
import com.foodapp.util.JsonUtil;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;

/**
 * GET  /api/orders             -> logged-in user's own order history
 * GET  /api/orders?all=true    -> ALL orders (staff only)
 * POST /api/orders             -> checkout: convert current cart into an order
 * PUT  /api/orders/{id}/status  { status }  -> advance order status (staff only)
 *
 * Path handling is done manually via getPathInfo() since we're not using
 * a routing framework (no Spring MVC here).
 */
@WebServlet("/api/orders/*")
public class OrderServlet extends HttpServlet {

    private final OrderDao orderDao = new OrderDao();
    private final CartDao cartDao = new CartDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Integer userId = SessionUtil.getLoggedInUserId(req);
        if (userId == null) {
            JsonUtil.writeError(resp, 401, "Login required");
            return;
        }
        try {
            boolean wantsAll = "true".equals(req.getParameter("all"));
            if (wantsAll) {
                if (!SessionUtil.isStaff(req)) {
                    JsonUtil.writeError(resp, 403, "Staff access required");
                    return;
                }
                JsonUtil.writeJson(resp, 200, orderDao.findAllOrders());
            } else {
                List<Order> orders = orderDao.findOrdersForUser(userId);
                JsonUtil.writeJson(resp, 200, orders);
            }
        } catch (SQLException e) {
            JsonUtil.writeError(resp, 500, "Database error: " + e.getMessage());
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Integer userId = SessionUtil.getLoggedInUserId(req);
        if (userId == null) {
            JsonUtil.writeError(resp, 401, "Login required");
            return;
        }
        try {
            List<CartItem> cart = cartDao.getCartForUser(userId);
            if (cart.isEmpty()) {
                JsonUtil.writeError(resp, 400, "Cart is empty, nothing to check out");
                return;
            }
            Order order = orderDao.checkout(userId, cart);
            JsonUtil.writeJson(resp, 201, order);
        } catch (IllegalStateException ise) {
            JsonUtil.writeError(resp, 400, ise.getMessage());
        } catch (SQLException e) {
            JsonUtil.writeError(resp, 500, "Checkout failed: " + e.getMessage());
        }
    }

    /**
     * Expects PUT /api/orders/{id}/status with body { "status": "PREPARING" }
     * Only STAFF can advance an order's status, and only along legal transitions
     * (enforced in OrderDao.isValidTransition).
     */
    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Integer userId = SessionUtil.getLoggedInUserId(req);
        if (userId == null) {
            JsonUtil.writeError(resp, 401, "Login required");
            return;
        }
        if (!SessionUtil.isStaff(req)) {
            JsonUtil.writeError(resp, 403, "Staff access required");
            return;
        }

        String pathInfo = req.getPathInfo(); // e.g. "/5/status"
        if (pathInfo == null || !pathInfo.endsWith("/status")) {
            JsonUtil.writeError(resp, 404, "Not found");
            return;
        }
        String[] parts = pathInfo.split("/"); // ["", "5", "status"]
        if (parts.length < 3) {
            JsonUtil.writeError(resp, 400, "Malformed URL, expected /api/orders/{id}/status");
            return;
        }

        try {
            int orderId = Integer.parseInt(parts[1]);
            StatusRequest body = JsonUtil.readBody(req, StatusRequest.class);
            if (body == null || body.status == null) {
                JsonUtil.writeError(resp, 400, "status is required");
                return;
            }
            boolean updated = orderDao.updateStatus(orderId, body.status);
            if (!updated) {
                JsonUtil.writeError(resp, 409, "Invalid status transition");
                return;
            }
            JsonUtil.writeJson(resp, 200, orderDao.findById(orderId));
        } catch (NumberFormatException nfe) {
            JsonUtil.writeError(resp, 400, "Order id must be a number");
        } catch (SQLException e) {
            JsonUtil.writeError(resp, 500, "Database error: " + e.getMessage());
        }
    }

    private static class StatusRequest {
        String status;
    }
}
