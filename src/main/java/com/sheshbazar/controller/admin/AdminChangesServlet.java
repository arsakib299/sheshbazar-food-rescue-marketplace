package com.sheshbazar.controller.admin;

import com.sheshbazar.controller.BaseServlet;
import com.sheshbazar.exception.BusinessException;
import com.sheshbazar.exception.ValidationException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Sellers' change requests (shop name or category, product details): approve or reject, plus recent history. */
@WebServlet("/admin/changes")
public class AdminChangesServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("pending", app().changeRequestService().pending());
        req.setAttribute("decided", app().changeRequestService().recentDecided());
        req.setAttribute("zoneById", com.sheshbazar.controller.seller.SellerShopServlet.zoneById(app().shopService().zones()));
        render(req, resp, "admin/changes");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        long adminId = currentUser(req).getId();
        long id = requiredId(req, "id");
        try {
            if ("approve".equals(req.getParameter("action"))) {
                app().changeRequestService().approve(adminId, id);
                flash(req, "success", "adminChanges.approved");
            } else if ("reject".equals(req.getParameter("action"))) {
                app().changeRequestService().reject(adminId, id, req.getParameter("reason"));
                flash(req, "success", "adminChanges.rejected");
            }
        } catch (ValidationException e) {
            flash(req, "danger", "adminChanges.reasonTooLong");
        } catch (BusinessException e) {
            failAndRedirect(req, resp, e, "/admin/changes");
            return;
        }
        redirect(req, resp, "/admin/changes");
    }
}
