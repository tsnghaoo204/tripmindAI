import { itineraryApi } from "@/client/api/itinerary-api"
import { getErrorMessage } from "@/client/errors"
import type { Activity, ActivityStatus, ActivityType, SkipReason } from "@/client/types"
import { Button } from "@/components/ui/button"
import {
  Dialog,
  DialogBody,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog"
import { Input } from "@/components/ui/input"
import { Clock, DollarSign, Pencil } from "lucide-react"
import { useEffect, useState } from "react"
import { toast } from "sonner"

const ACTIVITY_TYPES: Array<{ id: ActivityType; label: string }> = [
  { id: "SIGHTSEEING", label: "Tham quan / Thắng cảnh" },
  { id: "FOOD", label: "Ăn uống / Nhà hàng" },
  { id: "ACCOMMODATION", label: "Nghỉ ngơi / Khách sạn" },
  { id: "TRANSPORT", label: "Di chuyển" },
  { id: "REST", label: "Nghỉ ngơi tự do" },
  { id: "OTHER", label: "Khác" },
]

export const STATUS_LABELS: Record<ActivityStatus, string> = {
  PLANNED: "Dự kiến",
  DOING: "Đang làm",
  DONE: "Đã xong",
  SKIPPED: "Bỏ qua",
}

export const SKIP_REASON_LABELS: Record<SkipReason, string> = {
  RAIN: "Trời mưa",
  TIRED: "Mệt, cần nghỉ",
  CLOSED: "Địa điểm đóng cửa",
  NO_TIME: "Không kịp giờ",
  OTHER: "Lý do khác",
}

const selectClass =
  "w-full rounded-lg border border-border bg-background px-3 py-2 text-xs focus:ring-2 focus:ring-ring outline-none"

interface EditActivityModalProps {
  activity: Activity | null
  onClose: () => void
  onSuccess: () => void
}

export function EditActivityModal({ activity, onClose, onSuccess }: EditActivityModalProps) {
  const [title, setTitle] = useState("")
  const [activityType, setActivityType] = useState<ActivityType>("SIGHTSEEING")
  const [startTime, setStartTime] = useState("")
  const [endTime, setEndTime] = useState("")
  const [estimatedCost, setEstimatedCost] = useState("")
  const [notes, setNotes] = useState("")
  const [status, setStatus] = useState<ActivityStatus>("PLANNED")
  const [skipReason, setSkipReason] = useState<SkipReason>("OTHER")
  const [loading, setLoading] = useState(false)

  useEffect(() => {
    if (!activity) return
    setTitle(activity.title)
    setActivityType(activity.activityType)
    setStartTime(activity.startTime?.slice(0, 5) ?? "")
    setEndTime(activity.endTime?.slice(0, 5) ?? "")
    setEstimatedCost(activity.estimatedCost != null ? String(activity.estimatedCost) : "")
    setNotes(activity.notes ?? "")
    setStatus(activity.status ?? "PLANNED")
    setSkipReason(activity.skipReason ?? "OTHER")
  }, [activity])

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault()
    if (!activity) return
    if (startTime && endTime && endTime < startTime) {
      toast.error("Giờ kết thúc không được trước giờ bắt đầu")
      return
    }
    setLoading(true)
    try {
      await itineraryApi.updateActivity(activity.id, {
        title: title.trim(),
        activityType,
        startTime: startTime || undefined,
        endTime: endTime || undefined,
        estimatedCost: estimatedCost ? Number(estimatedCost) : undefined,
        notes,
        status,
        skipReason: status === "SKIPPED" ? skipReason : undefined,
      })
      toast.success("Đã cập nhật hoạt động")
      onSuccess()
      onClose()
    } catch (err) {
      toast.error(getErrorMessage(err, "Không thể cập nhật hoạt động"))
    } finally {
      setLoading(false)
    }
  }

  return (
    <Dialog open={activity != null} onOpenChange={(open) => !open && !loading && onClose()}>
      <DialogContent className="max-w-lg">
        <DialogHeader>
          <div className="p-2 rounded-lg bg-primary/10 text-primary">
            <Pencil className="h-5 w-5" aria-hidden />
          </div>
          <div>
            <DialogTitle>Sửa hoạt động</DialogTitle>
            <DialogDescription>Đổi giờ thì hoạt động tự xếp lại theo thứ tự thời gian trong ngày</DialogDescription>
          </div>
        </DialogHeader>

        <form onSubmit={handleSubmit} className="flex flex-col min-h-0">
          <DialogBody className="space-y-4 text-xs">
            <div className="space-y-1.5">
              <label htmlFor="edit-activity-title" className="text-xs font-medium">
                Tên hoạt động *
              </label>
              <Input
                id="edit-activity-title"
                required
                maxLength={200}
                value={title}
                onChange={(e) => setTitle(e.target.value)}
              />
            </div>

            <div className="grid grid-cols-2 gap-3">
              <div className="space-y-1.5">
                <label htmlFor="edit-activity-type" className="text-xs font-medium">
                  Phân loại
                </label>
                <select
                  id="edit-activity-type"
                  className={selectClass}
                  value={activityType}
                  onChange={(e) => setActivityType(e.target.value as ActivityType)}
                >
                  {ACTIVITY_TYPES.map((t) => (
                    <option key={t.id} value={t.id}>
                      {t.label}
                    </option>
                  ))}
                </select>
              </div>
              <div className="space-y-1.5">
                <label htmlFor="edit-activity-status" className="text-xs font-medium">
                  Trạng thái
                </label>
                <select
                  id="edit-activity-status"
                  className={selectClass}
                  value={status}
                  onChange={(e) => setStatus(e.target.value as ActivityStatus)}
                >
                  {(Object.keys(STATUS_LABELS) as ActivityStatus[]).map((s) => (
                    <option key={s} value={s}>
                      {STATUS_LABELS[s]}
                    </option>
                  ))}
                </select>
              </div>
            </div>

            {status === "SKIPPED" && (
              <div className="space-y-1.5">
                <label htmlFor="edit-activity-skip" className="text-xs font-medium">
                  Lý do bỏ qua
                </label>
                <select
                  id="edit-activity-skip"
                  className={selectClass}
                  value={skipReason}
                  onChange={(e) => setSkipReason(e.target.value as SkipReason)}
                >
                  {(Object.keys(SKIP_REASON_LABELS) as SkipReason[]).map((r) => (
                    <option key={r} value={r}>
                      {SKIP_REASON_LABELS[r]}
                    </option>
                  ))}
                </select>
              </div>
            )}

            <div className="grid grid-cols-2 gap-3">
              <div className="space-y-1.5">
                <label htmlFor="edit-activity-start" className="text-xs font-medium flex items-center gap-1">
                  <Clock className="h-3.5 w-3.5 text-primary" aria-hidden /> Bắt đầu
                </label>
                <Input
                  id="edit-activity-start"
                  type="time"
                  value={startTime}
                  onChange={(e) => setStartTime(e.target.value)}
                />
              </div>
              <div className="space-y-1.5">
                <label htmlFor="edit-activity-end" className="text-xs font-medium flex items-center gap-1">
                  <Clock className="h-3.5 w-3.5 text-primary" aria-hidden /> Kết thúc
                </label>
                <Input
                  id="edit-activity-end"
                  type="time"
                  value={endTime}
                  onChange={(e) => setEndTime(e.target.value)}
                />
              </div>
            </div>

            <div className="space-y-1.5">
              <label htmlFor="edit-activity-cost" className="text-xs font-medium flex items-center gap-1">
                <DollarSign className="h-3.5 w-3.5 text-emerald-500" aria-hidden /> Chi phí ước tính
              </label>
              <Input
                id="edit-activity-cost"
                type="number"
                min={0}
                value={estimatedCost}
                onChange={(e) => setEstimatedCost(e.target.value)}
              />
            </div>

            <div className="space-y-1.5">
              <label htmlFor="edit-activity-notes" className="text-xs font-medium">
                Ghi chú
              </label>
              <textarea
                id="edit-activity-notes"
                rows={3}
                maxLength={2000}
                value={notes}
                onChange={(e) => setNotes(e.target.value)}
                className="w-full rounded-lg border border-border bg-background p-2.5 text-xs outline-none focus:ring-1 focus:ring-primary resize-none leading-relaxed"
              />
            </div>
          </DialogBody>

          <DialogFooter>
            <Button type="button" variant="outline" size="sm" onClick={onClose} disabled={loading}>
              Hủy
            </Button>
            <Button type="submit" size="sm" disabled={loading}>
              {loading ? "Đang lưu..." : "Lưu thay đổi"}
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  )
}
