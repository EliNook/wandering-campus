package com.gzus.wandering_campus.web;

import com.gzus.wandering_campus.dto.ImageResponse;
import com.gzus.wandering_campus.entity.Account;
import com.gzus.wandering_campus.entity.Image;
import com.gzus.wandering_campus.service.ImageUploadService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 图片接口（api.md「图库图片管理/图片预览资源」模块）：上传、信息查询、内联预览与附件下载。
 */
@RestController
@RequestMapping("/api/images")
public class ImageController {

    private final ImageUploadService imageUploadService;

    public ImageController(ImageUploadService imageUploadService) {
        this.imageUploadService = imageUploadService;
    }

    /** 上传图片：file 必填，name 选填（留空用原文件名），成功返回 201。 */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ImageResponse> upload(@AuthenticationPrincipal Account user,
            @RequestParam(value = "file", required = false) MultipartFile file,
            @RequestParam(value = "name", required = false) String name) {
        ImageResponse response = imageUploadService.upload(user.getId(), file, name);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /** 图片信息：与上传响应同结构；不存在或不属于当前用户返回 404。 */
    @GetMapping("/{id}")
    public ImageResponse info(@AuthenticationPrincipal Account user, @PathVariable Long id) {
        return imageUploadService.getInfo(id, user.getId());
    }

    /** 内联预览图片字节，Content-Type 为图片实际类型。 */
    @GetMapping("/{id}/preview")
    public ResponseEntity<byte[]> preview(@AuthenticationPrincipal Account user, @PathVariable Long id) {
        Image image = imageUploadService.getOwnedImage(id, user.getId());
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(image.getType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline")
                .body(imageUploadService.readBytes(image));
    }

    /** 附件下载：文件名补全扩展名，非 ASCII 按 RFC 5987 编码；不存在或他人图片返回 404。 */
    @GetMapping("/{id}/download")
    public ResponseEntity<byte[]> download(@AuthenticationPrincipal Account user, @PathVariable Long id) {
        Image image = imageUploadService.getOwnedImage(id, user.getId());
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(image.getType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, imageUploadService.contentDisposition(image))
                .body(imageUploadService.readBytes(image));
    }
}
