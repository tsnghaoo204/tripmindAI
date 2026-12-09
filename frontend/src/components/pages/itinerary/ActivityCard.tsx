import type { Activity, ActivityType } from "@/client/types"
import { Button } from "@/components/ui/button"
import { Card, CardContent } from "@/components/ui/card"
import { formatCurrency } from "@/lib/utils"
import {
  BedDouble,
  Bus,
  Clock,
  Coffee,
  HelpCircle,
  MapPin,
  Navigation,
  Pencil,
  Sparkles,
  Star,
  Trash2,
  Utensils,
} from "lucide-react"
import { ActivityAlternatives, supportsAlternatives } from "./ActivityAlternatives"
import { SKIP_REASON_LABELS, STATUS_LABELS } from "./EditActivityModal"
import { isCommunityTip } from "./place-tag"

const TYPE_CONFIG: Record<
  ActivityType,
  { icon: React.ReactNode; bg: string; text: string; border: string; label: string }
> = {
  FOOD: {
    icon: <Utensils className="h-4 w-4" aria-hidden />,
    bg: "bg-amber-500/12",
    text: "text-amber-700 dark:text-amber-300",
    border: "border-l-amber-500",
    label: "Ẩm thực",
  },
  ACCOMMODATION: {
    icon: <BedDouble className="h-4 w-4" aria-hidden />,
    bg: "bg-teal-500/12",
    text: "text-teal-700 dark:text-teal-300",
    border: "border-l-teal-600",
    label: "Lưu trú",
  },
  TRANSPORT: {
    icon: <Bus className="h-4 w-4" aria-hidden />,
    bg: "bg-sky-500/12",
    text: "text-sky-700 dark:text-sky-300",
    border: "border-l-sky-500",
    label: "Di chuyển",
  },
  REST: {
    icon: <Coffee className="h-4 w-4" aria-hidden />,
    bg: "bg-rose-500/12",
    text: "text-rose-700 dark:text-rose-300",
    border: "border-l-rose-500",
    label: "Nghỉ ngơi",
  },
  SIGHTSEEING: {
    icon: <MapPin className="h-4 w-4" aria-hidden />,
    bg: "bg-emerald-500/12",
    text: "text-emerald-700 dark:text-emerald-300",
    border: "border-l-emerald-500",
    label: "Tham quan",
  },
  OTHER: {
    icon: <MapPin className="h-4 w-4" aria-hidden />,
    bg: "bg-muted",
    text: "text-muted-foreground",
    border: "border-l-muted-foreground",
    label: "Hoạt động",
  },
}

interface ActivityCardProps {
  activity: Activity
  currency: string
  deleting: boolean
  onExplain: (activityId: string) => void
  onDelete: (activityId: string) => void
  onEdit: (activity: Activity) => void
  onChanged: () => void
}

const STATUS_STYLE: Record<string, string> = {
  DOING: "bg-sky-500/15 text-sky-700 dark:text-sky-300",
  DONE: "bg-emerald-500/15 text-emerald-700 dark:text-emerald-300",
  SKIPPED: "bg-muted text-muted-foreground",
}

export function ActivityCard({
  activity,
  currency,
  deleting,
  onExplain,
  onDelete,
  onEdit,
  onChanged,
}: ActivityCardProps) {
  const placeName = activity.place?.name || activity.placeName
  const cost = activity.estimatedCost
  const cfg = TYPE_CONFIG[activity.activityType] ?? TYPE_CONFIG.OTHER
  const hasCommunityTip = isCommunityTip(activity.place, activity.notes)

  return (
    <Card
      className={`card-hover-effect border-l-4 ${cfg.border} bg-card hover:border-primary/40 transition-all ${
        activity.status === "SKIPPED" ? "opacity-60" : ""
      }`}
    >
      <CardContent className="p-4 flex flex-col gap-3">
        <div className="flex items-start justify-between gap-3">
          <div className="flex items-start gap-3 flex-1 min-w-0">
            <div className={`p-2.5 rounded-xl ${cfg.bg} ${cfg.text} shrink-0 mt-0.5`}>{cfg.icon}</div>

            <div className="space-y-1.5 flex-1 min-w-0">
              <div className="flex items-center gap-2 flex-wrap">
                <span
                  className={`font-bold text-sm text-foreground tracking-tight ${
                    activity.status === "SKIPPED" ? "line-through" : ""
                  }`}
                >
                  {activity.title}
                </span>

                {activity.status && activity.status !== "PLANNED" && (
                  <span
                    className={`text-[10px] font-semibold px-2 py-0.5 rounded-full ${STATUS_STYLE[activity.status]}`}
                  >
                    {STATUS_LABELS[activity.status]}
                    {activity.status === "SKIPPED" && activity.skipReason
                      ? `: ${SKIP_REASON_LABELS[activity.skipReason]}`
                      : ""}
                  </span>
                )}

                <span className={`text-[10px] font-semibold px-2 py-0.5 rounded-full ${cfg.bg} ${cfg.text}`}>
                  {cfg.label}
                </span>

                {hasCommunityTip && (
                  <span className="inline-flex items-center gap-1 text-[10px] font-semibold px-2 py-0.5 rounded-full bg-amber-500/15 text-amber-700 dark:text-amber-300 border border-amber-500/25">
                    Mẹo bản địa
                  </span>
                )}

                {activity.fromProposalId && (
                  <span
                    className="inline-flex items-center gap-1 text-[10px] font-medium px-2 py-0.5 rounded-full bg-accent text-accent-foreground"
                    title="Đề xuất từ trợ lý"
                  >
                    <Sparkles className="h-2.5 w-2.5" /> Gợi ý
                  </span>
                )}
              </div>

              <div className="flex items-center gap-2.5 text-xs text-muted-foreground flex-wrap">
                {(activity.startTime || activity.endTime) && (
                  <div className="inline-flex items-center gap-1 font-mono text-[11px] font-medium px-2 py-0.5 rounded-md bg-muted/70 text-foreground">
                    <Clock className="h-3 w-3 text-primary" aria-hidden />
                    <span>
                      {activity.startTime?.slice(0, 5) || "--"} – {activity.endTime?.slice(0, 5) || "--"}
                    </span>
                  </div>
                )}

                {placeName && (
                  <span className="inline-flex items-center gap-1 text-[11px] font-medium text-foreground/85">
                    <MapPin className="h-3 w-3 text-primary shrink-0" aria-hidden />
                    <span className="truncate max-w-[200px]">{placeName}</span>
                  </span>
                )}

                {activity.place?.rating != null && (
                  <div className="inline-flex items-center gap-1 text-amber-600 dark:text-amber-400 font-semibold text-[11px] tabular-nums">
                    <Star className="h-3 w-3 fill-current" />
                    <span>{activity.place.rating}</span>
                    {activity.place.userRatingsTotal != null && (
                      <span className="text-muted-foreground font-normal">({activity.place.userRatingsTotal})</span>
                    )}
                  </div>
                )}

                {cost != null && (
                  <span className="font-bold tabular-nums text-foreground px-2 py-0.5 rounded-md bg-secondary text-[11px]">
                    {cost === 0 ? "Miễn phí" : formatCurrency(cost, currency)}
                  </span>
                )}
              </div>

              {activity.place?.address && (
                <p className="text-[11px] text-muted-foreground/90 truncate max-w-xl">{activity.place.address}</p>
              )}

              {activity.formattedTravelTimeToNext && (
                <div className="inline-flex items-center gap-1.5 text-[11px] text-primary font-medium pt-0.5">
                  <Navigation className="h-3 w-3" aria-hidden />
                  <span>
                    Di chuyển kế tiếp: {activity.formattedTravelTimeToNext}
                    {activity.formattedDistanceToNext ? ` (${activity.formattedDistanceToNext})` : ""}
                  </span>
                </div>
              )}

              {activity.notes && (
                <div className="text-[11px] text-muted-foreground bg-muted/60 rounded-xl px-3 py-2 border-l-2 border-primary/50 mt-1">
                  {activity.notes}
                </div>
              )}
            </div>
          </div>

          <div className="flex items-center gap-1 shrink-0 self-start">
            {activity.fromProposalId && (
              <Button
                size="icon"
                variant="ghost"
                onClick={() => onExplain(activity.id)}
                className="h-7 w-7 text-muted-foreground hover:text-primary hover:bg-primary/10 rounded-lg cursor-pointer"
                title="Xem lý do gợi ý"
                aria-label={`Xem lý do cho ${activity.title}`}
              >
                <HelpCircle className="h-3.5 w-3.5" />
              </Button>
            )}
            <Button
              size="icon"
              variant="ghost"
              onClick={() => onEdit(activity)}
              className="h-7 w-7 text-muted-foreground hover:text-primary hover:bg-primary/10 rounded-lg cursor-pointer"
              title="Sửa hoạt động"
              aria-label={`Sửa hoạt động ${activity.title}`}
            >
              <Pencil className="h-3.5 w-3.5" />
            </Button>
            <Button
              size="icon"
              variant="ghost"
              disabled={deleting}
              onClick={() => onDelete(activity.id)}
              className="h-7 w-7 text-muted-foreground hover:text-destructive hover:bg-destructive/10 rounded-lg cursor-pointer"
              title="Xoá hoạt động"
              aria-label={`Xoá hoạt động ${activity.title}`}
            >
              <Trash2 className="h-3.5 w-3.5" />
            </Button>
          </div>
        </div>

        {supportsAlternatives(activity) && (
          <ActivityAlternatives activity={activity} currency={currency} onChanged={onChanged} />
        )}
      </CardContent>
    </Card>
  )
}
