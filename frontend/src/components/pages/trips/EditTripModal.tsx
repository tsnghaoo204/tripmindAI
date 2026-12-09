import { tripApi } from "@/client/api/trip-api"
import { ApiError, getErrorMessage } from "@/client/errors"
import type { Trip } from "@/client/types"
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
import { useMutation } from "@tanstack/react-query"
import { AlertTriangle, Pencil } from "lucide-react"
import { useEffect, useState } from "react"
import { toast } from "sonner"

interface EditTripModalProps {
  trip: Trip
  isOpen: boolean
  onClose: () => void
  onSaved: () => void
}

export function EditTripModal({ trip, isOpen, onClose, onSaved }: EditTripModalProps) {
  const [name, setName] = useState("")
  const [startDate, setStartDate] = useState("")
  const [endDate, setEndDate] = useState("")
  const [travelers, setTravelers] = useState("1")
  const [budget, setBudget] = useState("")
  // Rút ngắn chuyến mà các ngày bị cắt còn hoạt động: hỏi lại trước khi xoá
  const [needConfirmDrop, setNeedConfirmDrop] = useState(false)

  useEffect(() => {
    if (!isOpen) return
    setName(trip.name)
    setStartDate(trip.startDate)
    setEndDate(trip.endDate)
    setTravelers(String(trip.travelers ?? 1))
    setBudget(trip.budget != null ? String(trip.budget) : "")
    setNeedConfirmDrop(false)
  }, [isOpen, trip])

  const saveMutation = useMutation({
    mutationFn: (confirmDropDays: boolean) =>
      tripApi.updateTrip(trip.id, {
        name: name.trim(),
        startDate,
        endDate,
        travelers: Number(travelers),
        budget: budget ? Number(budget) : undefined,
        confirmDropDays,
      }),
    onSuccess: () => {
      toast.success("Đã cập nhật chuyến đi")
      onSaved()
      onClose()
    },
    onError: (err) => {
      if (err instanceof ApiError && err.code === "DAYS_HAVE_ACTIVITIES") {
        setNeedConfirmDrop(true)
        return
      }
      toast.error(getErrorMessage(err, "Không thể cập nhật chuyến đi"))
    },
  })

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault()
    if (!name.trim()) {
      toast.error("Vui lòng nhập tên chuyến đi")
      return
    }
    if (endDate < startDate) {
      toast.error("Ngày về không được trước ngày đi")
      return
    }
    if (Number(travelers) < 1) {
      toast.error("Số người đi phải từ 1 trở lên")
      return
    }
    saveMutation.mutate(needConfirmDrop)
  }

  return (
    <Dialog open={isOpen} onOpenChange={(open) => !open && !saveMutation.isPending && onClose()}>
      <DialogContent className="max-w-md">
        <DialogHeader>
          <div className="p-2 rounded-lg bg-primary/10 text-primary">
            <Pencil className="h-5 w-5" aria-hidden />
          </div>
          <div>
            <DialogTitle>Sửa thông tin chuyến đi</DialogTitle>
            <DialogDescription>Đổi ngày thì lịch trình dời theo; rút ngắn thì các ngày cuối bị bỏ</DialogDescription>
          </div>
        </DialogHeader>

        <form onSubmit={handleSubmit} className="flex flex-col min-h-0">
          <DialogBody className="space-y-4 text-xs">
            <div className="space-y-1.5">
              <label htmlFor="edit-trip-name" className="text-xs font-medium">
                Tên chuyến đi *
              </label>
              <Input
                id="edit-trip-name"
                required
                maxLength={160}
                value={name}
                onChange={(e) => setName(e.target.value)}
              />
            </div>

            <div className="grid grid-cols-2 gap-3">
              <div className="space-y-1.5">
                <label htmlFor="edit-trip-start" className="text-xs font-medium">
                  Ngày đi
                </label>
                <Input
                  id="edit-trip-start"
                  type="date"
                  required
                  value={startDate}
                  onChange={(e) => {
                    setStartDate(e.target.value)
                    setNeedConfirmDrop(false)
                  }}
                />
              </div>
              <div className="space-y-1.5">
                <label htmlFor="edit-trip-end" className="text-xs font-medium">
                  Ngày về
                </label>
                <Input
                  id="edit-trip-end"
                  type="date"
                  required
                  min={startDate}
                  value={endDate}
                  onChange={(e) => {
                    setEndDate(e.target.value)
                    setNeedConfirmDrop(false)
                  }}
                />
              </div>
            </div>

            <div className="grid grid-cols-2 gap-3">
              <div className="space-y-1.5">
                <label htmlFor="edit-trip-travelers" className="text-xs font-medium">
                  Số người
                </label>
                <Input
                  id="edit-trip-travelers"
                  type="number"
                  min={1}
                  max={50}
                  required
                  value={travelers}
                  onChange={(e) => setTravelers(e.target.value)}
                />
              </div>
              <div className="space-y-1.5">
                <label htmlFor="edit-trip-budget" className="text-xs font-medium">
                  Ngân sách ({trip.currency})
                </label>
                <Input
                  id="edit-trip-budget"
                  type="number"
                  min={0}
                  value={budget}
                  onChange={(e) => setBudget(e.target.value)}
                />
              </div>
            </div>

            {needConfirmDrop && (
              <div
                role="alert"
                className="p-2.5 rounded-xl bg-destructive/10 border border-destructive/30 flex items-start gap-2 text-destructive"
              >
                <AlertTriangle className="h-4 w-4 shrink-0 mt-0.5" aria-hidden />
                <span>
                  Các ngày bị cắt bớt vẫn còn hoạt động. Bấm &quot;Vẫn lưu&quot; để xoá luôn các hoạt động đó, hoặc
                  chỉnh lại ngày.
                </span>
              </div>
            )}
          </DialogBody>

          <DialogFooter>
            <Button type="button" variant="outline" size="sm" onClick={onClose} disabled={saveMutation.isPending}>
              Hủy
            </Button>
            <Button
              type="submit"
              size="sm"
              variant={needConfirmDrop ? "destructive" : "default"}
              disabled={saveMutation.isPending}
            >
              {saveMutation.isPending ? "Đang lưu..." : needConfirmDrop ? "Vẫn lưu" : "Lưu thay đổi"}
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  )
}
