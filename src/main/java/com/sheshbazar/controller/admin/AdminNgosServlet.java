package com.sheshbazar.controller.admin;

import com.sheshbazar.controller.BaseServlet;
import com.sheshbazar.exception.BusinessException;
import com.sheshbazar.exception.ValidationException;
import com.sheshbazar.model.Ngo;
import com.sheshbazar.model.NgoKind;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/** Partner organisations that receive unsold food (add, edit, pause) and the platform's donations. */
@WebServlet("/admin/ngos")
public class AdminNgosServlet extends BaseServlet {
    private static final String PATH = "/admin/ngos";

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        optionalLong(req, "edit").ifPresent(id -> {
            Ngo n = app().donationService().ngo(id);
            Map<String, String> form = new HashMap<>();
            form.put("id", String.valueOf(n.id()));
            form.put("name", n.name());
            form.put("kind", n.kind().name());
            form.put("about", n.about());
            form.put("address", n.address());
            form.put("contact", n.contact());
            form.put("email", n.email());
            form.put("mobile", n.mobile());
            form.put("zoneId", String.valueOf(n.zoneId()));
            form.put("lang", n.lang());
            form.put("demo", n.demo() ? "1" : "");
            req.setAttribute("form", form);
        });
        show(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        long adminId = currentUser(req).getId();
        String action = req.getParameter("action");
        Map<String, String> form = form(req, "id", "name", "kind", "about", "address", "contact", "email", "mobile", "zoneId", "lang", "demo");
        try {
            if ("enable".equals(action) || "disable".equals(action)) {
                app().donationService().setNgoActive(adminId, requiredId(req, "id"), "enable".equals(action));
                flash(req, "success", "enable".equals(action) ? "ngos.enabled" : "ngos.disabled");
            } else {
                app().donationService().saveNgo(adminId, optionalLong(req, "id").orElse(0L), form);
                flash(req, "success", "ngos.saved");
            }
            redirect(req, resp, PATH);
        } catch (ValidationException e) {
            load(req);
            renderInvalid(req, resp, "admin/ngos", e, form);
        } catch (BusinessException e) {
            failAndRedirect(req, resp, e, PATH);
        }
    }

    private void show(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        load(req);
        render(req, resp, "admin/ngos");
    }

    private void load(HttpServletRequest req) {
        req.setAttribute("ngos", app().donationService().ngos());
        req.setAttribute("kinds", NgoKind.values());
        req.setAttribute("zones", app().donationService().zones());
        req.setAttribute("donations", app().donationService().recent());
        req.setAttribute("totals", app().donationService().totals());
    }
}
