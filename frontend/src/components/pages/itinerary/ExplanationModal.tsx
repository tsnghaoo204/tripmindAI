import { aiApi } from "@/client/api/ai-api"
import { Button } from "@/components/ui/button"
import {
  Dialog,
  DialogBody,
  DialogClose,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog"
import { queryKeys } from "@/hooks/query-keys"
import { useQuery } from "@tanstack/react-query"
import { AlertTriangle, CheckCircle, HelpCircle, Sparkles } from "lucide-react"

interface ExplanationModalProps {
  activityId: string | null
  onClose: () => void
}

interface RejectedCandidate {
  title?: string
  reason?: string
}

function rejectedList(value: unknown): RejectedCandidate[] {
  return Array.isArray(value) ? value.filter((r): r is RejectedCandidate => !!r && typeof r === "object") : []
}

const REASON_LABELS: Record<string, string> = {
  DAY_FULL: "Lịch trình ngày đã đủ hoạt động",
  PLACE_NOT_FOUND: "Không khớp thông tin thực tế",
  DISLIKED: "Người dùng từng đánh giá không thích",
  CATEGORY_MISMATCH: "Không phù hợp loại hoạt động",
  IN_TRANSIT: "Lúc đó đoàn còn đang trên đường tới",
  BEFORE_ARRIVAL: "Trước giờ tới nơi (cần nghỉ sau chặng đi)",
  AFTER_DEPARTURE: "Sau giờ khởi hành chặng về",
  SUNRISE_TOO_LATE: "Giờ này trời đã sáng, không còn săn mây được",
}

const TOOL_LABELS: Record<string, string> = {
  search_places: "Xác thực hạ tầng Google Places",
  get_weather: "Đối soát thời tiết Open-Meteo",
  get_destination_knowledge: "Tổng hợp mẹo từ cộng đồng bản địa",
}

export function ExplanationModal({ activityId, onClose }: ExplanationModalProps) {
  const { data, isLoading } = useQuery({
    queryKey: queryKeys.explanation(activityId ?? ""),
    queryFn: () => aiApi.getExplanation(activityId as string),
    enabled: activityId != null,
  })
  const rejected = rejectedList(data?.rejected)

  return (
    <Dialog open={activityId != null} onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="rounded-2xl">
        <DialogHeader>
          <div className="p-2 rounded-xl bg-primary/10 text-primary">
            <Sparkles className="h-5 w-5" aria-hidden />
          </div>
          <div>
            <DialogTitle>Cơ sở Lựa chọn Điểm đến</DialogTitle>
            <DialogDescription>Lý do đề xuất & dữ liệu đối soát thực tế</DialogDescription>
          </div>
        </DialogHeader>

        <DialogBody className="space-y-4 text-xs">
          {isLoading ? (
            <div className="py-8 text-center text-muted-foreground">Đang tải thông tin đề xuất...</div>
          ) : !data || !data.known ? (
            <div className="py-6 text-center space-y-2">
              <HelpCircle className="h-8 w-8 text-muted-foreground mx-auto" aria-hidden />
              <p className="font-semibold text-foreground">Không có dữ liệu đề xuất</p>
              <p className="text-muted-foreground">
                {data?.unknownReason || "Hoạt động này do bạn tự thêm hoặc không có dữ liệu đối soát tự động."}
              </p>
            </div>
          ) : (
            <>
              <div className="p-3.5 rounded-xl bg-primary/5 border border-primary/20 space-y-1.5">
                <div className="font-semibold text-primary flex items-center gap-1.5">
                  <CheckCircle className="h-4 w-4" aria-hidden /> Lý do lựa chọn:
                </div>
                <p className="text-foreground leading-relaxed">
                  {data.changeReason || data.proposalReason || data.proposalSummary}
                </p>
              </div>

              {data.tools && data.tools.length > 0 && (
                <div className="space-y-2">
                  <span className="font-semibold text-muted-foreground uppercase text-[10px] tracking-wider">
                    Dữ liệu & Công cụ đối soát
                  </span>
                  <ul className="space-y-1.5">
                    {data.tools.map((t) => (
                      <li
                        key={t.id}
                        className="p-2.5 rounded-xl bg-muted/60 border border-border/60 flex items-center justify-between"
                      >
                        <div className="flex items-center gap-2">
                          <Sparkles className="h-3.5 w-3.5 text-primary" aria-hidden />
                          <span className="font-medium text-foreground">{TOOL_LABELS[t.toolName] || t.toolName}</span>
                        </div>
                        <span className="text-[10px] text-muted-foreground font-mono">
                          {t.executionTimeMs ?? "--"} ms
                        </span>
                      </li>
                    ))}
                  </ul>
                </div>
              )}

              {rejected.length > 0 && (
                <div className="space-y-2 pt-2 border-t border-border/60">
                  <span className="font-semibold text-muted-foreground uppercase text-[10px] tracking-wider flex items-center gap-1">
                    <AlertTriangle className="h-3.5 w-3.5 text-amber-500" aria-hidden /> Phương án đã sàng lọc
                  </span>
                  <ul className="space-y-1">
                    {rejected.map((r, idx) => (
                      <li
                        key={`${r.title}-${idx}`}
                        className="p-2 rounded-lg bg-muted/40 text-muted-foreground text-[11px] flex justify-between gap-2 border border-border/40"
                      >
                        <span className="truncate">{r.title}</span>
                        <span className="font-medium text-foreground shrink-0">
                          {REASON_LABELS[r.reason || ""] || r.reason}
                        </span>
                      </li>
                    ))}
                  </ul>
                </div>
              )}
            </>
          )}
        </DialogBody>

        <DialogFooter>
          <DialogClose asChild>
            <Button size="sm" className="rounded-xl">
              Đóng
            </Button>
          </DialogClose>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  )
}
