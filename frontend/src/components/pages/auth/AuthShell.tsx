import { Logo } from "@/components/common/Logo"
import { Calendar, Compass, MapPin, Wallet } from "lucide-react"
import type * as React from "react"

interface AuthShellProps {
  title: string
  subtitle: string
  children: React.ReactNode
}

const HIGHLIGHTS = [
  { icon: Calendar, label: "Lịch trình chi tiết theo ngày" },
  { icon: MapPin, label: "Bản đồ lộ trình trực quan" },
  { icon: Wallet, label: "Kiểm soát ngân sách & chi tiêu" },
]

const ROUTES_PREVIEW = [
  {
    place: "Đà Lạt",
    days: "3N2Đ",
    tag: "Săn mây Cầu Đất",
    chip: "bg-[#dce5de] text-[#21422e] border-[#bdcebf] dark:bg-emerald-500/15 dark:text-emerald-200 dark:border-emerald-500/30",
  },
  {
    place: "Nha Trang",
    days: "4N3Đ",
    tag: "Vịnh & Hải sản",
    chip: "bg-[#dce5ea] text-[#1f4150] border-[#bdced6] dark:bg-sky-500/15 dark:text-sky-200 dark:border-sky-500/30",
  },
  {
    place: "Hội An",
    days: "3N2Đ",
    tag: "Phố cổ & Cù Lao",
    chip: "bg-[#ebe0d1] text-[#4e341b] border-[#d7c4ab] dark:bg-amber-500/15 dark:text-amber-200 dark:border-amber-500/30",
  },
]

/** Warm editorial split layout shared by login and register screens. */
export function AuthShell({ title, subtitle, children }: AuthShellProps) {
  return (
    <div className="min-h-screen grid lg:grid-cols-12 bg-background">
      {/* Left Matte Travel Journal Showcase */}
      <aside className="relative hidden lg:flex lg:col-span-6 xl:col-span-7 flex-col justify-between overflow-hidden bg-gradient-to-br from-[#dfe7e3] via-[#eae6dd] to-[#e6ded0] dark:from-[#082628] dark:via-[#0c3f43] dark:to-[#11232e] p-10 xl:p-14 border-r border-border">
        {/* Delicate Topographic Contour SVG */}
        <svg
          className="pointer-events-none absolute inset-0 h-full w-full opacity-35 dark:opacity-20"
          viewBox="0 0 800 900"
          fill="none"
          preserveAspectRatio="xMidYMid slice"
          aria-hidden="true"
        >
          <path
            d="M-40 180 C160 90 290 250 510 150 C670 75 740 190 860 120"
            stroke="#1d5c55"
            strokeOpacity="0.22"
            strokeWidth="1.5"
          />
          <path
            d="M-40 240 C190 150 320 310 540 210 C690 140 760 260 860 185"
            stroke="#1d5c55"
            strokeOpacity="0.16"
            strokeWidth="1"
          />
          <path
            d="M-40 580 C180 460 340 620 560 510 C710 435 770 540 860 480"
            stroke="#9c6a32"
            strokeOpacity="0.22"
            strokeWidth="1.2"
          />
          <path
            d="M120 710 Q320 420 620 320"
            stroke="#1d5c55"
            strokeOpacity="0.35"
            strokeWidth="2.5"
            strokeDasharray="6 6"
          />
          <circle cx="120" cy="710" r="7" fill="#1d5c55" />
          <circle cx="385" cy="495" r="6" fill="#9c6a32" />
          <circle cx="620" cy="320" r="8" fill="#1d5c55" />
        </svg>

        <div className="relative z-10">
          <div className="inline-flex items-center gap-3">
            <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-primary text-primary-foreground shadow-sm dark:bg-teal-500 dark:text-slate-950">
              <Compass className="h-5 w-5" />
            </div>
            <span className="text-xl font-extrabold tracking-tight text-foreground dark:text-white">TripMind</span>
          </div>
        </div>

        <div className="relative z-10 max-w-xl space-y-8">
          <div className="space-y-4">
            <span className="inline-flex items-center gap-2 rounded-full border border-border bg-card/85 px-3.5 py-1 text-xs font-semibold text-primary shadow-2xs dark:border-teal-300/25 dark:bg-teal-300/10 dark:text-teal-100">
              Nền tảng lập kế hoạch du lịch
            </span>
            <h2 className="font-display text-4xl xl:text-5xl font-semibold leading-[1.15] tracking-tight text-foreground dark:text-white">
              Thiết kế hành trình <span className="italic text-primary dark:text-amber-200">trọn vẹn</span>, từng điểm
              dừng rõ nét.
            </h2>
            <p className="text-sm xl:text-base text-muted-foreground dark:text-teal-100/80 leading-relaxed max-w-md">
              Quản lý lịch trình theo ngày, xem bản đồ tuyến đi, theo dõi ngân sách và lưu giữ kinh nghiệm từ cộng đồng.
            </p>
          </div>

          <div className="grid grid-cols-3 gap-3">
            {ROUTES_PREVIEW.map((r) => (
              <div
                key={r.place}
                className="rounded-2xl border border-border bg-card/90 p-3.5 shadow-2xs backdrop-blur-md space-y-1.5 dark:border-white/15 dark:bg-white/[0.07]"
              >
                <div className="flex items-center justify-between text-[11px]">
                  <span className={`font-mono px-1.5 py-0.5 rounded-md border text-[10px] font-semibold ${r.chip}`}>
                    {r.days}
                  </span>
                  <MapPin className="h-3.5 w-3.5 text-[#9c6a32] dark:text-amber-300" aria-hidden />
                </div>
                <div className="font-bold text-sm text-foreground dark:text-white">{r.place}</div>
                <div className="text-[11px] text-muted-foreground dark:text-white/70 truncate">{r.tag}</div>
              </div>
            ))}
          </div>
        </div>

        <div className="relative z-10 flex flex-wrap items-center gap-5 border-t border-border/80 dark:border-white/15 pt-6 text-xs font-medium text-muted-foreground dark:text-teal-100/80">
          {HIGHLIGHTS.map(({ icon: Icon, label }) => (
            <div key={label} className="flex items-center gap-2">
              <Icon className="h-4 w-4 text-teal-700 dark:text-teal-300 shrink-0" aria-hidden />
              <span>{label}</span>
            </div>
          ))}
        </div>
      </aside>

      {/* Right Auth Form Column */}
      <main className="lg:col-span-6 xl:col-span-5 flex flex-col justify-center px-5 py-10 sm:px-10 bg-background">
        <div className="mx-auto w-full max-w-[420px] space-y-7 animate-slide-up">
          <div className="lg:hidden flex justify-center">
            <Logo />
          </div>

          <div className="space-y-2 text-center lg:text-left">
            <h1 className="text-2xl sm:text-3xl font-extrabold tracking-tight text-foreground">{title}</h1>
            <p className="text-sm text-muted-foreground">{subtitle}</p>
          </div>

          <div className="rounded-2xl border border-border bg-card p-6 sm:p-7 shadow-[0_8px_30px_-12px_rgba(15,23,42,0.08)]">
            {children}
          </div>
        </div>
      </main>
    </div>
  )
}
