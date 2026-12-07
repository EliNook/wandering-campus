package com.gzus.wandering_campus.service;

import com.gzus.wandering_campus.dto.ClueResponse;
import com.gzus.wandering_campus.entity.AccountClue;
import com.gzus.wandering_campus.entity.Clue;
import com.gzus.wandering_campus.exception.ResourceNotFoundException;
import com.gzus.wandering_campus.repository.AccountClueRepository;
import com.gzus.wandering_campus.repository.ClueRepository;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 线索服务：列出当前账号的线索册、收集某条线索。 */
@Service
public class ClueService {

    private final ClueRepository clueRepository;
    private final AccountClueRepository accountClueRepository;

    public ClueService(ClueRepository clueRepository, AccountClueRepository accountClueRepository) {
        this.clueRepository = clueRepository;
        this.accountClueRepository = accountClueRepository;
    }

    /** 返回全部线索定义，并标出当前账号已收集的。 */
    @Transactional(readOnly = true)
    public List<ClueResponse> listForAccount(Long accountId) {
        Set<Long> collected =
                accountClueRepository.findByAccountId(accountId).stream()
                        .map(AccountClue::getClueId)
                        .collect(Collectors.toSet());
        return clueRepository.findAllByOrderByOrderIndexAsc().stream()
                .map(clue -> ClueResponse.from(clue, collected.contains(clue.getId())))
                .toList();
    }

    /** 只返回指定章节的线索，并标出当前账号已收集的。供多章节下的线索册 / 提示进度隔离。 */
    @Transactional(readOnly = true)
    public List<ClueResponse> listForChapter(Long accountId, Long chapterId) {
        Set<Long> collected =
                accountClueRepository.findByAccountId(accountId).stream()
                        .map(AccountClue::getClueId)
                        .collect(Collectors.toSet());
        return clueRepository.findByChapterIdOrderByOrderIndexAsc(chapterId).stream()
                .map(clue -> ClueResponse.from(clue, collected.contains(clue.getId())))
                .toList();
    }

    /** 当前账号在指定章节里已收集的线索数（结局评级、提示等级按章节隔离用）。 */
    @Transactional(readOnly = true)
    public int countCollectedByChapter(Long accountId, Long chapterId) {
        Set<Long> collected =
                accountClueRepository.findByAccountId(accountId).stream()
                        .map(AccountClue::getClueId)
                        .collect(Collectors.toSet());
        return (int)
                clueRepository.findByChapterIdOrderByOrderIndexAsc(chapterId).stream()
                        .filter(clue -> collected.contains(clue.getId()))
                        .count();
    }

    /**
     * 若该账号尚未收集此线索，则写入收集记录并返回这条线索（表示「新获得」）。
     * 已收集或线索不存在时返回 empty，保证幂等。
     */
    @Transactional
    public Optional<Clue> collectIfAbsent(Long accountId, Long clueId) {
        if (accountClueRepository.existsByAccountIdAndClueId(accountId, clueId)) {
            return Optional.empty();
        }
        Clue clue = clueRepository.findById(clueId).orElse(null);
        if (clue == null) {
            return Optional.empty();
        }
        try {
            accountClueRepository.save(new AccountClue(accountId, clueId));
        } catch (DataIntegrityViolationException ignored) {
            // 并发或重复插入：唯一约束兜底，视为已收集
            return Optional.empty();
        }
        return Optional.of(clue);
    }

    /** 手动收集（幂等），返回带 collected=true 的线索。 */
    @Transactional
    public ClueResponse collect(Long accountId, Long clueId) {
        Clue clue = clueRepository.findById(clueId).orElseThrow(ResourceNotFoundException::new);
        collectIfAbsent(accountId, clueId);
        return ClueResponse.from(clue, true);
    }
}
