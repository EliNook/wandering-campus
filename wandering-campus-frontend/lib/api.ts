export type Account = {
  id: number;
  username: string;
  email: string;
  createdAt: string;
};

export type LoginResult = {
  user: Account;
  token: string;
};

export class ApiError extends Error {
  readonly status: number;
  readonly key: string;

  constructor(status: number, key: string, message: string) {
    super(message);
    this.name = "ApiError";
    this.status = status;
    this.key = key;
  }
}

const TOKEN_KEY = "image-station.token";

export function readToken(): string | null {
  if (typeof window === "undefined") return null;
  return window.localStorage.getItem(TOKEN_KEY);
}

export function writeToken(token: string | null) {
  if (typeof window === "undefined") return;
  if (token) {
    window.localStorage.setItem(TOKEN_KEY, token);
  } else {
    window.localStorage.removeItem(TOKEN_KEY);
  }
}

/**
 * 统一请求封装：
 * - 相对路径 /api/*，由 next.config.ts 的 rewrites 转发到后端；
 * - 自动附加 Authorization: Bearer <token>；
 * - 204 或空响应体直接返回 null（退出接口即是 204）；
 * - 非 2xx 抛出带 status / key 的 ApiError，供页面映射中文提示。
 */
export async function apiFetch<T>(
  path: string,
  init: RequestInit = {},
): Promise<T> {
  const headers = new Headers(init.headers);
  const token = readToken();
  if (token) headers.set("Authorization", `Bearer ${token}`);
  if (init.body && !(init.body instanceof FormData)) {
    headers.set("Content-Type", "application/json");
  }

  let response: Response;
  try {
    response = await fetch(path, { ...init, headers, cache: "no-store" });
  } catch {
    throw new ApiError(0, "NETWORK_ERROR", "网络异常，请稍后重试");
  }

  if (response.status === 204 || response.headers.get("content-length") === "0") {
    return null as T;
  }

  const text = await response.text();
  let data: unknown = null;
  if (text) {
    try {
      data = JSON.parse(text);
    } catch {
      data = null;
    }
  }

  if (!response.ok) {
    const body = (data ?? {}) as { key?: string; message?: string };
    throw new ApiError(
      response.status,
      body.key ?? "UNKNOWN",
      body.message ?? "请求失败，请稍后重试",
    );
  }

  return data as T;
}

export const authApi = {
  register(identifier: string, password: string) {
    return apiFetch<Account>("/api/auth/register", {
      method: "POST",
      body: JSON.stringify({ identifier, password }),
    });
  },
  login(identifier: string, password: string) {
    return apiFetch<LoginResult>("/api/auth/login", {
      method: "POST",
      body: JSON.stringify({ identifier, password }),
    });
  },
  me() {
    return apiFetch<Account>("/api/auth/me");
  },
  logout() {
    return apiFetch<null>("/api/auth/logout", { method: "POST" });
  },
};
