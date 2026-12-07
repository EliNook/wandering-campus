import { apiFetch } from "./api";

export type ChatMsg = { role: "user" | "assistant"; content: string };

export type HintResult = {
  reply: string;
  /** 扣减后的最新精神值（前端用于就地更新状态条）。 */
  sanity: number | null;
  battery: number | null;
  /** 当前已收集线索数。 */
  clueCount: number;
  /** 提示等级 0~3，越大透露越多。 */
  hintLevel: number;
  /** false 表示精神不足、未扣费也未生成提示。 */
  afforded: boolean;
};

/** 每次求提示消耗的精神值，需与后端 AiService.HINT_SANITY_COST 保持一致。 */
export const HINT_SANITY_COST = 6;

export const aiApi = {
  /** 与守夜人对话：带上当前章节 / 节点与对话历史，返回守夜人的回复（自由对话，不消耗状态）。 */
  chat(chapterId: number, nodeId: number | null, messages: ChatMsg[]) {
    return apiFetch<{ reply: string }>("/api/ai/chat", {
      method: "POST",
      body: JSON.stringify({ chapterId, nodeId, messages }),
    });
  },

  /** 求一次正式提示：质量按已收集线索数分级，消耗精神值，返回最新状态。 */
  hint(chapterId: number, nodeId: number | null, messages: ChatMsg[]) {
    return apiFetch<HintResult>("/api/ai/hint", {
      method: "POST",
      body: JSON.stringify({ chapterId, nodeId, messages }),
    });
  },
};
