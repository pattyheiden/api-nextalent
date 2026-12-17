package com.nextalent.config;

import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class JwtTokenService {
    private final byte[] secret;
    private final ObjectMapper mapper;

    public JwtTokenService(@Value("${app.auth.jwt-secret}") String secret, ObjectMapper mapper) {
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        this.mapper = mapper;
        if (secret.length() < 32) throw new IllegalStateException("JWT_SECRET must have at least 32 characters");
    }

    public String issue(AuthPrincipal principal) {
        try {
            Map<String, Object> claims = new LinkedHashMap<>();
            claims.put("sub", principal.identityId());
            claims.put("name", principal.name());
            claims.put("jobTitle", principal.jobTitle());
            claims.put("role", principal.role());
            claims.put("permissions", principal.permissions());
            claims.put("exp", Instant.now().plusSeconds(8 * 60 * 60).getEpochSecond());
            String head = enc(mapper.writeValueAsBytes(Map.of("alg", "HS256", "typ", "JWT")));
            String body = enc(mapper.writeValueAsBytes(claims));
            String input = head + "." + body;
            return input + "." + enc(sign(input));
        } catch (Exception e) {
            throw new IllegalStateException("Could not issue token", e);
        }
    }

    @SuppressWarnings("unchecked")
    public AuthPrincipal verify(String token) {
        try {
            String[] parts = token.split("\\.");
            if (parts.length != 3) return null;
            String input = parts[0] + "." + parts[1];
            if (!java.security.MessageDigest.isEqual(sign(input), Base64.getUrlDecoder().decode(parts[2]))) return null;
            Map<String, Object> c = mapper.readValue(Base64.getUrlDecoder().decode(parts[1]), Map.class);
            if (((Number) c.get("exp")).longValue() <= Instant.now().getEpochSecond()) return null;
            return new AuthPrincipal((String) c.get("role"), (String) c.get("sub"), (String) c.getOrDefault("name", ""),
                    (String) c.getOrDefault("jobTitle", ""), new java.util.HashSet<>((java.util.List<String>) c.getOrDefault("permissions", java.util.List.of())));
        } catch (Exception e) {
            return null;
        }
    }

    private byte[] sign(String s) throws Exception {
        Mac m = Mac.getInstance("HmacSHA256");
        m.init(new SecretKeySpec(secret, "HmacSHA256"));
        return m.doFinal(s.getBytes(StandardCharsets.UTF_8));
    }

    private String enc(byte[] b) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
    }
}
