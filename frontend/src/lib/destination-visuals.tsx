/**
 * Warm matte editorial destination themes & vector topographic motifs
 * engineered for low-glare daylight viewing, with clean dark-mode fallbacks.
 */

export type TerrainTheme = "COASTAL" | "HIGHLAND" | "HERITAGE" | "METRO" | "ISLAND"

export interface DestinationVisual {
  terrain: TerrainTheme
  gradient: string
  titleText: string
  subText: string
  badgeBg: string
  pillBg: string
  artColor: string
  glowColor: string
  regionLabel: string
}

const THEMES: Record<TerrainTheme, Omit<DestinationVisual, "terrain" | "regionLabel">> = {
  COASTAL: {
    gradient: "from-[#dce6ea] via-[#e4ecee] to-[#d3e0e5] dark:from-[#0a2e3d] dark:via-[#0e5a6d] dark:to-[#11425a]",
    titleText: "text-[#1f262b] dark:text-white",
    subText: "text-[#2c4f5c] dark:text-cyan-200",
    badgeBg:
      "bg-[#f6f4ee]/85 border-[#c0cfd6] text-[#1c3e4a] shadow-2xs dark:bg-cyan-400/20 dark:border-cyan-300/30 dark:text-cyan-100",
    pillBg: "bg-[#f6f4ee]/70 border-[#c6d4da] text-[#2b3940] dark:bg-black/30 dark:border-white/15 dark:text-white",
    artColor: "text-[#2c5e70] dark:text-white",
    glowColor: "bg-[#9ab8c4]/25 dark:bg-cyan-400/20",
  },
  HIGHLAND: {
    gradient: "from-[#dde6df] via-[#e5ebe4] to-[#d4dfd5] dark:from-[#122620] dark:via-[#1c4639] dark:to-[#283c34]",
    titleText: "text-[#1f262b] dark:text-white",
    subText: "text-[#2b4c39] dark:text-emerald-200",
    badgeBg:
      "bg-[#f6f4ee]/85 border-[#c1d1c4] text-[#1f3d2b] shadow-2xs dark:bg-emerald-400/20 dark:border-emerald-300/30 dark:text-emerald-100",
    pillBg: "bg-[#f6f4ee]/70 border-[#c7d5c9] text-[#2c3b31] dark:bg-black/30 dark:border-white/15 dark:text-white",
    artColor: "text-[#2e5a3f] dark:text-white",
    glowColor: "bg-[#9ebaa4]/25 dark:bg-emerald-400/20",
  },
  HERITAGE: {
    gradient: "from-[#eae0d2] via-[#efe7db] to-[#e2d4c1] dark:from-[#2d1a14] dark:via-[#5c301e] dark:to-[#3f2218]",
    titleText: "text-[#24201b] dark:text-white",
    subText: "text-[#634323] dark:text-amber-200",
    badgeBg:
      "bg-[#f7f4ec]/85 border-[#d5c2aa] text-[#4a3219] shadow-2xs dark:bg-amber-400/20 dark:border-amber-300/30 dark:text-amber-100",
    pillBg: "bg-[#f7f4ec]/70 border-[#dacbb7] text-[#3d3326] dark:bg-black/30 dark:border-white/15 dark:text-white",
    artColor: "text-[#7a5027] dark:text-white",
    glowColor: "bg-[#c8ab86]/25 dark:bg-amber-400/20",
  },
  ISLAND: {
    gradient: "from-[#d9e7e4] via-[#e3ece9] to-[#cddfd9] dark:from-[#082438] dark:via-[#0f5b78] dark:to-[#146a76]",
    titleText: "text-[#1e2626] dark:text-white",
    subText: "text-[#234d46] dark:text-teal-200",
    badgeBg:
      "bg-[#f6f4ee]/85 border-[#bbd1cc] text-[#18443e] shadow-2xs dark:bg-teal-400/20 dark:border-teal-300/30 dark:text-teal-100",
    pillBg: "bg-[#f6f4ee]/70 border-[#c3d6d1] text-[#293c39] dark:bg-black/30 dark:border-white/15 dark:text-white",
    artColor: "text-[#255c54] dark:text-white",
    glowColor: "bg-[#94bcb3]/25 dark:bg-teal-300/20",
  },
  METRO: {
    gradient: "from-[#e0e3ea] via-[#e8e9ed] to-[#d5d9e2] dark:from-[#171d29] dark:via-[#263248] dark:to-[#1c2433]",
    titleText: "text-[#1f242b] dark:text-white",
    subText: "text-[#3f495e] dark:text-sky-200",
    badgeBg:
      "bg-[#f6f4ee]/85 border-[#c6cbd7] text-[#252f42] shadow-2xs dark:bg-sky-400/20 dark:border-sky-300/30 dark:text-sky-100",
    pillBg: "bg-[#f6f4ee]/75 border-[#cccfd9] text-[#313845] dark:bg-black/30 dark:border-white/15 dark:text-white",
    artColor: "text-[#424f6b] dark:text-white",
    glowColor: "bg-[#a5aec4]/25 dark:bg-amber-400/15",
  },
}

const KEYWORD_MATCHERS: Array<{ keys: string[]; terrain: TerrainTheme; regionLabel: string }> = [
  {
    keys: ["nha trang", "vũng tàu", "quy nhơn", "phan thiết", "mũi né", "đà nẵng", "da nang"],
    terrain: "COASTAL",
    regionLabel: "Duyên hải biển xanh",
  },
  {
    keys: ["phú quốc", "phu quoc", "côn đảo", "con dao", "cát bà", "cat ba", "hạ long", "ha long"],
    terrain: "ISLAND",
    regionLabel: "Biển đảo & Vịnh",
  },
  {
    keys: ["tam đảo", "tam dao", "đà lạt", "da lat", "sa pa", "sapa", "mộc châu", "moc chau", "hà giang", "ha giang"],
    terrain: "HIGHLAND",
    regionLabel: "Cao nguyên & Núi rừng",
  },
  {
    keys: ["hội an", "hoi an", "huế", "hue", "ninh bình", "ninh binh"],
    terrain: "HERITAGE",
    regionLabel: "Di sản & Phố cổ",
  },
  {
    keys: ["hà nội", "ha noi", "hồ chí minh", "ho chi minh", "sài gòn", "cần thơ", "can tho"],
    terrain: "METRO",
    regionLabel: "Đô thị & Văn hóa",
  },
]

export function getDestinationVisual(destinationName?: string | null): DestinationVisual {
  const normalized = (destinationName || "").toLowerCase()
  for (const matcher of KEYWORD_MATCHERS) {
    if (matcher.keys.some((k) => normalized.includes(k))) {
      return {
        terrain: matcher.terrain,
        regionLabel: matcher.regionLabel,
        ...THEMES[matcher.terrain],
      }
    }
  }
  return {
    terrain: "COASTAL",
    regionLabel: "Điểm đến khám phá",
    ...THEMES.COASTAL,
  }
}

export function DestinationArtwork({ terrain, className = "" }: { terrain: TerrainTheme; className?: string }) {
  if (terrain === "HIGHLAND") {
    return (
      <svg viewBox="0 0 400 180" fill="none" className={className} aria-hidden="true">
        <path
          d="M0 140 L75 72 L140 120 L225 48 L305 112 L400 60 L400 180 L0 180 Z"
          fill="currentColor"
          fillOpacity="0.09"
        />
        <path
          d="M0 160 L110 96 L185 138 L280 76 L355 128 L400 104 L400 180 L0 180 Z"
          fill="currentColor"
          fillOpacity="0.13"
        />
        <circle cx="330" cy="42" r="18" fill="currentColor" fillOpacity="0.12" />
      </svg>
    )
  }
  if (terrain === "COASTAL" || terrain === "ISLAND") {
    return (
      <svg viewBox="0 0 400 180" fill="none" className={className} aria-hidden="true">
        <circle cx="325" cy="46" r="24" fill="currentColor" fillOpacity="0.11" />
        <path
          d="M0 125 C65 102 125 142 200 122 C275 102 335 138 400 118 L400 180 L0 180 Z"
          fill="currentColor"
          fillOpacity="0.09"
        />
        <path
          d="M0 146 C75 130 140 162 225 142 C300 126 355 154 400 140 L400 180 L0 180 Z"
          fill="currentColor"
          fillOpacity="0.14"
        />
      </svg>
    )
  }
  if (terrain === "HERITAGE") {
    return (
      <svg viewBox="0 0 400 180" fill="none" className={className} aria-hidden="true">
        <circle cx="320" cy="52" r="22" stroke="currentColor" strokeOpacity="0.2" strokeWidth="2" />
        <path d="M40 180 L40 128 L70 112 L100 128 L100 180 Z" fill="currentColor" fillOpacity="0.09" />
        <path d="M120 180 L120 116 L170 92 L220 116 L220 180 Z" fill="currentColor" fillOpacity="0.12" />
        <path d="M240 180 L240 132 L285 110 L330 132 L330 180 Z" fill="currentColor" fillOpacity="0.08" />
      </svg>
    )
  }
  return (
    <svg viewBox="0 0 400 180" fill="none" className={className} aria-hidden="true">
      <rect x="42" y="102" width="32" height="78" rx="3" fill="currentColor" fillOpacity="0.08" />
      <rect x="86" y="76" width="40" height="104" rx="3" fill="currentColor" fillOpacity="0.12" />
      <rect x="140" y="90" width="28" height="90" rx="3" fill="currentColor" fillOpacity="0.08" />
      <rect x="250" y="64" width="38" height="116" rx="3" fill="currentColor" fillOpacity="0.11" />
      <rect x="302" y="94" width="44" height="86" rx="3" fill="currentColor" fillOpacity="0.09" />
    </svg>
  )
}
