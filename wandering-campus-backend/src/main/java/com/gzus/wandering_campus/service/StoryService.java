package com.gzus.wandering_campus.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.gzus.wandering_campus.dto.ChapterResponse;
import com.gzus.wandering_campus.dto.ChoiceResponse;
import com.gzus.wandering_campus.dto.ClueResponse;
import com.gzus.wandering_campus.dto.EndingRating;
import com.gzus.wandering_campus.dto.ExploreResult;
import com.gzus.wandering_campus.dto.NodeResponse;
import com.gzus.wandering_campus.dto.PuzzleResult;
import com.gzus.wandering_campus.dto.SceneObjectView;
import com.gzus.wandering_campus.entity.Clue;
import com.gzus.wandering_campus.entity.PlayerState;
import com.gzus.wandering_campus.entity.StoryChoice;
import com.gzus.wandering_campus.entity.StoryNode;
import com.gzus.wandering_campus.entity.Chapter;
import com.gzus.wandering_campus.exception.NodeNotFoundException;
import com.gzus.wandering_campus.repository.ChapterRepository;
import com.gzus.wandering_campus.repository.ClueRepository;
import com.gzus.wandering_campus.repository.PlayerStateRepository;
import com.gzus.wandering_campus.repository.StoryChoiceRepository;
import com.gzus.wandering_campus.repository.StoryNodeRepository;
import com.gzus.wandering_campus.web.ObjectMapperHolder;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 剧情读取服务：章节列表、节点读取、选项推进、密码校验、场景探索；读取节点时顺带发现该节点的线索。 */
@Service
public class StoryService {

    private final ChapterRepository chapterRepository;
    private final StoryNodeRepository nodeRepository;
    private final StoryChoiceRepository choiceRepository;
    private final ClueRepository clueRepository;
    private final ClueService clueService;
    private final PlayerStateRepository playerStateRepository;

    /** 密码尝试次数：key = accountId + ":" + nodeId。进程内跟踪，重启清零（课程项目可接受）。 */
    private final ConcurrentHashMap<String, AtomicInteger> puzzleAttempts = new ConcurrentHashMap<>();

    /** 每走一步（选一个选项）默认消耗的电量：代表时间流逝、灯在耗电。选项可显式覆盖。 */
    private static final int DEFAULT_BATTERY_COST = 10;

    /** 好结局节点 code：只有到达这些节点才可能拿 S/A/B；其余 ENDING 一律硬封顶 C。 */
    private static final Set<String> GOOD_ENDING_CODES = Set.of("n17", "c2_good");

    /** 各章节「精神崩溃」坏结局 code：玩家所在章节决定跳到哪个崩溃结局，避免跨章节串台。 */
    private static final Map<String, String> BREAKDOWN_ENDING_BY_CHAPTER =
            Map.of("chapter-1", "n21", "chapter-2", "c2_breakdown");

    /** 各章节「电量耗尽」坏结局 code。 */
    private static final Map<String, String> LAMPOUT_ENDING_BY_CHAPTER =
            Map.of("chapter-1", "n22", "chapter-2", "c2_lampout");

    /**
     * 第一章 S 级解锁的隐藏尾声（黑暗反转）。
     * 表面好结局 n17 让玩家以为「帮林晚解脱、天亮离开」，
     * 集齐全部线索（S 级）才揭示真相：林晚不是被困的幽灵，而是「守夜人」岗位的上一任——
     * 她每晚签名、留纸条、守灯，是在面试/挑选下一任接替者。玩家通过了她的测试，
     * 好结局其实是「交接完成」：从今夜起，你才是那个要守着灯的人。
     */
    private static final String HIDDEN_EPILOGUE_CH1 =
            "天快亮的时候，你把那盏台灯重新放回登记册旁边。光稳稳地亮着，"
                    + "像有什么人在你看不见的地方，轻轻说了一声谢谢。"
                    + "你走出图书馆，阳光晃得你睁不开眼，口袋里那朵小白花不知道什么时候，悄悄地开了。"
                    + "后来你再回到这所学校，四楼的阅览室永远锁着门。"
                    + "可每到闭馆的深夜，你都会做同一个梦——梦里你坐在那张桌前，拿起笔，"
                    + "在登记册今天那一页，签下「林晚」两个字。笔迹和三年前的那一本，分毫不差。"
                    + "你醒来时总觉得，口袋里的花，又比昨天香了一点。"
                    + "你这才想起，那天你根本不记得自己为什么要去图书馆。"
                    + "——你解锁了真结局：「长明」。";

    /**
     * 第二章 S 级解锁的隐藏尾声（黑暗反转）。
     * 表面好结局 c2_good 让玩家以为「帮她完成实验、矿石终于发光」；
     * S 级才揭示：前七次实验并非失败，而是每次都「亮了几秒就灭」——矿石自己的光不够，
     * 需要借一点活人的光才能长明。玩家说出「萤石」的那一刻，就是把自己的光借给了她；
     * 从此那块石头在暗处亮着，用的是你的命。
     */
    private static final String HIDDEN_EPILOGUE_CH2 =
            "后来你再经过旧实验楼，三楼的灯再也没亮过，门也重新焊死了。"
                    + "可你口袋里那块小石头，每到关灯之后，都会在暗处泛起一点绿莹莹的光。"
                    + "起初你觉得漂亮。后来你发现，只要那块石头亮着，你就格外困；"
                    + "你强撑着不睡，它就灭，像被抽走了力气。"
                    + "有天夜里你盯着它看了很久，忽然在那点绿光的最深处，看见了一张女生的脸——"
                    + "她正笑着，像在替你守着什么。"
                    + "第二天清晨，你怎么也找不到那块石头了。可你的影子，比昨天淡了一点。"
                    + "你这才明白，她那晚说的「不用再做第八次」是什么意思。"
                    + "——你解锁了真结局：「微光」。";

    /** 每个好结局 code → 它的 S 级尾声。没有映射的好结局拿 S 时不显示尾声。 */
    private static final Map<String, String> HIDDEN_EPILOGUE_BY_ENDING =
            Map.of("n17", HIDDEN_EPILOGUE_CH1, "c2_good", HIDDEN_EPILOGUE_CH2);

    public StoryService(
            ChapterRepository chapterRepository,
            StoryNodeRepository nodeRepository,
            StoryChoiceRepository choiceRepository,
            ClueRepository clueRepository,
            ClueService clueService,
            PlayerStateRepository playerStateRepository) {
        this.chapterRepository = chapterRepository;
        this.nodeRepository = nodeRepository;
        this.choiceRepository = choiceRepository;
        this.clueRepository = clueRepository;
        this.clueService = clueService;
        this.playerStateRepository = playerStateRepository;
    }

    @Transactional(readOnly = true)
    public List<ChapterResponse> listChapters() {
        return chapterRepository.findAllByOrderByOrderIndexAsc().stream()
                .map(ChapterResponse::from)
                .toList();
    }

    /** 取某章节的入口节点（type=START，没有就拿该章第一个）。 */
    @Transactional
    public NodeResponse entryNode(Long chapterId, Long accountId) {
        StoryNode node =
                nodeRepository
                        .findFirstByChapterIdAndTypeOrderByOrderIndexAsc(chapterId, "START")
                        .or(
                                () ->
                                        nodeRepository
                                                .findByChapterIdOrderByOrderIndexAsc(chapterId)
                                                .stream()
                                                .findFirst())
                        .orElseThrow(NodeNotFoundException::new);
        resetState(accountId);
        return toNodeResponse(node, accountId);
    }

    /** 按 id 取节点。 */
    @Transactional
    public NodeResponse getNode(Long nodeId, Long accountId) {
        StoryNode node = nodeRepository.findById(nodeId).orElseThrow(NodeNotFoundException::new);
        return toNodeResponse(node, accountId);
    }

    /** 点选一个选项：先结算精神值/电量变化，若任一项归零则跳转到该章节对应的坏结局，否则跳到目标节点。 */
    @Transactional
    public NodeResponse choose(Long choiceId, Long accountId) {
        StoryChoice choice =
                choiceRepository.findById(choiceId).orElseThrow(NodeNotFoundException::new);
        PlayerState state = applyChoiceDeltas(accountId, choice);
        Long targetId = choice.getTargetNodeId();
        // 用「来源节点所在章节」决定跳哪个崩溃/灯灭结局，避免第二章玩家串到第一章的结局。
        Long sourceChapterId =
                nodeRepository.findById(choice.getNodeId()).map(StoryNode::getChapterId).orElse(null);
        if (state.getSanity() <= 0) {
            targetId = endingNodeForChapter(sourceChapterId, BREAKDOWN_ENDING_BY_CHAPTER, targetId);
        } else if (state.getBattery() <= 0) {
            targetId = endingNodeForChapter(sourceChapterId, LAMPOUT_ENDING_BY_CHAPTER, targetId);
        }
        return getNode(targetId, accountId);
    }

    /** 按来源节点所在章节选出该章对应的坏结局节点 id；查不到则回退到原目标节点。 */
    private Long endingNodeForChapter(
            Long chapterId, Map<String, String> codeByChapter, Long fallback) {
        if (chapterId == null) {
            return fallback;
        }
        String chapterCode = chapterRepository.findById(chapterId).map(Chapter::getCode).orElse(null);
        String endingCode = codeByChapter.get(chapterCode);
        if (endingCode == null) {
            return fallback;
        }
        return nodeRepository.findByCode(endingCode).map(StoryNode::getId).orElse(fallback);
    }

    /** 结算一个选项对精神值/电量的影响（这两个数值的唯一写入入口），并返回更新后的状态。 */
    private PlayerState applyChoiceDeltas(Long accountId, StoryChoice choice) {
        PlayerState state = getOrInitState(accountId);
        int sanityDelta = choice.getSanityDelta() != null ? choice.getSanityDelta() : 0;
        // 未显式配置电量变化的选项，按默认每步消耗电量计算；探索物件不经过这里，不耗电。
        int batteryDelta =
                choice.getBatteryDelta() != null ? choice.getBatteryDelta() : -DEFAULT_BATTERY_COST;
        if (sanityDelta != 0 || batteryDelta != 0) {
            state.setSanity(clamp(state.getSanity() + sanityDelta));
            state.setBattery(clamp(state.getBattery() + batteryDelta));
            playerStateRepository.save(state);
        }
        return state;
    }

    private PlayerState getOrInitState(Long accountId) {
        return playerStateRepository
                .findByAccountId(accountId)
                .orElseGet(() -> playerStateRepository.save(new PlayerState(accountId)));
    }

    /** 进入章节入口时调用：把精神值/电量重置为满值，开始新的一轮。 */
    private void resetState(Long accountId) {
        PlayerState state =
                playerStateRepository
                        .findByAccountId(accountId)
                        .orElseGet(() -> new PlayerState(accountId));
        state.setSanity(PlayerState.MAX);
        state.setBattery(PlayerState.MAX);
        state.setHintCount(0);
        playerStateRepository.save(state);
    }

    /**
     * 玩家成功求一次提示：在同一事务里扣除精神、本局提示次数 +1。
     * 与 {@link #choose} 共用 {@link PlayerState} 这条唯一写入通道，
     * 保证精神值/提示次数只有一处会被改写，避免多源漂移。余额不足返回 false 且不扣除、不计数。
     */
    @Transactional
    public boolean recordHint(Long accountId, int cost) {
        PlayerState state = getOrInitState(accountId);
        if (state.getSanity() < cost) {
            return false;
        }
        state.setSanity(clamp(state.getSanity() - cost));
        state.setHintCount(state.getHintCount() + 1);
        playerStateRepository.save(state);
        return true;
    }

    public int getSanity(Long accountId) {
        return getOrInitState(accountId).getSanity();
    }

    public int getBattery(Long accountId) {
        return getOrInitState(accountId).getBattery();
    }

    private static int clamp(int value) {
        return Math.max(0, Math.min(PlayerState.MAX, value));
    }

    private NodeResponse toNodeResponse(StoryNode node, Long accountId) {
        List<ChoiceResponse> choices =
                choiceRepository.findByNodeIdOrderByOrderIndexAsc(node.getId()).stream()
                        .map(ChoiceResponse::from)
                        .toList();
        List<SceneObjectDef> defs = parseSceneObjects(node);
        List<SceneObjectView> sceneViews =
                defs.stream().map(d -> new SceneObjectView(d.code(), d.name())).toList();

        ClueResponse collected = null;
        // 有探索物件时，线索必须由玩家手动点击物件获得，到达节点不再自动赠送。
        if (defs.isEmpty() && node.getClueId() != null) {
            collected =
                    clueService
                            .collectIfAbsent(accountId, node.getClueId())
                            .map(c -> ClueResponse.from(c, true))
                            .orElse(null);
        }
        PlayerState state = getOrInitState(accountId);
        EndingRating rating = null;
        if ("ENDING".equals(node.getType())) {
            rating =
                    computeEndingRating(
                            node, accountId, GOOD_ENDING_CODES.contains(node.getCode()));
        }
        return NodeResponse.from(
                node,
                choices,
                collected,
                attemptsLeft(accountId, node),
                sceneViews,
                state.getSanity(),
                state.getBattery(),
                rating);
    }

    /**
     * 计算结局评级：透明 0-100 分制，一次定义不补丁式修改。
     * 线索分 = 本章已收集/本章总数 × 60；精神分 = 剩余精神/100 × 20；提示分 = max(0, 20 − 本局提示次数 × 5)。
     * 线索按「当前结局所在章节」隔离统计，避免多章节互相污染分母。
     * 硬门槛：坏结局直接封顶 C；只有好结局且分数 ≥85 并集齐该章全部线索才能拿 S（解锁对应尾声）。
     */
    private EndingRating computeEndingRating(StoryNode node, Long accountId, boolean goodEnding) {
        Long chapterId = node.getChapterId();
        int totalClues = clueRepository.findByChapterIdOrderByOrderIndexAsc(chapterId).size();
        int clueCount = clueService.countCollectedByChapter(accountId, chapterId);
        PlayerState state = getOrInitState(accountId);
        int remainingSanity = state.getSanity();
        int hintCount = state.getHintCount();

        int clueScore = totalClues > 0 ? clueCount * 60 / totalClues : 0;
        int sanityScore = remainingSanity * 20 / 100;
        int hintScore = Math.max(0, 20 - hintCount * 5);
        int score = clueScore + sanityScore + hintScore;

        String grade;
        String hiddenEpilogue = null;
        if (!goodEnding) {
            grade = "C"; // 硬门槛：坏结局封顶 C
        } else if (totalClues > 0 && clueCount >= totalClues && score >= 85) {
            grade = "S";
            hiddenEpilogue = HIDDEN_EPILOGUE_BY_ENDING.get(node.getCode());
        } else if (score >= 70) {
            grade = "A";
        } else if (score >= 50) {
            grade = "B";
        } else {
            grade = "C";
        }

        String breakdown =
                String.format(
                        "线索 %d/%d +%d · 精神 %d +%d · 提示 %d 次 +%d",
                        clueCount, totalClues, clueScore,
                        remainingSanity, sanityScore,
                        hintCount, hintScore);
        return new EndingRating(
                grade, score, clueCount, hintCount, remainingSanity, breakdown, hiddenEpilogue);
    }

    /** 玩家点击场景里的某个物件：返回反馈文本；若物件藏有线索且首次发现，附带新线索。 */
    @Transactional
    public ExploreResult explore(Long nodeId, String objectCode, Long accountId) {
        StoryNode node = nodeRepository.findById(nodeId).orElseThrow(NodeNotFoundException::new);
        SceneObjectDef hit =
                parseSceneObjects(node).stream()
                        .filter(d -> objectCode.equals(d.code()))
                        .findFirst()
                        .orElse(null);
        if (hit == null) {
            return new ExploreResult("这里没什么特别的。", null);
        }
        ClueResponse collected = null;
        if (hit.clueCode() != null && !hit.clueCode().isBlank()) {
            Clue clue = clueRepository.findByCode(hit.clueCode()).orElse(null);
            if (clue != null) {
                collected =
                        clueService
                                .collectIfAbsent(accountId, clue.getId())
                                .map(c -> ClueResponse.from(c, true))
                                .orElse(null);
            }
        }
        return new ExploreResult(hit.feedback(), collected);
    }

    private List<SceneObjectDef> parseSceneObjects(StoryNode node) {
        if (node.getSceneObjects() == null || node.getSceneObjects().isBlank()) {
            return List.of();
        }
        try {
            return ObjectMapperHolder.MAPPER.readValue(
                    node.getSceneObjects(), new TypeReference<List<SceneObjectDef>>() {});
        } catch (Exception e) {
            return List.of();
        }
    }

    /** 数据库里存储的探索物件定义（含 clueCode/feedback，不下发前端）。 */
    record SceneObjectDef(String code, String name, String clueCode, String feedback) {}

    /** 校验密码。正确则跳到成功节点；错误累计到上限则跳到失败节点，否则留在当前节点继续尝试。 */
    @Transactional
    public PuzzleResult submitPuzzle(Long nodeId, String password, Long accountId) {
        StoryNode node = nodeRepository.findById(nodeId).orElseThrow(NodeNotFoundException::new);
        if (node.getPuzzlePassword() == null || node.getPuzzlePassword().isBlank()) {
            throw new NodeNotFoundException();
        }
        String key = accountId + ":" + nodeId;
        int max = node.getPuzzleMaxAttempts() != null ? node.getPuzzleMaxAttempts() : 3;

        if (node.getPuzzlePassword().trim().equals(password.trim())) {
            puzzleAttempts.remove(key);
            NodeResponse next = getNode(node.getPuzzleSuccessNodeId(), accountId);
            return new PuzzleResult(true, false, next, null, null);
        }

        AtomicInteger counter = puzzleAttempts.computeIfAbsent(key, k -> new AtomicInteger(0));
        int used = counter.incrementAndGet();
        int left = max - used;
        if (left <= 0) {
            puzzleAttempts.remove(key);
            NodeResponse fail = getNode(node.getPuzzleFailNodeId(), accountId);
            return new PuzzleResult(false, true, fail, "密码错误次数已用尽。", 0);
        }
        return new PuzzleResult(false, false, null, "密码不对，再想想线索册里的数字。", left);
    }

    /** 当前账号在该密码锁节点还剩几次尝试。 */
    private Integer attemptsLeft(Long accountId, StoryNode node) {
        if (node.getPuzzlePassword() == null || node.getPuzzlePassword().isBlank()) {
            return null;
        }
        int max = node.getPuzzleMaxAttempts() != null ? node.getPuzzleMaxAttempts() : 3;
        AtomicInteger counter = puzzleAttempts.get(accountId + ":" + node.getId());
        int used = counter != null ? counter.get() : 0;
        return Math.max(0, max - used);
    }
}
