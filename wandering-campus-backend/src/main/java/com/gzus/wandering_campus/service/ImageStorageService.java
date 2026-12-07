package com.gzus.wandering_campus.service;

import com.gzus.wandering_campus.config.ImageStorageProperties;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

/**
 * 图片文件存储服务：以 UUID + 按 MIME 推断的扩展名落盘，
 * 用户输入不参与落盘路径（杜绝路径穿越）；保存后按存储名读回。
 */
@Service
public class ImageStorageService {

    private final Path storageDir;

    public ImageStorageService(ImageStorageProperties properties) {
        this.storageDir = Path.of(properties.getDir()).toAbsolutePath().normalize();
    }

    /** 保存图片字节，返回存储名（UUID + 扩展名）。 */
    public String store(InputStream content, String mime) {
        String storedName = UUID.randomUUID() + ImageTypeDetector.extensionOf(mime);
        try {
            Files.createDirectories(storageDir);
            try (content) {
                Files.copy(content, storageDir.resolve(storedName), StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("图片文件保存失败", e);
        }
        return storedName;
    }

    /** 按存储名读取文件路径；文件已丢失视为图片不存在。 */
    public Path read(String storedName) {
        Path path = storageDir.resolve(storedName).normalize();
        if (!path.startsWith(storageDir) || !Files.exists(path)) {
            throw new com.gzus.wandering_campus.exception.ImageNotFoundException();
        }
        return path;
    }
}
