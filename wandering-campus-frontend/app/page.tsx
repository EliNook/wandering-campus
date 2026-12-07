import { AppShell } from "@/components/AppShell";
import { AuthProvider } from "@/lib/auth";

export default function Home() {
  return (
    <AuthProvider>
      <AppShell />
    </AuthProvider>
  );
}
