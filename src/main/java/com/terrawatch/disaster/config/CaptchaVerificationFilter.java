package com.terrawatch.disaster.config;

import com.terrawatch.disaster.service.CaptchaService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Verifies and consumes the single-use server-generated SVG CAPTCHA
 * before Spring Security processes form-based admin login (POST /login).
 */
public class CaptchaVerificationFilter extends OncePerRequestFilter {

    private final CaptchaService captchaService;

    public CaptchaVerificationFilter(CaptchaService captchaService) {
        this.captchaService = captchaService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        if ("POST".equalsIgnoreCase(request.getMethod())
                && "/login".equals(request.getServletPath())) {
            String captchaId = request.getParameter("captchaId");
            String captchaAnswer = request.getParameter("captchaAnswer");
            if (!captchaService.verifyAndConsume(captchaId, captchaAnswer)) {
                response.sendRedirect(request.getContextPath() + "/login?error=captcha");
                return;
            }
        }
        filterChain.doFilter(request, response);
    }
}
