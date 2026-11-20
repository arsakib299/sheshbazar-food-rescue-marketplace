package com.sheshbazar.controller.admin;

import com.sheshbazar.controller.BaseServlet;
import com.sheshbazar.exception.BusinessException;
import com.sheshbazar.exception.ValidationException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Demo clock: fast-forward application time (+1h / +6h / +24h), reset it, and set the stop-selling buffer. */
@WebServlet("/admin/clock")
public class AdminClockServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("clock", app().demoClockService().state());
        render(req, resp, "admin/clock");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long adminId = currentUser(req).getId();
        String action = req.getParameter("action");
        try {
            switch (action == null ? "" : action) {
                case "advance" -> {
                    int hours = intParam(req, "hours", 0);
                    app().demoClockService().advance(adminId, hours);
                    flash(req, "success", "flash.clockAdvanced", hours);
                }
                case "reset" -> {
                    app().demoClockService().reset(adminId);
                    flash(req, "success", "flash.clockReset");
                }
                case "buffer" -> {
                    int changed = app().demoClockService().changeBuffer(adminId, req.getParameter("buffer"));
                    flash(req, "success", "flash.bufferSaved", changed);
                }
                default -> throw new BusinessException("error.notFound");
            }
        } catch (ValidationException e) {
            flash(req, "danger", e.getFieldErrors().values().iterator().next());
        } catch (BusinessException e) {
            flash(req, "danger", e.getMessageKey(), e.getArgs());
        }
        redirect(req, resp, "/admin/clock");
    }
}
