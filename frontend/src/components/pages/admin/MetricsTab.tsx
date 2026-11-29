import { adminApi } from "@/client/api/admin-api"
import { Badge } from "@/components/ui/badge"
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card"
import { queryKeys } from "@/hooks/query-keys"
import { useQuery } from "@tanstack/react-query"
import { Activity, Cpu, MessageSquare, Zap } from "lucide-react"
import { AdminQueryError } from "./AdminQueryError"

const num = (v: number | null | undefined) => Number(v ?? 0).toLocaleString("vi-VN")

export function MetricsTab() {
  const {
    data: metrics,
    isPending,
    isError,
    error,
  } = useQuery({
    queryKey: queryKeys.admin.usage,
    queryFn: adminApi.getAiUsage,
  })

  if (isError) return <AdminQueryError error={error} />
  if (isPending) return <div className="py-12 text-center text-xs text-muted-foreground">Đang tải thống kê...</div>

  const errorRate = metrics.toolErrorRate || 0
  const maxToolCalls = Math.max(1, ...(metrics.topTools?.map((t) => t.calls) ?? [1]))

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between text-xs text-muted-foreground">
        <span>Kỳ thống kê: {metrics.from} → {metrics.to}</span>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <Card className="p-4.5 space-y-2 border-t-2 border-t-primary">
          <div className="flex items-center justify-between text-xs text-muted-foreground">
            <span>Tổng lượt hội thoại</span>
            <MessageSquare className="h-4 w-4 text-primary" />
          </div>
          <div className="text-2xl font-extrabold tabular-nums text-foreground">{num(metrics.assistantTurns)}</div>
          <div className="text-[11px] text-muted-foreground">Phản hồi từ trợ lý</div>
        </Card>

        <Card className="p-4.5 space-y-2 border-t-2 border-t-teal-500">
          <div className="flex items-center justify-between text-xs text-muted-foreground">
            <span>Lượng token sử dụng</span>
            <Zap className="h-4 w-4 text-teal-500" />
          </div>
          <div className="text-2xl font-extrabold tabular-nums text-primary">{num(metrics.totalTokens)}</div>
          <div className="text-[11px] text-muted-foreground tabular-nums">
            Đầu vào: {num(metrics.promptTokens)} &bull; Đầu ra: {num(metrics.completionTokens)}
          </div>
        </Card>

        <Card className="p-4.5 space-y-2 border-t-2 border-t-emerald-500">
          <div className="flex items-center justify-between text-xs text-muted-foreground">
            <span>Tỷ lệ lỗi công cụ</span>
            <Activity className="h-4 w-4 text-emerald-500" />
          </div>
          <div className={`text-2xl font-extrabold tabular-nums ${errorRate > 0.1 ? "text-destructive" : "text-emerald-600 dark:text-emerald-400"}`}>
            {Math.round(errorRate * 100)}%
          </div>
          <div className="text-[11px] text-muted-foreground tabular-nums">Trên {num(metrics.toolCalls)} lượt gọi</div>
        </Card>

        <Card className="p-4.5 space-y-2 border-t-2 border-t-amber-500">
          <div className="flex items-center justify-between text-xs text-muted-foreground">
            <span>Thời gian phản hồi TB</span>
            <Cpu className="h-4 w-4 text-amber-500" />
          </div>
          <div className="text-2xl font-extrabold tabular-nums text-foreground">{num(metrics.avgToolMs)} ms</div>
          <div className="text-[11px] text-muted-foreground">Mỗi lượt thực thi công cụ</div>
        </Card>
      </div>

      <Card className="p-5">
        <CardHeader className="p-0 pb-4 border-b border-border/70 mb-4">
          <CardTitle className="text-sm font-bold flex items-center gap-2">
            <Cpu className="h-4 w-4 text-primary" aria-hidden /> Tần suất sử dụng công cụ
          </CardTitle>
        </CardHeader>
        <CardContent className="p-0">
          {metrics.topTools?.length ? (
            <ol className="space-y-3">
              {metrics.topTools.map((t, idx) => (
                <li key={t.tool} className="space-y-1.5 text-xs">
                  <div className="flex items-center justify-between gap-2">
                    <div className="flex items-center gap-2">
                      <span className="font-mono text-muted-foreground w-5">#{idx + 1}</span>
                      <span className="font-mono font-semibold text-foreground">{t.tool}</span>
                    </div>
                    <div className="flex items-center gap-1.5">
                      {t.failures > 0 && (
                        <Badge variant="outline" className="text-destructive border-destructive/30">
                          {t.failures} lỗi
                        </Badge>
                      )}
                      <Badge variant="secondary" className="tabular-nums">{t.calls} lượt</Badge>
                    </div>
                  </div>
                  <div className="h-2 w-full rounded-full bg-muted overflow-hidden">
                    <div
                      className="h-full rounded-full bg-primary transition-all"
                      style={{ width: `${Math.round((t.calls / maxToolCalls) * 100)}%` }}
                    />
                  </div>
                </li>
              ))}
            </ol>
          ) : (
            <p className="text-xs text-muted-foreground py-4 text-center">Chưa có dữ liệu thống kê công cụ.</p>
          )}
        </CardContent>
      </Card>
    </div>
  )
}
