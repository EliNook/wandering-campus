package com.gzus.wandering_campus;

import com.gzus.wandering_campus.service.IdentifierValidator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * identifier 校验规则边界值测试（api.md：邮箱含 @，用户名 2–32 字符不含空格）。
 */
class IdentifierValidatorTest {

    @Test
    void 含at的合法邮箱应识别为邮箱() {
        assertTrue(IdentifierValidator.isEmail("user@example.com"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"a@b", "user@@example.com", "user example@test.com", "user@", "@example.com"})
    void 非法邮箱不应识别为邮箱(String identifier) {
        assertFalse(IdentifierValidator.isEmail(identifier));
    }

    @Test
    void 合法用户名应通过校验() {
        assertTrue(IdentifierValidator.isValidUsername("alice"));
        assertTrue(IdentifierValidator.isValidUsername("ab"));           // 下边界：2 字符
        assertTrue(IdentifierValidator.isValidUsername("a".repeat(32))); // 上边界：32 字符
    }

    @ParameterizedTest
    @ValueSource(strings = {"a", "a b", "a　b", "", "   "})
    void 非法用户名不应通过校验(String username) {
        assertFalse(IdentifierValidator.isValidUsername(username)); // 1 字符 / 含空格 / 全角空格 / 空
    }
}
