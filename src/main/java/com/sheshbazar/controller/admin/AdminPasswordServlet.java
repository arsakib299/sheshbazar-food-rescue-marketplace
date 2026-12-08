package com.sheshbazar.controller.admin;

import com.sheshbazar.controller.BaseServlet;
import com.sheshbazar.exception.BusinessException;
import com.sheshbazar.exception.ValidationException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * The admin changes their own password (current password required; wrong tries count towards the login lock).
 * A new session id is issued afterwards, like for sellers and customers.
 */
@WebServlet("/admin/password")
public class AdminPasswordServlet extends BaseServlet {

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long adminId = currentUser(req).getId();
        try {
            app().accountService().changePassword(adminId, req.getParameter("currentPassword"),
                    req.getParameter("newPassword"), req.getParameter("confirmPassword"));
            startSession(req, currentUser(req));
            flash(req, "success", "flash.passwordChanged");
        } catch (ValidationException e) {
            flash(req, "danger", e.getFieldErrors().values().iterator().next());
        } catch (BusinessException e) {
            flash(req, "danger", e.getMessageKey(), e.getArgs());
        }
        redirect(req, resp, "/admin/dashboard#admin-password");
    }
}
