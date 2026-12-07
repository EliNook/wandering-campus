import { apiFetch } from "./api";

export type Clue = {
  id: number;
  code: string;
  title: string;
  description: string;
  chapterId: number;
  orderIndex: number;
  /** 当前登录账号是否已收集这条线索。 */
  collected: boolean;
};

export const clueApi = {
  /**
   * 线索册：带当前账号是否已收集。
   * 传 chapterId 时只返回该章节的线索——多章节下隔离线索册与提示进度。
   */
  list(chapterId?: number) {
    const qs = chapterId != null ? `?chapterId=${chapterId}` : "";
    return apiFetch<Clue[]>(`/api/clues${qs}`);
  },

  /** 手动收集某条线索（幂等）。 */
  collect(clueId: number) {
    return apiFetch<Clue>(`/api/clues/${clueId}/collect`, { method: "POST" });
  },
};
