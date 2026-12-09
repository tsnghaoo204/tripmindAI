import type { TravelStyle, Trip, TripPhase } from "@/client/types"
import { Button } from "@/components/ui/button"
import { DestinationArtwork, getDestinationVisual } from "@/lib/destination-visuals"
import { formatCurrency, formatDateRange } from "@/lib/utils"
import { Calendar, Copy, DollarSign, MapPin, Pencil, Sparkles, ThumbsUp, Trash2, Users } from "lucide-react"

export const PHASE_LABEL: Record<TripPhase, string> = {
  BEFORE: "Chưa đi",
  DURING: "Đang đi",
  AFTER: "Đã xong",
}

const STYLE_LABEL: Record<TravelStyle, string> = {
  RELAXED: "Thư thả",
  BALANCED: "Cân bằng",
  FAST_PACED: "Khám phá dày",
}

interface TripHeroProps {
  trip: Trip
  canGenerate: boolean
  isGenerating: boolean
  onGenerate: () => void
  onChangePhase: (phase: TripPhase) => void
  onReview: () => void
  onEdit: () => void
  onDuplicate: () => void
  onDelete: () => void
  onRecap?: () => void
  isGeneratingRecap?: boolean
}

export function TripHero({
  trip,
  canGenerate,
  isGenerating,
  onGenerate,
  onChangePhase,
  onReview,
  onEdit,
  onDuplicate,
  onDelete,
  onRecap,
  isGeneratingRecap,
}: TripHeroProps) {
  const visual = getDestinationVisual(trip.destination.name)

  return (
    <div
      className={`rounded-3xl bg-gradient-to-br ${visual.gradient} p-6 sm:p-8 shadow-sm relative overflow-hidden border border-border/80 animate-fade-in`}
    >
      <DestinationArtwork
        terrain={visual.terrain}
        className={`pointer-events-none absolute inset-0 h-full w-full ${visual.artColor}`}
      />
      <div
        className={`pointer-events-none absolute -top-24 -right-24 h-72 w-72 rounded-full ${visual.glowColor} blur-3xl`}
      />

      <div className="relative z-10 flex flex-col lg:flex-row lg:items-center justify-between gap-6">
        <div className="space-y-4 max-w-2xl min-w-0 flex-1">
          <div className="flex flex-wrap items-center gap-2">
            <span
              className={`inline-flex items-center gap-1.5 rounded-full border px-3 py-1 text-xs font-semibold backdrop-blur-md ${visual.badgeBg}`}
            >
              <MapPin className="h-3.5 w-3.5" aria-hidden />
              {trip.destination.name}, {trip.destination.country}
            </span>

            <fieldset className="flex items-center gap-0.5 bg-card/80 dark:bg-black/35 p-1 rounded-xl backdrop-blur-md border border-border dark:border-white/15">
              <legend className="sr-only">Giai đoạn chuyến đi</legend>
              {(["BEFORE", "DURING", "AFTER"] as const).map((p) => (
                <button
                  type="button"
                  key={p}
                  aria-pressed={trip.phase === p}
                  onClick={() => onChangePhase(p)}
                  className={`px-2.5 py-1 rounded-lg text-[11px] font-semibold transition-all cursor-pointer ${
                    trip.phase === p
                      ? "bg-primary text-primary-foreground shadow-xs font-bold dark:bg-white dark:text-slate-950"
                      : "text-foreground/75 hover:text-foreground hover:bg-black/5 dark:text-white/75 dark:hover:text-white dark:hover:bg-white/10"
                  }`}
                >
                  {PHASE_LABEL[p]}
                </button>
              ))}
            </fieldset>

            {trip.travelStyle && (
              <span
                className={`px-2.5 py-1 rounded-full text-[11px] font-semibold backdrop-blur-md border ${visual.pillBg}`}
              >
                {STYLE_LABEL[trip.travelStyle] ?? trip.travelStyle}
              </span>
            )}
          </div>

          <h1
            className={`font-display text-2xl sm:text-4xl font-semibold tracking-tight break-words ${visual.titleText}`}
          >
            {trip.name}
          </h1>

          <div className="flex flex-wrap items-center gap-2.5 text-xs sm:text-sm font-medium">
            <div className={`flex items-center gap-2 px-3 py-1.5 rounded-xl backdrop-blur-md border ${visual.pillBg}`}>
              <Calendar className="h-4 w-4 text-primary" aria-hidden />
              <span>{formatDateRange(trip.startDate, trip.endDate)}</span>
            </div>
            <div className={`flex items-center gap-2 px-3 py-1.5 rounded-xl backdrop-blur-md border ${visual.pillBg}`}>
              <Users className="h-4 w-4 text-primary" aria-hidden />
              <span>{trip.travelers} thành viên</span>
            </div>
            {trip.budget != null && (
              <div
                className={`flex items-center gap-2 px-3 py-1.5 rounded-xl backdrop-blur-md border tabular-nums ${visual.pillBg}`}
              >
                <DollarSign className="h-4 w-4 text-primary" aria-hidden />
                <span>Ngân sách: {formatCurrency(trip.budget, trip.currency)}</span>
              </div>
            )}
          </div>
        </div>

        <div className="flex flex-wrap lg:flex-col items-stretch gap-2.5 shrink-0">
          {canGenerate && (
            <Button
              onClick={onGenerate}
              disabled={isGenerating}
              className="font-bold gap-2 shadow-sm rounded-xl cursor-pointer"
            >
              <Sparkles className="h-4 w-4" />
              {isGenerating ? "Đang lên lịch trình..." : "Tạo lịch trình gợi ý"}
            </Button>
          )}

          {trip.phase === "AFTER" && (
            <div className="flex flex-wrap gap-2">
              <Button
                size="sm"
                variant="outline"
                onClick={onReview}
                className="bg-card/85 dark:bg-white/15 font-semibold gap-1.5 rounded-xl"
              >
                <ThumbsUp className="h-3.5 w-3.5" /> Đánh giá điểm đến
              </Button>
              {onRecap && (
                <Button
                  size="sm"
                  onClick={onRecap}
                  disabled={isGeneratingRecap}
                  className="font-semibold gap-1.5 shadow-sm rounded-xl"
                >
                  <Sparkles className="h-3.5 w-3.5" />
                  {isGeneratingRecap ? "Đang soạn bài..." : "Soạn bài chia sẻ"}
                </Button>
              )}
            </div>
          )}

          <div className="flex gap-2">
            <Button
              variant="outline"
              size="sm"
              onClick={onEdit}
              className="bg-card/85 dark:bg-white/12 dark:text-white dark:border-white/15 gap-1.5 rounded-xl"
            >
              <Pencil className="h-3.5 w-3.5" /> Sửa
            </Button>
            <Button
              variant="outline"
              size="sm"
              onClick={onDuplicate}
              className="flex-1 bg-card/85 dark:bg-white/12 dark:text-white dark:border-white/15 gap-1.5 rounded-xl"
            >
              <Copy className="h-3.5 w-3.5" /> Nhân bản
            </Button>
            <Button
              variant="outline"
              size="sm"
              onClick={onDelete}
              className="bg-card/85 hover:bg-destructive/10 hover:text-destructive hover:border-destructive/40 dark:bg-white/12 dark:hover:bg-rose-600 dark:text-white dark:border-white/15 gap-1.5 rounded-xl"
            >
              <Trash2 className="h-3.5 w-3.5" /> Xoá
            </Button>
          </div>
        </div>
      </div>
    </div>
  )
}
