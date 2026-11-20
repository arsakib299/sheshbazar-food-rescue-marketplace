package com.sheshbazar.controller.admin;

import com.sheshbazar.controller.BaseServlet;
import com.sheshbazar.exception.BusinessException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Customer management: no-show counts, Cash on Pickup reset, enable/disable accounts. */
@WebServlet("/admin/customers")
public class AdminCustomersServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("customers", app().adminService().customers());
        render(req, resp, "admin/customers");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long adminId = currentUser(req).getId();
        long userId = requiredId(req, "userId");
        String action = req.getParameter("action");
        try {
            switch (action == null ? "" : action) {
                case "resetNoShow" -> app().adminService().resetNoShows(adminId, userId, req.getParameter("reason"));
                case "disable" -> app().adminService().setActive(adminId, userId, false, req.getParameter("reason"));
                case "enable" -> app().adminService().setActive(adminId, userId, true, req.getParameter("reason"));
                default -> throw new BusinessException("error.notFound");
            }
            flash(req, "success", "flash.admin." + action);
        } catch (BusinessException e) {
            flash(req, "danger", e.getMessageKey(), e.getArgs());
        }
        redirect(req, resp, safeNext(req.getParameter("back"), "/admin/customers"));
    }
}
