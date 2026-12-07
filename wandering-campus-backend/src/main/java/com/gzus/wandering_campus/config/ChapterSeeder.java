package com.gzus.wandering_campus.config;

import com.gzus.wandering_campus.entity.Chapter;
import com.gzus.wandering_campus.repository.ChapterRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 启动时确保章节行存在（幂等）。章节是剧本与线索的根，必须最先就位，
 * 所以标注 @Order(0)，先于 StorySeeder(1) / ClueSeeder(2)。
 * 以前 chapter-1 是手动插进数据库的，这里把它和第二章一起纳入代码管理：
 * 已存在则刷新标题/简介/顺序，不存在才插入。
 */
@Component
@Order(0)
public class ChapterSeeder implements CommandLineRunner {

    private final ChapterRepository chapterRepository;

    public ChapterSeeder(ChapterRepository chapterRepository) {
        this.chapterRepository = chapterRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        ensureChapter(
                "chapter-1",
                "旧图书馆 · 四楼",
                "闭馆后，电梯把你送到了从没按过的四楼。一盏灯还亮着，有人在等你替她守到天亮。",
                1);
        ensureChapter(
                "chapter-2",
                "旧实验楼 · 三层",
                "封了三年的实验楼，深夜三楼的灯又亮了。那里有个一直没做完的实验，和一个等了三年的名字。",
                2);
    }

    private void ensureChapter(String code, String title, String summary, int orderIndex) {
        chapterRepository
                .findByCode(code)
                .ifPresentOrElse(
                        existing -> {
                            existing.setTitle(title);
                            existing.setSummary(summary);
                            existing.setOrderIndex(orderIndex);
                            chapterRepository.save(existing);
                        },
                        () -> chapterRepository.save(new Chapter(code, title, summary, orderIndex)));
    }
}
