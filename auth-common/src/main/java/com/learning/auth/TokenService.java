package com.learning.auth;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class TokenService {
    private static final String HEADER = "{\"alg\":\"HS256\",\"typ\":\"JWT\"}";
    private static final long TOKEN_LIFETIME_SECONDS = 24 * 60 * 60L;
    private static final Pattern SUBJECT = Pattern.compile("\"sub\":\"([0-9]+)\"");
    private static final Pattern EXPIRATION = Pattern.compile("\"exp\":([0-9]+)");
    private final byte[] signingKey;
    private final Base64.Encoder encoder = Base64.getUrlEncoder().withoutPadding();
    private final Base64.Decoder decoder = Base64.getUrlDecoder();

    public TokenService(String secret) {
        this.signingKey = secret.getBytes(StandardCharsets.UTF_8);
        if (signingKey.length < 32) {
            throw new IllegalArgumentException("JWT_SECRET must be at least 32 bytes");
        }
    }

    public String issue(Long userId) {
        long now = System.currentTimeMillis() / 1000L;
        String header = encoder.encodeToString(HEADER.getBytes(StandardCharsets.UTF_8));
        String payload = encoder.encodeToString(("{\"sub\":\"" + userId + "\",\"iat\":" + now
                + ",\"exp\":" + (now + TOKEN_LIFETIME_SECONDS) + "}")
                .getBytes(StandardCharsets.UTF_8));
        String unsignedToken = header + "." + payload;
        return unsignedToken + "." + encoder.encodeToString(sign(unsignedToken));
    }

    public Long userId(String token) {
        try {
            String[] parts = token.split("\\.", -1);
            if (parts.length != 3 || !HEADER.equals(new String(decoder.decode(parts[0]), StandardCharsets.UTF_8))) {
                throw new IllegalArgumentException("Invalid token");
            }
            String unsignedToken = parts[0] + "." + parts[1];
            if (!MessageDigest.isEqual(sign(unsignedToken), decoder.decode(parts[2]))) {
                throw new IllegalArgumentException("Invalid token signature");
            }
            String payload = new String(decoder.decode(parts[1]), StandardCharsets.UTF_8);
            Matcher subject = SUBJECT.matcher(payload);
            Matcher expiration = EXPIRATION.matcher(payload);
            if (!subject.find() || !expiration.find()
                    || Long.parseLong(expiration.group(1)) <= System.currentTimeMillis() / 1000L) {
                throw new IllegalArgumentException("Expired or invalid token");
            }
            return Long.valueOf(subject.group(1));
        } catch (IllegalArgumentException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw new IllegalArgumentException("Invalid token", exception);
        }
    }

    private byte[] sign(String value) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(signingKey, "HmacSHA256"));
            return mac.doFinal(value.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Unable to sign authentication token", exception);
        }
    }
}
