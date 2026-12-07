import type { Metadata } from "next";
import "./globals.css";

export const metadata: Metadata = {
  title: "夜巡校园",
  description: "夜巡校园 · 分支剧情解谜",
};

export default function RootLayout({ children }: LayoutProps<"/">) {
  return (
    <html lang="zh-CN" className="h-full antialiased">
      <body className="min-h-full">{children}</body>
    </html>
  );
}
