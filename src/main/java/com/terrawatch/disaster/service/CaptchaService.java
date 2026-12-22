package com.terrawatch.disaster.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class CaptchaService {

    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final long TTL_SECONDS = 300;

    private final SecureRandom random = new SecureRandom();
    private final PasswordEncoder passwordEncoder;
    private final Map<String, CaptchaEntry> store = new ConcurrentHashMap<>();

    public CaptchaService(PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
    }

    public record CaptchaChallenge(String captchaId, String svgDataUrl, long expiresInSeconds) {}

    private record CaptchaEntry(String hash, Instant expiresAt) {}

    public CaptchaChallenge generate() {
        cleanup();
        StringBuilder code = new StringBuilder(6);
        for (int i = 0; i < 6; i++) {
            code.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        String captchaId = UUID.randomUUID().toString();
        String hash = passwordEncoder.encode(code.toString());
        store.put(captchaId, new CaptchaEntry(hash, Instant.now().plusSeconds(TTL_SECONDS)));

        String svg = buildSvg(code.toString());
        String b64 = Base64.getEncoder().encodeToString(svg.getBytes(StandardCharsets.UTF_8));
        return new CaptchaChallenge(captchaId, "data:image/svg+xml;base64," + b64, TTL_SECONDS);
    }

    public boolean verifyAndConsume(String captchaId, String answer) {
        if (captchaId == null || captchaId.isBlank() || answer == null || answer.isBlank()) {
            return false;
        }
        CaptchaEntry entry = store.remove(captchaId.trim());
        if (entry == null || entry.expiresAt().isBefore(Instant.now())) {
            return false;
        }
        return passwordEncoder.matches(answer.trim().toUpperCase(), entry.hash());
    }

    private void cleanup() {
        Instant now = Instant.now();
        store.entrySet().removeIf(e -> e.getValue().expiresAt().isBefore(now));
    }

    private String buildSvg(String code) {
        StringBuilder sb = new StringBuilder();
        sb.append("<svg xmlns='http://www.w3.org/2000/svg' width='174' height='44' viewBox='0 0 174 44'>");
        sb.append("<rect width='174' height='44' fill='#f8fafc' rx='6'/>");
        for (int i = 0; i < 3; i++) {
            int y1 = 8 + random.nextInt(28);
            int y2 = 8 + random.nextInt(28);
            sb.append("<line x1='4' y1='").append(y1)
              .append("' x2='170' y2='").append(y2)
              .append("' stroke='#cbd5e1' stroke-width='1.5'/>");
        }
        for (int i = 0; i < code.length(); i++) {
            int x = 18 + i * 24;
            int y = 29 + (random.nextInt(7) - 3);
            int rot = random.nextInt(19) - 9;
            sb.append("<text x='").append(x).append("' y='").append(y)
              .append("' font-family='monospace' font-size='21' font-weight='700' fill='#0f172a' transform='rotate(")
              .append(rot).append(" ").append(x).append(" ").append(y).append(")'>")
              .append(code.charAt(i)).append("</text>");
        }
        sb.append("</svg>");
        return sb.toString();
    }
}
