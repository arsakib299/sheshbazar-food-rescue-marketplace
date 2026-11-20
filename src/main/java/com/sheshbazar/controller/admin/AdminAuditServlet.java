package com.sheshbazar.controller.admin;

import com.sheshbazar.controller.BaseServlet;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Read-only audit log: who did what, when and why. */
@WebServlet("/admin/audit")
public class AdminAuditServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("entries", app().adminService().audit());
        render(req, resp, "admin/audit");
    }
}
