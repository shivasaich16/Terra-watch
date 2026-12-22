package com.terrawatch.disaster.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class OtpService {

    private static final long OTP_TTL_SECONDS = 300;
    private static final long COOLDOWN_SECONDS = 10;
    private static final int MAX_ATTEMPTS = 5;

    private final SecureRandom random = new SecureRandom();
    private final PasswordEncoder passwordEncoder;
    private final Map<String, OtpRecord> store = new ConcurrentHashMap<>();

    public OtpService(PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
    }

    private static class OtpRecord {
        final String hash;
        final Long userId;
        final Instant expiresAt;
        final Instant lastSentAt;
        int attempts;

        OtpRecord(String hash, Long userId, Instant expiresAt, Instant lastSentAt) {
            this.hash = hash;
            this.userId = userId;
            this.expiresAt = expiresAt;
            this.lastSentAt = lastSentAt;
        }
    }

    public record IssueResult(boolean issued, String code, long expiresInSeconds, String error) {}

    public record VerifyResult(boolean verified, Long userId, boolean locked, String error) {}

    public static String digitsOnly(String phone) {
        return phone == null ? "" : phone.replaceAll("\\D", "");
    }

    public static String maskPhone(String phone) {
        String d = digitsOnly(phone);
        if (d.length() < 4) return "****";
        return "****" + d.substring(d.length() - 4);
    }

    public IssueResult issueOtp(String phone, Long userId) {
        String key = digitsOnly(phone);
        Instant now = Instant.now();
        store.entrySet().removeIf(e -> e.getValue().expiresAt.isBefore(now));

        OtpRecord existing = store.get(key);
        if (existing != null) {
            long elapsed = Duration.between(existing.lastSentAt, now).getSeconds();
            if (elapsed < COOLDOWN_SECONDS) {
                return new IssueResult(false, null, 0,
                        "Please wait " + (COOLDOWN_SECONDS - elapsed) + "s before requesting a new OTP.");
            }
        }

        String code = String.valueOf(100000 + random.nextInt(900000));
        store.put(key, new OtpRecord(
                passwordEncoder.encode(code),
                userId,
                now.plusSeconds(OTP_TTL_SECONDS),
                now
        ));
        return new IssueResult(true, code, OTP_TTL_SECONDS, null);
    }

    public VerifyResult verifyAndConsume(String phone, String otp) {
        String key = digitsOnly(phone);
        OtpRecord rec = store.get(key);
        if (rec == null || rec.expiresAt.isBefore(Instant.now())) {
            store.remove(key);
            return new VerifyResult(false, null, false, "OTP expired or not found. Request a new OTP.");
        }
        if (rec.attempts >= MAX_ATTEMPTS) {
            store.remove(key);
            return new VerifyResult(false, null, true, "Maximum OTP attempts reached. Request a new OTP.");
        }
        if (otp == null || !passwordEncoder.matches(otp.replaceAll("\\D", ""), rec.hash)) {
            rec.attempts++;
            int remaining = MAX_ATTEMPTS - rec.attempts;
            if (remaining <= 0) {
                store.remove(key);
                return new VerifyResult(false, null, true, "Maximum OTP attempts reached. Request a new OTP.");
            }
            return new VerifyResult(false, null, false,
                    "Invalid OTP code. " + remaining + " attempt(s) remaining.");
        }
        // Strictly single-use OTP
        store.remove(key);
        return new VerifyResult(true, rec.userId, false, null);
    }
}
