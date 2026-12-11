package com.attendance.web;

import java.io.IOException;
import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

/** Every /api/* call except /api/auth needs a logged-in teacher. */
public class AuthFilter implements Filter {

    public static final String USER = "user";
    public static final String USER_NAME = "userName";

    @Override
    public void init(FilterConfig filterConfig) { }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;
        String path = req.getRequestURI().substring(req.getContextPath().length());

        HttpSession session = req.getSession(false);
        boolean loggedIn = session != null && session.getAttribute(USER) != null;
        if (loggedIn || path.equals("/api/auth")) {
            chain.doFilter(request, response);
            return;
        }
        resp.setStatus(401);
        resp.setContentType("application/json;charset=UTF-8");
        resp.getWriter().write("{\"ok\":false,\"error\":\"Please log in\"}");
    }

    @Override
    public void destroy() { }
}
