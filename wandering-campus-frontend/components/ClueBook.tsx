"use client";

import type { Clue } from "@/lib/clue";

type Props = {
  open: boolean;
  clues: Clue[];
  onClose: () => void;
};

/** 线索册面板：列出全部线索，已收集的展示详情，未收集的打码。 */
export function ClueBook({ open, clues, onClose }: Props) {
  if (!open) return null;
  const collected = clues.filter((c) => c.collected).length;

  return (
    <div className="vn-overlay" onClick={onClose}>
      <div className="vn-panel vn-panel-wide" onClick={(e) => e.stopPropagation()}>
        <div className="vn-panel-head">
          <h3>
            线索册
            <span className="vn-panel-sub">
              已收集 {collected} / {clues.length}
            </span>
          </h3>
          <button type="button" className="vn-icon-btn" onClick={onClose} aria-label="关闭">
            ×
          </button>
        </div>
        <div className="vn-clue-grid">
          {clues.length === 0 ? (
            <p className="vn-empty">还没有线索，继续探索剧情吧。</p>
          ) : (
            clues.map((c) => (
              <div
                key={c.id}
                className={`vn-clue-card ${c.collected ? "is-collected" : "is-locked"}`}
              >
                {c.collected ? (
                  <>
                    <div className="vn-clue-title">{c.title}</div>
                    <p className="vn-clue-desc">{c.description}</p>
                  </>
                ) : (
                  <>
                    <div className="vn-clue-title">？？？</div>
                    <p className="vn-clue-desc">尚未发现的线索，继续探索剧情。</p>
                  </>
                )}
              </div>
            ))
          )}
        </div>
      </div>
    </div>
  );
}
