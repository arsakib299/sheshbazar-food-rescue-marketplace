package com.sheshbazar.controller.admin;

import com.sheshbazar.controller.BaseServlet;
import com.sheshbazar.exception.BusinessException;
import com.sheshbazar.exception.ValidationException;
import com.sheshbazar.service.SellerDecision;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** One seller: details, decision form (approve / reject / request info / suspend / reinstate) and audit trail. */
@WebServlet("/admin/seller")
public class AdminSellerServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("detail", app().sellerAdminService().detail(requiredId(req, "id")));
        render(req, resp, "admin/seller");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        long sellerId = requiredId(req, "id");
        SellerDecision decision = enumParam(req, "decision", SellerDecision.class);
        String back = "/admin/seller?id=" + sellerId;
        if (decision == null) {
            redirect(req, resp, back);
            return;
        }
        try {
            app().sellerAdminService().decide(currentUser(req).getId(), sellerId, decision, req.getParameter("reason"));
            flash(req, "success", "flash.decision." + decision.name());
            redirect(req, resp, back);
        } catch (ValidationException e) {
            req.setAttribute("errors", e.getFieldErrors());
            req.setAttribute("form", form(req, "reason"));
            req.setAttribute("failedDecision", decision.name());
            req.setAttribute(FLASH, com.sheshbazar.controller.Flash.of("danger", "error.validation"));
            resp.setStatus(422);
            req.setAttribute("detail", app().sellerAdminService().detail(sellerId));
            render(req, resp, "admin/seller");
        } catch (BusinessException e) {
            failAndRedirect(req, resp, e, back);
        }
    }
}
