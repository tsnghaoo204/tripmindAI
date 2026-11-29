import { CreateTripModal } from "@/components/pages/trips/CreateTripModal"
import { PHASE_LABEL } from "@/components/pages/trips/TripHero"
import { Button } from "@/components/ui/button"
import { Card, CardContent } from "@/components/ui/card"
import { Input } from "@/components/ui/input"
import { useAuth } from "@/contexts/auth-context"
import { useTrips } from "@/hooks/use-trips"
import { DestinationArtwork, getDestinationVisual } from "@/lib/destination-visuals"
import { formatCurrency, formatDateRange } from "@/lib/utils"
import { PROMPT_MAX_LENGTH } from "@/lib/validation"
import { useQueryClient } from "@tanstack/react-query"
import { Link, createFileRoute } from "@tanstack/react-router"
import {
  ArrowUpRight,
  Calendar,
  Compass,
  MapPin,
  Plus,
  Search,
  Sparkles,
  Users,
  Wallet,
  Wand2,
} from "lucide-react"
import { useMemo, useState } from "react"

export const Route = createFileRoute("/_layout/")({
  component: DashboardPage,
})

const QUICK_IDEA_CHIPS = [
  { label: "Nha Trang 2N1Đ", prompt: "tôi muốn lên kế hoạch đi nha trang 2 ngày 1 đêm" },
  { label: "Đà Lạt 3N2Đ", prompt: "tôi muốn đi đà lạt 3 ngày 2 đêm cùng người yêu, ngân sách 5 triệu" },
  { label: "Phú Quốc gia đình", prompt: "kế hoạch đi phú quốc 4 ngày 3 đêm cho gia đình có 2 bé nhỏ, ngân sách 15 triệu" },
  { label: "Quy Nhơn 3N2Đ", prompt: "đi quy nhơn 3 ngày 2 đêm 2 người, ngân sách 6 triệu, ăn chay" },
  { label: "Côn Đảo 3N2Đ", prompt: "lên kế hoạch đi côn đảo 3 ngày 2 đêm cho 4 người" },
]

function DashboardPage() {
  const { user } = useAuth()
  const [filter, setFilter] = useState<"upcoming" | "past">("upcoming")
  const [searchTrip, setSearchTrip] = useState("")
  const queryClient = useQueryClient()
  const { data: trips = [], isPending: loading, isError } = useTrips(filter)
  const [isCreateOpen, setIsCreateOpen] = useState(false)
  const [homePrompt, setHomePrompt] = useState("")

  const filteredTrips = useMemo(() => {
    const q = searchTrip.trim().toLowerCase()
    if (!q) return trips
    return trips.filter(
      (t) =>
        t.name.toLowerCase().includes(q) ||
        t.destination?.name?.toLowerCase().includes(q) ||
        t.id.toLowerCase().includes(q),
    )
  }, [trips, searchTrip])

  const totalBudgetSum = useMemo(() => trips.reduce((acc, t) => acc + (t.budget || 0), 0), [trips])
  const avgProgress = useMemo(() => {
    if (trips.length === 0) return 0
    return Math.round(trips.reduce((acc, t) => acc + (t.planningProgress || 0), 0) / trips.length)
  }, [trips])

  const handleTriggerPrompt = (text?: string) => {
    const promptToUse = text ?? homePrompt
    setHomePrompt(promptToUse)
    setIsCreateOpen(true)
  }

  return (
    <div className="container mx-auto max-w-7xl px-4 sm:px-6 py-8 space-y-8 animate-fade-in">
      {/* Editorial Top Header + Live Summary Stats */}
      <section className="flex flex-col lg:flex-row lg:items-end justify-between gap-6">
        <div className="space-y-1.5">
          <div className="text-xs font-semibold uppercase tracking-wider text-primary">
            {user?.name ? `Xin chào, ${user.name}` : "Bảng điều khiển"}
          </div>
          <h1 className="font-display text-3xl sm:text-4xl font-semibold tracking-tight text-foreground">
            Hành trình của bạn
          </h1>
        </div>

        <div className="flex flex-wrap items-center gap-3">
          <div className="grid grid-cols-3 gap-2.5 sm:gap-3">
            <div className="rounded-xl border border-border/80 bg-card px-3.5 py-2 shadow-2xs">
              <div className="text-[11px] text-muted-foreground">Số chuyến</div>
              <div className="text-lg font-extrabold tabular-nums text-foreground">{trips.length}</div>
            </div>
            <div className="rounded-xl border border-border/80 bg-card px-3.5 py-2 shadow-2xs">
              <div className="text-[11px] text-muted-foreground">Hoàn thiện TB</div>
              <div className="text-lg font-extrabold tabular-nums text-primary">{avgProgress}%</div>
            </div>
            <div className="rounded-xl border border-border/80 bg-card px-3.5 py-2 shadow-2xs">
              <div className="text-[11px] text-muted-foreground">Tổng dự toán</div>
              <div className="text-sm sm:text-base font-extrabold tabular-nums text-foreground">
                {totalBudgetSum > 0 ? formatCurrency(totalBudgetSum, "VND") : "—"}
              </div>
            </div>
          </div>

          <Button
            size="lg"
            onClick={() => {
              setHomePrompt("")
              setIsCreateOpen(true)
            }}
            className="gap-2 shrink-0"
          >
            <Plus className="h-4 w-4" />
            Tạo chuyến đi
          </Button>
        </div>
      </section>

      {/* Matte Warm Stone Prompt Composer */}
      <section className="relative overflow-hidden rounded-3xl bg-gradient-to-br from-[#e0e8e4] via-[#f1eee7] to-[#e9e1d4] dark:from-[#0b2f33] dark:via-[#0f494d] dark:to-[#132b38] p-6 sm:p-8 shadow-xs border border-border">
        <div className="pointer-events-none absolute -right-24 -top-24 h-72 w-72 rounded-full bg-[#9ab8b0]/20 dark:bg-teal-400/15 blur-3xl" />
        <div className="pointer-events-none absolute -bottom-24 left-12 h-64 w-64 rounded-full bg-[#cdb794]/20 dark:bg-amber-400/15 blur-3xl" />

        <div className="relative z-10 max-w-4xl space-y-4">
          <div className="flex items-center gap-2 text-xs font-semibold text-primary dark:text-teal-200">
            <Sparkles className="h-4 w-4 text-[#9c6a32] dark:text-amber-300" aria-hidden />
            <span>Khởi tạo nhanh lịch trình từ mô tả</span>
          </div>

          <div className="flex flex-col sm:flex-row gap-2.5">
            <Input
              placeholder="Ví dụ: Đà Lạt 3 ngày 2 đêm cho 2 người, ngân sách 6 triệu, thích săn mây và ẩm thực..."
              aria-label="Mô tả chuyến đi"
              maxLength={PROMPT_MAX_LENGTH}
              value={homePrompt}
              onChange={(e) => setHomePrompt(e.target.value)}
              onKeyDown={(e) => {
                if (e.key === "Enter") {
                  e.preventDefault()
                  handleTriggerPrompt()
                }
              }}
              className="h-12 flex-1 rounded-xl border-[#c7c0b2] bg-[#faf8f3] text-sm text-foreground placeholder:text-muted-foreground shadow-2xs dark:border-white/20 dark:bg-white/10 dark:text-white dark:placeholder:text-teal-100/60"
            />
            <Button
              type="button"
              size="lg"
              onClick={() => handleTriggerPrompt()}
              className="h-12 shrink-0 bg-primary text-primary-foreground hover:bg-primary/90 font-bold shadow-xs"
            >
              <Wand2 className="h-4 w-4" />
              Phân tích &amp; Tạo
            </Button>
          </div>

          <div className="flex items-center gap-2 flex-wrap pt-1">
            <span className="text-[11px] font-medium text-muted-foreground dark:text-teal-100/70">Gợi ý:</span>
            {QUICK_IDEA_CHIPS.map((chip) => (
              <button
                key={chip.label}
                type="button"
                onClick={() => handleTriggerPrompt(chip.prompt)}
                className="rounded-full border border-[#cbc4b5] bg-card/85 px-3 py-1 text-xs font-medium text-foreground/85 hover:bg-card hover:border-primary/45 hover:text-primary transition-all cursor-pointer shadow-2xs dark:border-white/15 dark:bg-white/10 dark:text-white/90 dark:hover:bg-white/20"
              >
                {chip.label}
              </button>
            ))}
          </div>
        </div>
      </section>

      {/* Filter Toolbar */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 border-b border-border/80 pb-4">
        <div className="inline-flex rounded-xl bg-muted/80 p-1 border border-border/70 self-start">
          <button
            type="button"
            onClick={() => setFilter("upcoming")}
            className={`px-4 py-1.5 rounded-lg text-xs sm:text-sm font-semibold transition-all cursor-pointer ${
              filter === "upcoming"
                ? "bg-card text-foreground shadow-xs"
                : "text-muted-foreground hover:text-foreground"
            }`}
          >
            Sắp tới &amp; Đang đi
          </button>
          <button
            type="button"
            onClick={() => setFilter("past")}
            className={`px-4 py-1.5 rounded-lg text-xs sm:text-sm font-semibold transition-all cursor-pointer ${
              filter === "past" ? "bg-card text-foreground shadow-xs" : "text-muted-foreground hover:text-foreground"
            }`}
          >
            Đã hoàn thành
          </button>
        </div>

        <div className="relative w-full sm:w-72">
          <Search className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 h-4 w-4 text-muted-foreground" />
          <Input
            aria-label="Lọc chuyến đi"
            placeholder="Tìm theo tên hoặc điểm đến..."
            value={searchTrip}
            onChange={(e) => setSearchTrip(e.target.value)}
            className="pl-9 h-9 text-xs sm:text-sm"
          />
        </div>
      </div>

      {/* Trips Grid */}
      {loading ? (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
          {[1, 2, 3].map((k) => (
            <div key={k} className="h-64 rounded-2xl border border-border bg-card animate-pulse" />
          ))}
        </div>
      ) : isError ? (
        <Card className="py-16 text-center text-sm text-muted-foreground">Không thể tải danh sách chuyến đi.</Card>
      ) : filteredTrips.length === 0 ? (
        <Card className="py-16 text-center border-dashed p-8 max-w-lg mx-auto">
          <div className="p-3.5 rounded-2xl bg-primary/10 text-primary w-fit mx-auto mb-4">
            <Compass className="h-7 w-7" />
          </div>
          <h3 className="font-bold text-lg mb-1">
            {searchTrip ? "Không tìm thấy chuyến đi phù hợp" : "Chưa có chuyến đi nào"}
          </h3>
          <p className="text-xs text-muted-foreground mb-5">
            {searchTrip ? "Thử từ khóa khác hoặc tạo chuyến đi mới." : "Khởi tạo chuyến đi mới cho kỳ nghỉ sắp tới."}
          </p>
          <Button onClick={() => setIsCreateOpen(true)} className="gap-2">
            <Plus className="h-4 w-4" /> Tạo chuyến đi
          </Button>
        </Card>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
          {filteredTrips.map((trip) => {
            const visual = getDestinationVisual(trip.destination?.name)
            return (
              <Link key={trip.id} to="/trips/$tripId" params={{ tripId: String(trip.id) }} className="block group">
                <Card className="card-hover-effect overflow-hidden border-border/80 hover:border-primary/45 h-full flex flex-col">
                  {/* Bespoke Destination Header */}
                  <div
                    className={`relative h-36 bg-gradient-to-br ${visual.gradient} p-4.5 flex flex-col justify-between overflow-hidden border-b border-border/50`}
                  >
                    <DestinationArtwork
                      terrain={visual.terrain}
                      className={`pointer-events-none absolute inset-0 h-full w-full ${visual.artColor}`}
                    />
                    <div className="relative z-10 flex items-center justify-between gap-2">
                      <span
                        className={`inline-flex items-center gap-1 rounded-full border px-2.5 py-0.5 text-[11px] font-semibold backdrop-blur-md ${visual.badgeBg}`}
                      >
                        <MapPin className="h-3 w-3" aria-hidden />
                        {trip.destination?.name || "Điểm đến"}
                      </span>
                      <span
                        className={`rounded-lg border px-2.5 py-0.5 text-[11px] font-semibold backdrop-blur-md ${visual.pillBg}`}
                      >
                        {PHASE_LABEL[trip.phase]}
                      </span>
                    </div>

                    <div className="relative z-10 flex items-end justify-between gap-2">
                      <div className="min-w-0">
                        <span className={`font-mono text-[10px] block mb-0.5 ${visual.subText}`}>{trip.id}</span>
                        <h3
                          className={`font-bold text-base sm:text-lg group-hover:text-primary dark:group-hover:text-amber-200 transition-colors line-clamp-1 ${visual.titleText}`}
                        >
                          {trip.name}
                        </h3>
                      </div>
                      <ArrowUpRight className={`h-4 w-4 opacity-70 group-hover:opacity-100 group-hover:translate-x-0.5 group-hover:-translate-y-0.5 transition-all shrink-0 ${visual.titleText}`} />
                    </div>
                  </div>

                  {/* Body */}
                  <CardContent className="p-4.5 space-y-4 flex-1 flex flex-col justify-between">
                    <div className="grid grid-cols-2 gap-2.5 text-xs text-muted-foreground">
                      <div className="flex items-center gap-1.5 rounded-lg bg-muted/60 px-2.5 py-1.5">
                        <Calendar className="h-3.5 w-3.5 text-primary shrink-0" aria-hidden />
                        <span className="truncate font-medium text-foreground">
                          {formatDateRange(trip.startDate, trip.endDate)}
                        </span>
                      </div>
                      <div className="flex items-center gap-1.5 rounded-lg bg-muted/60 px-2.5 py-1.5">
                        <Users className="h-3.5 w-3.5 text-primary shrink-0" aria-hidden />
                        <span className="font-medium text-foreground">{trip.travelers} thành viên</span>
                      </div>
                    </div>

                    <div className="space-y-2.5 pt-2 border-t border-border/60">
                      <div className="flex items-center justify-between text-xs">
                        <div className="flex items-center gap-1.5 text-muted-foreground">
                          <Wallet className="h-3.5 w-3.5" aria-hidden />
                          <span>Ngân sách:</span>
                          <span className="font-bold tabular-nums text-foreground">
                            {trip.budget != null ? formatCurrency(trip.budget, trip.currency) : "Chưa đặt"}
                          </span>
                        </div>
                        <span className="font-bold tabular-nums text-primary">{trip.planningProgress}%</span>
                      </div>
                      <div className="w-full bg-muted rounded-full h-1.5 overflow-hidden">
                        <div
                          className="bg-primary h-full rounded-full transition-all duration-500"
                          style={{ width: `${trip.planningProgress}%` }}
                        />
                      </div>
                    </div>
                  </CardContent>
                </Card>
              </Link>
            )
          })}
        </div>
      )}

      <CreateTripModal
        isOpen={isCreateOpen}
        onClose={() => setIsCreateOpen(false)}
        onSuccess={() => queryClient.invalidateQueries({ queryKey: ["trips"] })}
        initialPrompt={homePrompt}
      />
    </div>
  )
}
