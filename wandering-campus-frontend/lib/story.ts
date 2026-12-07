import { apiFetch } from "./api";
import type { Clue } from "./clue";

export type Chapter = {
  id: number;
  code: string;
  title: string;
  summary: string;
  orderIndex: number;
};

export type NodeChoice = {
  id: number;
  text: string;
  orderIndex: number;
};

/** 场景里可点击的探索物件（只下发 code 和名称，不暴露是否藏线索）。 */
export type SceneObject = {
  code: string;
  name: string;
};

/** 点击物件后的结果：feedback 是描述，若首次发现线索则 collectedClue 有值。 */
export type ExploreResult = {
  feedback: string;
  collectedClue?: Clue | null;
};

/** 结局评级：仅 ENDING 节点下发。hiddenEpilogue 只在 S 级时非空（解锁的隐藏尾声）。 */
export type EndingRating = {
  grade: "S" | "A" | "B" | "C";
  score: number;
  clueCount: number;
  hintCount: number;
  remainingSanity: number;
  breakdown: string;
  hiddenEpilogue?: string | null;
};

export type StoryNode = {
  id: number;
  code: string;
  title: string;
  content: string;
  type: string; // START / NORMAL / ENDING
  chapterId: number;
  choices: NodeChoice[];
  /** 进入这个节点时新获得的线索（首次发现才有值，用于弹提示）。 */
  collectedClue?: Clue | null;
  /** 是否为密码锁节点。为 true 时前端渲染密码输入框（正确密码不下发）。 */
  hasPuzzle?: boolean;
  /** 谜题类型：PASSWORD=数字密码（默认）/ KEYWORD=关键词文本。决定输入框渲染。 */
  puzzleType?: "PASSWORD" | "KEYWORD" | null;
  /** 密码位数，用于限制输入长度。 */
  puzzleLength?: number | null;
  /** 给玩家的密码提示。 */
  puzzleHint?: string | null;
  /** 剩余尝试次数。 */
  puzzleAttemptsLeft?: number | null;
  /** 该节点的可探索物件。非空时玩家需点击物件才收集线索。 */
  sceneObjects?: SceneObject[];
  /** 当前精神值（0-100），归 0 触发崩溃坏结局。 */
  sanity?: number | null;
  /** 当前电量（0-100），归 0 触发灯灭坏结局。 */
  battery?: number | null;
  /** 结局评级：仅 ENDING 节点有值。 */
  endingRating?: EndingRating | null;
};

/** 密码校验结果：正确返回 success 节点；次数耗尽返回 fail 节点；否则留在当前节点。 */
export type PuzzleResult = {
  correct: boolean;
  exhausted: boolean;
  node: StoryNode | null;
  message?: string | null;
  attemptsLeft?: number | null;
};

export const storyApi = {
  chapters() {
    return apiFetch<Chapter[]>("/api/story/chapters");
  },

  /** 取某章节的入口节点。 */
  entryNode(chapterId: number) {
    return apiFetch<StoryNode>(`/api/story/chapters/${chapterId}/entry`);
  },

  /** 按 id 取节点。 */
  node(nodeId: number) {
    return apiFetch<StoryNode>(`/api/story/nodes/${nodeId}`);
  },

  /** 点选一个选项，返回它指向的下一个节点。 */
  choose(choiceId: number) {
    return apiFetch<StoryNode>("/api/story/choices", {
      method: "POST",
      body: JSON.stringify({ choiceId }),
    });
  },

  /** 提交密码。正确→成功节点；错误→剩余次数；次数耗尽→失败结局节点。 */
  submitPuzzle(nodeId: number, password: string) {
    return apiFetch<PuzzleResult>("/api/story/puzzle", {
      method: "POST",
      body: JSON.stringify({ nodeId, password }),
    });
  },

  /** 点击场景里的可探索物件，返回反馈；若藏有线索且首次发现则附上新线索。 */
  explore(nodeId: number, objectCode: string) {
    return apiFetch<ExploreResult>("/api/story/explore", {
      method: "POST",
      body: JSON.stringify({ nodeId, objectCode }),
    });
  },
};
