import { adminApi } from "@/client/api/admin-api"
import { Badge } from "@/components/ui/badge"
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card"
import { queryKeys } from "@/hooks/query-keys"
import { useQuery } from "@tanstack/react-query"
import {
  Activity,
  Award,
  BarChart3,
  Calendar,
  Compass,
  Cpu,
  Flame,
  Heart,
  MapPin,
  MessageSquare,
  Star,
  TrendingUp,
  Users,
  Zap,
} from "lucide-react"
import { useState } from "react"
import { AdminQueryError } from "./AdminQueryError"

const num = (v: number | null | undefined) => Number(v ?? 0).toLocaleString("vi-VN")

const CATEGORY_LABELS: Record<string, string> = {
  tourist_attraction: "Tham quan",
  restaurant: "Ẩm thực",
  seafood_restaurant: "Hải sản",
  vietnamese_restaurant: "Món Việt",
  asian_restaurant: "Món Á",
  cafe: "Cà phê",
  resort_hotel: "Lưu trú",
  buddhist_temple: "Tâm linh",
  market: "Chợ đêm",
  nature_preserve: "Sinh thái",
  national_park: "Vườn QG",
  museum: "Bảo tàng",
}

function formatCategoryLabel(category: string | null | undefined) {
  if (!category) return "Địa điểm"
  return CATEGORY_LABELS[category] ?? category.replace(/_/g, " ")
}

export function MetricsTab() {
  const [chartMode, setChartMode] = useState<"usage" | "travel">("usage")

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
  const monthlyUsage = metrics.monthlyUsage ?? []
  const peakUsage = metrics.peakUsageMonth
  const peakTravel = metrics.peakTravelMonth
  const topDestinations = metrics.topDestinations ?? []
  const topPlaces = metrics.topPlaces ?? []

  const topDest = topDestinations[0]
  const topPlace = topPlaces[0]

  const monthlySeries =
    chartMode === "usage"
      ? monthlyUsage.filter((m) => m.totalUsage > 0 || m.activeUsers > 0)
      : monthlyUsage.filter((m) => m.plannedDepartures > 0)

  const maxMonthlyValue = Math.max(
    1,
    ...monthlySeries.map((m) => (chartMode === "usage" ? m.totalUsage : m.plannedDepartures)),
  )
  const maxDestScore = Math.max(1, ...(topDestinations.map((d) => d.interestScore) ?? [1]))
  const maxPlaceScore = Math.max(1, ...(topPlaces.map((p) => p.interestScore) ?? [1]))

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-2 text-xs text-muted-foreground">
        <span>
          Kỳ thống kê AI gần nhất: {metrics.from} → {metrics.to}
        </span>
        <span>Tổng hợp dữ liệu toàn hệ thống theo tháng &amp; mức độ quan tâm của người dùng</span>
      </div>

      {/* Điểm nhấn chính: Tháng sử dụng nhiều nhất & Địa điểm nhiều user quan tâm nhất */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">
        <Card className="p-5 border-t-2 border-t-primary bg-gradient-to-br from-primary/[0.04] via-card to-card">
          <div className="flex items-start justify-between gap-3">
            <div className="space-y-1">
              <div className="flex items-center gap-2 text-xs font-semibold uppercase tracking-wider text-primary">
                <Flame className="h-4 w-4" aria-hidden /> Tháng sử dụng nhiều nhất
              </div>
              <div className="font-display text-2xl sm:text-3xl font-bold text-foreground">
                {peakUsage ? peakUsage.monthLabel : "Chưa có dữ liệu"}
              </div>
            </div>
            {peakUsage && (
              <Badge className="bg-primary/15 text-primary border-primary/30 hover:bg-primary/20">
                Chiếm {peakUsage.sharePercent}% tổng lượt
              </Badge>
            )}
          </div>

          {peakUsage ? (
            <div className="mt-4 space-y-3">
              <div className="grid grid-cols-2 sm:grid-cols-4 gap-2.5 text-xs">
                <div className="rounded-lg bg-muted/50 px-3 py-2">
                  <div className="text-muted-foreground text-[11px]">Tổng tương tác</div>
                  <div className="font-bold text-base tabular-nums text-foreground">{num(peakUsage.totalUsage)}</div>
                </div>
                <div className="rounded-lg bg-muted/50 px-3 py-2">
                  <div className="text-muted-foreground text-[11px]">User hoạt động</div>
                  <div className="font-bold text-base tabular-nums text-primary">{num(peakUsage.activeUsers)}</div>
                </div>
                <div className="rounded-lg bg-muted/50 px-3 py-2">
                  <div className="text-muted-foreground text-[11px]">Chuyến đi tạo</div>
                  <div className="font-bold text-base tabular-nums text-foreground">{num(peakUsage.tripsCreated)}</div>
                </div>
                <div className="rounded-lg bg-muted/50 px-3 py-2">
                  <div className="text-muted-foreground text-[11px]">Hội thoại &amp; Tool</div>
                  <div className="font-bold text-base tabular-nums text-foreground">
                    {num(peakUsage.aiTurns + peakUsage.toolCalls)}
                  </div>
                </div>
              </div>
              {peakTravel && (
                <div className="flex items-center gap-2 text-xs text-muted-foreground pt-1 border-t border-border/60">
                  <Calendar className="h-3.5 w-3.5 text-amber-600 dark:text-amber-400 shrink-0" aria-hidden />
                  <span>
                    Mùa cao điểm khởi hành lịch trình:{" "}
                    <strong className="text-foreground">{peakTravel.monthLabel}</strong> (
                    {num(peakTravel.plannedDepartures)} chuyến • {num(peakTravel.plannedTravelers)} du khách)
                  </span>
                </div>
              )}
            </div>
          ) : (
            <p className="mt-3 text-xs text-muted-foreground">Chưa ghi nhận dữ liệu hoạt động theo tháng.</p>
          )}
        </Card>

        <Card className="p-5 border-t-2 border-t-amber-500 bg-gradient-to-br from-amber-500/[0.04] via-card to-card">
          <div className="flex items-start justify-between gap-3">
            <div className="space-y-1">
              <div className="flex items-center gap-2 text-xs font-semibold uppercase tracking-wider text-amber-600 dark:text-amber-400">
                <Award className="h-4 w-4" aria-hidden /> Địa điểm nhiều user quan tâm nhất
              </div>
              <div className="font-display text-2xl sm:text-3xl font-bold text-foreground">
                {topDest ? topDest.destinationName : "Chưa có dữ liệu"}
              </div>
            </div>
            {topDest && (
              <Badge
                variant="outline"
                className="border-amber-500/40 bg-amber-500/10 text-amber-700 dark:text-amber-300"
              >
                {num(topDest.uniqueUsers)} user quan tâm
              </Badge>
            )}
          </div>

          {topDest ? (
            <div className="mt-4 space-y-3">
              <div className="grid grid-cols-2 sm:grid-cols-4 gap-2.5 text-xs">
                <div className="rounded-lg bg-muted/50 px-3 py-2">
                  <div className="text-muted-foreground text-[11px]">User quan tâm</div>
                  <div className="font-bold text-base tabular-nums text-amber-600 dark:text-amber-400">
                    {num(topDest.uniqueUsers)}
                  </div>
                </div>
                <div className="rounded-lg bg-muted/50 px-3 py-2">
                  <div className="text-muted-foreground text-[11px]">Chuyến đi</div>
                  <div className="font-bold text-base tabular-nums text-foreground">{num(topDest.tripCount)}</div>
                </div>
                <div className="rounded-lg bg-muted/50 px-3 py-2">
                  <div className="text-muted-foreground text-[11px]">Lượt lưu điểm</div>
                  <div className="font-bold text-base tabular-nums text-foreground">{num(topDest.savedPlaceCount)}</div>
                </div>
                <div className="rounded-lg bg-muted/50 px-3 py-2">
                  <div className="text-muted-foreground text-[11px]">Bài viết review</div>
                  <div className="font-bold text-base tabular-nums text-foreground">{num(topDest.blogPostCount)}</div>
                </div>
              </div>
              {topPlace && (
                <div className="flex items-center gap-2 text-xs text-muted-foreground pt-1 border-t border-border/60">
                  <MapPin className="h-3.5 w-3.5 text-primary shrink-0" aria-hidden />
                  <span className="truncate">
                    Địa điểm cụ thể nổi bật: <strong className="text-foreground">{topPlace.placeName}</strong> (
                    {num(topPlace.uniqueUsers)} user đã lưu/lên lịch)
                  </span>
                </div>
              )}
            </div>
          ) : (
            <p className="mt-3 text-xs text-muted-foreground">Chưa có dữ liệu quan tâm theo địa điểm.</p>
          )}
        </Card>
      </div>

      {/* Biểu đồ sử dụng theo từng tháng */}
      <Card className="p-5">
        <CardHeader className="p-0 pb-4 border-b border-border/70 mb-5 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <div>
            <CardTitle className="text-sm font-bold flex items-center gap-2">
              <BarChart3 className="h-4 w-4 text-primary" aria-hidden />
              {chartMode === "usage"
                ? "Mức độ sử dụng hệ thống theo từng tháng"
                : "Xu hướng tháng khởi hành chuyến đi của người dùng"}
            </CardTitle>
            <p className="text-xs text-muted-foreground mt-0.5">
              {chartMode === "usage"
                ? "Tổng hợp từ chuyến đi tạo mới, hội thoại AI, lượt gọi công cụ và bài viết cộng đồng theo tháng"
                : "Số chuyến đi và tổng số du khách dự kiến khởi hành theo ngày bắt đầu lịch trình"}
            </p>
          </div>
          <div className="inline-flex rounded-lg border border-border bg-muted/40 p-0.5 text-xs shrink-0 self-start">
            <button
              type="button"
              onClick={() => setChartMode("usage")}
              className={`px-3 py-1.5 rounded-md font-medium transition-colors cursor-pointer ${
                chartMode === "usage"
                  ? "bg-background text-foreground shadow-sm"
                  : "text-muted-foreground hover:text-foreground"
              }`}
            >
              Lượt sử dụng
            </button>
            <button
              type="button"
              onClick={() => setChartMode("travel")}
              className={`px-3 py-1.5 rounded-md font-medium transition-colors cursor-pointer ${
                chartMode === "travel"
                  ? "bg-background text-foreground shadow-sm"
                  : "text-muted-foreground hover:text-foreground"
              }`}
            >
              Tháng khởi hành
            </button>
          </div>
        </CardHeader>

        <CardContent className="p-0 space-y-5">
          {monthlySeries.length > 0 ? (
            <>
              <div className="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-6 gap-3 items-end pt-2">
                {monthlySeries.map((m) => {
                  const val = chartMode === "usage" ? m.totalUsage : m.plannedDepartures
                  const isPeak = chartMode === "usage" ? m.month === peakUsage?.month : m.month === peakTravel?.month
                  const heightPct = Math.max(12, Math.round((val / maxMonthlyValue) * 100))

                  return (
                    <div
                      key={m.month}
                      className={`rounded-xl border p-3 flex flex-col justify-between gap-2 transition-colors ${
                        isPeak ? "border-primary/50 bg-primary/[0.04]" : "border-border/70 bg-muted/20"
                      }`}
                    >
                      <div className="flex items-center justify-between gap-1 text-[11px]">
                        <span className="font-semibold text-foreground">{m.month}</span>
                        {isPeak && (
                          <span className="px-1.5 py-0.5 rounded bg-primary text-primary-foreground text-[10px] font-semibold">
                            Cao nhất
                          </span>
                        )}
                      </div>

                      <div className="h-24 flex items-end pt-2">
                        <div className="w-full bg-muted rounded-md h-full flex items-end overflow-hidden p-1">
                          <div
                            className={`w-full rounded transition-all ${
                              isPeak ? "bg-primary" : "bg-teal-500/70 dark:bg-teal-400/70"
                            }`}
                            style={{ height: `${heightPct}%` }}
                          />
                        </div>
                      </div>

                      <div className="space-y-0.5">
                        <div className="text-lg font-extrabold tabular-nums text-foreground">
                          {num(val)}{" "}
                          <span className="text-[11px] font-normal text-muted-foreground">
                            {chartMode === "usage" ? "lượt" : "chuyến"}
                          </span>
                        </div>
                        <div className="text-[11px] text-muted-foreground tabular-nums">
                          {chartMode === "usage"
                            ? `${num(m.activeUsers)} user • ${num(m.tripsCreated)} chuyến`
                            : `${num(m.plannedTravelers)} du khách`}
                        </div>
                      </div>
                    </div>
                  )
                })}
              </div>

              <div className="overflow-x-auto border border-border/70 rounded-xl">
                <table className="w-full text-xs">
                  <thead className="bg-muted/40 text-muted-foreground border-b border-border/70">
                    <tr>
                      <th className="text-left font-semibold px-3.5 py-2.5">Tháng</th>
                      <th className="text-right font-semibold px-3 py-2.5">User hoạt động</th>
                      <th className="text-right font-semibold px-3 py-2.5">Chuyến đi tạo</th>
                      <th className="text-right font-semibold px-3 py-2.5">Khởi hành</th>
                      <th className="text-right font-semibold px-3 py-2.5">Hội thoại AI</th>
                      <th className="text-right font-semibold px-3 py-2.5">Công cụ AI</th>
                      <th className="text-right font-semibold px-3 py-2.5">Bài viết</th>
                      <th className="text-right font-semibold px-3.5 py-2.5">Tổng tương tác</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-border/60">
                    {monthlyUsage.map((m) => {
                      const isPeak = m.month === peakUsage?.month
                      return (
                        <tr key={m.month} className={isPeak ? "bg-primary/[0.04]" : "hover:bg-muted/20"}>
                          <td className="px-3.5 py-2 font-medium text-foreground whitespace-nowrap">
                            <div className="flex items-center gap-2">
                              <span>{m.monthLabel}</span>
                              {isPeak && (
                                <Badge className="text-[10px] h-4 px-1.5 bg-primary/15 text-primary border-primary/30">
                                  Cao điểm
                                </Badge>
                              )}
                            </div>
                          </td>
                          <td className="px-3 py-2 text-right tabular-nums">{num(m.activeUsers)}</td>
                          <td className="px-3 py-2 text-right tabular-nums">{num(m.tripsCreated)}</td>
                          <td className="px-3 py-2 text-right tabular-nums">{num(m.plannedDepartures)}</td>
                          <td className="px-3 py-2 text-right tabular-nums">{num(m.aiTurns)}</td>
                          <td className="px-3 py-2 text-right tabular-nums">{num(m.toolCalls)}</td>
                          <td className="px-3 py-2 text-right tabular-nums">{num(m.blogPosts)}</td>
                          <td className="px-3.5 py-2 text-right font-bold tabular-nums text-primary">
                            {num(m.totalUsage)}
                          </td>
                        </tr>
                      )
                    })}
                  </tbody>
                </table>
              </div>
            </>
          ) : (
            <p className="text-xs text-muted-foreground py-6 text-center">Chưa có dữ liệu sử dụng theo tháng.</p>
          )}
        </CardContent>
      </Card>

      {/* Xếp hạng địa điểm & điểm đến nhiều user quan tâm nhất */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">
        <Card className="p-5">
          <CardHeader className="p-0 pb-4 border-b border-border/70 mb-4">
            <CardTitle className="text-sm font-bold flex items-center gap-2">
              <Compass className="h-4 w-4 text-primary" aria-hidden /> Top Điểm đến được nhiều user quan tâm nhất
            </CardTitle>
          </CardHeader>
          <CardContent className="p-0">
            {topDestinations.length > 0 ? (
              <ol className="space-y-3.5">
                {topDestinations.map((dest, idx) => (
                  <li key={dest.destinationId} className="space-y-1.5 text-xs">
                    <div className="flex items-center justify-between gap-2">
                      <div className="flex items-center gap-2 min-w-0">
                        <span
                          className={`inline-flex items-center justify-center w-5 h-5 rounded-full text-[11px] font-bold shrink-0 ${
                            idx === 0
                              ? "bg-amber-500/20 text-amber-700 dark:text-amber-300"
                              : idx === 1
                                ? "bg-primary/15 text-primary"
                                : idx === 2
                                  ? "bg-teal-500/15 text-teal-700 dark:text-teal-300"
                                  : "bg-muted text-muted-foreground"
                          }`}
                        >
                          {idx + 1}
                        </span>
                        <span className="font-semibold text-foreground truncate">{dest.destinationName}</span>
                        <span className="text-[11px] text-muted-foreground shrink-0">({dest.country})</span>
                      </div>
                      <div className="flex items-center gap-1.5 shrink-0">
                        <Badge variant="secondary" className="tabular-nums gap-1">
                          <Users className="h-3 w-3" aria-hidden /> {num(dest.uniqueUsers)} user
                        </Badge>
                      </div>
                    </div>
                    <div className="h-2 w-full rounded-full bg-muted overflow-hidden">
                      <div
                        className={`h-full rounded-full transition-all ${idx === 0 ? "bg-amber-500" : "bg-primary"}`}
                        style={{ width: `${Math.max(8, Math.round((dest.interestScore / maxDestScore) * 100))}%` }}
                      />
                    </div>
                    <div className="flex flex-wrap items-center gap-x-3 gap-y-0.5 text-[11px] text-muted-foreground tabular-nums">
                      <span>{num(dest.tripCount)} chuyến đi</span>
                      <span>{num(dest.travelersCount)} khách</span>
                      <span>{num(dest.savedPlaceCount)} lượt lưu</span>
                      <span>{num(dest.blogPostCount)} bài viết</span>
                    </div>
                  </li>
                ))}
              </ol>
            ) : (
              <p className="text-xs text-muted-foreground py-6 text-center">Chưa có dữ liệu điểm đến.</p>
            )}
          </CardContent>
        </Card>

        <Card className="p-5">
          <CardHeader className="p-0 pb-4 border-b border-border/70 mb-4">
            <CardTitle className="text-sm font-bold flex items-center gap-2">
              <TrendingUp className="h-4 w-4 text-amber-500" aria-hidden /> Top Địa điểm cụ thể được yêu thích nhất
            </CardTitle>
          </CardHeader>
          <CardContent className="p-0">
            {topPlaces.length > 0 ? (
              <ol className="space-y-3.5">
                {topPlaces.map((place, idx) => (
                  <li key={place.placeId} className="space-y-1.5 text-xs">
                    <div className="flex items-center justify-between gap-2">
                      <div className="flex items-center gap-2 min-w-0">
                        <span
                          className={`inline-flex items-center justify-center w-5 h-5 rounded-full text-[11px] font-bold shrink-0 ${
                            idx === 0
                              ? "bg-amber-500/20 text-amber-700 dark:text-amber-300"
                              : idx === 1
                                ? "bg-primary/15 text-primary"
                                : "bg-muted text-muted-foreground"
                          }`}
                        >
                          {idx + 1}
                        </span>
                        <span className="font-semibold text-foreground truncate">{place.placeName}</span>
                        <Badge variant="outline" className="text-[10px] px-1.5 py-0 shrink-0">
                          {formatCategoryLabel(place.category)}
                        </Badge>
                      </div>
                      <Badge variant="secondary" className="tabular-nums gap-1 shrink-0">
                        <Heart className="h-3 w-3 text-rose-500" aria-hidden /> {num(place.uniqueUsers)} user
                      </Badge>
                    </div>
                    <div className="h-2 w-full rounded-full bg-muted overflow-hidden">
                      <div
                        className={`h-full rounded-full transition-all ${idx === 0 ? "bg-amber-500" : "bg-teal-500"}`}
                        style={{ width: `${Math.max(8, Math.round((place.interestScore / maxPlaceScore) * 100))}%` }}
                      />
                    </div>
                    <div className="flex flex-wrap items-center gap-x-3 gap-y-0.5 text-[11px] text-muted-foreground tabular-nums">
                      {place.rating != null && (
                        <span className="inline-flex items-center gap-0.5 text-amber-600 dark:text-amber-400 font-medium">
                          <Star className="h-3 w-3 fill-current" aria-hidden /> {place.rating}
                        </span>
                      )}
                      <span>{num(place.savedCount)} lượt lưu</span>
                      <span>{num(place.scheduledCount)} lần vào lịch trình</span>
                      {place.address && <span className="truncate max-w-[220px]">{place.address}</span>}
                    </div>
                  </li>
                ))}
              </ol>
            ) : (
              <p className="text-xs text-muted-foreground py-6 text-center">Chưa có dữ liệu địa điểm cụ thể.</p>
            )}
          </CardContent>
        </Card>
      </div>

      {/* Hiệu năng Trợ lý AI & Công cụ */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <Card className="p-4.5 space-y-2 border-t-2 border-t-primary">
          <div className="flex items-center justify-between text-xs text-muted-foreground">
            <span>Tổng lượt hội thoại AI</span>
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
          <div
            className={`text-2xl font-extrabold tabular-nums ${
              errorRate > 0.1 ? "text-destructive" : "text-emerald-600 dark:text-emerald-400"
            }`}
          >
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
            <Cpu className="h-4 w-4 text-primary" aria-hidden /> Tần suất sử dụng công cụ AI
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
                      <Badge variant="secondary" className="tabular-nums">
                        {t.calls} lượt
                      </Badge>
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
