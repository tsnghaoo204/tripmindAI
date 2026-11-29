import { Header } from "@/components/common/Header"
import { getToken } from "@/lib/auth-storage"
import { Outlet, createFileRoute, redirect } from "@tanstack/react-router"

export const Route = createFileRoute("/_layout")({
  beforeLoad: ({ location }) => {
    if (!getToken()) {
      throw redirect({ to: "/login", search: { redirect: location.href } })
    }
  },
  component: LayoutComponent,
})

function LayoutComponent() {
  return (
    <div className="flex min-h-screen flex-col bg-background">
      <Header />
      <main className="flex-1">
        <Outlet />
      </main>
      <footer className="border-t border-border/80 bg-secondary/45 py-5 text-xs text-muted-foreground">
        <div className="container mx-auto max-w-7xl px-4 sm:px-6 flex flex-col sm:flex-row items-center justify-between gap-2">
          <span className="font-medium text-foreground/80">TripMind &copy; 2026</span>
          <span>Nền tảng lập kế hoạch và quản lý hành trình du lịch</span>
        </div>
      </footer>
    </div>
  )
}
