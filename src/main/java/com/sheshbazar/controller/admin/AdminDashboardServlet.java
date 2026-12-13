package com.sheshbazar.controller.admin;

import com.sheshbazar.controller.BaseServlet;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Admin dashboard: platform metrics and the queues that need attention. */
@WebServlet("/admin/dashboard")
public class AdminDashboardServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("m", app().adminService().metrics());
        req.setAttribute("pendingChanges", app().changeRequestService().pendingCount());
        req.setAttribute("adminEmail", app().authService().emailOf(currentUser(req).getId()));
        req.setAttribute("openIssues", app().issueService().waitingForAdmin());
        render(req, resp, "admin/dashboard");
    }
}
