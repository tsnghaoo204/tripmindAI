import { itineraryApi } from "@/client/api/itinerary-api"
import { tripApi } from "@/client/api/trip-api"
import { getErrorMessage } from "@/client/errors"
import type { Activity, ItineraryDay, TripWeather } from "@/client/types"
import { type MapPoint, TripMap } from "@/components/common/TripMap"
import { Button } from "@/components/ui/button"
import { ConfirmDialog } from "@/components/ui/confirm-dialog"
import { formatCurrency } from "@/lib/utils"
import { useMutation } from "@tanstack/react-query"
import { Calendar, CloudRain, CloudSun, Download, Map as MapIcon, Plus, Sparkles } from "lucide-react"
import { useMemo, useState } from "react"
import { toast } from "sonner"
import { ActivityCard } from "./ActivityCard"
import { AddActivityModal } from "./AddActivityModal"
import { EditActivityModal } from "./EditActivityModal"
import { ExplanationModal } from "./ExplanationModal"

interface DayTimelineProps {
  tripId: string
  currency: string
  days: ItineraryDay[]
  weather?: TripWeather
  onRefresh: () => void
  onOpenAiChat: () => void
}

export function DayTimeline({ tripId, currency, days, weather, onRefresh, onOpenAiChat }: DayTimelineProps) {
  const [selectedDayNumber, setSelectedDayNumber] = useState(1)
  const [explainingActivityId, setExplainingActivityId] = useState<string | null>(null)
  const [isAddModalOpen, setIsAddModalOpen] = useState(false)
  const [deletingActivityId, setDeletingActivityId] = useState<string | null>(null)
  const [editingActivity, setEditingActivity] = useState<Activity | null>(null)
  const [showMap, setShowMap] = useState(true)
  const [selectedPointId, setSelectedPointId] = useState<number | string | null>(null)

  const activeDay = days.find((d) => d.dayNumber === selectedDayNumber) || days[0]
  const activeDayNumber = activeDay?.dayNumber ?? selectedDayNumber
  const dayWeather = weather?.days?.find((w) => w.dayNumber === activeDayNumber)

  const mapPoints = useMemo(() => {
    if (!activeDay) return []
    return activeDay.activities
      .map((a, idx) => ({
        id: a.id,
        name: a.place?.name || a.title,
        latitude: a.place?.latitude ?? Number.NaN,
        longitude: a.place?.longitude ?? Number.NaN,
        address: a.place?.address || undefined,
        category: a.place?.category || undefined,
        time:
          a.startTime && a.endTime ? `${a.startTime.slice(0, 5)} - ${a.endTime.slice(0, 5)}` : a.startTime?.slice(0, 5),
        orderIndex: idx,
        rating: a.place?.rating,
      }))
      .filter((p) => !Number.isNaN(p.latitude) && !Number.isNaN(p.longitude))
  }, [activeDay])

  // Hoạt động đã bỏ qua không tính vào dự toán (khớp cách backend cộng tổng)
  const costOf = (a: Activity) => (a.status === "SKIPPED" ? 0 : a.estimatedCost || 0)
  const dayEstimatedCost = (activeDay?.activities ?? []).reduce((s, a) => s + costOf(a), 0)
  const totalEstimatedCost = days.reduce((sum, d) => sum + d.activities.reduce((s, a) => s + costOf(a), 0), 0)

  const exportMutation = useMutation({
    mutationFn: () => tripApi.exportIcs(tripId),
    onSuccess: () => toast.success("Đã tải tệp lịch .ics"),
    onError: (err) => toast.error(getErrorMessage(err, "Không thể xuất tệp .ics")),
  })

  const deleteMutation = useMutation({
    mutationFn: (activityId: string) => itineraryApi.deleteActivity(activityId),
    onSuccess: () => {
      toast.success("Đã xoá hoạt động")
      setDeletingActivityId(null)
      onRefresh()
    },
    onError: (err) => toast.error(getErrorMessage(err, "Không thể xoá hoạt động")),
  })

  const hasMapSplit = showMap && mapPoints.length > 0

  return (
    <div className="space-y-6">
      {/* Day Selector + Action Bar */}
      <div className="flex flex-col lg:flex-row lg:items-center justify-between gap-4 border-b border-border/80 pb-4">
        <div className="flex items-center gap-2 overflow-x-auto no-scrollbar pb-1 lg:pb-0">
          {days.map((day) => {
            const active = activeDayNumber === day.dayNumber
            return (
              <button
                type="button"
                key={day.id}
                aria-pressed={active}
                onClick={() => setSelectedDayNumber(day.dayNumber)}
                className={`px-4 py-2 rounded-xl text-xs font-semibold whitespace-nowrap transition-all cursor-pointer border ${
                  active
                    ? "bg-primary text-primary-foreground border-primary shadow-sm shadow-primary/20"
                    : "bg-card text-muted-foreground border-border/80 hover:border-primary/40 hover:text-foreground"
                }`}
              >
                <div>Ngày {day.dayNumber}</div>
                <span
                  className={`block text-[10px] font-normal ${active ? "text-primary-foreground/80" : "opacity-75"}`}
                >
                  {new Date(day.date).toLocaleDateString("vi-VN", { day: "2-digit", month: "2-digit" })}
                </span>
              </button>
            )
          })}
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <Button
            size="sm"
            variant={showMap ? "secondary" : "outline"}
            onClick={() => setShowMap(!showMap)}
            className="text-xs gap-1.5"
          >
            <MapIcon className="h-3.5 w-3.5" /> {showMap ? "Ẩn bản đồ" : "Hiện bản đồ"}
          </Button>
          <Button
            size="sm"
            variant="outline"
            onClick={() => exportMutation.mutate()}
            disabled={exportMutation.isPending}
            className="text-xs gap-1.5"
          >
            <Download className="h-3.5 w-3.5" /> {exportMutation.isPending ? "Đang xuất..." : "Xuất lịch .ics"}
          </Button>
          <Button size="sm" onClick={() => setIsAddModalOpen(true)} className="text-xs gap-1.5">
            <Plus className="h-3.5 w-3.5" /> Thêm hoạt động
          </Button>
        </div>
      </div>

      {/* Day Summary Ribbon */}
      <div className="flex flex-wrap items-center justify-between gap-3 rounded-2xl bg-card border border-border/80 px-4 py-3 shadow-2xs text-xs">
        <div className="flex items-center gap-3 flex-wrap">
          {dayWeather ? (
            <div className="flex items-center gap-2 px-3 py-1.5 rounded-xl bg-sky-500/10 text-sky-700 dark:text-sky-300 border border-sky-500/20">
              {(dayWeather.precipitationProbability ?? 0) > 40 ? (
                <CloudRain className="h-4 w-4 text-sky-600 dark:text-sky-400" aria-hidden />
              ) : (
                <CloudSun className="h-4 w-4 text-amber-500" aria-hidden />
              )}
              <span className="font-semibold">{dayWeather.summary}</span>
              <span className="text-muted-foreground font-normal tabular-nums">
                {dayWeather.tempMin ?? "--"}°–{dayWeather.tempMax ?? "--"}°C
              </span>
              {(dayWeather.precipitationProbability ?? 0) > 0 && (
                <span className="text-[10px] font-semibold tabular-nums">
                  &bull; Mưa {dayWeather.precipitationProbability}%
                </span>
              )}
            </div>
          ) : (
            <div className="flex items-center gap-1.5 font-medium text-foreground">
              <Calendar className="h-4 w-4 text-primary" />
              <span>Ngày {activeDayNumber}</span>
            </div>
          )}

          <span className="text-muted-foreground">
            <strong className="text-foreground tabular-nums">{activeDay?.activities.length ?? 0}</strong> hoạt động
            trong ngày
          </span>
        </div>

        <div className="flex items-center gap-4 text-xs">
          <div className="text-muted-foreground">
            Trong ngày:{" "}
            <span className="font-bold tabular-nums text-foreground">{formatCurrency(dayEstimatedCost, currency)}</span>
          </div>
          <div className="px-3 py-1 rounded-xl bg-accent text-accent-foreground border border-primary/20 font-semibold tabular-nums">
            Tổng dự toán: {formatCurrency(totalEstimatedCost, currency)}
          </div>
        </div>
      </div>

      {/* Split Workspace: Timeline + Sticky Map */}
      <div className="grid grid-cols-1 xl:grid-cols-12 gap-6 items-start">
        <div className={hasMapSplit ? "xl:col-span-7" : "xl:col-span-12"}>
          {!activeDay || activeDay.activities.length === 0 ? (
            <div className="py-14 text-center rounded-2xl border border-dashed border-border p-8 bg-card/60">
              <Calendar className="h-9 w-9 text-muted-foreground mx-auto mb-3 opacity-60" aria-hidden />
              <h4 className="font-bold text-base">Ngày {activeDayNumber} chưa có hoạt động</h4>
              <p className="text-xs text-muted-foreground max-w-sm mx-auto mt-1 mb-5">
                Thêm địa điểm thủ công hoặc mở Trợ lý hành trình để tạo gợi ý theo ngày.
              </p>
              <div className="flex justify-center gap-3">
                <Button size="sm" onClick={() => setIsAddModalOpen(true)} variant="outline">
                  <Plus className="h-3.5 w-3.5" /> Thêm điểm dừng
                </Button>
                <Button size="sm" onClick={onOpenAiChat} className="gap-1.5">
                  <Sparkles className="h-3.5 w-3.5" /> Mở trợ lý
                </Button>
              </div>
            </div>
          ) : (
            <ol className="relative pl-9 space-y-4 before:absolute before:left-3.5 before:top-4 before:bottom-4 before:w-px before:bg-border">
              {activeDay.activities.map((activity, idx) => (
                <li key={activity.id} className="relative">
                  <span className="absolute -left-9 top-3.5 flex h-7 w-7 items-center justify-center rounded-full border border-primary/40 bg-card text-[11px] font-bold font-mono text-primary shadow-2xs">
                    {String(idx + 1).padStart(2, "0")}
                  </span>
                  <ActivityCard
                    activity={activity}
                    currency={currency}
                    deleting={deleteMutation.isPending && deleteMutation.variables === activity.id}
                    onExplain={setExplainingActivityId}
                    onDelete={(id) => setDeletingActivityId(id)}
                    onEdit={setEditingActivity}
                    onChanged={onRefresh}
                  />
                </li>
              ))}
            </ol>
          )}
        </div>

        {hasMapSplit && (
          <aside className="xl:col-span-5 xl:sticky xl:top-20 rounded-2xl overflow-hidden border border-border/80 bg-card shadow-sm">
            <div className="bg-muted/50 px-4 py-2.5 border-b border-border/70 flex items-center justify-between text-xs">
              <span className="font-semibold flex items-center gap-1.5 text-foreground">
                <MapIcon className="h-3.5 w-3.5 text-primary" /> Bản đồ Ngày {activeDayNumber}
              </span>
              <span className="text-muted-foreground font-mono text-[11px]">{mapPoints.length} điểm</span>
            </div>
            <TripMap
              points={mapPoints}
              height="h-80 xl:h-[500px]"
              selectedPointId={selectedPointId}
              onSelectPoint={(p: MapPoint) => setSelectedPointId(p.id)}
              showRoute={true}
            />
          </aside>
        )}
      </div>

      <ExplanationModal activityId={explainingActivityId} onClose={() => setExplainingActivityId(null)} />

      <AddActivityModal
        tripId={tripId}
        dayNumber={activeDayNumber}
        isOpen={isAddModalOpen}
        onClose={() => setIsAddModalOpen(false)}
        onSuccess={onRefresh}
      />

      <EditActivityModal activity={editingActivity} onClose={() => setEditingActivity(null)} onSuccess={onRefresh} />

      <ConfirmDialog
        open={deletingActivityId !== null}
        onOpenChange={(open) => !open && setDeletingActivityId(null)}
        title="Xoá hoạt động"
        description="Bạn có chắc chắn muốn xoá hoạt động này khỏi lịch trình không?"
        confirmText="Xoá hoạt động"
        variant="destructive"
        isLoading={deleteMutation.isPending}
        onConfirm={() => {
          if (deletingActivityId) deleteMutation.mutate(deletingActivityId)
        }}
      />
    </div>
  )
}
