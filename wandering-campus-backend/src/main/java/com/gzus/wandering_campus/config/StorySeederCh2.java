package com.gzus.wandering_campus.config;

import com.gzus.wandering_campus.entity.Chapter;
import com.gzus.wandering_campus.entity.StoryChoice;
import com.gzus.wandering_campus.entity.StoryNode;
import com.gzus.wandering_campus.repository.ChapterRepository;
import com.gzus.wandering_campus.repository.StoryChoiceRepository;
import com.gzus.wandering_campus.repository.StoryNodeRepository;
import com.gzus.wandering_campus.web.ObjectMapperHolder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 启动时重灌第二章「旧实验楼 · 三层」的剧本。
 * 与 {@link StorySeeder} 同级（@Order 1），各自只清自己章节的节点，互不干扰。
 * 第二章的谜题是「关键词」类型（puzzleType=KEYWORD）：玩家要从 4 条线索推理出矿石名「萤石」，
 * 与第一章的「数字密码」形成机制差异。
 */
@Component
@Order(1)
public class StorySeederCh2 implements CommandLineRunner {

    private final ChapterRepository chapterRepository;
    private final StoryNodeRepository nodeRepository;
    private final StoryChoiceRepository choiceRepository;

    public StorySeederCh2(
            ChapterRepository chapterRepository,
            StoryNodeRepository nodeRepository,
            StoryChoiceRepository choiceRepository) {
        this.chapterRepository = chapterRepository;
        this.nodeRepository = nodeRepository;
        this.choiceRepository = choiceRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        Chapter chapter = chapterRepository.findByCode("chapter-2").orElse(null);
        if (chapter == null) {
            return;
        }
        reseedChapter(chapter.getId());
    }

    /** 清空本章旧节点与相关选项，再写入最新剧本（与 StorySeeder 同套路）。 */
    private void reseedChapter(Long chapterId) {
        List<StoryNode> oldNodes = nodeRepository.findByChapterIdOrderByOrderIndexAsc(chapterId);
        if (!oldNodes.isEmpty()) {
            List<Long> oldIds = oldNodes.stream().map(StoryNode::getId).toList();
            List<StoryChoice> oldChoices = new ArrayList<>();
            oldChoices.addAll(choiceRepository.findByNodeIdIn(oldIds));
            oldChoices.addAll(choiceRepository.findByTargetNodeIdIn(oldIds));
            if (!oldChoices.isEmpty()) {
                choiceRepository.deleteAllInBatch(oldChoices);
            }
            nodeRepository.deleteAllInBatch(oldNodes);
            nodeRepository.flush();
        }

        Map<String, StoryNode> n = new HashMap<>();
        n.put("c2_start", save(chapterId, "c2_start", "三楼走廊",
                "夜巡的手电照到三楼时，你停住了——这层楼封了三年，铁门明明挂着锁，门缝底下却透出一点绿莹莹的光。锁是开着的，像是有人刚刚进去。走廊尽头的实验室门虚掩着，里面传来很轻的、反复的念叨声：「还差一点……就快发光了……」",
                "START", 1));
        n.put("c2_lab", save(chapterId, "c2_lab", "实验室",
                "你推门进去。实验台上摆着一套半完成的装置，烧杯里的液体微微发着光。墙上贴着元素周期表，角落堆着泛黄的实验记录本，试剂架上的瓶子蒙了一层灰。空气里有股淡淡的矿物味，像是什么东西被碾磨过。那个念叨声停了，像是在等你先开口。",
                "NORMAL", 2));
        n.put("c2_desk", save(chapterId, "c2_desk", "实验台",
                "你走近实验台。台面上摊着一张写满字的草稿，最后一行被反复描过：「为什么不亮……为什么不亮……」你伸手想碰那个烧杯，身后忽然响起一个女生的声音，很轻，像隔着一层水：「别碰。它还没找到自己的光。」你回头，身后没有人，只有绿荧荧的光在墙上晃。",
                "NORMAL", 3));
        n.put("c2_corridor", save(chapterId, "c2_corridor", "走廊尽头",
                "你退回走廊。手电往楼梯口一照——下去的路被一堆倒塌的货架堵死了，电梯也没了反应。实验室里的绿光一闪一闪，像在呼吸。你忽然明白：这层楼，今晚只许进，不许出。",
                "NORMAL", 4));

        // c2_puzzle：关键词谜题。答案「萤石」(CaF₂)，由 4 条线索推理得出。
        StoryNode puzzle = new StoryNode(chapterId, "c2_puzzle", "她的问题",
                "绿光里慢慢浮出一个女生的影子，低着头，手里攥着一小块矿石。她没有看你，只是轻声问：「我做了七次实验，每次都失败了。你帮我……告诉我，我找了三年的那种矿石，叫什么名字？说出它的名字，实验就成了。」",
                "NORMAL", 5);
        puzzle.setPuzzlePassword("萤石");
        puzzle.setPuzzleType("KEYWORD");
        puzzle.setPuzzleSuccessNodeId(null); // 下面回填
        puzzle.setPuzzleFailNodeId(null);
        puzzle.setPuzzleHint("两个字的矿石名。它的化学式是 CaF₂，在完全黑暗的地方会发出荧光。");
        puzzle.setPuzzleMaxAttempts(3);
        n.put("c2_puzzle", nodeRepository.save(puzzle));

        n.put("c2_good", save(chapterId, "c2_good", "长明的萤",
                "你说出那两个字。她手里的矿石忽然亮了——不是反射你的手电，是它自己在发光，绿莹莹的，像把一整个夏天的萤火虫都关在了里面。她抬起头，对你笑了一下，很轻：「谢谢你……我终于，可以不用再做第八次了。」绿光漫上来，漫过实验台，漫过走廊。等你再睁眼，天已经亮了，你站在实验楼外，铁门重新锁好。口袋里多了一小块温热的石头，在阳光下不显眼，可你知道，暗处它会一直亮着。你摸了摸口袋——那块石头是温的，比你的体温，还高一点。",
                "ENDING", 6));
        n.put("c2_bad", save(chapterId, "c2_bad", "第七次失败",
                "你说错了。她的影子剧烈地颤抖起来，绿光变成刺眼的白。「不对……不对……」她的声音一重又一重，叠在一起，「七次了，还是不对。」你想后退，脚却钉在地上。实验台上的烧杯开始沸腾，绿光吞没了一切。第二天，有人发现三楼实验室的门开着，台上多了第八次实验的记录——署名是你的名字。",
                "ENDING", 7));
        n.put("c2_flee", save(chapterId, "c2_flee", "走不出去的楼梯",
                "你不想卷进去，转身往楼下跑。可每下一层，楼梯口都贴着同一张泛黄的封条：「旧实验楼 · 三层」。你跑了很久，喘不上气，等你停下来，面前还是那扇透着绿光的门。实验室里，那个声音轻轻说：「你也想做第八次实验吗？」",
                "ENDING", 8));

        // 精神崩溃 / 电量耗尽（手电筒熄灭）触发的坏结局，第二章专用。
        n.put("c2_breakdown", save(chapterId, "c2_breakdown", "崩溃",
                "绿光在你眼里碎成无数跳动的斑点，耳边全是她重复的念叨。你想喊，喉咙却像被攥住。实验台上的矿石忽然变得无比灼热，你抓起来想砸掉它，却发现自己的手正在变透明。第二天清晨，有人在三楼发现了空荡的实验室——和一块自己在发光的、温热的矿石。",
                "ENDING", 9));
        n.put("c2_lampout", save(chapterId, "c2_lampout", "黑暗",
                "手电灭了——不是没电，是它自己暗下去的。整层楼瞬间只剩那点绿荧荧的光，而那光正一点点往你这边挪。黑暗里有什么东西贴近了你耳边，呼出的气冰凉：「把你的光，也给我吧。」你再也没能走下三楼。",
                "ENDING", 10));

        // 回填谜题跳转目标（c2_good / c2_bad 已落库拿到 id）。
        puzzle.setPuzzleSuccessNodeId(n.get("c2_good").getId());
        puzzle.setPuzzleFailNodeId(n.get("c2_bad").getId());
        nodeRepository.save(puzzle);

        configureSceneObjects(n);
        nodeRepository.flush();

        choice(n, "c2_start", "推开那扇透着绿光的门", "c2_lab", 1);
        choice(n, "c2_start", "先在走廊里看看", "c2_corridor", 2);

        choice(n, "c2_lab", "走向实验台深处", "c2_desk", 1);
        choice(n, "c2_lab", "离开实验室，回走廊", "c2_corridor", 2);

        choice(n, "c2_desk", "对着空气说：我来帮你做完它", "c2_puzzle", 1);
        choice(n, "c2_desk", "再四处找找线索", "c2_lab", 2, 5, null);

        choice(n, "c2_corridor", "回实验室", "c2_lab", 1);
        choice(n, "c2_corridor", "摸黑往楼下跑", "c2_flee", 2, -20, -15);

        // c2_puzzle：关键词输入在前端渲染，这里留一个放弃出口。
        choice(n, "c2_puzzle", "答不上来，先离开", "c2_corridor", 1);
    }

    private StoryNode save(
            Long chapterId, String code, String title, String content, String type, int order) {
        return nodeRepository.save(new StoryNode(chapterId, code, title, content, type, order));
    }

    private void choice(
            Map<String, StoryNode> n, String fromCode, String text, String toCode, int order) {
        choice(n, fromCode, text, toCode, order, null, null);
    }

    private void choice(
            Map<String, StoryNode> n,
            String fromCode,
            String text,
            String toCode,
            int order,
            Integer sanity,
            Integer battery) {
        StoryNode from = n.get(fromCode);
        StoryNode to = n.get(toCode);
        if (from == null || to == null) {
            return;
        }
        StoryChoice c = new StoryChoice(from.getId(), text, to.getId(), order);
        c.setSanityDelta(sanity);
        c.setBatteryDelta(battery);
        choiceRepository.save(c);
    }

    /** 给实验室节点配置可探索物件：4 个藏线索 + 2 个干扰项。 */
    private void configureSceneObjects(Map<String, StoryNode> n) {
        setObjects(
                n.get("c2_lab"),
                List.of(
                        obj("periodic", "墙上的元素周期表", "clue-periodic",
                                "你凑近看，周期表上「F 氟」和「Ca 钙」被铅笔圈了出来，旁边批注：「萤石的主要成分」。圈痕旁还有一行被反复擦掉又描上的小字：「七次了，还是不够亮。要活的。」"),
                        obj("notebook", "泛黄的实验记录本", "clue-c2-notebook",
                                "记录本最后一页：『第 7 次，光只亮了三秒就灭了。老师说：矿石自己的光不够，要在完全黑暗里，借一点活人的光，它才会一直亮。』"),
                        obj("photo", "墙角的旧照片", "clue-c2-photo",
                                "照片里是个举着矿石的女生，背面画了一只萤火虫，写着：『像它一样，在夜里发光。』背面还有一行更小的字：『萤火虫的光只有七天，可它从不吝啬。』"),
                        obj("shelf", "蒙灰的试剂架", "clue-label",
                                "试剂架上一个瓶子的标签被刮花了，只剩化学式「CaF₂」还清晰。瓶子是空的，瓶底凝着一层灰白色的粉末，不像矿物残留，倒像是什么东西烧尽后的灰。"),
                        obj("sink", "生锈的水槽", null, "水槽里干涸着一层白色粉末，闻起来有股矿物味——和瓶底那层，颜色一模一样。"),
                        obj("board", "墙边的黑板", null, "黑板上写满了推导公式，最后一行被擦得只剩一个问号，问号下面重重描了两个字：「活人」。")));
    }

    private void setObjects(StoryNode node, List<Map<String, String>> objects) {
        if (node == null) {
            return;
        }
        try {
            node.setSceneObjects(ObjectMapperHolder.MAPPER.writeValueAsString(objects));
            nodeRepository.save(node);
        } catch (Exception e) {
            // 序列化失败不应阻断启动；该节点退化为无探索物件。
        }
    }

    private Map<String, String> obj(String code, String name, String clueCode, String feedback) {
        Map<String, String> m = new HashMap<>();
        m.put("code", code);
        m.put("name", name);
        m.put("clueCode", clueCode);
        m.put("feedback", feedback);
        return m;
    }
}
