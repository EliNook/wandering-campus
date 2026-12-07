"use client";

import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
  type ReactNode,
} from "react";
import {
  ApiError,
  authApi,
  readToken,
  writeToken,
  type Account,
} from "./api";

export type AuthStatus = "loading" | "anonymous" | "authenticated";

type AuthContextValue = {
  status: AuthStatus;
  user: Account | null;
  notice: string | null;
  clearNotice: () => void;
  signIn: (identifier: string, password: string) => Promise<void>;
  signOut: () => Promise<void>;
  expireSession: (message?: string) => void;
};

const AuthContext = createContext<AuthContextValue | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [status, setStatus] = useState<AuthStatus>("loading");
  const [user, setUser] = useState<Account | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  // 挂载时恢复会话：有 token 就向后端确认，401 则清理。
  useEffect(() => {
    let cancelled = false;

    async function restore() {
      if (!readToken()) {
        if (!cancelled) setStatus("anonymous");
        return;
      }
      try {
        const account = await authApi.me();
        if (cancelled) return;
        setUser(account);
        setStatus("authenticated");
      } catch (error) {
        if (cancelled) return;
        writeToken(null);
        setUser(null);
        setStatus("anonymous");
        if (error instanceof ApiError && error.status === 401) {
          setNotice("登录已失效，请重新登录");
        }
      }
    }

    void restore();
    return () => {
      cancelled = true;
    };
  }, []);

  const signIn = useCallback(async (identifier: string, password: string) => {
    const result = await authApi.login(identifier, password);
    writeToken(result.token);
    setUser(result.user);
    setNotice(null);
    setStatus("authenticated");
  }, []);

  const signOut = useCallback(async () => {
    try {
      await authApi.logout();
    } catch {
      // 退出接口失败不影响本地清理，避免残留登录态。
    } finally {
      writeToken(null);
      setUser(null);
      setStatus("anonymous");
    }
  }, []);

  const clearNotice = useCallback(() => setNotice(null), []);

  // 业务接口返回 401 时调用：token 已失效，只做本地清理，不再请求退出接口。
  const expireSession = useCallback((message = "登录已失效，请重新登录") => {
    writeToken(null);
    setUser(null);
    setStatus("anonymous");
    setNotice(message);
  }, []);

  const value = useMemo<AuthContextValue>(
    () => ({
      status,
      user,
      notice,
      clearNotice,
      signIn,
      signOut,
      expireSession,
    }),
    [status, user, notice, clearNotice, signIn, signOut, expireSession],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthContextValue {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error("useAuth 必须在 AuthProvider 内使用");
  }
  return context;
}
