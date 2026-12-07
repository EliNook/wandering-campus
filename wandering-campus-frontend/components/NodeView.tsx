"use client";

import { useCallback, useEffect, useState, useRef } from "react";
import { ApiError } from "@/lib/api";
import { useAuth } from "@/lib/auth";
import { storyApi, type EndingRating, type StoryNode } from "@/lib/story";
import { clueApi, type Clue } from "@/lib/clue";
import { saveApi, type SaveSlot } from "@/lib/save";
import { ClueBook } from "./ClueBook";
import { SavePanel } from "./SavePanel";
import { NightWatcherChat } from "./NightWatcherChat";

type Props = {
  chapterId: number;
  chapterTitle: string;
  /** 传入则从该节点开始（读档），不传则从章节入口开始。 */
  initialNodeId?: number;
  onExit: () => void;
  /** 在面板里点「读档」时回调，父组件据此切换章节 / 节点。 */
  onLoadSave?: (save: SaveSlot) => void;
};

/**
 * 视觉小说风格的剧情节点页。
 * 结构分层：场景背景层 → 浮尘粒子 → 人物立绘 → 顶部栏 → 底部对话框。
 * 顶部栏可打开线索册 / 存档面板；进入带线索的节点会弹「获得新线索」提示。
 */
export function NodeView({
  chapterId,
  chapterTitle,
  initialNodeId,
  onExit,
  onLoadSave,
}: Props) {
  const { expireSession } = useAuth();
  const [node, setNode] = useState<StoryNode | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [choosing, setChoosing] = useState(false);
  const [pwd, setPwd] = useState("");
  const [puzzleMsg, setPuzzleMsg] = useState<string | null>(null);
  const [puzzleLeft, setPuzzleLeft] = useState<number | null>(null);
  const [puzzleBusy, setPuzzleBusy] = useState(false);
  const [displayedText, setDisplayedText] = useState("");
  const [transitioning, setTransitioning] = useState(false);

  // 场景探索：本节点已点过的物件（变灰）、最近一次反馈、请求中
  const [exploredCodes, setExploredCodes] = useState<Set<string>>(new Set());
  const [exploreFeedback, setExploreFeedback] = useState<string | null>(null);
  const [exploreBusy, setExploreBusy] = useState(false);

  const [showClues, setShowClues] = useState(false);
  const [showSaves, setShowSaves] = useState(false);
  const [showChat, setShowChat] = useState(false);
  const [clues, setClues] = useState<Clue[]>([]);
  const [saves, setSaves] = useState<SaveSlot[]>([]);
  const [saveBusy, setSaveBusy] = useState(false);
  const [toast, setToast] = useState<string | null>(null);
  const toastTimer = useRef<ReturnType<typeof setTimeout> | null>(null);
  const typewriterRef = useRef<ReturnType<typeof setInterval> | null>(null);

  /* ------------- 场景演出状态机 ------------- */
  type SceneActing = "idle" | "walking" | "arriving" | "fading";
  // TargetKind 既决定条件渲染什么物体,也隐含了人物该走不走、走到哪、走多快
  // 覆盖全部 40+ 条 choice 文案的语义分类
  type TargetKind =
    | "door"       // 门 / 推开那扇门 / 密码门
    | "elevator"   // 电梯 / 电梯按钮
    | "window"     // 窗户
    | "register"   // 登记册 / 翻页
    | "drawer"     // 抽屉
    | "desk_lamp"  // 桌上台灯(区别天花板吊灯 lamp)
    | "photo"      // 墙上相框 / 旧照片
    | "bookshelf"  // 书架 / 笔记本 / 书脊朝外的书
    | "beaker"     // 实验台 / 烧杯 / 绿光 / 元素周期表
    | "keypad"     // 密码盘
    | "lamp"       // 天花板吊灯(极少命中)
    | "stairs"     // 楼梯 / 往下跑 / 下楼
    | "ghost"      // 对方 / 她 / 影子 / 空里对话
    | "stationary" // 原地不动: 守着 / 等 / 对话 / 说
    | "look_around"// 原地 360° 环顾: 四处 / 找找
    | "turn_back"  // 原地 180° 转身: 转身 / 回去 / 走开
    | "run_away"   // 狂奔, 速度加倍: 跑 / 拼命 / 冲
    | "walk"       // 正常走, 默认目标中间某处
    | "none";

  // arriveKind: 到达后人物该做什么动作(bend=弯腰, push=伸手推门, reach=伸手够, stand=站定低头, turn=原地转身, look=环顾)
  type ArriveKind = "none" | "bend" | "push" | "reach" | "stand" | "turn" | "look" | "run_in_place";

  const [sceneActing, setSceneActing] = useState<SceneActing>("idle");
  const [characterX, setCharacterX] = useState(50);
  const [targetX, setTargetX] = useState<number | null>(null);
  const [targetKind, setTargetKind] = useState<TargetKind>("none");
  const [arriveKind, setArriveKind] = useState<ArriveKind>("none");
  const [isRunAway, setIsRunAway] = useState(false);
  // door / lamp / beaker 等物体可以根据 choice 文案携带 "绿光""暖光" 等背景光色线索
  const [backGlow, setBackGlow] = useState<"none" | "green" | "warm" | "cold">("none");
  // 到达后物体触发反馈: 门打开 / 灯亮 / 抽屉拉开 等
  const [objectTriggered, setObjectTriggered] = useState(false);
  const actTimerRef = useRef<ReturnType<typeof setTimeout> | null>(null);

  // 打字机：逐字显示正文
  const startTypewriter = (text: string) => {
    if (typewriterRef.current) clearInterval(typewriterRef.current);
    setDisplayedText("");
    let i = 0;
    typewriterRef.current = setInterval(() => {
      i += 2;
      setDisplayedText(text.slice(0, i));
      if (i >= text.length) {
        if (typewriterRef.current) clearInterval(typewriterRef.current);
        setDisplayedText(text);
      }
    }, 28);
  };

  // 顶部提示：3 秒后自动消失
  const showToast = (msg: string) => {
    setToast(msg);
    if (toastTimer.current) clearTimeout(toastTimer.current);
    toastTimer.current = setTimeout(() => setToast(null), 3200);
  };

  useEffect(() => {
    return () => {
      if (typewriterRef.current) clearInterval(typewriterRef.current);
      if (toastTimer.current) clearTimeout(toastTimer.current);
      if (actTimerRef.current) clearTimeout(actTimerRef.current);
    };
  }, []);

  const load = useCallback(
    (promise: Promise<StoryNode>) => {
      setTransitioning(true);
      setError(null);
      // 淡入淡出：先淡出，再加载新节点，再淡入
      setTimeout(() => {
        promise
          .then((data) => {
            setNode(data);
            startTypewriter(data.content);
            if (data.collectedClue) {
              showToast(`获得新线索：${data.collectedClue.title}`);
            }
          })
          .catch((cause) => {
            if (cause instanceof ApiError && cause.status === 401) {
              expireSession();
              return;
            }
            setError(cause instanceof ApiError ? cause.message : "网络异常，请稍后重试");
          })
          .finally(() => {
            setLoading(false);
            setChoosing(false);
            setTransitioning(false);
            // 演出收尾: 人物和物体全部回到 idle
            setSceneActing("idle");
            setCharacterX(50);
            setTargetX(null);
            setTargetKind("none");
            setArriveKind("none");
            setIsRunAway(false);
            setBackGlow("none");
            setObjectTriggered(false);
          });
      }, 320);
    },
    [expireSession],
  );

  useEffect(() => {
    load(initialNodeId ? storyApi.node(initialNodeId) : storyApi.entryNode(chapterId));
  }, [chapterId, initialNodeId, load]);

  /**
   * 根据 choice 文案推断 TargetKind。
   * 规则优先级从高到低: 动作动词(暗示物体) → 具体物体 → 空间位置 → 动作模式 → 兜底。
   * 这样 "推开...门" 里门优先于 "亮着灯" 的灯。
   */
  const inferTarget = (
    choiceText: string,
    choiceIndex: number,
    totalChoices: number,
  ): TargetKind => {
    const rules: Array<{ re: RegExp; kind: TargetKind }> = [
      // --- 动作动词 + 物体(暗示该物体是目标) ---
      { re: /推.*门|推开.*门|推开门|那扇.*门|密码.*门|密码盘/, kind: "door" },
      { re: /拉.*抽屉|拉开桌/, kind: "drawer" },
      { re: /按.*电梯|回电梯|电梯按钮|电梯门/, kind: "elevator" },
      // beaker 必须是具体的实验元素, "实验" 单字不行 —— 否则 "回实验室""离开实验室" 也会误命中
      { re: /实验台|烧杯|实验装置|绿光|绿莹莹|装置|矿石|元素周期表|草稿|记录本|做实验|实验成功|发光|还没找到自己的光|实验就成了/, kind: "beaker" },
      { re: /登记册|册子|摊开|翻开|翻.*页|继续往前翻/, kind: "register" },
      { re: /照片|相框|墙上.*旧照片|挂回去/, kind: "photo" },
      { re: /书架|书脊|笔记本|本子|那本书|抽出来|往后读/, kind: "bookshelf" },
      { re: /窗|窗户|玻璃窗/, kind: "window" },
      // --- 物体名词(大多数是桌上台灯, 很少是天花板吊灯) ---
      { re: /灯|光|台灯|吊灯|亮着|暖光|灯下|那盏|关掉|亮.*灯/, kind: "desk_lamp" },
      // --- 密码盘 ---
      { re: /密码|五位数字|放弃解谜/, kind: "keypad" },
      // --- 空间位置(楼梯优先级高于纯 run_away, 因为 "往楼下跑" 本质是楼梯行为) ---
      // 注意 "摸黑往楼下跑" 里 "往下" 不是连续两个字, 是 "往-楼-下", 所以加 /往.*楼下|楼下/
      { re: /楼梯|下楼|往上|往.*楼下|往下跑|跑.*楼|冲.*楼/, kind: "stairs" },
      { re: /她|影子|女生|林晚|空里|喊一声|回答你的话|对着.*说|告诉她|问她/, kind: "ghost" },
      // --- 动作模式(没有明确物体, 但有动作意图) ---
      // look_around 覆盖 "看看""逛逛""观察" 这些单独动词 —— "先在走廊里看看" 也能命中
      { re: /环顾|四处|找找|看看|逛逛|观察周围|四下|看看.*四周|去别处.*找|找别的线索/, kind: "look_around" },
      { re: /转身|回去|走开|退.*回.*走廊|放回去离开|先离开|不想卷进去|答不上来/, kind: "turn_back" },
      // run_away 只匹配纯动作词, 不匹配能被 stairs/door 同时解释的 "往楼下跑" —— 让这些先命中空间位置
      { re: /拼命跑|狂奔|赶紧跑|赶紧离开|拼命冲|逃离|豁出去跑/, kind: "run_away" },
      { re: /守着|等天亮|等着|等.*回来|说一句|告诉她.*灯还亮着|沉默|等.*亮着|守着.*灯/, kind: "stationary" },
      // walk 涵盖 "回阅览室""回实验室""回走廊""离开实验室回走廊""对照""走到""走向" —— 单纯移动, 没有特定目标物体
      { re: /回阅览室|回实验室|回房间|回走廊|对照|继续往前|走到|走向|退回|退到|离开.*回/, kind: "walk" },
    ];
    for (const r of rules) {
      if (r.re.test(choiceText)) return r.kind;
    }
    return "none";
  };

  /**
   * 根据 TargetKind + choice 文案共同决定:
   *   - 目标 X 位置
   *   - arriveKind(到达后人物做什么动作)
   *   - walkMs(0=原地不走, 1500=正常走, 600=狂奔)
   *   - runAway 标志(人物 is-running class)
   *   - objectKinds(条件渲染物体)
   * 关键点: 同一个 kind 遇到 choice 文案里有 "跑/狂奔/冲" 语气时,
   *  walkMs 可以从 1500 降到 600, arriveKind 可以从 "none" 或 "bend" 覆盖为 "run_in_place"。
   */
  const planAct = (kind: TargetKind, choiceText: string, choiceIndex: number, totalChoices: number) => {
    // 文案里有 "跑/狂奔/冲" 这类关键词 → 整体演出加速 + 动作变狂奔
    const runAway = /拼命跑|狂奔|赶紧跑|赶紧离开|拼命冲|逃离|豁出去跑|往下跑|往楼.*跑|摸黑.*跑/.test(choiceText);

    // x 位置
    const posLeft  = ["door", "elevator", "stairs", "keypad"] as TargetKind[];
    const posRight = ["register", "drawer", "desk_lamp", "beaker", "photo", "bookshelf", "window", "lamp"] as TargetKind[];
    let x: number | null;
    if (posLeft.includes(kind))       x = 28;
    else if (posRight.includes(kind)) x = 72;
    else if (kind === "ghost")        x = 58;
    else if (kind === "walk" || kind === "none") {
      if (totalChoices <= 1) x = 50;
      else x = 38 + (choiceIndex / (totalChoices - 1)) * 24; // 中间 38~62
    } else if (kind === "run_away") {
      // 纯 run_away(没有明确物体), 但也要走到中间偏左再停下
      x = 35;
    } else {
      // stationary / look_around / turn_back: 原地不动
      x = null;
    }

    // arriveKind
    const arriveMap: Partial<Record<TargetKind, ArriveKind>> = {
      door:       "push",
      elevator:   "reach",
      register:   "bend",
      drawer:     "bend",
      desk_lamp:  "stand",
      lamp:       "stand",
      beaker:     "bend",
      photo:      "reach",
      bookshelf:  "reach",
      keypad:     "reach",
      stairs:     "bend",   // 纯 stairs 是弯腰看台阶; 但如果 runAway=true 会被覆盖成 run_in_place
      ghost:      "stand",
      stationary: "stand",
      look_around:"look",
      turn_back:  "turn",
      run_away:   "run_in_place",
      window:     "reach",
      walk:       "none",
      none:       "none",
    };
    let arriveKind = arriveMap[kind] ?? "none";
    // runAway 覆盖 arriveKind: "跑" 语气把 arrive 动作换成 run_in_place
    if (runAway) arriveKind = "run_in_place";

    // 走路时长(ms)
    let walkMs = 1500;
    if (kind === "run_away")  walkMs = 600;
    else if (kind === "stationary" || kind === "look_around" || kind === "turn_back") walkMs = 0;
    else if (runAway) walkMs = 600;  // 任何 kind 只要 choice 有 "跑" 语气就加速

    // 物体反馈是否启用
    const objectKinds: TargetKind[] = ["door", "elevator", "register", "drawer", "desk_lamp", "lamp", "beaker", "photo", "bookshelf", "keypad", "window", "stairs"];

    return { x, arriveKind, walkMs, runAway, objectKinds: objectKinds.includes(kind) };
  };

  /**
   * 点击选项 → 完整演出序列。
   * 不同 TargetKind 的分支:
   *   stationary / look_around / turn_back → 不走, 直接进入 arriving 做动作
   *   run_away → 走 600ms(速度加倍), arriving 做原地跑
   *   有物体 → 走 1500ms, arriving 物体触发反馈 + 人物做 arrive 动作
   *   无物体 → 走 1500ms, arriving 普通停下
   */
  const runChoiceAct = (
    choiceId: number,
    choiceText: string,
    choiceIndex: number,
    totalChoices: number,
  ) => {
    if (sceneActing !== "idle" || choosing) return;
    setChoosing(true);
    setObjectTriggered(false);

    const kind = inferTarget(choiceText, choiceIndex, totalChoices);
    const { x, arriveKind, walkMs, runAway, objectKinds: shouldShowObject } = planAct(kind, choiceText, choiceIndex, totalChoices);

    // 从 choice 文案提取光色线索 —— 让 door/lamp/beaker 等物体能"透出"对应颜色
    let glow: "none" | "green" | "warm" | "cold" = "none";
    if (/绿光|绿莹莹|绿荧荧|绿光/.test(choiceText)) glow = "green";
    else if (/暖光|暖黄|黄灯|亮着灯|暖|那盏灯/.test(choiceText)) glow = "warm";
    else if (/冷光|冷|蓝.*光|白光|银色/.test(choiceText)) glow = "cold";

    setTargetKind(kind);
    setArriveKind(arriveKind);
    setIsRunAway(runAway);
    setBackGlow(glow);
    if (x !== null) setTargetX(x); else setTargetX(null);
    setCharacterX(x ?? 50);

    if (walkMs === 0) {
      // 原地动作: 直接进 arriving
      setSceneActing("arriving");
      setObjectTriggered(shouldShowObject);
      actTimerRef.current = setTimeout(() => {
        setSceneActing("fading");
        actTimerRef.current = setTimeout(() => {
          load(storyApi.choose(choiceId));
        }, 360);
      }, arriveKind === "look" ? 1000 : arriveKind === "turn" ? 500 : 800);
    } else {
      setSceneActing("walking");
      actTimerRef.current = setTimeout(() => {
        setSceneActing("arriving");
        setObjectTriggered(shouldShowObject);
        actTimerRef.current = setTimeout(() => {
          setSceneActing("fading");
          actTimerRef.current = setTimeout(() => {
            load(storyApi.choose(choiceId));
          }, 360);
        }, 600);
      }, walkMs);
    }
  };

  // 切换节点时清空密码输入与探索状态
  useEffect(() => {
    setPwd("");
    setPuzzleMsg(null);
    setPuzzleLeft(null);
    setExploredCodes(new Set());
    setExploreFeedback(null);
  }, [node?.id]);

  const isEnding = node?.type === "ENDING";
  const textDone = displayedText.length >= (node?.content.length ?? 0);
  // 谜题类型：KEYWORD=关键词文本（允许中文），其余按数字密码处理（含兼容旧数据的 null）。
  const isKeywordPuzzle = node?.puzzleType === "KEYWORD";

  // 点击对话框跳过打字机
  const skipTypewriter = () => {
    if (typewriterRef.current) clearInterval(typewriterRef.current);
    if (node) setDisplayedText(node.content);
  };

  const openClueBook = async () => {
    setShowClues(true);
    try {
      // 只看当前章节的线索，避免多章节互相混入线索册。
      setClues(await clueApi.list(node?.chapterId));
    } catch {
      /* 面板里已有空状态兜底 */
    }
  };

  const openSavePanel = async () => {
    setShowSaves(true);
    try {
      setSaves(await saveApi.list());
    } catch {
      /* 忽略 */
    }
  };

  const doSave = async () => {
    if (!node) return;
    setSaveBusy(true);
    try {
      const created = await saveApi.create(chapterId, node.id, `${node.title} · 手动存档`);
      setSaves((prev) => [created, ...prev]);
      showToast("已存档");
    } catch {
      showToast("存档失败，请稍后重试");
    } finally {
      setSaveBusy(false);
    }
  };

  const doDeleteSave = async (id: number) => {
    try {
      await saveApi.remove(id);
      setSaves((prev) => prev.filter((s) => s.id !== id));
      showToast("已删除存档");
    } catch {
      showToast("删除失败，请稍后重试");
    }
  };

  // 提交密码：正确→好结局；错满→坏结局；否则留在原地继续试
  const submitPuzzle = async () => {
    if (!node) return;
    setPuzzleBusy(true);
    setPuzzleMsg(null);
    try {
      const res = await storyApi.submitPuzzle(node.id, pwd);
      if (res.correct || res.exhausted) {
        if (res.node) load(Promise.resolve(res.node));
      } else {
        setPuzzleLeft(res.attemptsLeft ?? 0);
        setPuzzleMsg(res.message ?? "密码不对");
        setPwd("");
      }
    } catch (cause) {
      if (cause instanceof ApiError && cause.status === 401) {
        expireSession();
        return;
      }
      setPuzzleMsg("网络异常，请稍后重试");
    } finally {
      setPuzzleBusy(false);
    }
  };

  // 点击场景里的可探索物件：返回反馈；若首次发现线索则弹提示。
  const doExplore = async (objectCode: string) => {
    if (!node || exploreBusy) return;
    setExploreBusy(true);
    try {
      const res = await storyApi.explore(node.id, objectCode);
      setExploreFeedback(res.feedback);
      if (res.collectedClue) {
        showToast(`🔍 发现新线索：${res.collectedClue.title}`);
      }
      setExploredCodes((prev) => {
        const next = new Set(prev);
        next.add(objectCode);
        return next;
      });
    } catch (cause) {
      if (cause instanceof ApiError && cause.status === 401) {
        expireSession();
        return;
      }
      setExploreFeedback("什么也没发现。");
    } finally {
      setExploreBusy(false);
    }
  };

  return (
    <div
      className={`vn-scene ${transitioning ? "is-transitioning" : ""} ${
        sceneActing === "walking" ? "is-walking" : ""
      } ${sceneActing === "arriving" ? "is-arriving" : ""} ${
        sceneActing === "fading" ? "is-fading" : ""
      }`}
    >
      {/* 转场幕布 */}
      <div
        className={`vn-curtain ${
          sceneActing === "fading" || transitioning ? "is-on" : ""
        }`}
      />

      {/* === fake 3D 走廊背景 === */}
      <div className="vn-bg" />
      <div className="vn-ceiling" />
      <div className="vn-wall-left" />
      <div className="vn-wall-right" />
      <div className="vn-floor" />
      <div className="vn-end-wall" />

      {/* === 根据选项推断出来的目标物体 (条件渲染, 跟着人物一起滑到目标位置) === */}
      {targetKind === "door" && (
        <div
          className="vn-object"
          style={{ left: `${targetX ?? 50}%` }}
        >
          <div className={`vn-door glow-${backGlow} ${objectTriggered ? "is-triggered" : ""}`} />
        </div>
      )}
      {targetKind === "lamp" && (
        <div
          className="vn-object"
          style={{ left: `${targetX ?? 50}%` }}
        >
          {/* 吊灯: wire + head + light */}
          <div className={`vn-lamp ${objectTriggered ? "is-triggered" : ""}`}>
            <div className="vn-lamp-wire" />
            <div className="vn-lamp-head" />
            <div className="vn-lamp-light" />
          </div>
        </div>
      )}
      {targetKind === "window" && (
        <div
          className="vn-object"
          style={{ left: `${targetX ?? 50}%` }}
        >
          <div className={`vn-window ${objectTriggered ? "is-triggered" : ""}`} />
        </div>
      )}
      {targetKind === "elevator" && (
        <div
          className="vn-object"
          style={{ left: `${targetX ?? 50}%` }}
        >
          <div className={`vn-elevator ${objectTriggered ? "is-triggered" : ""}`} />
        </div>
      )}
      {targetKind === "register" && (
        <div
          className="vn-object"
          style={{ left: `${targetX ?? 50}%` }}
        >
          {/* 书桌 + 摊开的登记册 */}
          <div className="vn-desk">
            <div className="vn-desk-top" />
            <div className="vn-desk-leg l" />
            <div className="vn-desk-leg r" />
            <div className={`vn-register ${objectTriggered ? "is-triggered" : ""}`}>
              <div className="vn-register-page left" />
              <div className="vn-register-page right" />
            </div>
          </div>
        </div>
      )}
      {targetKind === "drawer" && (
        <div
          className="vn-object"
          style={{ left: `${targetX ?? 50}%` }}
        >
          {/* 书桌 + 抽屉 */}
          <div className="vn-desk">
            <div className="vn-desk-top" />
            <div className="vn-desk-leg l" />
            <div className="vn-desk-leg r" />
            <div className={`vn-drawer ${objectTriggered ? "is-triggered" : ""}`} />
          </div>
        </div>
      )}
      {targetKind === "desk_lamp" && (
        <div className="vn-object" style={{ left: `${targetX ?? 72}%` }}>
          {/* 桌上台灯 + 登记册 + 茶 + 花 — 亮灯的阅览室 */}
          <div className="vn-desk vn-desk-wide">
            <div className="vn-desk-top" />
            <div className="vn-desk-leg l" />
            <div className="vn-desk-leg r" />
            {/* 桌上台灯 */}
            <div className={`vn-desk-lamp glow-${backGlow} ${objectTriggered ? "is-triggered" : ""}`}>
              <div className="vn-desk-lamp-base" />
              <div className="vn-desk-lamp-rod" />
              <div className="vn-desk-lamp-shade" />
              <div className="vn-desk-lamp-bulb" />
            </div>
            {/* 翻开的登记册(桌上摆着) */}
            <div className="vn-register vn-register-small">
              <div className="vn-register-page left" />
              <div className="vn-register-page right" />
            </div>
            {/* 旁边的茶 */}
            <div className="vn-cup" />
          </div>
        </div>
      )}
      {targetKind === "photo" && (
        <div className="vn-object" style={{ left: `${targetX ?? 72}%` }}>
          <div className={`vn-photo-frame ${objectTriggered ? "is-triggered" : ""}`}>
            <div className="vn-photo-inner" />
          </div>
        </div>
      )}
      {targetKind === "bookshelf" && (
        <div className="vn-object" style={{ left: `${targetX ?? 72}%` }}>
          <div className={`vn-bookshelf ${objectTriggered ? "is-triggered" : ""}`}>
            <div className="vn-book b1" />
            <div className="vn-book b2" />
            <div className="vn-book b3" />
            <div className="vn-book b4" />
            <div className="vn-book b5" />
          </div>
        </div>
      )}
      {targetKind === "beaker" && (
        <div className="vn-object" style={{ left: `${targetX ?? 72}%` }}>
          <div className="vn-desk">
            <div className="vn-desk-top" />
            <div className="vn-desk-leg l" />
            <div className="vn-desk-leg r" />
            <div className={`vn-beaker ${objectTriggered ? "is-triggered" : ""}`} />
            <div className="vn-beaker-glow" />
          </div>
        </div>
      )}
      {targetKind === "keypad" && (
        <div className="vn-object" style={{ left: `${targetX ?? 28}%` }}>
          <div className={`vn-keypad-door ${objectTriggered ? "is-triggered" : ""}`}>
            <div className="vn-keypad-screen" />
            <div className="vn-keypad-buttons">
              <span /><span /><span /><span /><span />
            </div>
          </div>
        </div>
      )}
      {targetKind === "ghost" && (
        <div className="vn-object" style={{ left: `${targetX ?? 58}%` }}>
          {/* 桌上的椅子 + 对面模糊的影子 */}
          <div className="vn-desk vn-desk-wide">
            <div className="vn-desk-top" />
            <div className="vn-desk-leg l" />
            <div className="vn-desk-leg r" />
            <div className="vn-desk-lamp vn-desk-lamp-lit">
              <div className="vn-desk-lamp-base" />
              <div className="vn-desk-lamp-rod" />
              <div className="vn-desk-lamp-shade" />
              <div className="vn-desk-lamp-bulb" />
            </div>
          </div>
          <div className={`vn-chair`} style={{ left: "60%" }} />
          <div className={`vn-ghost-figure ${objectTriggered ? "is-triggered" : ""}`} style={{ left: "60%", bottom: "26%" }} />
        </div>
      )}
      {targetKind === "stairs" && (
        <div className="vn-object" style={{ left: `${targetX ?? 28}%` }}>
          <div className={`vn-stairs ${objectTriggered ? "is-triggered" : ""}`}>
            <div className="vn-stair s1" />
            <div className="vn-stair s2" />
            <div className="vn-stair s3" />
            <div className="vn-stair s4" />
          </div>
        </div>
      )}

      {/* === 暗角 === */}
      <div className="vn-vignette" />
      {/* === 浮尘粒子 === */}
      <div className="vn-particles">
        {Array.from({ length: 20 }).map((_, i) => (
          <span key={i} className={`vn-particle p${(i % 6) + 1}`} />
        ))}
      </div>

      {/* 顶部栏 */}
      <div className="vn-topbar">
        <button type="button" className="vn-back" onClick={onExit}>
          ← 返回章节列表
        </button>
        <span className="vn-chapter-name">{chapterTitle}</span>
        <div className="vn-topbar-actions">
          <button type="button" className="vn-back" onClick={openClueBook}>
            线索册
          </button>
          <button type="button" className="vn-back" onClick={openSavePanel}>
            存档
          </button>
          <button type="button" className="vn-back" onClick={() => setShowChat(true)}>
            守夜人
          </button>
        </div>
      </div>

      {/* 状态栏：精神值 / 电量，归 0 会触发坏结局 */}
      <div className="vn-statusbar">
        <div className="vn-meter">
          <span className="vn-meter-label">精神</span>
          <div className="vn-meter-track">
            <div
              className={`vn-meter-fill vn-meter-sanity ${
                (node?.sanity ?? 100) <= 30 ? "low" : ""
              }`}
              style={{ width: `${node?.sanity ?? 100}%` }}
            />
          </div>
          <span className="vn-meter-value">{node?.sanity ?? 100}</span>
        </div>
        <div className="vn-meter">
          <span className="vn-meter-label">电量</span>
          <div className="vn-meter-track">
            <div
              className={`vn-meter-fill vn-meter-battery ${
                (node?.battery ?? 100) <= 30 ? "low" : ""
              }`}
              style={{ width: `${node?.battery ?? 100}%` }}
            />
          </div>
          <span className="vn-meter-value">{node?.battery ?? 100}</span>
        </div>
      </div>

      {/* 人物剪影: 分开的头/躯干/两条手臂/两条腿 — 走路时各自摆动,arriving 时根据 arriveKind 做不同动作 */}
      <div
        className={[
          "vn-character",
          sceneActing === "walking" ? "is-walking" : "",
          isRunAway ? "is-running" : "",
          sceneActing === "arriving" && arriveKind !== "none" ? `arrive-${arriveKind}` : "",
          sceneActing === "arriving" && arriveKind === "none" ? "arrive-idle" : "",
        ].filter(Boolean).join(" ")}
        style={{ left: `${characterX}%` }}
      >
        <div className="vn-silhouette">
          <div className="vn-head" />
          <div className="vn-torso" />
          <div className="vn-arm left" />
          <div className="vn-arm right" />
          <div className="vn-legs">
            <div className="vn-leg left" />
            <div className="vn-leg right" />
          </div>
        </div>
        <div className="vn-floor-shadow" />
      </div>

      {/* 获得新线索提示 */}
      {toast ? <div className="vn-toast">🔍 {toast}</div> : null}

      {/* 底部对话框 */}
      {error ? (
        <div className="vn-dialog vn-dialog-error">
          <p>{error}</p>
          <button
            type="button"
            className="vn-btn primary"
            onClick={() =>
              load(initialNodeId ? storyApi.node(initialNodeId) : storyApi.entryNode(chapterId))
            }
          >
            重试
          </button>
        </div>
      ) : !loading && node ? (
        <div className="vn-dialog" onClick={skipTypewriter}>
          <div className="vn-dialog-title">
            {isEnding ? <span className="vn-ending-badge">结局</span> : null}
            {node.title}
          </div>
          <p className="vn-text">
            {displayedText}
            {!textDone ? <span className="vn-cursor">▌</span> : null}
          </p>
          {textDone ? (
            <div className="vn-choices">
              {isEnding && node.endingRating ? (
                <div
                  className={`vn-rating vn-rating-${node.endingRating.grade.toLowerCase()}`}
                  onClick={(e) => e.stopPropagation()}
                >
                  <div className="vn-rating-grade">{node.endingRating.grade}</div>
                  <div className="vn-rating-score">
                    {node.endingRating.score}
                    <span> / 100</span>
                  </div>
                  <div className="vn-rating-breakdown">{node.endingRating.breakdown}</div>
                  {node.endingRating.hiddenEpilogue ? (
                    <p className="vn-rating-epilogue">{node.endingRating.hiddenEpilogue}</p>
                  ) : null}
                </div>
              ) : null}
              {node.sceneObjects && node.sceneObjects.length > 0 ? (
                <div className="vn-explore" onClick={(e) => e.stopPropagation()}>
                  <div className="vn-explore-label">🔎 调查现场</div>
                  <div className="vn-explore-objects">
                    {node.sceneObjects.map((obj) => {
                      const done = exploredCodes.has(obj.code);
                      return (
                        <button
                          key={obj.code}
                          type="button"
                          className={`vn-explore-btn ${done ? "is-done" : ""}`}
                          disabled={exploreBusy}
                          onClick={() => void doExplore(obj.code)}
                        >
                          {obj.name}
                          {done ? <span className="vn-explore-check">✓</span> : null}
                        </button>
                      );
                    })}
                  </div>
                  {exploreFeedback ? (
                    <p className="vn-explore-feedback">{exploreFeedback}</p>
                  ) : null}
                </div>
              ) : null}
              {node.hasPuzzle ? (
                <div className="vn-puzzle">
                  <div className="vn-puzzle-hint">
                    {isKeywordPuzzle ? "🗝️ " : "🔒 "}
                    {node.puzzleHint}
                  </div>
                  <div className="vn-puzzle-row">
                    <input
                      className="vn-puzzle-input"
                      type="text"
                      inputMode={isKeywordPuzzle ? "text" : "numeric"}
                      maxLength={isKeywordPuzzle ? 20 : node.puzzleLength ?? 6}
                      placeholder={isKeywordPuzzle ? "输入口令" : "输入密码"}
                      value={pwd}
                      onChange={(e) =>
                        setPwd(
                          isKeywordPuzzle
                            ? e.target.value
                            : e.target.value.replace(/\D/g, "")
                        )
                      }
                      onClick={(e) => e.stopPropagation()}
                      disabled={puzzleBusy}
                      onKeyDown={(e) => {
                        if (e.key === "Enter") {
                          e.preventDefault();
                          void submitPuzzle();
                        }
                      }}
                    />
                    <button
                      type="button"
                      className="vn-btn primary"
                      disabled={puzzleBusy || pwd.length === 0}
                      onClick={(e) => {
                        e.stopPropagation();
                        void submitPuzzle();
                      }}
                    >
                      {puzzleBusy ? "校验中…" : "确认"}
                    </button>
                  </div>
                  <div className="vn-puzzle-meta">
                    剩余尝试次数：{puzzleLeft ?? node.puzzleAttemptsLeft ?? 3}
                    {puzzleMsg ? (
                      <span className="vn-puzzle-msg">{puzzleMsg}</span>
                    ) : null}
                  </div>
                </div>
              ) : null}
              {!isEnding
                ? node.choices.map((choice, idx) => (
                    <button
                      key={choice.id}
                      type="button"
                      className="vn-choice"
                      disabled={choosing}
                      onClick={(e) => {
                        e.stopPropagation();
                        runChoiceAct(choice.id, choice.text, idx, node.choices.length);
                      }}
                    >
                      <span className="vn-choice-arrow">▸</span>
                      {choice.text}
                    </button>
                  ))
                : null}
              {isEnding ? (
                <button type="button" className="vn-btn primary" onClick={onExit}>
                  回到章节列表
                </button>
              ) : null}
            </div>
          ) : (
            <div className="vn-hint">点击任意处跳过 ▸</div>
          )}
        </div>
      ) : (
        <div className="vn-loading">夜巡中…</div>
      )}

      <ClueBook open={showClues} clues={clues} onClose={() => setShowClues(false)} />
      <SavePanel
        open={showSaves}
        saves={saves}
        canSave={!!node}
        busy={saveBusy}
        onClose={() => setShowSaves(false)}
        onSave={doSave}
        onLoad={(save) => {
          setShowSaves(false);
          onLoadSave?.(save);
        }}
        onDelete={doDeleteSave}
      />
      <NightWatcherChat
        open={showChat}
        chapterId={chapterId}
        nodeId={node?.id ?? null}
        sanity={node?.sanity ?? 100}
        onStateChange={(s, b) =>
          setNode((prev) => (prev ? { ...prev, sanity: s, battery: b } : prev))
        }
        onClose={() => setShowChat(false)}
      />
    </div>
  );
}
