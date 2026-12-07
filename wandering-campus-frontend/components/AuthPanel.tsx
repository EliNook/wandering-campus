"use client";

import { useState, type FormEvent } from "react";
import { ApiError, authApi } from "@/lib/api";
import { useAuth } from "@/lib/auth";
import { ArrowRightIcon, EyeIcon, EyeOffIcon, MoonIcon } from "./icons";

type Mode = "login" | "register";

function messageFor(error: unknown): string {
  if (error instanceof ApiError) {
    switch (error.key) {
      case "INVALID_CREDENTIALS":
        return "用户名、邮箱或密码错误";
      case "EMAIL_EXISTS":
        return "该邮箱已注册";
      case "USERNAME_EXISTS":
        return "该用户名已存在";
      default:
        return error.message;
    }
  }
  return "网络异常，请稍后重试";
}

export function AuthPanel() {
  const { signIn, notice, clearNotice } = useAuth();
  const [mode, setMode] = useState<Mode>("login");
  const [identifier, setIdentifier] = useState("");
  const [password, setPassword] = useState("");
  const [showPassword, setShowPassword] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  function switchMode(next: Mode) {
    if (busy || next === mode) return;
    setMode(next);
    setPassword("");
    setError(null);
    clearNotice();
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (busy) return;

    const trimmed = identifier.trim();
    if (!trimmed) {
      setError("请输入用户名或邮箱");
      return;
    }
    if (password.length < 6 || password.length > 64) {
      setError("密码需为 6—64 个字符");
      return;
    }

    setBusy(true);
    setError(null);
    clearNotice();
    try {
      if (mode === "register") {
        await authApi.register(trimmed, password);
      }
      await signIn(trimmed, password);
    } catch (submitError) {
      setError(messageFor(submitError));
    } finally {
      setBusy(false);
    }
  }

  const submitLabel = busy
    ? "正在处理…"
    : mode === "login"
      ? "进入校园"
      : "注册账号";

  return (
    <main className="auth-scene">
      {/* 深夜图书馆走廊渐变背景 */}
      <div className="auth-scene-bg" />
      {/* 暗角，营造手电筒 / 昏暗氛围 */}
      <div className="vn-vignette" />
      {/* 一扇亮着暖光的窗：故事的核心意象，会轻微闪烁 */}
      <div className="auth-window" aria-hidden="true">
        <div className="auth-window-frame">
          <div className="auth-window-light" />
        </div>
      </div>
      {/* 浮尘粒子：与游戏内场景同款 */}
      <div className="vn-particles">
        {Array.from({ length: 18 }).map((_, i) => (
          <span key={i} className={`vn-particle p${(i % 6) + 1}`} />
        ))}
      </div>

      <div className="auth-scene-content">
        <div className="auth-brand">
          <div className="auth-brand-mark">
            <MoonIcon size={34} />
          </div>
          <h1>
            夜巡校园<span>。</span>
          </h1>
          <p>十点以后，不要回头看四楼的灯。登录后从旧图书馆开始你的夜巡。</p>
        </div>

        <section className="auth-card" aria-label="账号登录与注册">
          <div className="app-glyph">
            <MoonIcon size={24} />
          </div>
          <h2>{mode === "login" ? "夜巡者，欢迎回来" : "成为夜巡者"}</h2>
          <div className="auth-tabs" role="tablist" aria-label="账号操作">
            <button
              type="button"
              role="tab"
              aria-selected={mode === "login"}
              onClick={() => switchMode("login")}
            >
              登录
            </button>
            <button
              type="button"
              role="tab"
              aria-selected={mode === "register"}
              onClick={() => switchMode("register")}
            >
              注册
            </button>
          </div>

          {notice ? <div className="feedback notice">{notice}</div> : null}
          {error ? (
            <div className="feedback error" role="alert">
              {error}
            </div>
          ) : null}

          <form onSubmit={handleSubmit}>
            <div className="field">
              <label htmlFor="identifier">用户名或邮箱</label>
              <input
                id="identifier"
                name="identifier"
                type="text"
                placeholder="用户名或邮箱"
                autoComplete="username"
                maxLength={254}
                value={identifier}
                onChange={(event) => setIdentifier(event.target.value)}
                required
              />
            </div>

            <div className="field">
              <label htmlFor="password">密码</label>
              <div className="password-input">
                <input
                  id="password"
                  name="password"
                  type={showPassword ? "text" : "password"}
                  autoComplete={mode === "login" ? "current-password" : "new-password"}
                  minLength={6}
                  maxLength={64}
                  value={password}
                  onChange={(event) => setPassword(event.target.value)}
                  aria-describedby="password-hint"
                  required
                />
                <button
                  type="button"
                  className="icon-button"
                  aria-label={showPassword ? "隐藏密码" : "显示密码"}
                  onClick={() => setShowPassword((value) => !value)}
                >
                  {showPassword ? <EyeOffIcon /> : <EyeIcon />}
                </button>
              </div>
              <p className="field-hint" id="password-hint">
                6—64个字符
              </p>
            </div>

            <button className="button primary submit" type="submit" disabled={busy}>
              {submitLabel}
              {busy ? null : <ArrowRightIcon />}
            </button>
          </form>
        </section>
      </div>
    </main>
  );
}
