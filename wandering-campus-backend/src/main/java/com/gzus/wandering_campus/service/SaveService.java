package com.gzus.wandering_campus.service;

import com.gzus.wandering_campus.dto.SaveSlotResponse;
import com.gzus.wandering_campus.entity.Chapter;
import com.gzus.wandering_campus.entity.SaveSlot;
import com.gzus.wandering_campus.entity.StoryNode;
import com.gzus.wandering_campus.exception.ResourceNotFoundException;
import com.gzus.wandering_campus.repository.ChapterRepository;
import com.gzus.wandering_campus.repository.SaveSlotRepository;
import com.gzus.wandering_campus.repository.StoryNodeRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 存档服务：列出、存盘、读档、删除，全部限定在当前账号自己的存档范围内。 */
@Service
public class SaveService {

    private final SaveSlotRepository saveSlotRepository;
    private final ChapterRepository chapterRepository;
    private final StoryNodeRepository nodeRepository;

    public SaveService(
            SaveSlotRepository saveSlotRepository,
            ChapterRepository chapterRepository,
            StoryNodeRepository nodeRepository) {
        this.saveSlotRepository = saveSlotRepository;
        this.chapterRepository = chapterRepository;
        this.nodeRepository = nodeRepository;
    }

    @Transactional(readOnly = true)
    public List<SaveSlotResponse> list(Long accountId) {
        return saveSlotRepository.findByAccountIdOrderByCreatedAtDesc(accountId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public SaveSlotResponse create(Long accountId, Long chapterId, Long nodeId, String label) {
        Chapter chapter =
                chapterRepository.findById(chapterId).orElseThrow(ResourceNotFoundException::new);
        StoryNode node = nodeRepository.findById(nodeId).orElseThrow(ResourceNotFoundException::new);
        String finalLabel =
                (label == null || label.isBlank()) ? node.getTitle() + " · 手动存档" : label;
        SaveSlot slot = saveSlotRepository.save(new SaveSlot(accountId, chapterId, nodeId, finalLabel));
        return SaveSlotResponse.from(slot, chapter.getTitle(), node.getTitle());
    }

    @Transactional(readOnly = true)
    public SaveSlotResponse get(Long accountId, Long id) {
        SaveSlot slot =
                saveSlotRepository
                        .findByIdAndAccountId(id, accountId)
                        .orElseThrow(ResourceNotFoundException::new);
        return toResponse(slot);
    }

    @Transactional
    public void delete(Long accountId, Long id) {
        SaveSlot slot =
                saveSlotRepository
                        .findByIdAndAccountId(id, accountId)
                        .orElseThrow(ResourceNotFoundException::new);
        saveSlotRepository.delete(slot);
    }

    private SaveSlotResponse toResponse(SaveSlot slot) {
        String chapterTitle =
                chapterRepository.findById(slot.getChapterId()).map(Chapter::getTitle).orElse("未知章节");
        String nodeTitle =
                nodeRepository.findById(slot.getNodeId()).map(StoryNode::getTitle).orElse("未知节点");
        return SaveSlotResponse.from(slot, chapterTitle, nodeTitle);
    }
}
