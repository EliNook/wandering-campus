"use client";

import { useState } from "react";
import type { SaveSlot } from "@/lib/save";

type Props = {
  open: boolean;
  saves: SaveSlot[];
  canSave: boolean;
  busy?: boolean;
  onClose: () => void;
  onSave: () => void;
  onLoad: (save: SaveSlot) => void;
  onDelete: (id: number) => void;
};

function formatTime(iso: string) {
  try {
    return new Date(iso).toLocaleString("zh-CN", { hour12: false });
  } catch {
    return iso;
  }
}

/** 存档 / 读档面板：存当前节点、列出历史存档并读档 / 删除。 */
export function SavePanel({
  open,
  saves,
  canSave,
  busy,
  onClose,
  onSave,
  onLoad,
  onDelete,
}: Props) {
  const [confirmId, setConfirmId] = useState<number | null>(null);
  if (!open) return null;

  return (
    <div className="vn-overlay" onClick={onClose}>
      <div className="vn-panel" onClick={(e) => e.stopPropagation()}>
        <div className="vn-panel-head">
          <h3>存档 / 读档</h3>
          <button type="button" className="vn-icon-btn" onClick={onClose} aria-label="关闭">
            ×
          </button>
        </div>

        <div className="vn-save-actions">
          <button
            type="button"
            className="vn-btn primary"
            disabled={!canSave || busy}
            onClick={onSave}
          >
            存到当前节点
          </button>
        </div>

        <div className="vn-save-list">
          {saves.length === 0 ? (
            <p className="vn-empty">还没有存档。</p>
          ) : (
            saves.map((s) => (
              <div key={s.id} className="vn-save-row">
                <div className="vn-save-info">
                  <div className="vn-save-title">{s.label}</div>
                  <div className="vn-save-meta">
                    {s.chapterTitle} · {s.nodeTitle}
                  </div>
                  <div className="vn-save-meta">{formatTime(s.createdAt)}</div>
                </div>
                <div className="vn-save-row-actions">
                  <button
                    type="button"
                    className="vn-btn primary"
                    onClick={() => onLoad(s)}
                  >
                    读档
                  </button>
                  <button
                    type="button"
                    className="vn-btn ghost"
                    onClick={() => setConfirmId(s.id)}
                  >
                    删除
                  </button>
                </div>
                {confirmId === s.id ? (
                  <div className="vn-confirm">
                    <span>确定删除这条存档？</span>
                    <button
                      type="button"
                      className="vn-btn danger"
                      onClick={() => {
                        onDelete(s.id);
                        setConfirmId(null);
                      }}
                    >
                      删除
                    </button>
                    <button
                      type="button"
                      className="vn-btn ghost"
                      onClick={() => setConfirmId(null)}
                    >
                      取消
                    </button>
                  </div>
                ) : null}
              </div>
            ))
          )}
        </div>
      </div>
    </div>
  );
}
