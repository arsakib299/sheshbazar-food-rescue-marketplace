package com.sheshbazar.controller;

import com.sheshbazar.exception.NotFoundException;
import com.sheshbazar.model.SessionUser;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** The photo of a reported problem: only for the customer, the shop and the admin. */
@WebServlet("/account/issue-photo")
public class IssuePhotoServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser me = currentUser(req);
        var photo = app().issueService().photo(requiredId(req, "id"), me.getId(), me.isAdmin()).orElseThrow(NotFoundException::new);
        resp.setHeader("Cache-Control", "private, max-age=3600");
        resp.setHeader("Content-Disposition", "inline");
        resp.setCharacterEncoding((String) null);
        resp.setContentType(photo.contentType());
        resp.setContentLength(photo.data().length);
        resp.getOutputStream().write(photo.data());
    }
}
