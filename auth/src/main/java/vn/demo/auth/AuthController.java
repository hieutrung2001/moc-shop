package vn.demo.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final JdbcTemplate db;
    private final String secret;
    private final SecureRandom random = new SecureRandom();

    public AuthController(JdbcTemplate db, @Value("${auth.jwt.secret}") String secret) {
        this.db = db;
        this.secret = secret;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public Token register(@RequestBody Credentials credentials) {
        validate(credentials);
        String email = normalize(credentials.email());
        byte[] salt = new byte[16];
        random.nextBytes(salt);
        String stored = Base64.getEncoder().encodeToString(salt) + ":" + derive(credentials.password().toCharArray(), salt);
        try {
            db.update("insert into auth_users(email,password_hash) values (?,?)", email, stored);
        } catch (DuplicateKeyException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email đã được đăng ký");
        }
        return issue(email);
    }

    @PostMapping("/login")
    public Token login(@RequestBody Credentials credentials) {
        if (credentials.email() == null || credentials.password() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Thiếu email hoặc mật khẩu");
        }
        String email = normalize(credentials.email());
        List<String> rows = db.query("select password_hash from auth_users where email=?",
                (rs, row) -> rs.getString(1), email);
        if (rows.isEmpty() || !verify(credentials.password(), rows.get(0))) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Thông tin đăng nhập không đúng");
        }
        return issue(email);
    }

    @GetMapping("/health")
    public Map<String, String> health() { return Map.of("status", "UP"); }

    private void validate(Credentials c) {
        if (c.email() == null || !c.email().matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")
                || c.password() == null || c.password().length() < 10) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email không hợp lệ hoặc mật khẩu dưới 10 ký tự");
        }
    }

    private String normalize(String s) { return s.trim().toLowerCase(Locale.ROOT); }

    private String derive(char[] password, byte[] salt) {
        try {
            PBEKeySpec spec = new PBEKeySpec(password, salt, 120000, 256);
            return Base64.getEncoder().encodeToString(
                    SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded());
        } catch (Exception e) { throw new IllegalStateException(e); }
    }

    private boolean verify(String password, String stored) {
        try {
            String[] parts = stored.split(":", 2);
            return parts.length == 2 && java.security.MessageDigest.isEqual(
                    Base64.getDecoder().decode(parts[1]),
                    Base64.getDecoder().decode(derive(password.toCharArray(), Base64.getDecoder().decode(parts[0]))));
        } catch (Exception e) { return false; }
    }

    private Token issue(String email) {
        long expiry = Instant.now().getEpochSecond() + 3600;
        String header = b64("{\"alg\":\"HS256\",\"typ\":\"JWT\"}");
        String payload = b64("{\"sub\":\"" + email + "\",\"exp\":" + expiry + "}");
        String unsigned = header + "." + payload;
        return new Token(unsigned + "." + sign(unsigned), "Bearer", 3600, email);
    }

    private String b64(String value) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private String sign(String value) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(mac.doFinal(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) { throw new IllegalStateException(e); }
    }

    public record Credentials(String email, String password) {}
    public record Token(String accessToken, String tokenType, int expiresIn, String email) {}
}
