package com.gzus.wandering_campus.service;

import com.gzus.wandering_campus.exception.UnsupportedImageTypeException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** 类型魔数识别测试：三种图片头识别正确，非法数据拒绝。 */
class ImageTypeDetectorTest {

    private final ImageTypeDetector detector = new ImageTypeDetector();

    @Test
    void detectsPng() {
        byte[] png = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0};
        assertEquals("image/png", detector.detect(png));
    }

    @Test
    void detectsJpeg() {
        byte[] jpeg = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0, 0, 0, 0, 0, 0, 0};
        assertEquals("image/jpeg", detector.detect(jpeg));
    }

    @Test
    void detectsWebp() {
        byte[] webp = {'R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'E', 'B', 'P'};
        assertEquals("image/webp", detector.detect(webp));
    }

    @Test
    void rejectsGifData() {
        byte[] gif = {'G', 'I', 'F', '8', '9', 'a', 0, 0, 0, 0, 0, 0};
        assertThrows(UnsupportedImageTypeException.class, () -> detector.detect(gif));
    }

    @Test
    void rejectsPlainText() {
        byte[] text = "hello world!!".getBytes();
        assertThrows(UnsupportedImageTypeException.class, () -> detector.detect(text));
    }

    @Test
    void rejectsTooShortHeader() {
        assertThrows(UnsupportedImageTypeException.class, () -> detector.detect(new byte[4]));
        assertThrows(UnsupportedImageTypeException.class, () -> detector.detect(null));
    }

    @Test
    void extensionMapping() {
        assertEquals(".png", ImageTypeDetector.extensionOf("image/png"));
        assertEquals(".jpg", ImageTypeDetector.extensionOf("image/jpeg"));
        assertEquals(".webp", ImageTypeDetector.extensionOf("image/webp"));
    }
}
