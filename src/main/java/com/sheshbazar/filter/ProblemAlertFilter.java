package com.sheshbazar.filter;

import com.sheshbazar.config.AppContext;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Outermost filter: when a request ends in an exception (the user sees the error page), the admin gets an e-mail
 * (throttled, see ProblemAlerts). The exception is passed on unchanged, so the error page still shows. A client that
 * closed the connection early is not a problem and is not reported.
 */
public class ProblemAlertFilter extends HttpFilter {

    @Override
    protected void doFilter(HttpServletRequest req, HttpServletResponse resp, FilterChain chain)
            throws IOException, ServletException {
        try {
            chain.doFilter(req, resp);
        } catch (IOException | ServletException | RuntimeException | Error e) {
            if (!isClientAbort(e)) {
                AppContext app = AppContext.get(getServletContext());
                if (app != null) {
                    app.problemAlerts().pageFailed(req.getMethod(),
                            req.getRequestURI().substring(req.getContextPath().length()), e);
                }
            }
            throw e;
        }
    }

    static boolean isClientAbort(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause() == t ? null : t.getCause()) {
            if (t.getClass().getSimpleName().equals("ClientAbortException")) {
                return true;
            }
        }
        return false;
    }
}
