package com.sheshbazar.controller.admin;

import com.sheshbazar.controller.BaseServlet;
import com.sheshbazar.service.GrowthService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Weekly growth charts and the list of shops that stopped publishing deals. */
@WebServlet("/admin/growth")
public class AdminGrowthServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("growth", app().growthService().growth());
        req.setAttribute("weeks", GrowthService.WEEKS);
        req.setAttribute("quietDays", GrowthService.QUIET.toDays());
        render(req, resp, "admin/growth");
    }
}
