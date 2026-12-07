package com.gzus.wandering_campus.service;

import com.gzus.wandering_campus.dto.ImagePageResponse;
import com.gzus.wandering_campus.dto.ImageResponse;
import com.gzus.wandering_campus.entity.Image;
import com.gzus.wandering_campus.exception.ImageNotFoundException;
import com.gzus.wandering_campus.exception.InvalidImageNameException;
import com.gzus.wandering_campus.repository.ImageRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** 图片查询与更名服务测试：分页参数换算、非法参数、更名只改 name、归属隔离。 */
@ExtendWith(MockitoExtension.class)
class ImageQueryServiceTest {

    private static final Instant UPLOAD_TIME = Instant.parse("2026-11-01T08:00:00Z");

    @Mock
    private ImageRepository imageRepository;

    @InjectMocks
    private ImageQueryService imageQueryService;

    private static Image newImage() {
        Image image = new Image();
        image.setId(5L);
        image.setAccountId(1L);
        image.setName("旧名称");
        image.setSize(2048);
        image.setType("image/png");
        image.setStoredName("uuid-5.png");
        image.setUploadTime(UPLOAD_TIME);
        return image;
    }

    @Test
    void listConvertsOneBasedPageToZeroBased() {
        Page<Image> result = new PageImpl<>(List.of(newImage()), PageRequest.of(0, 10), 21);
        when(imageRepository.findByAccountIdOrderByUploadTimeDescIdDesc(eq(1L), any(Pageable.class)))
                .thenReturn(result);

        ImagePageResponse response = imageQueryService.list(1L, 1, 10);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(imageRepository).findByAccountIdOrderByUploadTimeDescIdDesc(eq(1L), captor.capture());
        assertEquals(0, captor.getValue().getPageNumber());
        assertEquals(10, captor.getValue().getPageSize());
        assertEquals(1, response.getCurrentPage());
        assertEquals(10, response.getSize());
        assertEquals(21, response.getTotalElements());
        assertEquals(3, response.getTotalPages());
        assertEquals(1, response.getContent().size());
        assertEquals("旧名称", response.getContent().get(0).name());
        assertEquals("image/png", response.getContent().get(0).type());
    }

    @Test
    void listRejectsNonPositivePage() {
        assertThrows(IllegalArgumentException.class, () -> imageQueryService.list(1L, 0, 10));
        assertThrows(IllegalArgumentException.class, () -> imageQueryService.list(1L, -1, 10));
        verifyNoInteractions(imageRepository);
    }

    @Test
    void listRejectsSizeOutOfRange() {
        assertThrows(IllegalArgumentException.class, () -> imageQueryService.list(1L, 1, 0));
        assertThrows(IllegalArgumentException.class, () -> imageQueryService.list(1L, 1, 51));
        verifyNoInteractions(imageRepository);
    }

    @Test
    void renameUpdatesOnlyName() {
        Image image = newImage();
        when(imageRepository.findByIdAndAccountId(5L, 1L)).thenReturn(Optional.of(image));

        ImageResponse response = imageQueryService.rename(5L, 1L, "  新名称  ");

        assertEquals(5L, response.id());
        assertEquals("新名称", response.name());
        assertEquals(2048, response.size());
        assertEquals("image/png", response.type());
        assertEquals(UPLOAD_TIME.toString(), response.uploadTime());
        assertEquals("uuid-5.png", image.getStoredName());
    }

    @Test
    void renameRejectsInvalidName() {
        Image image = newImage();
        when(imageRepository.findByIdAndAccountId(5L, 1L)).thenReturn(Optional.of(image));

        assertThrows(InvalidImageNameException.class, () -> imageQueryService.rename(5L, 1L, "a/b"));

        assertEquals("旧名称", image.getName());
    }

    @Test
    void renameThrowsWhenImageMissingOrNotOwned() {
        when(imageRepository.findByIdAndAccountId(9L, 1L)).thenReturn(Optional.empty());

        assertThrows(ImageNotFoundException.class, () -> imageQueryService.rename(9L, 1L, "新名称"));
    }
}
