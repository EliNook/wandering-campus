package com.gzus.wandering_campus.service;

import com.gzus.wandering_campus.config.ImageStorageProperties;
import com.gzus.wandering_campus.exception.ImageNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 存储服务测试：存取往返一致、扩展名映射、目录隔离。 */
class ImageStorageServiceTest {

    @TempDir
    Path tempDir;

    private ImageStorageService newService() {
        ImageStorageProperties properties = new ImageStorageProperties();
        properties.setDir(tempDir.toString());
        return new ImageStorageService(properties);
    }

    @Test
    void storeAndReadRoundTrip() throws Exception {
        ImageStorageService service = newService();
        byte[] content = {(byte) 0x89, 0x50, 0x4E, 0x47, 1, 2, 3, 4};

        String storedName = service.store(new ByteArrayInputStream(content), "image/png");

        assertTrue(storedName.endsWith(".png"));
        Path path = service.read(storedName);
        assertArrayEquals(content, Files.readAllBytes(path));
        assertTrue(path.startsWith(tempDir.toAbsolutePath()));
    }

    @Test
    void jpegExtensionMapped() {
        String storedName = newService().store(new ByteArrayInputStream(new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0, 0, 0, 0, 0, 0, 0, 0, 0}), "image/jpeg");
        assertTrue(storedName.endsWith(".jpg"));
    }

    @Test
    void readMissingFileThrowsNotFound() {
        assertThrows(ImageNotFoundException.class, () -> newService().read("no-such-file.png"));
    }

    @Test
    void readRejectsPathTraversal() {
        assertThrows(ImageNotFoundException.class, () -> newService().read("../secret.txt"));
    }
}
