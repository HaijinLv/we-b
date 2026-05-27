package com.haijin.graphics.graphicsapiserver.interceptor;

import com.haijin.graphics.graphicsapiserver.entity.User;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class LoginInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // CORS preflight
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        String uri = request.getRequestURI();

        // Whitelist: public endpoints
        if (uri.startsWith("/api/auth/login")
                || uri.startsWith("/api/auth/register")
                || uri.startsWith("/api/auth/check-username")
                || uri.startsWith("/api/auth/session")
                || uri.startsWith("/api/system/")
                || uri.startsWith("/uploads/")) {
            return true;
        }

        // Protected: check session
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("user") == null) {
            // Check if it's an API JSON request
            String accept = request.getHeader("Accept");
            String requestedWith = request.getHeader("X-Requested-With");
            boolean isApiRequest = (accept != null && accept.contains("application/json"))
                    || "XMLHttpRequest".equals(requestedWith);

            if (isApiRequest) {
                response.setStatus(401);
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write("{\"code\":401,\"msg\":\"暂未登录或Token失效\"}");
            } else {
                // Browser direct access: redirect to login page
                response.sendRedirect("http://localhost:5173/login");
            }
            return false;
        }

        return true;
    }
}
