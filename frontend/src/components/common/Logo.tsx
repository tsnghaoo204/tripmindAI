import { Compass } from "lucide-react"

export function Logo({ className = "h-5 w-5" }: { className?: string }) {
  return (
    <div className="flex items-center gap-2.5 select-none">
      <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-primary text-primary-foreground shadow-xs dark:from-teal-500 dark:to-emerald-500 dark:text-slate-950">
        <Compass className={className} />
      </div>
      <div className="flex items-baseline gap-1.5">
        <span className="text-lg font-extrabold tracking-tight text-foreground">TripMind</span>
        <span className="h-1.5 w-1.5 rounded-full bg-[#b07d3c]" aria-hidden />
      </div>
    </div>
  )
}
