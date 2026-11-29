import { checklistApi } from "@/client/api/checklist-api"
import { getErrorMessage } from "@/client/errors"
import type { ChecklistCategory, ChecklistItem, ChecklistKind } from "@/client/types"
import { Button } from "@/components/ui/button"
import { Card } from "@/components/ui/card"
import { Input } from "@/components/ui/input"
import { queryKeys } from "@/hooks/query-keys"
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query"
import { CalendarCheck, Luggage, Plus, Sparkles } from "lucide-react"
import { useState } from "react"
import { toast } from "sonner"
import { ChecklistColumn } from "./ChecklistColumn"
import { ChecklistSuggestionsDialog } from "./ChecklistSuggestionsDialog"

interface ChecklistViewProps {
  tripId: string
}

const CATEGORIES: Array<{ id: ChecklistCategory; label: string }> = [
  { id: "CLOTHING", label: "Quần áo" },
  { id: "TOILETRIES", label: "Đồ vệ sinh" },
  { id: "HEALTH", label: "Sức khỏe" },
  { id: "DOCUMENTS", label: "Giấy tờ" },
  { id: "ELECTRONICS", label: "Điện tử" },
  { id: "MONEY", label: "Tiền" },
  { id: "BOOKING", label: "Đặt chỗ" },
  { id: "KIDS", label: "Trẻ em" },
  { id: "OTHER", label: "Khác" },
]

export function ChecklistView({ tripId }: ChecklistViewProps) {
  const queryClient = useQueryClient()
  const key = queryKeys.checklist(tripId)
  const [newTitle, setNewTitle] = useState("")
  const [newKind, setNewKind] = useState<ChecklistKind>("PACK")
  const [newCategory, setNewCategory] = useState<ChecklistCategory>("CLOTHING")
  const [isSuggestOpen, setIsSuggestOpen] = useState(false)

  const {
    data: items = [],
    isPending,
    isError,
    error,
  } = useQuery({
    queryKey: key,
    queryFn: () => checklistApi.getChecklist(tripId),
  })
  const invalidate = () => queryClient.invalidateQueries({ queryKey: key })

  const toggleMutation = useMutation({
    mutationFn: (item: ChecklistItem) => checklistApi.updateItem(item.id, { done: !item.done }),
    onSuccess: (updated) =>
      queryClient.setQueryData<ChecklistItem[]>(key, (prev) => prev?.map((i) => (i.id === updated.id ? updated : i))),
    onError: (err) => toast.error(getErrorMessage(err, "Lỗi khi cập nhật trạng thái")),
  })

  const deleteMutation = useMutation({
    mutationFn: (item: ChecklistItem) => checklistApi.deleteItem(item.id),
    onSuccess: (_res, item) => {
      queryClient.setQueryData<ChecklistItem[]>(key, (prev) => prev?.filter((i) => i.id !== item.id))
      toast.success("Đã xoá mục")
    },
    onError: (err) => toast.error(getErrorMessage(err, "Lỗi khi xoá mục")),
  })

  const addMutation = useMutation({
    mutationFn: () =>
      checklistApi.createItems(tripId, [{ title: newTitle.trim(), kind: newKind, category: newCategory }]),
    onSuccess: () => {
      setNewTitle("")
      toast.success("Đã thêm vào danh sách")
      invalidate()
    },
    onError: (err) => toast.error(getErrorMessage(err, "Không thể thêm mục")),
  })

  const handleAddItem = (e: React.FormEvent) => {
    e.preventDefault()
    if (newTitle.trim()) addMutation.mutate()
  }

  if (isError) {
    return (
      <div className="py-12 text-center text-xs text-muted-foreground">
        {getErrorMessage(error, "Không thể tải checklist")}
      </div>
    )
  }

  const packItems = items.filter((i) => i.kind === "PACK")
  const todoItems = items.filter((i) => i.kind === "TODO")
  const doneCount = items.filter((i) => i.done).length
  const pct = items.length > 0 ? Math.round((doneCount / items.length) * 100) : 0

  return (
    <div className="space-y-6">
      <Card className="p-5 bg-gradient-to-r from-[#dee7e2] via-[#eae7de] to-[#e7e0d4] dark:from-emerald-600/15 dark:via-teal-600/10 dark:to-amber-500/10 border-border">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
          <div className="space-y-2 flex-1 max-w-md">
            <div className="flex items-center justify-between">
              <h4 className="font-bold text-sm text-foreground flex items-center gap-2">
                <Luggage className="h-4 w-4 text-primary" aria-hidden />
                Danh sách chuẩn bị
              </h4>
              <span className="text-xs font-bold tabular-nums text-primary">
                {isPending ? "…" : `${doneCount}/${items.length} (${pct}%)`}
              </span>
            </div>
            <div className="h-2 w-full rounded-full bg-background/70 overflow-hidden border border-border/60">
              <div
                className="h-full rounded-full bg-primary transition-all duration-500"
                style={{ width: `${pct}%` }}
              />
            </div>
          </div>

          <Button size="sm" onClick={() => setIsSuggestOpen(true)} className="gap-1.5 shrink-0">
            <Sparkles className="h-3.5 w-3.5" /> Gợi ý theo thời tiết
          </Button>
        </div>
      </Card>

      <Card className="p-4">
        <form onSubmit={handleAddItem} className="flex flex-col sm:flex-row gap-2.5 sm:items-center text-xs">
          <Input
            aria-label="Tên mục chuẩn bị"
            maxLength={120}
            placeholder="Ví dụ: Kem chống nắng, Sạc dự phòng..."
            value={newTitle}
            onChange={(e) => setNewTitle(e.target.value)}
            className="flex-1"
          />
          <div className="flex items-center gap-2">
            <select
              aria-label="Loại mục"
              className="flex-1 sm:flex-initial h-10 rounded-xl border border-input bg-card px-3 text-xs font-medium outline-none focus:ring-2 focus:ring-ring"
              value={newKind}
              onChange={(e) => setNewKind(e.target.value as ChecklistKind)}
            >
              <option value="PACK">Đồ mang theo</option>
              <option value="TODO">Việc cần làm</option>
            </select>
            <select
              aria-label="Nhóm"
              className="flex-1 sm:flex-initial h-10 rounded-xl border border-input bg-card px-3 text-xs font-medium outline-none focus:ring-2 focus:ring-ring"
              value={newCategory}
              onChange={(e) => setNewCategory(e.target.value as ChecklistCategory)}
            >
              {CATEGORIES.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.label}
                </option>
              ))}
            </select>
            <Button type="submit" className="gap-1 shrink-0" disabled={addMutation.isPending}>
              <Plus className="h-3.5 w-3.5" /> Thêm
            </Button>
          </div>
        </form>
      </Card>

      <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
        <ChecklistColumn
          icon={<Luggage className="h-4 w-4 text-primary" aria-hidden />}
          title="Đồ cần mang"
          doneLabel="đã chuẩn bị"
          emptyText="Chưa có vật dụng nào."
          items={packItems}
          onToggle={(item) => toggleMutation.mutate(item)}
          onDelete={(item) => deleteMutation.mutate(item)}
        />
        <ChecklistColumn
          icon={<CalendarCheck className="h-4 w-4 text-amber-600 dark:text-amber-400" aria-hidden />}
          title="Việc cần làm"
          doneLabel="đã hoàn tất"
          emptyText="Chưa có đầu việc nào."
          items={todoItems}
          onToggle={(item) => toggleMutation.mutate(item)}
          onDelete={(item) => deleteMutation.mutate(item)}
        />
      </div>

      <ChecklistSuggestionsDialog
        tripId={tripId}
        isOpen={isSuggestOpen}
        onClose={() => setIsSuggestOpen(false)}
        onAdded={invalidate}
      />
    </div>
  )
}
