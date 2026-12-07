package com.gzus.wandering_campus.dto;

import com.gzus.wandering_campus.entity.Image;

/**
 * 对外公开的图片信息（对应 api.md 的 Image 模型），上传与查询响应共用此结构。
 */
public record ImageResponse(Long id, String name, int size, String type, String uploadTime) {

    public static ImageResponse from(Image image) {
        return new ImageResponse(image.getId(), image.getName(), image.getSize(),
                image.getType(), image.getUploadTime().toString());
    }
}
