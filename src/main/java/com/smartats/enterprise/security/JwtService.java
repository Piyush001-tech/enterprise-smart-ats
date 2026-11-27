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
