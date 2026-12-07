package com.gzus.wandering_campus.service;

import com.gzus.wandering_campus.dto.ImageResponse;
import com.gzus.wandering_campus.entity.Image;
import com.gzus.wandering_campus.exception.FileTooLargeException;
import com.gzus.wandering_campus.exception.ImageNotFoundException;
import com.gzus.wandering_campus.repository.ImageRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Locale;

/**
 * 图片上传与文件读取业务：校验顺序为文件非空 → 大小上限 → 魔数识别 → 名称校验 → 落盘 → 入库。
 * 预览/下载的字节读取与下载文件名规则（补扩展名、RFC 5987 编码）也由本服务提供。
 */
@Service
public class ImageUploadService {

    /** 业务层强制的大小上限：5 MiB（multipart 6MB 兜底之上抛 413）。 */
    public static final int MAX_SIZE_BYTES = 5 * 1024 * 1024;

    /** 魔数识别所需读取的文件头字节数。 */
    private static final int HEADER_LENGTH = 12;

    private final ImageRepository imageRepository;
    private final ImageStorageService storageService;
    private final ImageTypeDetector typeDetector;

    public ImageUploadService(ImageRepository imageRepository, ImageStorageService storageService,
                              ImageTypeDetector typeDetector) {
        this.imageRepository = imageRepository;
        this.storageService = storageService;
        this.typeDetector = typeDetector;
    }

    /**
     * 上传图片：文件为空抛 400，超过 5 MiB 抛 FileTooLargeException（413），
     * 魔数不是 PNG/JPEG/WebP 抛 UnsupportedImageTypeException（415），
     * 名称非法抛 InvalidImageNameException（400）；提供的名称留空时回退原文件名。
     */
    @Transactional
    public ImageResponse upload(Long accountId, MultipartFile file, String name) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("请选择要上传的图片文件");
        }
        if (file.getSize() > MAX_SIZE_BYTES) {
            throw new FileTooLargeException();
        }
        String mime = typeDetector.detect(readHeader(file));
        String finalName = ImageNameValidator.validate(resolveName(file, name));
        String storedName = storageService.store(openStream(file), mime);
        Image image = new Image();
        image.setAccountId(accountId);
        image.setName(finalName);
        image.setSize((int) file.getSize());
        image.setType(mime);
        image.setStoredName(storedName);
        return ImageResponse.from(imageRepository.save(image));
    }

    /** 按 id 查询当前用户的图片信息，与上传响应同结构；不存在或不属于该用户返回 404。 */
    @Transactional(readOnly = true)
    public ImageResponse getInfo(Long id, Long accountId) {
        return ImageResponse.from(getOwnedImage(id, accountId));
    }

    /** 按 id + 用户精确查询图片实体，查不到（不存在或他人图片）抛 ImageNotFoundException。 */
    @Transactional(readOnly = true)
    public Image getOwnedImage(Long id, Long accountId) {
        return imageRepository.findByIdAndAccountId(id, accountId)
                .orElseThrow(ImageNotFoundException::new);
    }

    /** 读取图片文件字节；文件已丢失视为图片不存在（抛 ImageNotFoundException）。 */
    public byte[] readBytes(Image image) {
        try {
            return Files.readAllBytes(storageService.read(image.getStoredName()));
        } catch (IOException e) {
            throw new UncheckedIOException("图片文件读取失败", e);
        }
    }

    /** 下载文件名：name 未包含类型对应扩展名时补全，已包含则原样返回。 */
    public String downloadName(Image image) {
        String extension = ImageTypeDetector.extensionOf(image.getType());
        if (extension.isEmpty()
                || image.getName().toLowerCase(Locale.ROOT).endsWith(extension.toLowerCase(Locale.ROOT))) {
            return image.getName();
        }
        return image.getName() + extension;
    }

    /** 下载响应的 Content-Disposition 头值：非 ASCII 文件名按 RFC 5987 编码并附 ASCII 回退名。 */
    public String contentDisposition(Image image) {
        String fileName = downloadName(image);
        String encoded = URLEncoder.encode(fileName, StandardCharsets.UTF_8).replace("+", "%20");
        String fallback = isPrintableAscii(fileName)
                ? escape(fileName)
                : "download" + ImageTypeDetector.extensionOf(image.getType());
        return "attachment; filename=\"" + fallback + "\"; filename*=UTF-8''" + encoded;
    }

    /** 名称留空（null 或纯空白）时回退原文件名。 */
    private static String resolveName(MultipartFile file, String name) {
        return name == null || name.isBlank() ? file.getOriginalFilename() : name;
    }

    /** 只读文件头 12 字节做魔数识别，不把整份文件读入内存。 */
    private static byte[] readHeader(MultipartFile file) {
        try (InputStream in = file.getInputStream()) {
            return in.readNBytes(HEADER_LENGTH);
        } catch (IOException e) {
            throw new UncheckedIOException("读取上传文件失败", e);
        }
    }

    private static InputStream openStream(MultipartFile file) {
        try {
            return file.getInputStream();
        } catch (IOException e) {
            throw new UncheckedIOException("读取上传文件失败", e);
        }
    }

    private static boolean isPrintableAscii(String fileName) {
        for (int i = 0; i < fileName.length(); i++) {
            char c = fileName.charAt(i);
            if (c <= 0x20 || c > 0x7E) {
                return false;
            }
        }
        return true;
    }

    private static String escape(String fileName) {
        return fileName.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
