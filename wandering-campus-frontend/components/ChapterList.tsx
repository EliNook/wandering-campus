"use client";

import { useEffect, useState } from "react";
import { ApiError } from "@/lib/api";
import { useAuth } from "@/lib/auth";
import { storyApi, type Chapter } from "@/lib/story";

type Props = {
  onOpen: (chapter: Chapter) => void;
};

export function ChapterList({ onOpen }: Props) {
  const { expireSession } = useAuth();
  const [chapters, setChapters] = useState<Chapter[] | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let cancelled = false;

    storyApi
      .chapters()
      .then((data) => {
        if (!cancelled) setChapters(data);
      })
      .catch((cause) => {
        if (cancelled) return;
        if (cause instanceof ApiError && cause.status === 401) {
          expireSession();
          return;
        }
        setError(cause instanceof ApiError ? cause.message : "网络异常，请稍后重试");
      });

    return () => {
      cancelled = true;
    };
  }, [expireSession]);

  return (
    <main className="library">
      <div className="library-title">
        <div>
          <h1>章节</h1>
          <p>十点以后，不要回头看四楼的灯。</p>
        </div>
      </div>

      {error ? (
        <section className="empty-state">
          <h2>章节暂时无法加载</h2>
          <p>{error}</p>
          <button
            type="button"
            className="button secondary"
            onClick={() => window.location.reload()}
          >
            重试
          </button>
        </section>
      ) : null}

      {!error && chapters === null ? (
        <div className="gallery-loading">正在加载章节…</div>
      ) : null}

      {!error && chapters !== null && chapters.length === 0 ? (
        <section className="empty-state">
          <h2>还没有章节</h2>
          <p>剧本内容将在后续版本中加入。</p>
        </section>
      ) : null}

      {!error && chapters !== null && chapters.length > 0 ? (
        <div className="chapter-grid">
          {chapters.map((chapter) => (
            <article className="chapter-card" key={chapter.id}>
              <span className="chapter-index">第 {chapter.orderIndex} 章</span>
              <h2>{chapter.title}</h2>
              <p>{chapter.summary}</p>
              <button type="button" className="button primary" onClick={() => onOpen(chapter)}>
                进入章节
              </button>
            </article>
          ))}
        </div>
      ) : null}
    </main>
  );
}
