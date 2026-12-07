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
 * 启动时把「旧图书馆 · 四楼」这一章的剧本重灌进数据库。
 * 剧情内容全部由本类维护（没有后台编辑器），所以每次启动都先清掉本章旧节点再写入最新版本，
 * 这样改了剧本只要重启后端就能生效。线索绑定由 {@link ClueSeeder} 在 @Order(2) 里按 code 对齐。
 */
@Component
@Order(1)
public class StorySeeder implements CommandLineRunner {

    private final ChapterRepository chapterRepository;
    private final StoryNodeRepository nodeRepository;
    private final StoryChoiceRepository choiceRepository;

    public StorySeeder(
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
        Chapter chapter = chapterRepository.findByCode("chapter-1").orElse(null);
        if (chapter == null) {
            return;
        }
        reseedChapter(chapter.getId());
    }

    /** 清空本章旧节点与相关选项，再写入最新剧本。 */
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

        // 先把所有节点存进去拿到 id，再用 code 建选项，避免前后依赖。
        Map<String, StoryNode> n = new HashMap<>();
        n.put(
                "n1",
                save(
                        chapterId,
                        "n1",
                        "四楼走廊",
                        "闭馆广播响过之后，你本该已经在一楼。可电梯停在了你没按过的四楼。门开了，走廊尽头那盏灯还亮着——管理员半小时前就该关灯了。脚下的地板嘎吱作响，空气里混着旧纸和潮气的味道。你回头想走，电梯门已经在身后合上。",
                        "START",
                        1));
        n.put(
                "n2",
                save(
                        chapterId,
                        "n2",
                        "亮灯的阅览室",
                        "推开门，阅览室里只有一盏台灯亮着。桌上摊着一本翻开的登记册，纸页边缘发黄，像是被人翻了很多遍。台灯旁边放着一杯茶——杯口还冒着热气，人刚走不远。你喊了一声「有人吗」，只有自己的回声。",
                        "NORMAL",
                        2));
        n.put(
                "n3",
                save(
                        chapterId,
                        "n3",
                        "电梯门口",
                        "你回到电梯口，按下一楼的按钮。电梯没有反应。你又按了一次，指示灯依旧毫无动静。身后的走廊里，那盏灯忽然闪了两下——像是有什么东西，在回应你的按键。",
                        "NORMAL",
                        3));
        n.put(
                "n4",
                save(
                        chapterId,
                        "n4",
                        "登记册",
                        "登记册最后一页的日期是今天，但签名栏空着。再往前翻，每一页都是同一个名字，笔迹一模一样，连最后一笔的弧度都不差。本子的夹层里掉出一张纸条，上面写着：「别让灯灭掉。」——字也是同一个人写的。",
                        "NORMAL",
                        4));
        n.put(
                "n5",
                save(
                        chapterId,
                        "n5",
                        "熄灭",
                        "你伸手按下开关，那盏灯灭了。整层楼陷入彻底的黑暗。你听见身后有呼吸声——很轻，很近。你不敢回头。有人在你耳边说：「灯灭了，就再也亮不起来了。」那是你自己的声音。",
                        "ENDING",
                        5));
        n.put(
                "n6",
                save(
                        chapterId,
                        "n6",
                        "旧登记页",
                        "你往前翻。这本登记册记了整整三年。每一页的签名都是「林晚」，日期一天不差——她每天闭馆后都来，从来没断过。直到三年前的今天：那一页有她的签名，再往后，全是空白。她最后一晚来了，签了名，然后就再也没有下一页。夹页里压着一朵干透的小白花。",
                        "NORMAL",
                        6));
        n.put(
                "n7",
                save(
                        chapterId,
                        "n7",
                        "阅览室角落",
                        "阅览室的角落很暗，是台灯光照不到的地方。墙上挂着一幅旧照片，落了厚厚一层灰。旁边的书架大多空着，最深处却有一本书像是刚被人抽出来过，书脊朝外，书名被磨掉了。",
                        "NORMAL",
                        7));
        n.put(
                "n8",
                save(
                        chapterId,
                        "n8",
                        "旧照片",
                        "你取下照片。是个女生，坐在你面前这张桌子前，对着镜头笑，身后就是那盏台灯——可她的眼睛被人用指甲仔细刮掉了，只留下两道浅浅的痕。照片背面用铅笔写着一行字：「林晚，四楼阅览室，2021 级。」字迹很轻，像是怕被人看见。角落还有一行被涂掉、又描上的小字：「下一任，看你了。」你拿着照片的手有点凉——这张照片，像是在等一个人来替她。",
                        "NORMAL",
                        8));
        n.put(
                "n9",
                save(
                        chapterId,
                        "n9",
                        "书架深处",
                        "你走到书架最深处。那本书不是书，是一本笔记本，封面用透明胶缠了又缠，像是怕它散架。抽出来的时候，灰尘扬了你一脸。笔记本第一页写着：「如果你看到这本本子，说明灯还亮着。谢谢你，陌生人。」",
                        "NORMAL",
                        9));
        n.put(
                "n10",
                save(
                        chapterId,
                        "n10",
                        "林晚的笔记本",
                        "是她的日记。前面写着备考的琐碎：今天借了哪本书，哪道题怎么也不会，阅览室的灯太暖容易犯困。最后几页，字迹开始发抖：「电梯又坏了。门从外面锁上了。灯还亮着，还好灯还亮着。」「我好冷。如果有人看到这本本子，请让灯一直亮着。我在黑暗里待得太久了。」——日期，停在三年前的今天。翻到最后，夹层里掉出一张更旧的纸，纸都脆了，笔迹和前面完全不同：「我守了九百一十二夜。灯交给你了。别怕，亮着就不黑。」你忽然分不清，这本本子的主人，到底是写日记的人，还是留这张纸条的人。",
                        "NORMAL",
                        10));
        n.put(
                "n11",
                save(
                        chapterId,
                        "n11",
                        "楼梯间",
                        "你推开走廊另一头的门，是楼梯间。往下的台阶漆黑一片。你掏出手机照明，却发现门上贴着一张纸条，胶带还是新的：「四楼维修中，请勿进入。」——可这栋楼根本没有在维修。纸条背面，是那个熟悉的笔迹：「别下楼。」",
                        "NORMAL",
                        11));
        n.put(
                "n12",
                save(
                        chapterId,
                        "n12",
                        "灯下",
                        "你站到台灯下。那朵干花在暖光里竟显得像是还活着，花瓣边缘泛着一点不真实的白。你这才注意到，整层楼的寒意都在这圈灯光之外——灯下，是唯一暖和的地方。茶早凉了，可杯子还在，像有人随时会回来端起它。「灯不能灭」——这个念头像是谁轻轻放进你脑子里的。",
                        "NORMAL",
                        12));
        n.put(
                "n13",
                save(
                        chapterId,
                        "n13",
                        "笔迹对照",
                        "你把照片背面、登记册、纸条上的字并排比对。一模一样——每一个「晚」字的最后一笔，都带着同样的、微微上挑的弧度。全是「林晚」写的：三年前的登记册，今天的纸条，甚至那张「维修中」的告示。可是不对。你把纸页对着光看——三年前的墨迹早已发褐发脆，今天这张却还是新的。笔迹能模仿，墨水不会。也就是说，这三年里，每晚都有人以「林晚」的名义，签自己的名，给自己留纸条，守着这盏灯。她大概早就忘了，自己是从哪一夜开始，变成「林晚」的。",
                        "NORMAL",
                        13));
        n.put(
                "n14",
                save(
                        chapterId,
                        "n14",
                        "呼唤",
                        "你深吸一口气，对着空荡的阅览室喊出那个名字：「林晚。」空气像是被人攥了一下。台灯的光晃了晃——明明是电灯，却像有火苗。桌对面的椅子上，慢慢浮出一个模糊的影子，低着头，像是还在写着什么。她没有抬头，只是轻声问：「……灯还亮着吗？」",
                        "NORMAL",
                        14));
        n.put(
                "n15",
                save(
                        chapterId,
                        "n15",
                        "逃离",
                        "你不敢再待下去，转身就往走廊跑。电梯、楼梯、那扇门——你挨个试。可无论你推开哪一扇、迈进去、再抬头，走廊尽头那盏灯都还亮着，登记册还摊在桌上，你又站回了四楼。这层楼，不想让你走。",
                        "NORMAL",
                        15));
        n.put(
                "n16",
                save(
                        chapterId,
                        "n16",
                        "楼梯下的黑暗",
                        "你摸黑往下冲。手机的光在第三层就灭了。你数着台阶：一层、两层、三层——可每一层的楼梯口，都贴着那张「四楼维修中」的纸条。你跑了不知道多久，腿已经发软。等你终于停下来喘气，抬头，面前又是那扇门，门里透出暖黄的灯光。你从来没有离开过四楼。",
                        "NORMAL",
                        16));
        n.put(
                "n17",
                save(
                        chapterId,
                        "n17",
                        "守夜",
                        "你在桌对面坐下，对那团影子说：「灯还亮着。你不用再守了。」她慢慢抬起头。你看不清她的脸，只看见她笑了一下，很轻。台灯的光开始变暖，变暖，直到整层楼都浸在一片金色里。远处传来清晨的第一声鸟鸣。影子站起身，向你欠了欠身，然后像水汽一样散进光里。灯，自己灭了——是天亮了的那种灭。电梯叮的一声，门开了。你走出去，阳光晃得你睁不开眼。口袋里，那朵小白花不知道什么时候，悄悄地开了。你走出图书馆的时候，忍不住回头看了一眼——四楼那扇窗里，灯还亮着，像是在等下一个人。",
                        "ENDING",
                        17));
        n.put(
                "n18",
                save(
                        chapterId,
                        "n18",
                        "第四个签名",
                        "你脱口而出：「你已经死了三年了，你知道吗？」影子猛地僵住。台灯开始剧烈地闪烁，像一颗快要停跳的心脏。她抬起头，你终于看清了——那张脸和照片里一模一样，只是没有眼睛。「死了……」她重复着，声音越来越多，越来越近，「那灯为什么还要亮着？」你想跑，可脚像长在了地板上。第二天清晨，登记册的最后一页，多了一个签名。笔迹你不认识——但那是你的名字。",
                        "ENDING",
                        18));
        n.put(
                "n19",
                save(
                        chapterId,
                        "n19",
                        "循环",
                        "你推开门，回到阅览室。灯还亮着，登记册还摊开着，茶还冒着热气——好像你从来没离开过。你忽然想不起自己是为什么来的了。你坐下，拿起笔，在登记册今天那一页签下了名字。笔尖落下的瞬间，你觉得这个动作你好像已经做过很多次了。四楼的夜，还很长。",
                        "ENDING",
                        19));

        // n21 精神崩溃：精神值归零触发的坏结局。
        n.put(
                "n21",
                save(
                        chapterId,
                        "n21",
                        "崩溃",
                        "你的心跳越来越快，走廊里的每一道阴影都像是活的。你想喊，却发不出声音——喉咙像被什么攥住了。台灯的光在你眼里碎成无数跳动的白点，然后，一切都安静了。第二天清晨，有人在四楼阅览室发现了你。你趴在登记册上，笔还握在手里，脸上带着一种很满足的、诡异的笑。登记册最后一页，多了一个名字——你的名字，和林晚的笔迹，一模一样。",
                        "ENDING",
                        21));

        // n22 灯灭：电量耗尽、灯自己灭掉触发的坏结局。
        n.put(
                "n22",
                save(
                        chapterId,
                        "n22",
                        "灯灭",
                        "灯，灭了。不是你关的，是它自己熬到了尽头。整层楼瞬间被黑暗吞没，你甚至来不及害怕。黑暗里有什么东西贴近了你的耳朵，呼出的气冰凉：「谢谢你，替我守到最后。」你想后退，却发现自己动不了。那盏台灯再也亮不起来了——而你，也没能走出去。",
                        "ENDING",
                        22));

        // n20 密码门：好结局的前置谜题。密码由 5 条线索各藏一位数字组成，
        // 顺序写在笔记本最后一页（灯→名→梯→照→本 = 3 7 4 1 9）。
        StoryNode n20 =
                new StoryNode(
                        chapterId,
                        "n20",
                        "密码门",
                        "她没有回答你的话，而是慢慢站起身，领着你走向阅览室最深处——那里有一扇你之前完全没注意到的门，嵌在两排书架之间，门缝里透出一点冷光。门上没有把手，只有一个五位数字的密码盘。「想让我走，」她背对着你，声音很轻，「就把这扇门打开。密码……散落在你找到的那些东西里。」",
                        "NORMAL",
                        20);
        n20.setPuzzlePassword("37419");
        n20.setPuzzleType("PASSWORD");
        n20.setPuzzleSuccessNodeId(n.get("n17").getId());
        n20.setPuzzleFailNodeId(n.get("n18").getId());
        n20.setPuzzleHint("五位数字。线索册里每样东西都藏着一位数，顺序写在笔记本最后一页。");
        n20.setPuzzleMaxAttempts(3);
        n.put("n20", nodeRepository.save(n20));

        // 给探索场景配置可点击物件：玩家点击物件才收集线索（clueCode 为空的是干扰项，只给反馈）。
        configureSceneObjects(n);

        nodeRepository.flush();

        // n1 四楼走廊
        choice(n, "n1", "推开走廊尽头那扇亮着灯的门", "n2", 1);
        choice(n, "n1", "转身回电梯，按下一楼", "n3", 2);

        // n2 亮灯的阅览室
        choice(n, "n2", "走向那本摊开的登记册", "n4", 1, 5, null);
        choice(n, "n2", "把那盏台灯关掉", "n5", 2, -20, null);
        choice(n, "n2", "先不碰桌上的东西，环顾阅览室四周", "n7", 3);
        choice(n, "n2", "拉开桌下的抽屉", "n2", 4, 3, 40);

        // n3 电梯门口
        choice(n, "n3", "再按一次电梯按钮", "n1", 1);
        choice(n, "n3", "电梯坏了，走楼梯下去", "n11", 2, -10, null);
        choice(n, "n3", "既然下不去，回阅览室看看", "n7", 3);

        // n4 登记册
        choice(n, "n4", "把纸条揣进兜里，继续往前翻登记册", "n6", 1, 5, null);
        choice(n, "n4", "抬头看那盏还亮着的台灯", "n12", 2, 5, null);
        choice(n, "n4", "放下登记册，去房间别处找找", "n7", 3);

        // n6 旧登记页
        choice(n, "n6", "把这朵花带到灯下看", "n12", 1);
        choice(n, "n6", "她最后一晚到底发生了什么？去找别的线索", "n7", 2);
        choice(n, "n6", "三年了……她还在这里吗？喊一声试试", "n14", 3);

        // n7 阅览室角落
        choice(n, "n7", "取下墙上的旧照片", "n8", 1, 5, null);
        choice(n, "n7", "走到书架深处，看看那本书", "n9", 2, 5, null);
        choice(n, "n7", "这里没什么，回到走廊", "n1", 3);

        // n8 旧照片
        choice(n, "n8", "照片背面的字……和登记册上的笔迹一样吗？", "n13", 1, 5, null);
        choice(n, "n8", "把照片挂回去，不想看了", "n7", 2);

        // n9 书架深处
        choice(n, "n9", "翻开笔记本往后读", "n10", 1, 5, null);
        choice(n, "n9", "太诡异了，放回去离开", "n7", 2);

        // n10 林晚的笔记本
        choice(n, "n10", "原来她一直在这里……去找她，告诉她灯还亮着", "n14", 1);
        choice(n, "n10", "把笔记本带走，趁灯还亮着赶紧离开", "n15", 2, -10, null);

        // n11 楼梯间
        choice(n, "n11", "不管了，摸着黑往下跑", "n16", 1, -20, -15);
        choice(n, "n11", "纸条是在拦我，还是在拦别的东西？回阅览室", "n7", 2);

        // n12 灯下
        choice(n, "n12", "守着这盏灯，等天亮", "n20", 1, 5, null);
        choice(n, "n12", "我得先弄清楚她是谁、发生了什么", "n7", 2);
        choice(n, "n12", "对着灯说一句：我会让它一直亮着", "n14", 3, 5, null);

        // n13 笔迹对照
        choice(n, "n13", "去找她，把这些都告诉她", "n14", 1);
        choice(n, "n13", "她意识不到自己已经……太可怜了，可我不想卷进去", "n15", 2);

        // n14 呼唤
        choice(n, "n14", "「灯还亮着。你可以不用再守着了。」", "n20", 1);
        choice(n, "n14", "「你已经死了三年了，你知道吗？」", "n18", 2, -30, null);
        choice(n, "n14", "沉默，转身走开", "n15", 3);

        // n15 逃离
        choice(n, "n15", "认命了，回阅览室守着那盏灯", "n20", 1);
        choice(n, "n15", "再试一次，拼命往楼下冲", "n16", 2, -15, null);
        choice(n, "n15", "既然走不了，那就问问她到底想要什么", "n14", 3);

        // n16 楼梯下的黑暗
        choice(n, "n16", "推开门，回到那片灯光里", "n19", 1);

        // n20 密码门：密码输入在前端渲染，这里只留一个放弃的兜底出口
        choice(n, "n20", "解不开，放弃解谜，转身离开", "n15", 1);
    }

    private StoryNode save(
            Long chapterId, String code, String title, String content, String type, int order) {
        return nodeRepository.save(new StoryNode(chapterId, code, title, content, type, order));
    }

    private void choice(
            Map<String, StoryNode> n, String fromCode, String text, String toCode, int order) {
        choice(n, fromCode, text, toCode, order, null, null);
    }

    /**
     * 带状态变化的选项。sanity/battery 为 null 表示走默认规则（电量每步 -10，精神 +0），
     * 显式传值则覆盖。正数回复、负数消耗。
     */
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

    /** 给关键节点配置可探索物件。clueCode 非空表示点击该物件会收集对应线索。 */
    private void configureSceneObjects(Map<String, StoryNode> n) {
        setObjects(
                n.get("n2"),
                List.of(
                        obj("lamp", "台灯", "clue-lamp",
                                "你凑近那盏台灯，灯罩底部刻着一个浅浅的数字——「3」。灯罩内侧还刻着一行几乎看不见的小字：「守住它，下一个就不用怕黑了。」"),
                        obj("register", "登记册", "clue-signature",
                                "登记册最后一页写着一个名字：林晚，日期停在 7 号，「晚」字的最后一笔弯弯地拖出去，像个数字 7。墨迹新旧不一，笔迹却分毫不差。"),
                        obj("frame", "墙上的相框", "clue-photo",
                                "相框里的照片被人刮掉了眼睛，背面角落写着学号末尾「1」，还有一句被涂掉又描上的话：「下一任，看你了。」"),
                        obj("notebook", "桌角的笔记本", "clue-notebook",
                                "笔记本最后一页潦草地写着：灯→名→梯→照→本。末了画着一个「9」。夹层里似乎还夹着一张更旧的纸。"),
                        obj("tea", "桌上的茶杯", null, "茶已经凉透了，杯壁上还留着半枚指印——不知道是谁的。"),
                        obj("window", "深色的窗", null, "窗外漆黑一片，玻璃上映出你自己的脸——嘴角似乎在笑，可你没有。")));
        setObjects(
                n.get("n3"),
                List.of(
                        obj("elevator", "电梯按钮", "clue-elevator",
                                "你按下电梯，门没开。按钮旁刻着一个磨损的数字「4」，整层只有 4 楼的灯亮着。面板内侧贴着一张褪色标签：「4 楼 · 守夜人专用」。"),
                        obj("poster", "墙上的海报", null, "一张泛黄的校园活动海报，边角已经卷起，没什么特别。")));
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
