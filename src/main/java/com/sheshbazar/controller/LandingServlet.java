package com.sheshbazar.controller;

import com.sheshbazar.model.SessionUser;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** First page: "How would you like to continue?" (customer or seller). Logged-in users go to their home. */
@WebServlet("")
public class LandingServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser user = currentUser(req);
        if (user != null) {
            redirect(req, resp, user.getHomePath());
            return;
        }
        req.setAttribute("impact", app().impactService().impact());
        render(req, resp, "landing");
    }
}
