package com.nextalent.config;

import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authorization.AuthorityAuthorizationManager;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.authorization.AuthorizationManagers;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final TokenAuthFilter tokenAuthFilter;
    private final String allowedOrigins;

    public SecurityConfig(
            TokenAuthFilter tokenAuthFilter,
            @Value("${app.cors.allowed-origins}") String allowedOrigins
    ) {
        this.tokenAuthFilter = tokenAuthFilter;
        this.allowedOrigins = allowedOrigins;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/health").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/login").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/public/meetings/*").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/public/meetings/*/join").permitAll()
                        .requestMatchers("/api/v1/users/**").hasAuthority("PERM_USERS_MANAGE")
                        .requestMatchers(HttpMethod.POST, "/api/v1/vacancies").hasAuthority("PERM_VACANCIES_MANAGE")
                        .requestMatchers(HttpMethod.PUT, "/api/v1/vacancies/**").hasAuthority("PERM_VACANCIES_MANAGE")
                        .requestMatchers(HttpMethod.POST, "/api/v1/vacancies/*/close").hasAuthority("PERM_VACANCIES_MANAGE")
                        .requestMatchers(HttpMethod.POST, "/api/v1/process-stages").hasAuthority("PERM_STAGES_MANAGE")
                        .requestMatchers(HttpMethod.PUT, "/api/v1/process-stages/**").hasAuthority("PERM_STAGES_MANAGE")
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/process-stages/**").hasAuthority("PERM_STAGES_MANAGE")
                        .requestMatchers(HttpMethod.GET, "/api/v1/process-stages").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/v1/interests", "/api/v1/compatibility", "/api/v1/reservations/**")
                        .hasAuthority("PERM_SELECTION_MANAGE")
                        .requestMatchers(HttpMethod.POST, "/api/v1/reservations").hasAuthority("PERM_SELECTION_MANAGE")
                        .requestMatchers(HttpMethod.PUT, "/api/v1/reservations/*/evaluation").hasAuthority("PERM_SELECTION_MANAGE")
                        .requestMatchers(HttpMethod.GET, "/api/v1/recommendations").authenticated()
                        .requestMatchers("/api/v1/recommendations/**").access(both("RECOMMENDATIONS_ACCESS", "EVOLUTIONS_MANAGE"))
                        .requestMatchers(HttpMethod.GET, "/api/v1/waitlist").hasAuthority("PERM_WAITLIST_ACCESS")
                        .requestMatchers("/api/v1/waitlist/**").access(both("WAITLIST_ACCESS", "SELECTION_MANAGE"))
                        .requestMatchers(HttpMethod.GET, "/api/v1/follow-ups").hasAuthority("PERM_FOLLOW_UPS_ACCESS")
                        .requestMatchers("/api/v1/follow-ups/**").access(both("FOLLOW_UPS_ACCESS", "SELECTION_MANAGE"))
                        .requestMatchers("/api/v1/meetings/**").hasAuthority("PERM_AGENDA_ACCESS")
                        .requestMatchers(HttpMethod.POST, "/api/v1/participants/*/dossiers").hasAuthority("PERM_EVOLUTIONS_MANAGE")
                        .requestMatchers(HttpMethod.POST, "/api/v1/cohorts", "/api/v1/cohorts/*/participants", "/api/v1/cohorts/*/publish", "/api/v1/cohorts/*/start", "/api/v1/cohorts/*/close").hasAuthority("PERM_COHORTS_MANAGE")
                        .requestMatchers(HttpMethod.PUT, "/api/v1/cohorts/**").hasAuthority("PERM_COHORTS_MANAGE")
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/cohorts/*/participants/*").hasAuthority("PERM_COHORTS_MANAGE")
                        .requestMatchers(HttpMethod.POST, "/api/v1/participants/*/evolutions").hasAuthority("PERM_EVOLUTIONS_MANAGE")
                        .requestMatchers(HttpMethod.PUT, "/api/v1/participants/*/evolutions/*").hasAuthority("PERM_EVOLUTIONS_MANAGE")
                        .requestMatchers(HttpMethod.POST, "/api/v1/participants").hasAuthority("PERM_COHORTS_MANAGE")
                        .requestMatchers(HttpMethod.PUT, "/api/v1/participants/*").hasAuthority("PERM_COHORTS_MANAGE")
                        .anyRequest().authenticated()
                )
                .addFilterBefore(tokenAuthFilter, UsernamePasswordAuthenticationFilter.class)
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((req, res, e) ->
                                writeJsonError(res, HttpServletResponse.SC_UNAUTHORIZED, "UNAUTHORIZED", "Missing or invalid authentication token"))
                        .accessDeniedHandler((req, res, e) ->
                                writeJsonError(res, HttpServletResponse.SC_FORBIDDEN, "FORBIDDEN", "Insufficient permissions"))
                )
                .build();
    }

    private AuthorizationManager<RequestAuthorizationContext> both(String first, String second) {
        return AuthorizationManagers.allOf(
                AuthorityAuthorizationManager.hasAuthority("PERM_" + first),
                AuthorityAuthorizationManager.hasAuthority("PERM_" + second));
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        List<String> origins = Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty() && !"*".equals(s))
                .toList();

        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(origins);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Content-Type", "Authorization"));
        config.setAllowCredentials(false);
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    private void writeJsonError(HttpServletResponse res, int status, String code, String message) throws IOException {
        res.setStatus(status);
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        res.setCharacterEncoding("UTF-8");
        res.getWriter().write(
                "{\"code\":\"" + code + "\",\"message\":\"" + message + "\",\"details\":{}}"
        );
    }
}
