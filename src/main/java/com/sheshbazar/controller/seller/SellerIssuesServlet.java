package com.sheshbazar.controller.seller;

import com.sheshbazar.controller.BaseServlet;
import com.sheshbazar.exception.BusinessException;
import com.sheshbazar.exception.ValidationException;
import com.sheshbazar.model.OrderIssue;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Problems customers reported, the shop's answers, and the shop's trust score with how it is calculated. */
@WebServlet("/seller/issues")
public class SellerIssuesServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        long sellerId = currentUser(req).getId();
        req.setAttribute("issues", app().issueService().forSeller(sellerId));
        req.setAttribute("offers", OrderIssue.Offer.values());
        req.setAttribute("trust", app().issueService().trust(app().shopService().shopOf(sellerId).getId()));
        render(req, resp, "seller/issues");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            app().issueService().answer(currentUser(req).getId(), requiredId(req, "id"), form(req, "offer", "reply"));
            flash(req, "success", "issue.answerSent");
        } catch (ValidationException e) {
            flash(req, "danger", "issue.answerIncomplete");
        } catch (BusinessException e) {
            flash(req, "danger", e.getMessageKey(), e.getArgs());
        }
        redirect(req, resp, "/seller/issues");
    }
}
