#!/bin/bash
set -e

echo "Installing Spring Security and JWT..."

python3 <<'PY'
from pathlib import Path
import re

pom = Path("pom.xml")
s = pom.read_text()

s = re.sub(
    r'\s*<dependency>\s*<groupId>org\.springframework\.security</groupId>\s*<artifactId>spring-security-crypto</artifactId>.*?</dependency>',
    '',
    s,
    flags=re.S
)

if "spring-boot-starter-security" not in s:
    dependency = """
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-security</artifactId>
        </dependency>
"""
    s = s.replace("</dependencies>", dependency + "\n    </dependencies>")

pom.write_text(s)

config = Path("src/main/resources/application.properties")
s = config.read_text()

if "spring.config.import=" not in s:
    s += "\nspring.config.import=optional:file:.security.properties[.properties]\n"

config.write_text(s)
PY

mkdir -p src/main/java/com/smartats/enterprise/security

if [ ! -f .security.properties ]; then
  SECRET=$(openssl rand -base64 48 | tr -d '\n')
  printf 'app.jwt.secret=%s\n' "$SECRET" > .security.properties
  chmod 600 .security.properties
fi

touch .gitignore
grep -qxF '.security.properties' .gitignore || echo '.security.properties' >> .gitignore

cat > src/main/java/com/smartats/enterprise/security/JwtService.java <<'JAVA'
package com.smartats.enterprise.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class JwtService {

    @Value("${app.jwt.secret}")
    private String secret;

    private static final long EXPIRATION_SECONDS = 2 * 60 * 60;

    private String encode(byte[] value) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(value);
    }

    private byte[] decode(String value) {
        return Base64.getUrlDecoder().decode(value);
    }

    private byte[] sign(String content) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(
            secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"
        ));
        return mac.doFinal(content.getBytes(StandardCharsets.UTF_8));
    }

    public String generateToken(Long userId, String email, String role) {
        try {
            long expiry = System.currentTimeMillis() / 1000 + EXPIRATION_SECONDS;

            String header = encode(
                "{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8)
            );

            String safeEmail = email.replace("\\", "\\\\").replace("\"", "\\\"");
            String payloadJson = "{\"uid\":" + userId
                + ",\"email\":\"" + safeEmail
                + "\",\"role\":\"" + role
                + "\",\"exp\":" + expiry + "}";

            String payload = encode(payloadJson.getBytes(StandardCharsets.UTF_8));
            String content = header + "." + payload;

            return content + "." + encode(sign(content));
        } catch (Exception e) {
            throw new IllegalStateException("Could not generate authentication token", e);
        }
    }

    public String[] validateToken(String token) {
        try {
            String[] parts = token.split("\\.");
            if (parts.length != 3) return null;

            String content = parts[0] + "." + parts[1];
            byte[] expected = sign(content);
            byte[] supplied = decode(parts[2]);

            if (!MessageDigest.isEqual(expected, supplied)) return null;

            String payload = new String(decode(parts[1]), StandardCharsets.UTF_8);

            String userId = extract(payload, "\"uid\"\\s*:\\s*(\\d+)");
            String email = extract(payload, "\"email\"\\s*:\\s*\"([^\"]+)\"");
            String role = extract(payload, "\"role\"\\s*:\\s*\"([A-Z]+)\"");
            String expiry = extract(payload, "\"exp\"\\s*:\\s*(\\d+)");

            if (userId == null || email == null || role == null || expiry == null) {
                return null;
            }

            if (Long.parseLong(expiry) <= System.currentTimeMillis() / 1000) {
                return null;
            }

            if (!role.equals("CANDIDATE") &&
                !role.equals("RECRUITER") &&
                !role.equals("ADMIN")) {
                return null;
            }

            return new String[]{userId, email, role};
        } catch (Exception e) {
            return null;
        }
    }

    private String extract(String source, String regex) {
        Matcher matcher = Pattern.compile(regex).matcher(source);
        return matcher.find() ? matcher.group(1) : null;
    }
}
JAVA

cat > src/main/java/com/smartats/enterprise/security/JwtAuthenticationFilter.java <<'JAVA'
package com.smartats.enterprise.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;

    public JwtAuthenticationFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    protected void doFilterInternal(
        HttpServletRequest request,
        HttpServletResponse response,
        FilterChain filterChain
    ) throws ServletException, IOException {

        String authorization = request.getHeader("Authorization");

        if (authorization != null && authorization.startsWith("Bearer ")) {
            String token = authorization.substring(7);
            String[] claims = jwtService.validateToken(token);

            if (claims != null) {
                var authentication = new UsernamePasswordAuthenticationToken(
                    claims[1],
                    null,
                    List.of(new SimpleGrantedAuthority("ROLE_" + claims[2]))
                );
                SecurityContextHolder.getContext().setAuthentication(authentication);
            } else {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.setContentType("application/json");
                response.getWriter().write("{\"error\":\"Invalid or expired token\"}");
                return;
            }
        }

        filterChain.doFilter(request, response);
    }
}
JAVA

cat > src/main/java/com/smartats/enterprise/security/SecurityConfig.java <<'JAVA'
package com.smartats.enterprise.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtFilter;

    public SecurityConfig(JwtAuthenticationFilter jwtFilter) {
        this.jwtFilter = jwtFilter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .sessionManagement(session ->
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                .requestMatchers(
                    "/api/users/login",
                    "/api/users/register",
                    "/api/users/email-exists"
                ).permitAll()
                .requestMatchers(HttpMethod.GET, "/api/jobs", "/api/jobs/**").permitAll()
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/jobs/**").hasAnyRole("RECRUITER", "ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/jobs/**").hasAnyRole("RECRUITER", "ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/jobs/**").hasAnyRole("RECRUITER", "ADMIN")
                .requestMatchers("/api/recruiters/**").hasAnyRole("RECRUITER", "ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/applications/**").hasAnyRole("CANDIDATE", "ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/applications/**").hasAnyRole("RECRUITER", "ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/applications/**").hasAnyRole("RECRUITER", "ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/interviews/**").hasAnyRole("RECRUITER", "ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/interviews/**").hasAnyRole("RECRUITER", "ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/interviews/**").hasAnyRole("RECRUITER", "ADMIN")
                .requestMatchers("/api/candidates/**").hasAnyRole("CANDIDATE", "RECRUITER", "ADMIN")
                .requestMatchers("/api/applications/**").hasAnyRole("CANDIDATE", "RECRUITER", "ADMIN")
                .requestMatchers("/api/resumes/**").hasAnyRole("CANDIDATE", "RECRUITER", "ADMIN")
                .requestMatchers("/api/interviews/**").hasAnyRole("CANDIDATE", "RECRUITER", "ADMIN")
                .requestMatchers("/api/resume-analysis/**").hasAnyRole("CANDIDATE", "RECRUITER", "ADMIN")
                .anyRequest().authenticated()
            )
            .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(List.of(
            "http://localhost:5500",
            "http://127.0.0.1:5500"
        ));
        configuration.setAllowedMethods(List.of(
            "GET", "POST", "PUT", "DELETE", "OPTIONS"
        ));
        configuration.setAllowedHeaders(List.of("*"));
        configuration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
JAVA

echo
echo "Security files created. Checking backend compilation..."
./mvnw -q -DskipTests compile

echo
echo "============================================"
echo "SECURITY CORE INSTALLED - COMPILATION PASS"
echo "============================================"
echo "JWT secret is stored locally in .security.properties"
echo "Do not share that file or its contents."
