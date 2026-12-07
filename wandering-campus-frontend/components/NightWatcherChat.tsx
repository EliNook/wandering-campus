"use client";

import { useEffect, useRef, useState } from "react";
import { aiApi, HINT_SANITY_COST, type ChatMsg } from "@/lib/ai";
import { clueApi, type Clue } from "@/lib/clue";

type Props = {
  open: boolean;
  chapterId: number;
  /** 当前所在节点 id，章节列表页时为 null。 */
  nodeId: number | null;
  /** 当前精神值，用于判断能否负担一次提示。 */
  sanity: number;
  /** 提示扣减精神后，把最新状态回传给父组件更新状态条。 */
  onStateChange: (sanity: number, battery: number) => void;
  onClose: () => void;
};

const GREETING: ChatMsg = {
  role: "assistant",
  content:
    "夜很深了……你终于来了。在这所学校里，有些东西只有关灯之后才会现身。想问什么？",
};

/** 按已收集线索数给出守夜人的低语等级标签。 */
function gradeLabel(collected: number, total: number): string {
  if (collected <= 0) return "沉默";
  if (total > 0 && collected >= total) return "通晓";
  if (total > 0 && collected / total <= 0.5) return "模糊";
  return "清晰";
}

/** 守夜人聊天面板：上下文感知的 AI 对话 + 消耗精神值的正式提示。 */
export function NightWatcherChat({
  open,
  chapterId,
  nodeId,
  sanity,
  onStateChange,
  onClose,
}: Props) {
  const [messages, setMessages] = useState<ChatMsg[]>([GREETING]);
  const [input, setInput] = useState("");
  const [loading, setLoading] = useState(false);
  const [hintLoading, setHintLoading] = useState(false);
  const [clueList, setClueList] = useState<Clue[] | null>(null);
  const logRef = useRef<HTMLDivElement>(null);

  // 每次打开面板时刷新一次线索进度（可能刚收集了新线索）。
  useEffect(() => {
    if (!open) return;
    let alive = true;
    clueApi
      .list(chapterId)
      .then((list) => {
        if (alive) setClueList(list);
      })
      .catch(() => {
        /* 线索列表加载失败不影响对话 */
      });
    return () => {
      alive = false;
    };
  }, [open]);

  useEffect(() => {
    if (logRef.current) logRef.current.scrollTop = logRef.current.scrollHeight;
  }, [messages, loading, hintLoading]);

  if (!open) return null;

  const busy = loading || hintLoading;
  const collected = clueList ? clueList.filter((c) => c.collected).length : 0;
  const total = clueList ? clueList.length : 0;
  const canAfford = sanity >= HINT_SANITY_COST;

  const send = async () => {
    const text = input.trim();
    if (!text || busy) return;
    const next = [...messages, { role: "user" as const, content: text }];
    setMessages(next);
    setInput("");
    setLoading(true);
    try {
      const { reply } = await aiApi.chat(chapterId, nodeId, next);
      setMessages((m) => [...m, { role: "assistant", content: reply }]);
    } catch (err) {
      const reason = err instanceof Error ? err.message : "";
      setMessages((m) => [
        ...m,
        {
          role: "assistant",
          content: reason
            ? `（守夜人沉默了……${reason}）`
            : "（守夜人沉默了……稍后再试。）",
        },
      ]);
    } finally {
      setLoading(false);
    }
  };

  const askHint = async () => {
    if (busy || !canAfford) return;
    const next = [
      ...messages,
      { role: "user" as const, content: "（求提示：我现在该怎么做？）" },
    ];
    setMessages(next);
    setHintLoading(true);
    try {
      const res = await aiApi.hint(chapterId, nodeId, next);
      setMessages((m) => [...m, { role: "assistant", content: res.reply }]);
      // 回传扣减后的最新状态，让父组件的状态条就地更新（下次选选项时后端真值覆盖）。
      if (res.sanity != null && res.battery != null) {
        onStateChange(res.sanity, res.battery);
      }
      // 提示响应里带了最新线索数，顺手刷新一下等级显示。
      if (clueList) {
        // 线索收集数可能因提示前的探索已变化，重新拉取一次确保准确。
        clueApi.list(chapterId).then(setClueList).catch(() => {});
      }
    } catch {
      setMessages((m) => [
        ...m,
        { role: "assistant", content: "（守夜人没有回应……）" },
      ]);
    } finally {
      setHintLoading(false);
    }
  };

  return (
    <div className="vn-overlay" onClick={onClose}>
      <div className="vn-panel vn-chat-panel" onClick={(e) => e.stopPropagation()}>
        <div className="vn-panel-head">
          <h3>
            守夜人
            <span className="vn-panel-sub">深夜的低语者</span>
          </h3>
          <button type="button" className="vn-icon-btn" onClick={onClose} aria-label="关闭">
            ×
          </button>
        </div>

        {clueList ? (
          <div className="vn-chat-meta">
            <span className="vn-clue-progress">
              已收集线索 {collected}/{total}
            </span>
            <span className={`vn-grade vn-grade-${gradeLabel(collected, total)}`}>
              低语：{gradeLabel(collected, total)}
            </span>
          </div>
        ) : null}

        <div className="vn-chat-log" ref={logRef}>
          {messages.map((m, i) => (
            <div key={i} className={`vn-chat-msg ${m.role}`}>
              <div className="vn-chat-bubble">{m.content}</div>
            </div>
          ))}
          {busy ? (
            <div className="vn-chat-msg assistant">
              <div className="vn-chat-bubble vn-typing">
                守夜人正在聆听
                <span className="vn-dots">…</span>
              </div>
            </div>
          ) : null}
        </div>

        <div className="vn-hint-row">
          <button
            type="button"
            className="vn-btn vn-hint-btn"
            onClick={askHint}
            disabled={busy || !canAfford}
            title={
              canAfford
                ? "求一次正式提示，消耗精神值"
                : "精神不足，无法承受守夜人的低语"
            }
          >
            求提示
            <span className="vn-hint-cost">精神 −{HINT_SANITY_COST}</span>
          </button>
          <span className="vn-hint-hint">
            线索收集得越多，守夜人透露得越多
          </span>
        </div>

        <div className="vn-chat-input">
          <input
            value={input}
            onChange={(e) => setInput(e.target.value)}
            onKeyDown={(e) => {
              if (e.key === "Enter") send();
            }}
            placeholder="低声问守夜人些什么……（自由对话不消耗精神）"
            disabled={busy}
          />
          <button
            type="button"
            className="vn-btn primary"
            onClick={send}
            disabled={busy || !input.trim()}
          >
            发送
          </button>
        </div>
      </div>
    </div>
  );
}
