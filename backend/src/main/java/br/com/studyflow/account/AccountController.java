package br.com.studyflow.account;

import java.time.Clock;
import java.util.List;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataAccessException;
import org.springframework.transaction.TransactionException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@Profile({"local", "prod"})
@ConditionalOnWebApplication
class AccountController {
    private final AccountRegistration registration;
    private final AttemptLimiter attempts;
    private final AuthenticationManager authentication;
    private final HttpSessionSecurityContextRepository contexts;
    private final CookieCsrfTokenRepository csrfTokens;
    private final Clock clock;

    AccountController(AccountRegistration registration, AuthenticationManager authentication,
                      HttpSessionSecurityContextRepository contexts, CookieCsrfTokenRepository csrfTokens,
                      Clock clock, AttemptLimiter attempts) {
        this.registration = registration;
        this.attempts = attempts;
        this.authentication = authentication;
        this.contexts = contexts;
        this.csrfTokens = csrfTokens;
        this.clock = clock;
    }

    record SessionAccount(long id, String email) {}
    record Failure(String code) {}

    @GetMapping("/csrf")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void csrf() {
        // Spring Security's SPA handler supplies the XSRF cookie.
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    SessionAccount register(@Valid @RequestBody Credentials credentials,
                            HttpServletRequest request, HttpServletResponse response) {
        attempts.checkRegistration(request.getRemoteAddr(), credentials.email());
        long id = registration.register(credentials);
        try {
            return startSession(new SessionAccount(id, credentials.email()), request, response);
        } catch (IllegalStateException unavailable) {
            throw new AccountError(HttpStatus.SERVICE_UNAVAILABLE, "login_required");
        }
    }

    @PostMapping("/login")
    SessionAccount login(@Valid @RequestBody Credentials credentials,
                         HttpServletRequest request, HttpServletResponse response) {
        attempts.checkLogin(request.getRemoteAddr(), credentials.email());
        var login = UsernamePasswordAuthenticationToken.unauthenticated(credentials.email(), credentials.password());
        var user = (AccountSecurity.AccountUser) authentication.authenticate(login).getPrincipal();
        return startSession(new SessionAccount(user.id, user.getUsername()), request, response);
    }

    @GetMapping("/session")
    SessionAccount current(@AuthenticationPrincipal SessionAccount account) {
        return account;
    }

    private SessionAccount startSession(SessionAccount account, HttpServletRequest request,
                                        HttpServletResponse response) {
        var previous = request.getSession(false);
        if (previous != null) {
            previous.invalidate();
        }
        var session = request.getSession(true);
        session.setAttribute(SessionLifetimeFilter.Lifetime.class.getName(),
                new SessionLifetimeFilter.Lifetime(clock.instant()));
        csrfTokens.saveToken(null, request, response);
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(account, null, List.of()));
        contexts.saveContext(context, request, response);
        SecurityContextHolder.setContext(context);
        return account;
    }

    @ExceptionHandler(AccountError.class)
    ResponseEntity<Failure> accountError(AccountError error) {
        return ResponseEntity.status(error.status()).body(new Failure(error.getMessage()));
    }

    @ExceptionHandler(BadCredentialsException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    Failure invalidCredentials() {
        return new Failure("invalid_credentials");
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, HttpMessageNotReadableException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    Failure validationError() {
        return new Failure("invalid_input");
    }

    @ExceptionHandler(AttemptLimiter.LimitReached.class)
    ResponseEntity<Failure> tooManyAttempts(AttemptLimiter.LimitReached limit) {
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .header("Retry-After", Long.toString(limit.retryAfterSeconds))
                .body(new Failure("try_again_later"));
    }

    @ExceptionHandler({DataAccessException.class, TransactionException.class, AuthenticationServiceException.class})
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    Failure unavailable() {
        return new Failure("temporarily_unavailable");
    }
}
