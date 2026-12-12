import { KnowledgeManagementTab } from "@/components/pages/admin/KnowledgeManagementTab"
import { MetricsTab } from "@/components/pages/admin/MetricsTab"
import { ToolsTab, adminToolsQuery } from "@/components/pages/admin/ToolsTab"
import { TripsTab, adminTripsQuery } from "@/components/pages/admin/TripsTab"
import { UsersTab, adminUsersQuery } from "@/components/pages/admin/UsersTab"
import { Button } from "@/components/ui/button"
import { Card } from "@/components/ui/card"
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs"
import { queryKeys } from "@/hooks/query-keys"
import { getStoredUser } from "@/lib/auth-storage"
import { useQuery, useQueryClient } from "@tanstack/react-query"
import { createFileRoute, redirect } from "@tanstack/react-router"
import { BarChart3, BookOpen, Compass, RotateCw, ShieldCheck, Users, Wrench } from "lucide-react"
import { useState } from "react"

export const Route = createFileRoute("/_layout/admin")({
  beforeLoad: () => {
    if (getStoredUser()?.role !== "ADMIN") throw redirect({ to: "/" })
  },
  component: AdminPage,
})

function AdminPage() {
  const queryClient = useQueryClient()
  const [activeTab, setActiveTab] = useState("users")

  const users = useQuery(adminUsersQuery)
  const trips = useQuery(adminTripsQuery)
  const tools = useQuery(adminToolsQuery)

  const kpis = [
    { label: "Tài khoản", value: users.data?.totalElements ?? "—", icon: Users, accent: "border-t-primary" },
    {
      label: "Kế hoạch chuyến đi",
      value: trips.data?.totalElements ?? "—",
      icon: Compass,
      accent: "border-t-emerald-500",
    },
    {
      label: "Nhật ký công cụ",
      value: tools.data?.totalElements ?? tools.data?.content.length ?? "—",
      icon: Wrench,
      accent: "border-t-amber-500",
    },
    { label: "Phiên bản quản trị", value: "v2.0", icon: ShieldCheck, accent: "border-t-sky-500" },
  ]

  return (
    <div className="container mx-auto max-w-7xl px-4 sm:px-6 py-8 space-y-8 animate-fade-in">
      <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-4 border-b border-border/80 pb-6">
        <div className="space-y-1">
          <span className="text-xs font-semibold uppercase tracking-wider text-amber-600 dark:text-amber-400">
            Điều hành nền tảng
          </span>
          <h1 className="font-display text-3xl sm:text-4xl font-semibold tracking-tight text-foreground">
            Quản trị hệ thống
          </h1>
        </div>

        <Button
          size="sm"
          variant="outline"
          onClick={() => queryClient.invalidateQueries({ queryKey: queryKeys.admin.all })}
          className="gap-1.5 self-start sm:self-auto"
        >
          <RotateCw className="h-3.5 w-3.5" /> Làm mới dữ liệu
        </Button>
      </div>

      {/* Executive KPI Overview */}
      <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
        {kpis.map(({ label, value, icon: Icon, accent }) => (
          <Card key={label} className={`p-4 space-y-2 border-t-2 ${accent}`}>
            <div className="flex items-center justify-between text-xs text-muted-foreground">
              <span>{label}</span>
              <Icon className="h-4 w-4 text-primary" aria-hidden />
            </div>
            <div className="text-2xl font-extrabold tabular-nums text-foreground">{value}</div>
          </Card>
        ))}
      </div>

      <Tabs value={activeTab} onValueChange={setActiveTab} className="space-y-6">
        <TabsList aria-label="Khu vực quản trị">
          <TabsTrigger value="users">
            <Users className="h-4 w-4" aria-hidden /> Tài khoản ({users.data?.totalElements ?? "…"})
          </TabsTrigger>
          <TabsTrigger value="trips">
            <Compass className="h-4 w-4" aria-hidden /> Chuyến đi ({trips.data?.totalElements ?? "…"})
          </TabsTrigger>
          <TabsTrigger value="knowledge">
            <BookOpen className="h-4 w-4" aria-hidden /> Cẩm nang điểm đến
          </TabsTrigger>
          <TabsTrigger value="metrics">
            <BarChart3 className="h-4 w-4" aria-hidden /> Thống kê vận hành
          </TabsTrigger>
          <TabsTrigger value="tools">
            <Wrench className="h-4 w-4" aria-hidden /> Nhật ký công cụ (
            {tools.data?.totalElements ?? tools.data?.content.length ?? "…"})
          </TabsTrigger>
        </TabsList>

        <TabsContent value="users">
          <UsersTab />
        </TabsContent>
        <TabsContent value="trips">
          <TripsTab />
        </TabsContent>
        <TabsContent value="knowledge">
          <KnowledgeManagementTab />
        </TabsContent>
        <TabsContent value="metrics">
          <MetricsTab />
        </TabsContent>
        <TabsContent value="tools">
          <ToolsTab />
        </TabsContent>
      </Tabs>
    </div>
  )
}
