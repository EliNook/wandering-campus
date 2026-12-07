package com.gzus.wandering_campus.service;

import com.gzus.wandering_campus.exception.UnsupportedImageTypeException;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * 图片类型魔数识别：只看文件头字节，不信任扩展名与客户端 Content-Type。
 * PNG: 89 50 4E 47 0D 0A 1A 0A；JPEG: FF D8 FF；WebP: RIFF....WEBP（前 12 字节）。
 */
@Service
public class ImageTypeDetector {

    private static final byte[] PNG_MAGIC = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};

    /** MIME → 落盘扩展名（下载/预览补全扩展名时也复用此映射）。 */
    private static final Map<String, String> EXTENSIONS = Map.of(
            "image/png", ".png",
            "image/jpeg", ".jpg",
            "image/webp", ".webp");

    /** 按文件头识别 MIME；非 PNG/JPEG/WebP 抛 UnsupportedImageTypeException。 */
    public String detect(byte[] header) {
        if (header == null || header.length < 12) {
            throw new UnsupportedImageTypeException();
        }
        if (startsWith(header, PNG_MAGIC)) {
            return "image/png";
        }
        if ((header[0] & 0xFF) == 0xFF && (header[1] & 0xFF) == 0xD8 && (header[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }
        if (header[0] == 'R' && header[1] == 'I' && header[2] == 'F' && header[3] == 'F'
                && header[8] == 'W' && header[9] == 'E' && header[10] == 'B' && header[11] == 'P') {
            return "image/webp";
        }
        throw new UnsupportedImageTypeException();
    }

    /** MIME 对应的扩展名（带点），未知 MIME 返回空串。 */
    public static String extensionOf(String mime) {
        return EXTENSIONS.getOrDefault(mime, "");
    }

    private static boolean startsWith(byte[] data, byte[] prefix) {
        for (int i = 0; i < prefix.length; i++) {
            if (data[i] != prefix[i]) {
                return false;
            }
        }
        return true;
    }
}
