import type { AdminTripRow } from "@/client/types"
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
import { Eye } from "lucide-react"

const formatDate = (value: string) => new Date(value).toLocaleDateString("vi-VN")

/** Summary of another user's trip. The itinerary itself stays private to its owner, so it is not linked here. */
export function TripInfoDialog({
  trip,
  phaseLabel,
  onClose,
}: { trip: AdminTripRow | null; phaseLabel: string; onClose: () => void }) {
  const rows = trip
    ? [
        ["Điểm đến", [trip.destinationName, trip.country].filter(Boolean).join(", ")],
        ["Thời gian", `${formatDate(trip.startDate)} - ${formatDate(trip.endDate)}`],
        ["Giai đoạn", phaseLabel],
        ["Số khách", `${trip.travelers || 1} người`],
        ["Số hoạt động", `${trip.activityCount || 0} mục`],
        ["Hội thoại với trợ lý", `${trip.conversationCount || 0} cuộc`],
        ["Người tạo", trip.userId],
        ["Ngày tạo", formatDate(trip.createdAt)],
      ]
    : []

  return (
    <Dialog open={trip != null} onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="max-w-md">
        <DialogHeader>
          <div className="p-2 rounded-lg bg-primary/10 text-primary">
            <Eye className="h-5 w-5" aria-hidden />
          </div>
          <div>
            <DialogTitle>{trip?.name}</DialogTitle>
            <DialogDescription>{trip?.id}</DialogDescription>
          </div>
        </DialogHeader>
        <DialogBody className="space-y-4 text-xs">
          <dl className="divide-y divide-border/60">
            {rows.map(([label, value]) => (
              <div key={label} className="flex justify-between gap-4 py-2">
                <dt className="text-muted-foreground">{label}</dt>
                <dd className="font-medium text-right">{value}</dd>
              </div>
            ))}
          </dl>
          <p className="text-muted-foreground">Nội dung lịch trình là riêng tư, chỉ chủ chuyến đi xem được.</p>
        </DialogBody>
        <DialogFooter>
          <Button type="button" variant="outline" size="sm" onClick={onClose}>
            Đóng
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  )
}
