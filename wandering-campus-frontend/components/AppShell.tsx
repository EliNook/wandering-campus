"use client";

import { useState } from "react";
import { useAuth } from "@/lib/auth";
import { AuthPanel } from "./AuthPanel";
import { ChapterList } from "./ChapterList";
import { NodeView } from "./NodeView";
import { LogoutIcon, MoonIcon } from "./icons";
import type { Chapter } from "@/lib/story";
import type { SaveSlot } from "@/lib/save";

function Header() {
  const { user, signOut } = useAuth();
  if (!user) return null;

  return (
    <header className="app-header">
      <div className="header-inner">
        <div className="wordmark">
          <span className="brand-icon">
            <MoonIcon size={18} />
          </span>
          夜巡校园
        </div>
        <div className="header-actions">
          <div className="user-chip">
            <strong>{user.username}</strong>
            <span>{user.email}</span>
          </div>
          <span className="avatar">{user.username.slice(0, 1)}</span>
          <button
            type="button"
            className="button"
            onClick={() => void signOut()}
          >
            <LogoutIcon />
            退出
          </button>
        </div>
      </div>
    </header>
  );
}

type Active = { chapter: Chapter; nodeId?: number };

export function AppShell() {
  const { status } = useAuth();
  const [active, setActive] = useState<Active | null>(null);

  if (status === "loading") {
    return <div className="loading-screen">正在恢复会话…</div>;
  }

  if (status === "anonymous") {
    return <AuthPanel />;
  }

  return (
    <div className="app-dark">
      <Header />
      {active ? (
        <NodeView
          chapterId={active.chapter.id}
          chapterTitle={active.chapter.title}
          initialNodeId={active.nodeId}
          onExit={() => setActive(null)}
          onLoadSave={(save: SaveSlot) =>
            setActive({
              // 用存档里带的章节信息构造一个最小 Chapter，NodeView 只需要 id 与标题
              chapter: {
                id: save.chapterId,
                code: "",
                title: save.chapterTitle,
                summary: "",
                orderIndex: 0,
              },
              nodeId: save.nodeId,
            })
          }
        />
      ) : (
        <ChapterList onOpen={(chapter) => setActive({ chapter })} />
      )}
    </div>
  );
}
