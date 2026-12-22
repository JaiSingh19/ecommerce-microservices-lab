package com.learning.auth;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletRequestWrapper;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class JwtServletFilter implements Filter {
    private static final Pattern USER_RESOURCE_PATH = Pattern.compile("^/users/(\\d+)$");
    private final TokenService tokenService;

    public JwtServletFilter(TokenService tokenService) {
        this.tokenService = tokenService;
    }

    @Override
    public void init(FilterConfig filterConfig) {}

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;
        String path = httpRequest.getRequestURI().substring(httpRequest.getContextPath().length());
        if ("/auth/register".equals(path) || "/auth/login".equals(path)) {
            chain.doFilter(request, response);
            return;
        }

        String authorization = httpRequest.getHeader("Authorization");
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            httpResponse.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        final String userId;
        try {
            userId = tokenService.userId(authorization.substring(7)).toString();
        } catch (RuntimeException exception) {
            httpResponse.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }
        Matcher userResource = USER_RESOURCE_PATH.matcher(path);
        if (userResource.matches() && !userId.equals(userResource.group(1))) {
            httpResponse.setStatus(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        HttpServletRequest authenticatedRequest = new HttpServletRequestWrapper(httpRequest) {
            @Override
            public String getHeader(String name) {
                if ("X-Authenticated-User".equalsIgnoreCase(name)) {
                    return userId;
                }
                return super.getHeader(name);
            }
        };
        chain.doFilter(authenticatedRequest, response);
    }

    @Override
    public void destroy() {}
}
