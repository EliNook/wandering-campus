package com.gzus.wandering_campus;

import com.gzus.wandering_campus.entity.Account;
import com.gzus.wandering_campus.security.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * JWT 签发与校验测试：签发后可解析、篡改 token 校验失败、过期 token 校验失败。
 */
class JwtServiceTest {

    private static final String SECRET = "unit-test-secret-key-must-be-at-least-32-bytes-long!!";

    private JwtService service(long expireHours) {
        return new JwtService(SECRET, expireHours);
    }

    private Account account() {
        Account account = new Account();
        account.setId(42L);
        account.setUsername("alice");
        return account;
    }

    @Test
    void 签发后应可解析且主题为用户id() {
        String token = service(24).generateToken(account());
        Claims claims = service(24).parse(token);
        assertEquals("42", claims.getSubject());
        assertEquals("alice", claims.get("username", String.class));
        assertNotNull(claims.getExpiration());
    }

    @Test
    void 篡改的token应校验失败() {
        String token = service(24).generateToken(account());
        String tampered = token.substring(0, token.length() - 2) + "xx";
        assertThrows(JwtException.class, () -> service(24).parse(tampered));
    }

    @Test
    void 过期的token应校验失败() {
        // 有效期 0 小时 => 立即过期
        String token = service(0).generateToken(account());
        assertThrows(JwtException.class, () -> service(24).parse(token));
    }
}
