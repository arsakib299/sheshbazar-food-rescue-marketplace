package com.sheshbazar.controller.customer;

import com.sheshbazar.controller.BaseServlet;
import com.sheshbazar.exception.BusinessException;
import com.sheshbazar.model.ReportReason;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** A customer reports wrong expiry, unsafe food or wrong information on a listing. */
@WebServlet("/customer/report")
public class ReportServlet extends BaseServlet {

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long listingId = requiredId(req, "listingId");
        try {
            app().reportService().report(currentUser(req).getId(), listingId,
                    enumParam(req, "reason", ReportReason.class), req.getParameter("details"));
            flash(req, "success", "flash.reported");
        } catch (BusinessException e) {
            flash(req, "danger", e.getMessageKey(), e.getArgs());
        }
        redirect(req, resp, "/listing?id=" + listingId);
    }
}
