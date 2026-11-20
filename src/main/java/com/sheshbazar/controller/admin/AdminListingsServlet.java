package com.sheshbazar.controller.admin;

import com.sheshbazar.controller.BaseServlet;
import com.sheshbazar.exception.BusinessException;
import com.sheshbazar.model.ListingStatus;
import com.sheshbazar.service.ReportService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Listing moderation: reported / auto-paused queue first, then all listings by status. */
@WebServlet("/admin/listings")
public class AdminListingsServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        ListingStatus status = enumParam(req, "status", ListingStatus.class);
        req.setAttribute("queue", app().reportService().moderationQueue());
        req.setAttribute("status", status);
        req.setAttribute("statuses", ListingStatus.values());
        req.setAttribute("all", app().adminService().listings(status));
        render(req, resp, "admin/listings");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        ReportService.Resolution resolution = enumParam(req, "resolution", ReportService.Resolution.class);
        try {
            if (resolution == null) {
                throw new BusinessException("error.notFound");
            }
            app().reportService().resolve(currentUser(req).getId(), requiredId(req, "listingId"), resolution,
                    req.getParameter("note"));
            flash(req, "success", "flash.moderation." + resolution.name());
        } catch (BusinessException e) {
            flash(req, "danger", e.getMessageKey(), e.getArgs());
        }
        redirect(req, resp, "/admin/listings");
    }
}
