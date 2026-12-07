package com.gzus.wandering_campus.service;

import com.gzus.wandering_campus.dto.ImagePageResponse;
import com.gzus.wandering_campus.dto.ImageResponse;
import com.gzus.wandering_campus.entity.Image;
import com.gzus.wandering_campus.exception.ImageNotFoundException;
import com.gzus.wandering_campus.repository.ImageRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 图片查询与更名服务（任务 B：列表与更名）。
 * 分页参数为前端语义的 1 起页码，在此换算为 Spring Data 的 0 起页码；
 * 更名按 id + 用户查询后只改 name，stored_name 与 upload_time 保持不变。
 */
@Service
public class ImageQueryService {

    /** 页码下限（1 起）。 */
    public static final int MIN_PAGE = 1;
    /** 每页数量下限。 */
    public static final int MIN_SIZE = 1;
    /** 每页数量上限。 */
    public static final int MAX_SIZE = 50;

    private final ImageRepository imageRepository;

    public ImageQueryService(ImageRepository imageRepository) {
        this.imageRepository = imageRepository;
    }

    /** 当前用户的图片分页列表；page 须为正整数、size 须为 1–50，违规抛 IllegalArgumentException（→400）。 */
    public ImagePageResponse list(Long accountId, int page, int size) {
        if (page < MIN_PAGE) {
            throw new IllegalArgumentException("page 须为正整数");
        }
        if (size < MIN_SIZE || size > MAX_SIZE) {
            throw new IllegalArgumentException("size 须为 1–50 的整数");
        }
        Page<Image> result = imageRepository.findByAccountIdOrderByUploadTimeDescIdDesc(
                accountId, PageRequest.of(page - 1, size));
        return ImagePageResponse.from(result, page, size);
    }

    /** 更名：先按 id + 用户查询（不存在或不属于当前用户→404），再校验名称（违规→400），只改 name。 */
    @Transactional
    public ImageResponse rename(Long id, Long accountId, String rawName) {
        Image image = imageRepository.findByIdAndAccountId(id, accountId)
                .orElseThrow(ImageNotFoundException::new);
        image.setName(ImageNameValidator.validate(rawName));
        return ImageResponse.from(image);
    }
}
