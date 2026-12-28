package br.com.studyflow.account;

import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

final class SessionLifetimeFilter extends OncePerRequestFilter {
    private final Clock clock;
    private final RequestMatcher catalog;

    SessionLifetimeFilter(Clock clock, RequestMatcher catalog) {
        this.clock = clock;
        this.catalog = catalog;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        var session = request.getSession(false);
        if (session != null && session.getAttribute(Lifetime.class.getName()) instanceof Lifetime lifetime) {
            boolean sessionQuery = "GET".equals(request.getMethod())
                    && "/api/auth/session".equals(request.getServletPath());
            boolean userActivity = "user".equals(request.getHeader("X-StudyFlow-Activity"))
                    && (sessionQuery || catalog.matches(request));
            if (!lifetime.accept(clock.instant(), userActivity)) {
                SecurityContextHolder.clearContext();
                session.invalidate();
            }
        }
        chain.doFilter(request, response);
    }

    // The servlet container counts background requests as activity.
    static final class Lifetime {
        private final Instant deadline;
        private Instant lastActivity;

        Lifetime(Instant now) {
            deadline = now.plus(Duration.ofHours(24));
            lastActivity = now;
        }

        synchronized boolean accept(Instant now, boolean userActivity) {
            if (!now.isBefore(deadline) || !now.isBefore(lastActivity.plus(Duration.ofMinutes(60)))) {
                return false;
            }
            if (userActivity && now.isAfter(lastActivity)) {
                lastActivity = now;
            }
            return true;
        }
    }
}
