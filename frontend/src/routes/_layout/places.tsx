import { placeApi } from "@/client/api/place-api"
import { getErrorMessage } from "@/client/errors"
import type { Place } from "@/client/types"
import { type MapPoint, TripMap } from "@/components/common/TripMap"
import { Badge } from "@/components/ui/badge"
import { Button } from "@/components/ui/button"
import { Card, CardContent } from "@/components/ui/card"
import { Input } from "@/components/ui/input"
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs"
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query"
import { createFileRoute } from "@tanstack/react-router"
import {
  BedDouble,
  Bookmark,
  Coffee,
  Compass,
  ExternalLink,
  Heart,
  LayoutGrid,
  Loader2,
  Map as MapIcon,
  MapPin,
  Search,
  Star,
  Utensils,
} from "lucide-react"
import { useMemo, useState } from "react"
import { toast } from "sonner"

export const Route = createFileRoute("/_layout/places")({
  component: PlacesPage,
})

const POPULAR_DESTINATIONS = [
  { id: "ALL", label: "Tất cả" },
  { id: "Tam Đảo", label: "Tam Đảo" },
  { id: "Nha Trang", label: "Nha Trang" },
  { id: "Đà Nẵng", label: "Đà Nẵng" },
  { id: "Hà Nội", label: "Hà Nội" },
  { id: "TP. Hồ Chí Minh", label: "TP. HCM" },
  { id: "Phú Quốc", label: "Phú Quốc" },
  { id: "Hội An", label: "Hội An" },
  { id: "Đà Lạt", label: "Đà Lạt" },
]

const CATEGORY_FILTERS = [
  { id: "ALL", label: "Tất cả loại hình" },
  { id: "FOOD", label: "Ẩm thực" },
  { id: "CAFE", label: "Cà phê" },
  { id: "SIGHTSEEING", label: "Tham quan" },
  { id: "LODGING", label: "Lưu trú" },
] as const

type CategoryFilterId = (typeof CATEGORY_FILTERS)[number]["id"]

function classifyCategory(category?: string | null): Exclude<CategoryFilterId, "ALL"> {
  const cat = (category || "").toUpperCase()
  if (cat.includes("CAFE") || cat.includes("COFFEE")) return "CAFE"
  if (cat.includes("HOTEL") || cat.includes("RESORT") || cat.includes("LODG")) return "LODGING"
  if (cat.includes("FOOD") || cat.includes("RESTAURANT") || cat.includes("AN_UONG")) return "FOOD"
  return "SIGHTSEEING"
}

function getCategoryStyle(category?: string | null) {
  const kind = classifyCategory(category)
  if (kind === "FOOD") {
    return {
      label: "Ẩm thực",
      icon: Utensils,
      banner: "from-[#ebe1d3] via-[#f0e8db] to-[#e3d4c0] dark:from-[#3b1c0e] dark:via-[#6b3216] dark:to-[#4a2210]",
      badgeClass:
        "bg-[#f6f4ee]/85 text-[#4e341b] border-[#d7c4ab] dark:bg-amber-400/20 dark:text-amber-100 dark:border-amber-300/30",
      iconColor: "text-[#8a5d2e]/30 dark:text-amber-200/25",
      coordColor: "text-[#5c4228]/70 dark:text-white/70",
      ratingClass:
        "bg-[#f6f4ee]/85 text-[#7a4f23] border border-[#d7c4ab] dark:bg-black/35 dark:text-amber-300 dark:border-white/10",
    }
  }
  if (kind === "CAFE") {
    return {
      label: "Cà phê",
      icon: Coffee,
      banner: "from-[#e7dfd7] via-[#ede6df] to-[#ddd1c4] dark:from-[#2d1e17] dark:via-[#543728] dark:to-[#3a251b]",
      badgeClass:
        "bg-[#f6f4ee]/85 text-[#473328] border-[#d1c0b2] dark:bg-orange-400/20 dark:text-orange-100 dark:border-orange-300/30",
      iconColor: "text-[#7d5843]/30 dark:text-orange-200/25",
      coordColor: "text-[#593e30]/70 dark:text-white/70",
      ratingClass:
        "bg-[#f6f4ee]/85 text-[#7a4f23] border border-[#d1c0b2] dark:bg-black/35 dark:text-amber-300 dark:border-white/10",
    }
  }
  if (kind === "LODGING") {
    return {
      label: "Lưu trú",
      icon: BedDouble,
      banner: "from-[#dce4ec] via-[#e5ebf0] to-[#d0dce7] dark:from-[#172136] dark:via-[#24395e] dark:to-[#1b2944]",
      badgeClass:
        "bg-[#f6f4ee]/85 text-[#223950] border-[#becbd9] dark:bg-sky-400/20 dark:text-sky-100 dark:border-sky-300/30",
      iconColor: "text-[#3c5a78]/30 dark:text-sky-200/25",
      coordColor: "text-[#2c4359]/70 dark:text-white/70",
      ratingClass:
        "bg-[#f6f4ee]/85 text-[#7a4f23] border border-[#becbd9] dark:bg-black/35 dark:text-amber-300 dark:border-white/10",
    }
  }
  return {
    label: "Tham quan",
    icon: Compass,
    banner: "from-[#dae6e2] via-[#e3ece8] to-[#cddcd7] dark:from-[#0b3135] dark:via-[#135359] dark:to-[#0e3f45]",
    badgeClass:
      "bg-[#f6f4ee]/85 text-[#1c443e] border-[#bad0ca] dark:bg-teal-400/20 dark:text-teal-100 dark:border-teal-300/30",
    iconColor: "text-[#2d635a]/28 dark:text-teal-200/25",
    coordColor: "text-[#224e47]/70 dark:text-white/70",
    ratingClass:
      "bg-[#f6f4ee]/85 text-[#7a4f23] border border-[#bad0ca] dark:bg-black/35 dark:text-amber-300 dark:border-white/10",
  }
}

function PlacesPage() {
  const queryClient = useQueryClient()
  const [searchInput, setSearchInput] = useState("")
  const [queryText, setQueryText] = useState("")
  const [selectedDestination, setSelectedDestination] = useState<string>("ALL")
  const [selectedCategory, setSelectedCategory] = useState<CategoryFilterId>("ALL")
  const [activeTab, setActiveTab] = useState<string>("explore")
  const [viewMode, setViewMode] = useState<"grid" | "map">("grid")
  const [selectedMapPointId, setSelectedMapPointId] = useState<number | string | null>(null)

  // Chỉ gõ tên điểm đến thì Google trả về chính thị trấn/thành phố đó; ghép thêm loại hình để ra địa điểm.
  const categoryQuery: Record<CategoryFilterId, string> = {
    ALL: "địa điểm du lịch nổi bật",
    FOOD: "quán ăn ngon",
    CAFE: "quán cà phê đẹp",
    SIGHTSEEING: "điểm tham quan",
    LODGING: "khách sạn homestay",
  }
  const effectiveQuery =
    queryText ||
    `${categoryQuery[selectedCategory]} ${selectedDestination !== "ALL" ? selectedDestination : "Việt Nam"}`
  const destinationParam = selectedDestination !== "ALL" ? selectedDestination : undefined

  const {
    data: searchResults = [],
    isLoading: isSearching,
    error: searchError,
  } = useQuery({
    queryKey: ["places", "search", effectiveQuery, destinationParam],
    queryFn: () => placeApi.search(effectiveQuery, destinationParam),
  })

  const { data: savedPlaces = [], isLoading: isSavedLoading } = useQuery({
    queryKey: ["saved-places"],
    queryFn: () => placeApi.getSavedPlaces(),
  })

  const filteredSearchResults = useMemo(() => {
    if (selectedCategory === "ALL") return searchResults
    return searchResults.filter((p) => classifyCategory(p.category || p.primaryType) === selectedCategory)
  }, [searchResults, selectedCategory])

  const savedPlaceIds = useMemo(() => {
    const map = new Map<string, string>()
    for (const sp of savedPlaces) {
      if (sp.place?.id) map.set(sp.place.id, sp.id)
    }
    return map
  }, [savedPlaces])

  const exploreMapPoints = useMemo(() => {
    return filteredSearchResults
      .filter(
        (p) => p.latitude != null && p.longitude != null && !Number.isNaN(p.latitude) && !Number.isNaN(p.longitude),
      )
      .map((p, idx) => ({
        id: p.id,
        name: p.name,
        latitude: Number(p.latitude),
        longitude: Number(p.longitude),
        address: p.address,
        category: p.category || p.primaryType,
        orderIndex: idx,
        rating: p.rating,
      }))
  }, [filteredSearchResults])

  const savedMapPoints = useMemo(() => {
    return savedPlaces
      .filter(
        (sp) =>
          sp.place?.latitude != null &&
          sp.place?.longitude != null &&
          !Number.isNaN(sp.place.latitude) &&
          !Number.isNaN(sp.place.longitude),
      )
      .map((sp, idx) => ({
        id: sp.place.id,
        name: sp.place.name,
        latitude: Number(sp.place.latitude),
        longitude: Number(sp.place.longitude),
        address: sp.place.address,
        category: sp.place.category || sp.place.primaryType,
        orderIndex: idx,
        rating: sp.place.rating,
      }))
  }, [savedPlaces])

  const saveMutation = useMutation({
    mutationFn: (placeId: string) => placeApi.savePlace(placeId),
    onSuccess: (saved) => {
      queryClient.invalidateQueries({ queryKey: ["saved-places"] })
      toast.success(`Đã lưu "${saved.place?.name || "địa điểm"}"`)
    },
    onError: (err) => toast.error(getErrorMessage(err, "Không thể lưu địa điểm")),
  })

  const unsaveMutation = useMutation({
    mutationFn: (placeId: string) => placeApi.unsavePlace(placeId),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["saved-places"] })
      toast.success("Đã bỏ lưu địa điểm")
    },
    onError: (err) => toast.error(getErrorMessage(err, "Không thể bỏ lưu địa điểm")),
  })

  const toggleSave = (place: Place) => {
    if (savedPlaceIds.has(place.id)) {
      unsaveMutation.mutate(place.id)
    } else {
      saveMutation.mutate(place.id)
    }
  }

  const handleSearchSubmit = (e: React.FormEvent) => {
    e.preventDefault()
    setQueryText(searchInput.trim())
  }

  const renderPlaceCard = (place: Place, isSaved: boolean) => {
    const cat = getCategoryStyle(place.category || place.primaryType)
    const CatIcon = cat.icon
    const isBusy =
      (saveMutation.isPending && saveMutation.variables === place.id) ||
      (unsaveMutation.isPending && unsaveMutation.variables === place.id)

    const mapSearchUrl = `https://www.google.com/maps/search/?api=1&query=${encodeURIComponent(
      `${place.name} ${place.address || ""}`.trim(),
    )}`

    return (
      <Card
        key={place.id}
        className="card-hover-effect overflow-hidden border-border/80 hover:border-primary/45 flex flex-col group"
      >
        <div
          className={`h-36 relative bg-gradient-to-br ${cat.banner} p-4 flex flex-col justify-between overflow-hidden border-b border-border/50`}
        >
          <CatIcon
            className={`pointer-events-none absolute -right-3 -bottom-3 h-24 w-24 ${cat.iconColor}`}
            aria-hidden
          />

          <div className="relative z-10 flex items-center justify-between gap-2">
            <Badge variant="outline" className={`text-[11px] px-2.5 py-0.5 backdrop-blur-md ${cat.badgeClass}`}>
              <CatIcon className="h-3 w-3 mr-1" />
              {cat.label}
            </Badge>

            <Button
              type="button"
              aria-label={isSaved ? "Bỏ lưu địa điểm" : "Lưu địa điểm"}
              size="icon"
              variant="secondary"
              onClick={() => toggleSave(place)}
              disabled={isBusy}
              className={`h-8 w-8 rounded-full shadow-xs backdrop-blur-md transition-transform active:scale-95 cursor-pointer ${
                isSaved
                  ? "bg-card text-[#b93838] hover:bg-[#efe4e0] border border-[#dbb8b4]"
                  : "bg-card/85 hover:bg-card text-foreground/75 hover:text-foreground border border-border dark:bg-black/30 dark:text-white dark:border-white/15"
              }`}
            >
              <Heart className={`h-4 w-4 ${isSaved ? "fill-rose-500 text-rose-500" : ""}`} />
            </Button>
          </div>

          <div className="relative z-10 flex items-end justify-between gap-2">
            {place.latitude != null && place.longitude != null && (
              <span className={`font-mono text-[10px] ${cat.coordColor}`}>
                {Number(place.latitude).toFixed(2)}°N · {Number(place.longitude).toFixed(2)}°E
              </span>
            )}
            <div
              className={`inline-flex items-center gap-1 rounded-lg px-2 py-0.5 text-xs font-bold backdrop-blur-md tabular-nums ${cat.ratingClass}`}
            >
              <Star className="h-3 w-3 fill-amber-400 text-amber-500" />
              <span>{place.rating != null ? Number(place.rating).toFixed(1) : "4.5"}</span>
            </div>
          </div>
        </div>

        <CardContent className="p-4 flex-1 flex flex-col justify-between gap-3">
          <div className="space-y-1.5">
            <h3 className="font-bold text-base text-foreground line-clamp-1 group-hover:text-primary transition-colors">
              {place.name}
            </h3>

            {place.address && (
              <p className="text-xs text-muted-foreground flex items-start gap-1.5 line-clamp-2">
                <MapPin className="h-3.5 w-3.5 text-primary shrink-0 mt-0.5" />
                <span>{place.address}</span>
              </p>
            )}
          </div>

          <div className="pt-3 border-t border-border/60 flex items-center justify-between gap-2 text-xs">
            <div className="flex items-center gap-2 text-[11px] text-muted-foreground tabular-nums">
              <span>{place.userRatingsTotal ? `${place.userRatingsTotal.toLocaleString()} đánh giá` : "Phổ biến"}</span>
              {place.priceLevel != null && place.priceLevel > 0 && (
                <span className="font-semibold text-foreground">{"₫".repeat(Math.min(place.priceLevel, 4))}</span>
              )}
            </div>

            <a
              href={mapSearchUrl}
              target="_blank"
              rel="noreferrer"
              className="inline-flex items-center gap-1 text-xs text-primary hover:underline font-semibold"
            >
              <span>Bản đồ</span>
              <ExternalLink className="h-3 w-3" />
            </a>
          </div>
        </CardContent>
      </Card>
    )
  }

  return (
    <div className="container mx-auto max-w-7xl px-4 sm:px-6 py-8 space-y-8 animate-fade-in">
      {/* Compact Editorial Search Hero */}
      <section className="rounded-3xl border border-border/80 bg-card p-6 sm:p-8 shadow-sm space-y-5">
        <div className="flex flex-col md:flex-row md:items-end justify-between gap-4">
          <div className="space-y-1">
            <span className="text-xs font-semibold uppercase tracking-wider text-primary">Danh mục thực địa</span>
            <h1 className="font-display text-3xl sm:text-4xl font-semibold tracking-tight text-foreground">
              Khám phá địa điểm
            </h1>
          </div>

          <form onSubmit={handleSearchSubmit} className="flex gap-2 w-full md:w-auto md:min-w-[380px]">
            <div className="relative flex-1">
              <Search className="pointer-events-none absolute left-3.5 top-1/2 -translate-y-1/2 h-4 w-4 text-muted-foreground" />
              <Input
                aria-label="Tìm địa điểm"
                value={searchInput}
                onChange={(e) => setSearchInput(e.target.value)}
                placeholder="Quán ăn, cà phê, thắng cảnh..."
                className="pl-10"
              />
            </div>
            <Button type="submit" className="shrink-0">
              Tìm kiếm
            </Button>
          </form>
        </div>

        {/* Destination + Category filter strips */}
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 pt-2 border-t border-border/60">
          <div className="flex flex-wrap items-center gap-1.5">
            {POPULAR_DESTINATIONS.map((dest) => (
              <button
                type="button"
                key={dest.id}
                onClick={() => {
                  setSelectedDestination(dest.id)
                  setQueryText("")
                }}
                className={`px-3 py-1 rounded-full text-xs font-semibold transition-all cursor-pointer ${
                  selectedDestination === dest.id
                    ? "bg-primary text-primary-foreground shadow-xs"
                    : "bg-muted/80 text-muted-foreground hover:bg-muted hover:text-foreground"
                }`}
              >
                {dest.label}
              </button>
            ))}
          </div>

          <div className="flex flex-wrap items-center gap-1.5">
            {CATEGORY_FILTERS.map((c) => (
              <button
                type="button"
                key={c.id}
                onClick={() => setSelectedCategory(c.id)}
                className={`px-2.5 py-1 rounded-lg text-[11px] font-semibold border transition-all cursor-pointer ${
                  selectedCategory === c.id
                    ? "border-primary bg-accent text-accent-foreground"
                    : "border-border/70 bg-transparent text-muted-foreground hover:text-foreground"
                }`}
              >
                {c.label}
              </button>
            ))}
          </div>
        </div>
      </section>

      <Tabs value={activeTab} onValueChange={setActiveTab} className="space-y-6">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <TabsList>
            <TabsTrigger value="explore" className="gap-2">
              <Compass className="h-4 w-4" />
              Khám phá ({filteredSearchResults.length})
            </TabsTrigger>
            <TabsTrigger value="saved" className="gap-2">
              <Bookmark className="h-4 w-4" />
              Đã lưu ({savedPlaces.length})
            </TabsTrigger>
          </TabsList>

          <div className="inline-flex items-center gap-1 self-start sm:self-auto bg-muted/80 p-1 rounded-xl border border-border/70">
            <Button
              type="button"
              size="sm"
              variant={viewMode === "grid" ? "default" : "ghost"}
              className="h-8 px-3 text-xs gap-1.5 rounded-lg"
              onClick={() => setViewMode("grid")}
            >
              <LayoutGrid className="h-3.5 w-3.5" /> Dạng lưới
            </Button>
            <Button
              type="button"
              size="sm"
              variant={viewMode === "map" ? "default" : "ghost"}
              className="h-8 px-3 text-xs gap-1.5 rounded-lg"
              onClick={() => setViewMode("map")}
            >
              <MapIcon className="h-3.5 w-3.5" /> Bản đồ
            </Button>
          </div>
        </div>

        <TabsContent value="explore" className="mt-0">
          {isSearching ? (
            <div className="py-20 text-center space-y-3">
              <Loader2 className="h-7 w-7 animate-spin mx-auto text-primary" />
              <p className="text-sm text-muted-foreground">Đang tải địa điểm...</p>
            </div>
          ) : searchError ? (
            <Card className="py-16 text-center text-sm text-destructive">
              {getErrorMessage(searchError, "Lỗi khi tìm kiếm địa điểm.")}
            </Card>
          ) : filteredSearchResults.length === 0 ? (
            <Card className="py-16 text-center border-dashed p-8 space-y-2">
              <Search className="h-8 w-8 text-muted-foreground mx-auto opacity-50" />
              <p className="font-bold text-base">Không tìm thấy địa điểm phù hợp</p>
              <p className="text-xs text-muted-foreground">Thử từ khóa khác hoặc chọn loại hình Tất cả.</p>
            </Card>
          ) : viewMode === "map" ? (
            exploreMapPoints.length === 0 ? (
              <Card className="py-16 text-center border-dashed p-8 space-y-2">
                <MapIcon className="h-8 w-8 text-muted-foreground mx-auto opacity-50" />
                <p className="font-semibold text-sm">Chưa có tọa độ cho kết quả này</p>
              </Card>
            ) : (
              <div className="rounded-2xl overflow-hidden border border-border shadow-md bg-card">
                <div className="bg-muted/40 px-4 py-2.5 border-b border-border flex items-center justify-between text-xs">
                  <span className="font-semibold flex items-center gap-1.5">
                    <MapIcon className="h-3.5 w-3.5 text-primary" /> {exploreMapPoints.length} địa điểm tại{" "}
                    {effectiveQuery}
                  </span>
                </div>
                <TripMap
                  points={exploreMapPoints}
                  height="h-[540px]"
                  selectedPointId={selectedMapPointId}
                  onSelectPoint={(p: MapPoint) => setSelectedMapPointId(p.id)}
                  showRoute={false}
                />
              </div>
            )
          ) : (
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-6">
              {filteredSearchResults.map((p) => renderPlaceCard(p, savedPlaceIds.has(p.id)))}
            </div>
          )}
        </TabsContent>

        <TabsContent value="saved" className="mt-0">
          {isSavedLoading ? (
            <div className="py-20 text-center space-y-3">
              <Loader2 className="h-7 w-7 animate-spin mx-auto text-primary" />
              <p className="text-sm text-muted-foreground">Đang tải danh sách đã lưu...</p>
            </div>
          ) : savedPlaces.length === 0 ? (
            <Card className="py-16 text-center border-dashed p-8 space-y-3">
              <Heart className="h-8 w-8 text-rose-500 mx-auto" />
              <p className="font-bold text-base">Chưa có địa điểm đã lưu</p>
              <Button variant="outline" size="sm" onClick={() => setActiveTab("explore")}>
                Chuyển sang Khám phá
              </Button>
            </Card>
          ) : viewMode === "map" ? (
            savedMapPoints.length === 0 ? (
              <Card className="py-16 text-center border-dashed p-8">
                <p className="font-semibold text-sm">Chưa có tọa độ cho các địa điểm đã lưu</p>
              </Card>
            ) : (
              <div className="rounded-2xl overflow-hidden border border-border shadow-md bg-card">
                <TripMap
                  points={savedMapPoints}
                  height="h-[540px]"
                  selectedPointId={selectedMapPointId}
                  onSelectPoint={(p: MapPoint) => setSelectedMapPointId(p.id)}
                  showRoute={false}
                />
              </div>
            )
          ) : (
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-6">
              {savedPlaces.map((sp) => renderPlaceCard(sp.place, true))}
            </div>
          )}
        </TabsContent>
      </Tabs>
    </div>
  )
}
