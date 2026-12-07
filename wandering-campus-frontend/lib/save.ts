import { apiFetch } from "./api";

export type SaveSlot = {
  id: number;
  chapterId: number;
  chapterTitle: string;
  nodeId: number;
  nodeTitle: string;
  label: string;
  createdAt: string;
};

export const saveApi = {
  /** 当前账号的全部存档（最新在前）。 */
  list() {
    return apiFetch<SaveSlot[]>("/api/saves");
  },

  /** 在 chapterId 的 nodeId 处存一条，可选备注。 */
  create(chapterId: number, nodeId: number, label?: string) {
    return apiFetch<SaveSlot>("/api/saves", {
      method: "POST",
      body: JSON.stringify({ chapterId, nodeId, label }),
    });
  },

  /** 读档：取某条存档的章节/节点信息。 */
  get(id: number) {
    return apiFetch<SaveSlot>(`/api/saves/${id}`);
  },

  /** 删除某条存档。 */
  remove(id: number) {
    return apiFetch<null>(`/api/saves/${id}`, { method: "DELETE" });
  },
};
