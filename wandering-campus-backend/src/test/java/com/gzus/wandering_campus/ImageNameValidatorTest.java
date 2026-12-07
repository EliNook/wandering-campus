package com.gzus.wandering_campus.service;

import com.gzus.wandering_campus.exception.InvalidImageNameException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** 图片名称校验测试：边界长度、斜杠与控制字符。 */
class ImageNameValidatorTest {

    @Test
    void trimsWhitespace() {
        assertEquals("樱花", ImageNameValidator.validate("  樱花  "));
    }

    @Test
    void acceptsMinAndMaxLength() {
        assertEquals("a", ImageNameValidator.validate("a"));
        assertEquals(80, ImageNameValidator.validate("x".repeat(80)).length());
    }

    @Test
    void rejectsEmpty() {
        assertThrows(InvalidImageNameException.class, () -> ImageNameValidator.validate(null));
        assertThrows(InvalidImageNameException.class, () -> ImageNameValidator.validate("   "));
    }

    @Test
    void rejectsTooLong() {
        assertThrows(InvalidImageNameException.class, () -> ImageNameValidator.validate("x".repeat(81)));
    }

    @Test
    void rejectsSlashes() {
        assertThrows(InvalidImageNameException.class, () -> ImageNameValidator.validate("a/b"));
        assertThrows(InvalidImageNameException.class, () -> ImageNameValidator.validate("a\\b"));
    }

    @Test
    void rejectsControlCharacters() {
        assertThrows(InvalidImageNameException.class, () -> ImageNameValidator.validate("a\u0000b"));
        assertThrows(InvalidImageNameException.class, () -> ImageNameValidator.validate("a\nb"));
    }
}
