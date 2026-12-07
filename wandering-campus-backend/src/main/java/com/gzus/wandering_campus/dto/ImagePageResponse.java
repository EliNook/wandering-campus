package com.gzus.wandering_campus.dto;

import com.gzus.wandering_campus.entity.Image;
import lombok.Getter;
import org.springframework.data.domain.Page;

import java.util.List;

/**
 * 图片分页列表响应（对应 api.md：content、totalElements、totalPages、currentPage、size）。
 * currentPage 为前端语义的页码（1 起），与 Spring Data 的 0 起页码区分。
 */
@Getter
public class ImagePageResponse {

    /** 当前页图片列表。 */
    private final List<ImageResponse> content;

    /** 总条数。 */
    private final long totalElements;

    /** 总页数。 */
    private final int totalPages;

    /** 当前页码（1 起，即请求的 page 值）。 */
    private final int currentPage;

    /** 每页数量。 */
    private final int size;

    public ImagePageResponse(List<ImageResponse> content, long totalElements,
                             int totalPages, int currentPage, int size) {
        this.content = content;
        this.totalElements = totalElements;
        this.totalPages = totalPages;
        this.currentPage = currentPage;
        this.size = size;
    }

    /** 从 Spring Data 分页结果转换；page 为前端语义的页码（1 起）。 */
    public static ImagePageResponse from(Page<Image> data, int page, int size) {
        List<ImageResponse> content = data.getContent().stream()
                .map(ImageResponse::from)
                .toList();
        return new ImagePageResponse(content, data.getTotalElements(),
                data.getTotalPages(), page, size);
    }
}
