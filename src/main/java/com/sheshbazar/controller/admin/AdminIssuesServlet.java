package com.sheshbazar.controller.admin;

import com.sheshbazar.controller.BaseServlet;
import com.sheshbazar.exception.BusinessException;
import com.sheshbazar.exception.ValidationException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Cases the customer and the shop could not solve: the admin decides, with a reason both sides see. */
@WebServlet("/admin/issues")
public class AdminIssuesServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("issues", app().issueService().forAdmin());
        render(req, resp, "admin/issues");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            boolean upheld = "uphold".equals(req.getParameter("action"));
            app().issueService().decide(currentUser(req).getId(), requiredId(req, "id"), upheld, req.getParameter("note"));
            flash(req, "success", "issue.decided");
        } catch (ValidationException e) {
            flash(req, "danger", e.getFieldErrors().values().iterator().next());
        } catch (BusinessException e) {
            flash(req, "danger", e.getMessageKey(), e.getArgs());
        }
        redirect(req, resp, "/admin/issues");
    }
}
