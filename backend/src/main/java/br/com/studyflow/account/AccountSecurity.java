package br.com.studyflow.account;

import java.time.Clock;
import java.util.List;

import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpMethod;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextHolderFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;

@Configuration(proxyBeanMethods = false)
@EnableScheduling
@Profile({"local", "prod"})
@ConditionalOnWebApplication
class AccountSecurity {
    private static final String SUBJECTS = "/api/catalog/subjects";
    private static final String TOPICS = SUBJECTS + "/{subjectId}/topics";

    private static RequestMatcher studyRequests() {
        var paths = PathPatternRequestMatcher.withDefaults();
        return new OrRequestMatcher(
                paths.matcher(HttpMethod.GET, "/api/routine"),
                paths.matcher(HttpMethod.PUT, "/api/routine"),
                paths.matcher(HttpMethod.GET, SUBJECTS),
                paths.matcher(HttpMethod.POST, SUBJECTS),
                paths.matcher(HttpMethod.PATCH, SUBJECTS + "/{subjectId}"),
                paths.matcher(HttpMethod.GET, TOPICS),
                paths.matcher(HttpMethod.POST, TOPICS),
                paths.matcher(HttpMethod.PATCH, TOPICS + "/{topicId}"));
    }

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    AuthenticationManager authenticationManager(AccountRepository accounts, PasswordEncoder encoder) {
        var provider = new DaoAuthenticationProvider(email -> accounts.findByEmail(email)
                .map(AccountUser::new)
                .orElseThrow(() -> new UsernameNotFoundException("invalid_credentials")));
        provider.setPasswordEncoder(encoder);
        return new ProviderManager(provider);
    }

    static final class AccountUser extends User {
        final long id;

        AccountUser(Account account) {
            super(account.email(), account.passwordHash(), List.of());
            this.id = account.id();
        }
    }

    @Bean
    HttpSessionSecurityContextRepository sessionContexts() {
        var contexts = new HttpSessionSecurityContextRepository();
        contexts.setDisableUrlRewriting(true);
        return contexts;
    }

    @Bean
    CookieCsrfTokenRepository csrfTokens() {
        var tokens = CookieCsrfTokenRepository.withHttpOnlyFalse();
        tokens.setCookieCustomizer(cookie -> cookie.sameSite("Lax").path("/"));
        return tokens;
    }

    @Bean
    SecurityFilterChain api(HttpSecurity http, HttpSessionSecurityContextRepository contexts,
                            CookieCsrfTokenRepository tokens, Clock clock) {
        var study = studyRequests();
        return http
                .securityContext(context -> context.securityContextRepository(contexts))
                .requestCache(cache -> cache.disable())
                .csrf(csrf -> csrf.spa().csrfTokenRepository(tokens))
                .addFilterAfter(new SessionLifetimeFilter(clock, study), SecurityContextHolderFilter.class)
                .authorizeHttpRequests(access -> access
                        .requestMatchers(HttpMethod.GET, "/api/auth/csrf").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/register", "/api/auth/login").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/auth/session").authenticated()
                        .requestMatchers(study).authenticated()
                        .anyRequest().denyAll())
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((request, response, failure) -> response.setStatus(401))
                        .accessDeniedHandler((request, response, failure) -> response.setStatus(403)))
                .logout(logout -> logout.logoutUrl("/api/auth/logout")
                        .deleteCookies("JSESSIONID")
                        .logoutSuccessHandler((request, response, authentication) -> response.setStatus(204)))
                .build();
    }
}
