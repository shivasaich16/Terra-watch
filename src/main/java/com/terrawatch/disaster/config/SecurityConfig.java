
package com.terrawatch.disaster.config;

import com.terrawatch.disaster.service.CaptchaService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.session.HttpSessionEventPublisher;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public HttpSessionEventPublisher httpSessionEventPublisher() {
        return new HttpSessionEventPublisher();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            CaptchaService captchaService) throws Exception {

        http
            .csrf(csrf -> csrf
                .csrfTokenRepository(
                    CookieCsrfTokenRepository.withHttpOnlyFalse()
                )
            )

            .addFilterBefore(
                new CaptchaVerificationFilter(captchaService),
                UsernamePasswordAuthenticationFilter.class
            )

            .authorizeHttpRequests(auth -> auth
                .requestMatchers(
                    "/css/**", "/js/**", "/favicon.ico",
                    "/login", "/captcha", "/setup-admin",
                    "/staff/register", "/staff/otp/**",
                    "/api/health", "/api/auth/**",
                    "/ws/**", "/error"
                ).permitAll()

                .requestMatchers("/staff/**")
                    .hasAnyRole("ADMIN", "AUTHORITY", "RESCUER")

                .requestMatchers(
                    "/api/incidents/**",
                    "/api/villages/**",
                    "/api/alerts/**",
                    "/api/maps/**",
                    "/api/teams/**",
                    "/api/staff/**",
                    "/api/field-reports/**"
                ).hasAnyRole("ADMIN", "AUTHORITY", "RESCUER")

                .requestMatchers("/api/dispatch/**")
                    .hasAnyRole("ADMIN", "AUTHORITY", "RESCUER")

                .requestMatchers("/api/admin/**")
                    .hasRole("ADMIN")

                .anyRequest().authenticated()
            )

            .formLogin(form -> form
                .loginPage("/login")
                .defaultSuccessUrl("/", true)
                .failureUrl("/login?error=credentials")
                .permitAll()
            )

            .logout(logout -> logout
                .logoutSuccessUrl("/login?logout")
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID")
                .permitAll()
            )

            .sessionManagement(session -> session
                .maximumSessions(2)
                .maxSessionsPreventsLogin(true)
            )

            // Content Security Policy for Leaflet and satellite imagery
            .headers(headers -> headers
                .contentSecurityPolicy(csp -> csp.policyDirectives(

                    "default-src 'self'; " +

                    "script-src 'self' 'unsafe-inline' " +
                    "https://cdn.jsdelivr.net; " +

                    "style-src 'self' 'unsafe-inline' " +
                    "https://cdn.jsdelivr.net " +
                    "https://fonts.googleapis.com; " +

                    "img-src 'self' data: blob: " +
                    "https://*.tile.openstreetmap.org " +
                    "https://tile.openstreetmap.org " +
                    "https://server.arcgisonline.com " +
                    "https://services.arcgisonline.com; " +

                    "font-src 'self' data: " +
                    "https://fonts.gstatic.com " +
                    "https://cdn.jsdelivr.net; " +

                    "connect-src 'self' ws: wss: " +
                    "https://cdn.jsdelivr.net " +
                    "https://server.arcgisonline.com " +
                    "https://services.arcgisonline.com " +
                    "https://nominatim.openstreetmap.org " +
                    "https://router.project-osrm.org;"
                ))
            );

        return http.build();
    }
}
