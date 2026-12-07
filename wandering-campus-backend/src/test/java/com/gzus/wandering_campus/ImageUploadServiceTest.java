package com.gzus.wandering_campus.service;

import com.gzus.wandering_campus.config.ImageStorageProperties;
import com.gzus.wandering_campus.dto.ImageResponse;
import com.gzus.wandering_campus.entity.Image;
import com.gzus.wandering_campus.exception.FileTooLargeException;
import com.gzus.wandering_campus.exception.ImageNotFoundException;
import com.gzus.wandering_campus.exception.InvalidImageNameException;
import com.gzus.wandering_campus.exception.UnsupportedImageTypeException;
import com.gzus.wandering_campus.repository.ImageRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 上传服务测试：校验顺序（非空 → 5 MiB → 魔数 → 名称）、落盘入库、
 * 归属隔离查询与下载文件名规则（补扩展名、RFC 5987 编码）。
 * ImageRepository 用 Mockito 打桩，存储服务用 @TempDir 构造真实实例。
 */
class ImageUploadServiceTest {

    private static final byte[] PNG_HEADER =
            {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0};
    private static final Long ACCOUNT_ID = 7L;

    @TempDir
    Path tempDir;

    private ImageRepository imageRepository;
    private ImageUploadService service;

    @BeforeEach
    void setUp() {
        imageRepository = mock(ImageRepository.class);
        ImageStorageProperties properties = new ImageStorageProperties();
        properties.setDir(tempDir.toString());
        service = new ImageUploadService(imageRepository,
                new ImageStorageService(properties), new ImageTypeDetector());
    }

    /** 模拟入库：填充自增 id 与 @PrePersist 才会生成的上传时间。 */
    private void savedImageReturnsId() {
        when(imageRepository.save(any(Image.class))).thenAnswer(invocation -> {
            Image image = invocation.getArgument(0);
            image.setId(42L);
            image.setUploadTime(Instant.parse("2026-11-09T08:00:00Z"));
            return image;
        });
    }

    private static MockMultipartFile pngFile(String filename, byte[] extra) {
        byte[] content = new byte[PNG_HEADER.length + extra.length];
        System.arraycopy(PNG_HEADER, 0, content, 0, PNG_HEADER.length);
        System.arraycopy(extra, 0, content, PNG_HEADER.length, extra.length);
        return new MockMultipartFile("file", filename, "image/png", content);
    }

    private static Image image(String name, String type) {
        Image image = new Image();
        image.setAccountId(ACCOUNT_ID);
        image.setName(name);
        image.setSize(16);
        image.setType(type);
        image.setStoredName("stored" + ImageTypeDetector.extensionOf(type));
        image.setUploadTime(Instant.parse("2026-11-09T08:00:00Z"));
        return image;
    }

    @Test
    void uploadSuccessWithProvidedName() {
        savedImageReturnsId();
        ImageResponse response = service.upload(ACCOUNT_ID, pngFile("raw.bin", new byte[8]), "我的图片");

        assertEquals(42L, response.id());
        assertEquals("我的图片", response.name());
        assertEquals(PNG_HEADER.length + 8, response.size());
        assertEquals("image/png", response.type());
        assertEquals("2026-11-09T08:00:00Z", response.uploadTime());
    }

    @Test
    void uploadFallsBackToOriginalFilenameWhenNameBlank() {
        savedImageReturnsId();

        ImageResponse withNull = service.upload(ACCOUNT_ID, pngFile("photo.png", new byte[0]), null);
        ImageResponse withBlank = service.upload(ACCOUNT_ID, pngFile("photo.png", new byte[0]), "   ");

        assertEquals("photo.png", withNull.name());
        assertEquals("photo.png", withBlank.name());
    }

    @Test
    void uploadStoresFileAndPersistsEntity() throws Exception {
        savedImageReturnsId();
        MockMultipartFile file = pngFile("photo.png", new byte[]{1, 2, 3, 4});

        service.upload(ACCOUNT_ID, file, null);

        ArgumentCaptor<Image> captor = ArgumentCaptor.forClass(Image.class);
        verify(imageRepository).save(captor.capture());
        Image saved = captor.getValue();
        assertEquals(ACCOUNT_ID, saved.getAccountId());
        assertEquals("photo.png", saved.getName());
        assertEquals(file.getSize(), saved.getSize());
        assertEquals("image/png", saved.getType());
        assertTrue(saved.getStoredName().endsWith(".png"));
        Path stored = tempDir.resolve(saved.getStoredName());
        assertTrue(Files.exists(stored));
        assertArrayEquals(file.getBytes(), Files.readAllBytes(stored));
    }

    @Test
    void uploadRejectsMissingOrEmptyFile() {
        assertThrows(IllegalArgumentException.class, () -> service.upload(ACCOUNT_ID, null, null));
        MockMultipartFile empty = new MockMultipartFile("file", "empty.png", "image/png", new byte[0]);
        assertThrows(IllegalArgumentException.class, () -> service.upload(ACCOUNT_ID, empty, null));
        verifyNoInteractions(imageRepository);
    }

    @Test
    void uploadRejectsFileOver5MiB() {
        byte[] big = new byte[ImageUploadService.MAX_SIZE_BYTES + 1];
        MockMultipartFile file = new MockMultipartFile("file", "big.png", "image/png", big);

        assertThrows(FileTooLargeException.class, () -> service.upload(ACCOUNT_ID, file, null));
        verifyNoInteractions(imageRepository);
    }

    @Test
    void uploadRejectsNonImageMagic() {
        MockMultipartFile file = new MockMultipartFile("file", "note.gif", "image/gif",
                "GIF89a........".getBytes(StandardCharsets.UTF_8));

        assertThrows(UnsupportedImageTypeException.class, () -> service.upload(ACCOUNT_ID, file, null));
        verifyNoInteractions(imageRepository);
    }

    @Test
    void uploadRejectsInvalidName() {
        MockMultipartFile file = pngFile("photo.png", new byte[0]);

        assertThrows(InvalidImageNameException.class, () -> service.upload(ACCOUNT_ID, file, "a/b"));
        verifyNoInteractions(imageRepository);
    }

    @Test
    void infoQueriesByIdAndAccountId() {
        when(imageRepository.findByIdAndAccountId(42L, ACCOUNT_ID))
                .thenReturn(Optional.of(image("photo.png", "image/png")));

        ImageResponse response = service.getInfo(42L, ACCOUNT_ID);

        assertEquals("photo.png", response.name());
        assertEquals("image/png", response.type());
        verify(imageRepository).findByIdAndAccountId(42L, ACCOUNT_ID);
    }

    @Test
    void infoReturnsNotFoundForMissingOrForeignImage() {
        when(imageRepository.findByIdAndAccountId(42L, ACCOUNT_ID)).thenReturn(Optional.empty());

        assertThrows(ImageNotFoundException.class, () -> service.getInfo(42L, ACCOUNT_ID));
        assertThrows(ImageNotFoundException.class, () -> service.getOwnedImage(42L, ACCOUNT_ID));
        verify(imageRepository, times(2)).findByIdAndAccountId(42L, ACCOUNT_ID);
    }

    @Test
    void readBytesReturnsStoredContent() throws Exception {
        byte[] content = {1, 2, 3, 4, 5};
        Files.write(tempDir.resolve("stored.png"), content);

        assertArrayEquals(content, service.readBytes(image("photo.png", "image/png")));
    }

    @Test
    void readBytesThrowsNotFoundWhenFileMissing() {
        assertThrows(ImageNotFoundException.class, () -> service.readBytes(image("photo.png", "image/png")));
    }

    @Test
    void downloadNameAppendsMissingExtension() {
        assertEquals("photo.png", service.downloadName(image("photo", "image/png")));
        assertEquals("photo.jpg", service.downloadName(image("photo", "image/jpeg")));
        assertEquals("photo.webp", service.downloadName(image("photo", "image/webp")));
    }

    @Test
    void downloadNameKeepsExistingExtension() {
        assertEquals("photo.png", service.downloadName(image("photo.png", "image/png")));
        assertEquals("photo.PNG", service.downloadName(image("photo.PNG", "image/png")));
    }

    @Test
    void contentDispositionKeepsAsciiNameAsFallback() {
        String header = service.contentDisposition(image("photo.png", "image/png"));

        assertEquals("attachment; filename=\"photo.png\"; filename*=UTF-8''photo.png", header);
    }

    @Test
    void contentDispositionEncodesNonAsciiName() {
        String header = service.contentDisposition(image("风景.png", "image/png"));

        assertTrue(header.startsWith("attachment;"));
        assertTrue(header.contains("filename=\"download.png\""));
        assertTrue(header.contains("filename*=UTF-8''%E9%A3%8E%E6%99%AF.png"));
    }
}
