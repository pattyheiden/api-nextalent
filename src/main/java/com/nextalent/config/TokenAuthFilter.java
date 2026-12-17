package com.nextalent.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.ArrayList;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class TokenAuthFilter extends OncePerRequestFilter {
    private final JwtTokenService tokens;
    private final JdbcTemplate jdbc;

    public TokenAuthFilter(JwtTokenService tokens, JdbcTemplate jdbc) {
        this.tokens = tokens;
        this.jdbc = jdbc;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            AuthPrincipal claims = tokens.verify(header.substring(7).trim());
            AuthPrincipal stored = claims == null ? null : jdbc.query("select id,name,job_title,role from users where id=? and active=true", rs -> rs.next() ? new AuthPrincipal(rs.getString("role"), rs.getString("id"), rs.getString("name"), rs.getString("job_title"), java.util.Set.of()) : null, claims.identityId());
            AuthPrincipal p = stored == null ? null : new AuthPrincipal(stored.role(), stored.identityId(), stored.name(), stored.jobTitle(), new java.util.HashSet<>(jdbc.query("select permission from user_permissions where user_id=?", (x, n) -> x.getString(1), stored.identityId())));
            if (p != null) {
                var authorities = new ArrayList<SimpleGrantedAuthority>();
                authorities.add(new SimpleGrantedAuthority("ROLE_" + p.role()));
                p.permissions().forEach(x -> authorities.add(new SimpleGrantedAuthority("PERM_" + x)));
                SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(p, null, authorities));
            }
        }
        chain.doFilter(request, response);
    }
}
