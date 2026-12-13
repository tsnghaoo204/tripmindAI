import { blogApi } from "@/client/api/blog-api"
import { getErrorMessage } from "@/client/errors"
import type { BlogPost, ExtractedKnowledge, KnowledgeCategory, KnowledgeRequest } from "@/client/types"
import { Button } from "@/components/ui/button"
import { Dialog, DialogContent, DialogDescription, DialogTitle } from "@/components/ui/dialog"
import { Input } from "@/components/ui/input"
import {
  AlertCircle,
  CheckCircle2,
  ChevronLeft,
  ChevronRight,
  Database,
  Lightbulb,
  Loader2,
  MapPin,
  Sparkles,
  Tag,
  Trash2,
} from "lucide-react"
import { useEffect, useState } from "react"
import { toast } from "sonner"

interface ExtractKnowledgeModalProps {
  post: BlogPost
  isOpen: boolean
  onClose: () => void
  onSuccess: (convertedKnowledgeId: string) => void
}

const CATEGORY_MAP: Record<KnowledgeCategory, { label: string; color: string }> = {
  FOOD: { label: "Ẩm thực & Quán xá", color: "text-amber-600 bg-amber-500/10 border-amber-500/30" },
  SIGHTSEEING: { label: "Tham quan & Check-in", color: "text-blue-600 bg-blue-500/10 border-blue-500/30" },
  ACCOMMODATION: { label: "Lưu trú & Khách sạn", color: "text-purple-600 bg-purple-500/10 border-purple-500/30" },
  TRANSPORT: { label: "Di chuyển & Phương tiện", color: "text-emerald-600 bg-emerald-500/10 border-emerald-500/30" },
  TIP: { label: "Mẹo & Kinh nghiệm thực tế", color: "text-indigo-600 bg-indigo-500/10 border-indigo-500/30" },
  WARNING: { label: "Cảnh báo & Lưu ý tránh bẫy", color: "text-rose-600 bg-rose-500/10 border-rose-500/30" },
}

interface TipDraft {
  key: number
  destinationName: string
  category: KnowledgeCategory
  title: string
  content: string
  placeName: string
  sourceName: string
  tagsStr: string
  priority: number
  active: boolean
  reasoning: string
}

/** Turns what the AI returned into editable drafts, falling back to the post itself when it returned nothing. */
function toDrafts(post: BlogPost, tips: ExtractedKnowledge[]): TipDraft[] {
  const source: Partial<ExtractedKnowledge>[] =
    tips.length > 0 ? tips : [{ title: post.title, content: post.content, category: "TIP" }]
  return source.map((tip, key) => ({
    key,
    destinationName: tip.destinationName || post.destinationName,
    category: tip.category || "TIP",
    title: tip.title || post.title,
    content: tip.content || "",
    placeName: tip.placeName || "",
    sourceName: tip.sourceName || `Cộng đồng TripMind - ${post.user.name}`,
    tagsStr: (tip.tags ?? []).join(", "),
    priority: tip.priority || 2,
    active: tip.active ?? true,
    reasoning: tip.reasoning || "",
  }))
}

const isComplete = (d: TipDraft) => Boolean(d.destinationName.trim() && d.title.trim() && d.content.trim())

export function ExtractKnowledgeModal({ post, isOpen, onClose, onSuccess }: ExtractKnowledgeModalProps) {
  const [loading, setLoading] = useState<boolean>(true)
  const [submitting, setSubmitting] = useState<boolean>(false)
  const [error, setError] = useState<string | null>(null)
  const [drafts, setDrafts] = useState<TipDraft[]>([])
  const [index, setIndex] = useState<number>(0)

  const sourceUrl = `${window.location.origin}/community?post=${post.id}`
  const draft = drafts[index]

  useEffect(() => {
    if (!isOpen) return

    let isMounted = true
    setLoading(true)
    setError(null)
    setIndex(0)

    blogApi
      .extractKnowledge(post.id)
      .then((tips) => {
        if (!isMounted) return
        setDrafts(toDrafts(post, tips))
        setLoading(false)
      })
      .catch((err) => {
        if (!isMounted) return
        setError(getErrorMessage(err, "Không thể trích xuất tri thức bằng AI. Bạn có thể tự điền nội dung."))
        setDrafts(toDrafts(post, []))
        setLoading(false)
      })

    return () => {
      isMounted = false
    }
  }, [isOpen, post])

  const patch = (changes: Partial<TipDraft>) =>
    setDrafts((all) => all.map((d, i) => (i === index ? { ...d, ...changes } : d)))

  const removeCurrent = () => {
    setDrafts((all) => all.filter((_, i) => i !== index))
    setIndex((i) => Math.max(0, Math.min(i, drafts.length - 2)))
  }

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault()
    const incomplete = drafts.findIndex((d) => !isComplete(d))
    if (incomplete >= 0) {
      setIndex(incomplete)
      toast.error(`Mẹo ${incomplete + 1} còn thiếu điểm đến, tiêu đề hoặc nội dung!`)
      return
    }

    setSubmitting(true)
    try {
      const items: KnowledgeRequest[] = drafts.map((d) => ({
        destinationName: d.destinationName.trim(),
        category: d.category,
        title: d.title.trim(),
        content: d.content.trim(),
        placeName: d.placeName.trim() || undefined,
        sourceName: d.sourceName.trim() || undefined,
        sourceUrl,
        tags: d.tagsStr
          .split(",")
          .map((t) => t.trim())
          .filter((t) => t.length > 0),
        priority: d.priority,
        active: d.active,
      }))

      const saved = await blogApi.convertToKnowledge(post.id, items)
      toast.success(`Đã lưu ${saved.length} mẹo vào cẩm nang điểm đến!`)
      onSuccess(saved[0].id)
      onClose()
    } catch (err) {
      toast.error(getErrorMessage(err, "Không thể lưu tri thức vào hệ thống"))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <Dialog open={isOpen} onOpenChange={(open) => !open && !submitting && onClose()}>
      <DialogContent className="max-w-2xl">
        {/* Header */}
        <div className="p-4 pr-12 border-b flex items-center justify-between bg-gradient-to-r from-amber-500/10 via-primary/10 to-transparent shrink-0">
          <div className="flex items-center gap-2.5">
            <div className="p-2 rounded-xl bg-amber-500/20 text-amber-600 dark:text-amber-400 border border-amber-500/30">
              <Sparkles className="h-5 w-5 animate-pulse" />
            </div>
            <div>
              <div className="flex items-center gap-2">
                <DialogTitle className="font-bold text-sm sm:text-base text-foreground">
                  Trích xuất Dataset Tri Thức Cho AI
                </DialogTitle>
                <span className="text-[10px] font-semibold px-2 py-0.5 rounded-full bg-amber-500/20 text-amber-700 dark:text-amber-300 border border-amber-500/30">
                  Admin Exclusive
                </span>
              </div>
              <DialogDescription className="text-[11px] line-clamp-1 mt-0.5">
                Bài viết: &quot;{post.title}&quot; &bull; {post.user.name} ({post.commentCount} bình luận)
              </DialogDescription>
            </div>
          </div>
        </div>

        {/* Content Body */}
        {loading || !draft ? (
          <div className="p-12 flex flex-col items-center justify-center text-center space-y-4">
            <div className="relative">
              <div className="w-16 h-16 rounded-2xl bg-amber-500/10 border border-amber-500/30 flex items-center justify-center animate-pulse">
                <Database className="h-8 w-8 text-amber-500" />
              </div>
              <Loader2 className="h-6 w-6 text-primary animate-spin absolute -top-2 -right-2" />
            </div>
            <div className="space-y-1.5 max-w-sm">
              <h4 className="font-semibold text-sm">AI đang tổng hợp & tinh gọn tri thức</h4>
              <p className="text-xs text-muted-foreground leading-relaxed">
                Đang đọc bài viết và {post.commentCount} bình luận của cộng đồng để lọc ra các kinh nghiệm, mẹo thực tế,
                địa điểm chất lượng cao...
              </p>
            </div>
          </div>
        ) : (
          <form onSubmit={handleSave} noValidate className="flex min-h-0 flex-1 flex-col text-xs">
            {/* One segment per extracted tip */}
            <div className="px-5 pt-4 pb-3 space-y-2 border-b shrink-0">
              <div className="flex gap-1.5">
                {drafts.map((d, i) => (
                  <button
                    key={d.key}
                    type="button"
                    onClick={() => setIndex(i)}
                    aria-label={`Mẹo ${i + 1}: ${d.title}`}
                    aria-current={i === index ? "step" : undefined}
                    title={d.title}
                    className="group flex-1 py-1.5 cursor-pointer"
                  >
                    <span
                      className={`block h-1.5 rounded-full transition-colors ${
                        !isComplete(d)
                          ? "bg-rose-500"
                          : i === index
                            ? "bg-amber-500"
                            : "bg-amber-500/25 group-hover:bg-amber-500/50"
                      }`}
                    />
                  </button>
                ))}
              </div>
              <div className="flex items-center justify-between gap-2">
                <span className="font-semibold text-foreground" aria-live="polite">
                  Mẹo {index + 1}/{drafts.length}
                  <span
                    className={`ml-2 hidden sm:inline-block px-2 py-0.5 rounded-full border text-[10px] ${CATEGORY_MAP[draft.category].color}`}
                  >
                    {CATEGORY_MAP[draft.category].label}
                  </span>
                </span>
                <div className="flex items-center gap-1">
                  <Button
                    type="button"
                    variant="ghost"
                    size="sm"
                    onClick={removeCurrent}
                    disabled={submitting || drafts.length === 1}
                    className="gap-1 text-xs text-rose-600"
                  >
                    <Trash2 className="h-3.5 w-3.5" /> Bỏ mẹo này
                  </Button>
                  <Button
                    type="button"
                    variant="outline"
                    size="sm"
                    onClick={() => setIndex(index - 1)}
                    disabled={index === 0}
                    aria-label="Mẹo trước"
                  >
                    <ChevronLeft className="h-3.5 w-3.5" />
                  </Button>
                  <Button
                    type="button"
                    variant="outline"
                    size="sm"
                    onClick={() => setIndex(index + 1)}
                    disabled={index === drafts.length - 1}
                    aria-label="Mẹo sau"
                  >
                    <ChevronRight className="h-3.5 w-3.5" />
                  </Button>
                </div>
              </div>
            </div>

            <div key={draft.key} className="p-5 space-y-4 overflow-y-auto flex-1 min-h-0">
              {post.isConvertedToKnowledge && (
                <p className="p-3 rounded-lg bg-muted/50 border border-border text-[11px] text-muted-foreground">
                  Bài này đã được lưu cẩm nang. Khi lưu lại, các mẹo cũ của bài sẽ được thay bằng danh sách này.
                </p>
              )}

              {error && (
                <div className="p-3 rounded-lg bg-rose-500/10 border border-rose-500/20 text-rose-600 dark:text-rose-400 text-xs flex items-center gap-2">
                  <AlertCircle className="h-4 w-4 shrink-0" />
                  <span>{error}</span>
                </div>
              )}

              {draft.reasoning && (
                <div className="p-3.5 rounded-xl bg-amber-500/10 border border-amber-500/25 space-y-1">
                  <div className="flex items-center gap-1.5 font-bold text-amber-700 dark:text-amber-300 text-xs">
                    <Lightbulb className="h-3.5 w-3.5" />
                    <span>Phân tích & Đánh giá của AI</span>
                  </div>
                  <p className="text-[11px] text-muted-foreground leading-relaxed">{draft.reasoning}</p>
                </div>
              )}

              {/* Destination & Category */}
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3.5">
                <div className="space-y-1">
                  <label htmlFor="extract-1" className="font-semibold text-foreground flex items-center gap-1">
                    <MapPin className="h-3.5 w-3.5 text-primary" /> Điểm đến *
                  </label>
                  <Input
                    id="extract-1"
                    required
                    placeholder="VD: Đà Nẵng, Hà Nội, Phú Quốc..."
                    value={draft.destinationName}
                    onChange={(e) => patch({ destinationName: e.target.value })}
                    maxLength={160}
                    className="h-8.5 text-xs bg-background"
                  />
                </div>

                <div className="space-y-1">
                  <label htmlFor="extract-2" className="font-semibold text-foreground">
                    Chuyên mục tri thức *
                  </label>
                  <select
                    id="extract-2"
                    value={draft.category}
                    onChange={(e) => patch({ category: e.target.value as KnowledgeCategory })}
                    className="w-full h-8.5 rounded-lg border border-border bg-background px-2.5 text-xs outline-none focus:ring-1 focus:ring-primary cursor-pointer font-medium"
                  >
                    {Object.entries(CATEGORY_MAP).map(([key, value]) => (
                      <option key={key} value={key}>
                        {value.label}
                      </option>
                    ))}
                  </select>
                </div>
              </div>

              {/* Title */}
              <div className="space-y-1">
                <label htmlFor="extract-3" className="font-semibold text-foreground">
                  Tiêu đề tri thức / mẹo *
                </label>
                <Input
                  id="extract-3"
                  required
                  placeholder="VD: Kinh nghiệm ăn Bánh xèo Bà Dưỡng chuẩn vị tránh hàng nhái"
                  value={draft.title}
                  onChange={(e) => patch({ title: e.target.value })}
                  maxLength={255}
                  className="h-8.5 text-xs bg-background"
                />
              </div>

              {/* Specific Place Name */}
              <div className="space-y-1">
                <label htmlFor="extract-4" className="font-semibold text-foreground flex items-center justify-between">
                  <span>Địa điểm cụ thể được đề cập (Tùy chọn)</span>
                  <span className="text-[10px] text-muted-foreground font-normal">
                    Nếu có, AI sẽ ưu tiên đưa vào lịch trình
                  </span>
                </label>
                <Input
                  id="extract-4"
                  placeholder="VD: Quán Bánh Xèo Bà Dưỡng, Hải Sản Năm Đảnh..."
                  value={draft.placeName}
                  onChange={(e) => patch({ placeName: e.target.value })}
                  maxLength={200}
                  className="h-8.5 text-xs bg-background"
                />
              </div>

              {/* Distilled Content */}
              <div className="space-y-1">
                <label htmlFor="extract-5" className="font-semibold text-foreground flex items-center justify-between">
                  <span>Nội dung đã được AI chắt lọc & đúc kết *</span>
                  <span className="text-[10px] text-primary font-medium">{draft.content.length} ký tự</span>
                </label>
                <textarea
                  id="extract-5"
                  required
                  rows={4}
                  placeholder="Nội dung tri thức tinh gọn, chứa mẹo, kinh nghiệm, thời điểm lý tưởng, lưu ý..."
                  value={draft.content}
                  onChange={(e) => patch({ content: e.target.value })}
                  maxLength={20000}
                  className="w-full rounded-lg border border-border bg-background p-2.5 text-xs outline-none focus:ring-1 focus:ring-primary resize-none leading-relaxed font-sans"
                />
              </div>

              {/* Tags & Priority */}
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3.5">
                <div className="space-y-1">
                  <label htmlFor="extract-6" className="font-semibold text-foreground flex items-center gap-1">
                    <Tag className="h-3 w-3 text-muted-foreground" /> Thẻ từ khóa (phân cách bằng dấu phẩy)
                  </label>
                  <Input
                    id="extract-6"
                    placeholder="ẩm thực, đặc sản, ăn tối, giá rẻ"
                    value={draft.tagsStr}
                    onChange={(e) => patch({ tagsStr: e.target.value })}
                    className="h-8.5 text-xs bg-background"
                  />
                </div>

                <div className="space-y-1">
                  <label htmlFor="extract-7" className="font-semibold text-foreground">
                    Độ ưu tiên cho AI gợi ý *
                  </label>
                  <select
                    id="extract-7"
                    value={draft.priority}
                    onChange={(e) => patch({ priority: Number(e.target.value) })}
                    className="w-full h-8.5 rounded-lg border border-border bg-background px-2.5 text-xs outline-none focus:ring-1 focus:ring-primary cursor-pointer font-medium"
                  >
                    <option value={1}>⭐ Mức 1 - Tham khảo bổ trợ</option>
                    <option value={2}>⭐⭐ Mức 2 - Ưu tiên đề xuất (Mặc định)</option>
                    <option value={3}>⭐⭐⭐ Mức 3 - Đặc biệt quan trọng</option>
                  </select>
                </div>
              </div>

              {/* Source info */}
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3.5 text-muted-foreground">
                <div className="space-y-1">
                  <label htmlFor="extract-8" className="font-medium text-[11px]">
                    Nguồn tham khảo
                  </label>
                  <Input
                    id="extract-8"
                    value={draft.sourceName}
                    onChange={(e) => patch({ sourceName: e.target.value })}
                    maxLength={100}
                    className="h-8 text-xs bg-background/50"
                  />
                </div>
                <div className="space-y-1">
                  <label htmlFor="extract-9" className="font-medium text-[11px]">
                    Link gốc
                  </label>
                  <Input id="extract-9" value={sourceUrl} readOnly className="h-8 text-xs bg-background/50" />
                </div>
              </div>
            </div>

            {/* Action buttons in footer */}
            <div className="px-5 py-3 border-t flex items-center justify-between gap-2 shrink-0">
              <label className="flex items-center gap-2 cursor-pointer select-none">
                <input
                  type="checkbox"
                  checked={draft.active}
                  onChange={(e) => patch({ active: e.target.checked })}
                  className="h-4 w-4 rounded border-border text-primary focus:ring-primary cursor-pointer"
                />
                <span className="font-semibold text-xs text-foreground">Cho AI dùng mẹo này</span>
              </label>

              <div className="flex items-center gap-2">
                <Button
                  type="button"
                  variant="outline"
                  size="sm"
                  onClick={onClose}
                  disabled={submitting}
                  className="text-xs"
                >
                  Hủy
                </Button>
                <Button
                  type="submit"
                  size="sm"
                  disabled={submitting}
                  className="gap-1.5 text-xs font-semibold bg-gradient-to-r from-amber-500 to-amber-600 hover:from-amber-600 hover:to-amber-700 text-white shadow-sm"
                >
                  {submitting ? (
                    <>
                      <Loader2 className="h-3.5 w-3.5 animate-spin" /> Đang lưu...
                    </>
                  ) : (
                    <>
                      <CheckCircle2 className="h-3.5 w-3.5" /> Lưu tất cả ({drafts.length})
                    </>
                  )}
                </Button>
              </div>
            </div>
          </form>
        )}
      </DialogContent>
    </Dialog>
  )
}
