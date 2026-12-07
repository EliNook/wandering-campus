package com.gzus.wandering_campus.config;

import com.gzus.wandering_campus.entity.Chapter;
import com.gzus.wandering_campus.entity.Clue;
import com.gzus.wandering_campus.repository.ChapterRepository;
import com.gzus.wandering_campus.repository.ClueRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 启动时播种线索定义（幂等）。线索不再自动绑定到节点：
 * 玩家需在场景中点击对应物件探索获得（物件配置见 StorySeeder 的 sceneObjects）。
 * 必须在 StorySeeder 之后运行，所以标注 @Order(2)。
 */
@Component
@Order(2)
public class ClueSeeder implements CommandLineRunner {

    private final ChapterRepository chapterRepository;
    private final ClueRepository clueRepository;

    public ClueSeeder(ChapterRepository chapterRepository, ClueRepository clueRepository) {
        this.chapterRepository = chapterRepository;
        this.clueRepository = clueRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        seedChapter1();
        seedChapter2();
    }

    private void seedChapter1() {
        Chapter chapter = chapterRepository.findByCode("chapter-1").orElse(null);
        if (chapter == null) {
            return;
        }

        Clue lamp =
                ensureClue(
                        "clue-lamp",
                        "亮着的台灯",
                        "闭馆后阅览室里唯一亮着的台灯，旁边放着一杯还冒热气的茶——说明有人刚离开，而且没走远。灯罩底部刻着一个浅浅的数字「3」。你凑近了才发现，灯罩内侧还用几乎看不见的笔迹刻着一行小字：「守住它，下一个就不用怕黑了。」",
                        chapter.getId(),
                        1);
        Clue signature =
                ensureClue(
                        "clue-signature",
                        "同笔迹的签名",
                        "登记册上每一页都是同一个名字，笔迹分毫不差，连最后一笔的弧度都一模一样。可你仔细辨认会发现：三年前的纸页和今天的纸页，用的墨水根本不是同一种——字却写得像同一个人。最后一页的日期是 7 号，「晚」字的最后一笔弯弯地拖出去，像个数字 7。",
                        chapter.getId(),
                        2);
        Clue elevator =
                ensureClue(
                        "clue-elevator",
                        "没有反应的电梯",
                        "你按下一楼的按钮，电梯毫无反应；身后走廊的灯忽然闪了两下，像是什么东西在回应你。电梯面板上只有 4 楼的按钮亮着，其他楼层一片漆黑。面板内侧贴着一张褪色的标签，写着：「4 楼 · 守夜人专用」。",
                        chapter.getId(),
                        3);
        Clue photo =
                ensureClue(
                        "clue-photo",
                        "褪色的旧照片",
                        "照片里的女生坐在这张桌前笑，身后就是那盏台灯；背面写着「林晚，四楼阅览室，2021 级」——可照片里那张脸的眼睛，被人用指甲仔细刮掉了。背面角落还有一行铅笔小字：学号末尾 1，字下面又被涂掉、再描上了一句：「下一任，看你了。」",
                        chapter.getId(),
                        4);
        Clue notebook =
                ensureClue(
                        "clue-notebook",
                        "林晚的笔记本",
                        "她的日记，最后一页停在三年前的今天：「如果有人看到这本本子，请让灯一直亮着。我在黑暗里待得太久了。」页脚写着「这是我守在这里的第 9 夜」，下面画了五个小圆圈，依次标注：灯、名、梯、照、本。本子的夹层里还夹着一张更旧的纸，笔迹完全不同，写着：「我守了九百一十二夜。现在轮到你了。别怕，灯亮着，就不黑。」",
                        chapter.getId(),
                        5);

        // 提示：以上 5 条线索由玩家在场景中探索物件获得，配置见 StorySeeder.sceneObjects。
    }

    private void seedChapter2() {
        Chapter chapter = chapterRepository.findByCode("chapter-2").orElse(null);
        if (chapter == null) {
            return;
        }

        // 第二章：4 条线索共同推理出矿石名「萤石」(CaF₂)，关键词谜题用。
        ensureClue(
                "clue-periodic",
                "圈出的元素周期表",
                "实验室墙上的元素周期表，「F 氟」和「Ca 钙」被铅笔圈了出来，旁边批注：「萤石的主要成分」。——氟化钙，CaF₂。圈痕旁边还有一行被反复擦掉又描上的小字：「七次了，还是不够亮。要活的。」",
                chapter.getId(),
                1);
        ensureClue(
                "clue-c2-notebook",
                "实验记录本",
                "泛黄的记录本最后一页：『第 7 次，光只亮了三秒就灭了。老师说：矿石自己的光不够，要在完全黑暗里，借一点活人的光，它才会一直亮。』——这种矿石在黑暗中会发光，但光不够久。",
                chapter.getId(),
                2);
        ensureClue(
                "clue-c2-photo",
                "旧照片背面的萤火虫",
                "墙角照片里是个举着矿石的女生，背面画了一只萤火虫，写着：『像它一样，在夜里发光。』——指向『萤』字。照片背面还有一行更小的字：『萤火虫的光只有七天，可它从不吝啬。』",
                chapter.getId(),
                3);
        ensureClue(
                "clue-label",
                "被刮花的试剂标签",
                "试剂架上一个瓶子的标签被刮花了，只剩化学式「CaF₂」还清晰。——CaF₂ 即氟化钙，俗称萤石。瓶子是空的，瓶底凝着一层薄薄的灰白色粉末，不像矿物残留，倒像是什么东西烧尽后的灰。",
                chapter.getId(),
                4);

        // 配置见 StorySeederCh2.configureSceneObjects。
    }

    private Clue ensureClue(
            String code, String title, String description, Long chapterId, int orderIndex) {
        return clueRepository
                .findByCode(code)
                .map(
                        existing -> {
                            // 已存在则更新内容，方便改剧本后重启即生效
                            existing.setTitle(title);
                            existing.setDescription(description);
                            existing.setOrderIndex(orderIndex);
                            return clueRepository.save(existing);
                        })
                .orElseGet(
                        () -> clueRepository.save(new Clue(code, title, description, chapterId, orderIndex)));
    }
}
