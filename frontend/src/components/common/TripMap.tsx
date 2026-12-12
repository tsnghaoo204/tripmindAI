import { APP_CONFIG } from "@/config/app.config"
import { isGoogleMapsLoaded, loadGoogleMaps } from "@/lib/google-maps-loader"
import L from "leaflet"
import { Car, Compass, Layers, Loader2, MapPin, RotateCcw } from "lucide-react"
import { useEffect, useRef, useState } from "react"

export interface MapPoint {
  id: number | string
  name: string
  latitude: number
  longitude: number
  address?: string | null
  category?: string | null
  time?: string | null
  orderIndex?: number
  rating?: number | null
}

export interface TripMapProps {
  points: MapPoint[]
  showRoute?: boolean
  height?: string
  className?: string
  selectedPointId?: number | string | null
  onPointClick?: (point: MapPoint) => void
  onSelectPoint?: (point: MapPoint) => void
}

type MapEngine = "google" | "leaflet"

function createNumberedSvgMarker(orderNumber: number, isSelected: boolean): google.maps.Icon {
  const bgColor = isSelected ? "#f59e0b" : "#2563eb"
  const strokeColor = "#ffffff"
  const svg = `
<svg xmlns="http://www.w3.org/2000/svg" width="36" height="44" viewBox="0 0 36 44">
  <defs>
    <filter id="shadow" x="-30%" y="-20%" width="160%" height="150%">
      <feDropShadow dx="0" dy="2" stdDeviation="2.5" flood-color="#000000" flood-opacity="0.35"/>
    </filter>
  </defs>
  <path d="M18 0 C8.06 0 0 8.06 0 18 C0 28 14.5 41 17.1 43.3 C17.6 43.8 18.4 43.8 18.9 43.3 C21.5 41 36 28 36 18 C36 8.06 27.94 0 18 0 Z"
    fill="${bgColor}" stroke="${strokeColor}" stroke-width="2.5" filter="url(#shadow)"/>
  <circle cx="18" cy="18" r="11.5" fill="rgba(255,255,255,0.2)"/>
  <text x="18" y="22.5" font-family="-apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif"
    font-size="12" font-weight="800" fill="#ffffff" text-anchor="middle">${orderNumber}</text>
</svg>
  `.trim()

  return {
    url: `data:image/svg+xml;charset=UTF-8,${encodeURIComponent(svg)}`,
    scaledSize: new google.maps.Size(36, 44),
    anchor: new google.maps.Point(18, 43),
  }
}

function createInfoWindowHtml(point: MapPoint, orderNum?: number): string {
  const query = encodeURIComponent(`${point.name} ${point.address || ""}`.trim())
  const googleMapsUrl = `https://www.google.com/maps/search/?api=1&query=${query}`
  const dirUrl = `https://www.google.com/maps/dir/?api=1&destination=${point.latitude},${point.longitude}`

  return `
    <div style="font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif; font-size: 13px; line-height: 1.45; min-width: 220px; max-width: 280px; padding: 2px;">
      <div style="display: flex; align-items: center; justify-content: space-between; gap: 8px; margin-bottom: 6px;">
        ${orderNum ? `<span style="background: #eff6ff; color: #2563eb; font-weight: 700; font-size: 11px; padding: 2px 7px; border-radius: 9999px; border: 1px solid #bfdbfe;">Điểm #${orderNum}</span>` : ""}
        ${point.category ? `<span style="background: #f1f5f9; color: #475569; font-size: 11px; padding: 2px 6px; border-radius: 4px; border: 1px solid #e2e8f0;">${point.category}</span>` : ""}
      </div>
      <div style="font-weight: 700; font-size: 14px; margin-bottom: 4px; color: #0f172a;">
        ${point.name}
      </div>
      ${point.time ? `<div style="color: #2563eb; font-weight: 600; font-size: 11px; margin-bottom: 4px;">🕒 ${point.time}</div>` : ""}
      ${point.rating ? `<div style="font-size: 11px; color: #d97706; font-weight: 700; margin-bottom: 4px;">★ ${Number(point.rating).toFixed(1)} <span style="font-size: 10px; color: #64748b; font-weight: normal;">đánh giá</span></div>` : ""}
      ${point.address ? `<div style="font-size: 11px; color: #64748b; margin-bottom: 8px; line-height: 1.3;">📍 ${point.address}</div>` : ""}
      <div style="margin-top: 8px; border-top: 1px solid #e2e8f0; padding-top: 8px; display: flex; align-items: center; justify-content: space-between; gap: 6px;">
        <a href="${dirUrl}" target="_blank" rel="noreferrer" style="
          display: inline-flex;
          align-items: center;
          gap: 4px;
          background: #2563eb;
          color: white;
          padding: 4px 10px;
          border-radius: 6px;
          font-weight: 600;
          text-decoration: none;
          font-size: 11px;
        ">
          Chỉ đường ↗
        </a>
        <a href="${googleMapsUrl}" target="_blank" rel="noreferrer" style="
          color: #2563eb;
          font-weight: 500;
          text-decoration: none;
          font-size: 11px;
        ">
          Mở Google Maps ↗
        </a>
      </div>
    </div>
  `
}

export function TripMap({
  points,
  showRoute = true,
  height = "h-[420px]",
  className = "",
  selectedPointId,
  onPointClick,
  onSelectPoint,
}: TripMapProps) {
  const containerRef = useRef<HTMLDivElement>(null)
  const handlePointSelect = onPointClick || onSelectPoint
  const onSelectRef = useRef(handlePointSelect)
  onSelectRef.current = handlePointSelect

  const [mapEngine, setMapEngine] = useState<MapEngine>(() => {
    return APP_CONFIG.googleMapsApiKey ? "google" : "leaflet"
  })
  const [isGMapReady, setIsGMapReady] = useState<boolean>(() => isGoogleMapsLoaded())
  const [isGMapLoading, setIsGMapLoading] = useState<boolean>(false)
  const [satelliteView, setSatelliteView] = useState<boolean>(false)
  const [trafficView, setTrafficView] = useState<boolean>(false)

  // Google Maps references
  const gmapInstanceRef = useRef<google.maps.Map | null>(null)
  const gmapMarkersRef = useRef<Array<{ id: number | string; marker: google.maps.Marker; point: MapPoint }>>([])
  const gmapPolylineRef = useRef<google.maps.Polyline | null>(null)
  const gmapInfoWindowRef = useRef<google.maps.InfoWindow | null>(null)
  const gmapTrafficLayerRef = useRef<google.maps.TrafficLayer | null>(null)

  // Leaflet references (for fallback or manual toggle)
  const leafletInstanceRef = useRef<L.Map | null>(null)
  const leafletLayerGroupRef = useRef<L.LayerGroup | null>(null)

  // Filter valid points
  const validPoints = points.filter(
    (p) =>
      typeof p.latitude === "number" &&
      typeof p.longitude === "number" &&
      !Number.isNaN(p.latitude) &&
      !Number.isNaN(p.longitude),
  )

  // 1. Attempt to load Google Maps SDK
  useEffect(() => {
    if (mapEngine !== "google") return
    if (isGoogleMapsLoaded()) {
      setIsGMapReady(true)
      return
    }

    let isMounted = true
    setIsGMapLoading(true)

    loadGoogleMaps()
      .then(() => {
        if (!isMounted) return
        setIsGMapReady(true)
        setIsGMapLoading(false)
      })
      .catch((err) => {
        console.warn("[TripMap] Google Maps failed to load, falling back to Leaflet:", err)
        if (!isMounted) return
        setIsGMapLoading(false)
        setMapEngine("leaflet")
      })

    return () => {
      isMounted = false
    }
  }, [mapEngine])

  // 2. Initialize Google Map when SDK is ready and engine is 'google'
  // biome-ignore lint/correctness/useExhaustiveDependencies: chỉ tạo bản đồ một lần; điểm và kiểu bản đồ được cập nhật ở effect 3 và 4
  useEffect(() => {
    if (mapEngine !== "google" || !isGMapReady || !containerRef.current) return

    // Clean up any existing Leaflet map first
    if (leafletInstanceRef.current) {
      leafletInstanceRef.current.remove()
      leafletInstanceRef.current = null
      leafletLayerGroupRef.current = null
    }

    if (!gmapInstanceRef.current) {
      const initialCenter =
        validPoints.length > 0
          ? { lat: validPoints[0].latitude, lng: validPoints[0].longitude }
          : { lat: 16.0544, lng: 108.2022 } // Da Nang default

      const map = new google.maps.Map(containerRef.current, {
        center: initialCenter,
        zoom: 13,
        mapTypeId: satelliteView ? google.maps.MapTypeId.HYBRID : google.maps.MapTypeId.ROADMAP,
        mapTypeControl: false,
        streetViewControl: false,
        fullscreenControl: true,
        zoomControl: true,
        gestureHandling: "cooperative",
        styles: [
          {
            featureType: "poi.business",
            stylers: [{ visibility: "off" }],
          },
          {
            featureType: "transit",
            elementType: "labels.icon",
            stylers: [{ visibility: "off" }],
          },
        ],
      })

      gmapInstanceRef.current = map
      gmapInfoWindowRef.current = new google.maps.InfoWindow()
    }

    return () => {
      // Clear markers and polyline
      for (const { marker } of gmapMarkersRef.current) marker.setMap(null)
      gmapMarkersRef.current = []
      if (gmapPolylineRef.current) {
        gmapPolylineRef.current.setMap(null)
        gmapPolylineRef.current = null
      }
      if (gmapTrafficLayerRef.current) {
        gmapTrafficLayerRef.current.setMap(null)
        gmapTrafficLayerRef.current = null
      }
      gmapInstanceRef.current = null
    }
  }, [mapEngine, isGMapReady])

  // 3. Update Google Maps elements (Markers, Polyline, Bounds)
  // biome-ignore lint/correctness/useExhaustiveDependencies: validPoints tính từ points ở mỗi lần render nên chỉ cần theo dõi points
  useEffect(() => {
    const map = gmapInstanceRef.current
    if (mapEngine !== "google" || !map || !isGMapReady) return

    // Clear old markers
    for (const { marker } of gmapMarkersRef.current) marker.setMap(null)
    gmapMarkersRef.current = []

    // Clear old polyline
    if (gmapPolylineRef.current) {
      gmapPolylineRef.current.setMap(null)
      gmapPolylineRef.current = null
    }

    if (validPoints.length === 0) return

    const coords: google.maps.LatLngLiteral[] = []
    const bounds = new google.maps.LatLngBounds()

    validPoints.forEach((point, index) => {
      const pos: google.maps.LatLngLiteral = { lat: point.latitude, lng: point.longitude }
      coords.push(pos)
      bounds.extend(pos)

      const num = point.orderIndex != null ? point.orderIndex + 1 : index + 1
      const isSelected = selectedPointId != null && String(selectedPointId) === String(point.id)

      const marker = new google.maps.Marker({
        position: pos,
        map,
        title: point.name,
        icon: createNumberedSvgMarker(num, isSelected),
        zIndex: isSelected ? 100 : 10 + index,
      })

      marker.addListener("click", () => {
        onSelectRef.current?.(point)
        if (gmapInfoWindowRef.current) {
          gmapInfoWindowRef.current.setContent(createInfoWindowHtml(point, num))
          gmapInfoWindowRef.current.open(map, marker)
        }
      })

      // If already selected, open InfoWindow
      if (isSelected && gmapInfoWindowRef.current) {
        gmapInfoWindowRef.current.setContent(createInfoWindowHtml(point, num))
        gmapInfoWindowRef.current.open(map, marker)
      }

      gmapMarkersRef.current.push({ id: point.id, marker, point })
    })

    // Draw route polyline
    if (showRoute && coords.length > 1) {
      const polyline = new google.maps.Polyline({
        path: coords,
        geodesic: true,
        strokeColor: "#2563eb",
        strokeOpacity: 0.9,
        strokeWeight: 4,
        icons: [
          {
            icon: {
              path: google.maps.SymbolPath.FORWARD_CLOSED_ARROW,
              strokeColor: "#1d4ed8",
              fillColor: "#3b82f6",
              fillOpacity: 1,
              scale: 2.2,
            },
            offset: "50%",
            repeat: "120px",
          },
        ],
      })
      polyline.setMap(map)
      gmapPolylineRef.current = polyline
    }

    // Fit bounds or center
    if (coords.length === 1) {
      map.setCenter(coords[0])
      map.setZoom(15)
    } else if (coords.length > 1) {
      map.fitBounds(bounds, { top: 50, right: 50, bottom: 50, left: 50 })
    }
  }, [mapEngine, isGMapReady, points, showRoute, selectedPointId])

  // 4. Update Map Type (Satellite vs Roadmap) & Traffic for Google Maps
  useEffect(() => {
    const map = gmapInstanceRef.current
    if (mapEngine !== "google" || !map) return

    map.setMapTypeId(satelliteView ? google.maps.MapTypeId.HYBRID : google.maps.MapTypeId.ROADMAP)

    if (trafficView) {
      if (!gmapTrafficLayerRef.current) {
        gmapTrafficLayerRef.current = new google.maps.TrafficLayer()
      }
      gmapTrafficLayerRef.current.setMap(map)
    } else {
      if (gmapTrafficLayerRef.current) {
        gmapTrafficLayerRef.current.setMap(null)
      }
    }
  }, [mapEngine, satelliteView, trafficView])

  // 5. Leaflet fallback initialization & rendering
  // biome-ignore lint/correctness/useExhaustiveDependencies: validPoints tính từ points ở mỗi lần render nên chỉ cần theo dõi points
  useEffect(() => {
    if (mapEngine !== "leaflet" || !containerRef.current) return

    // Clean up Google Maps if it was initialized
    if (gmapInstanceRef.current) {
      for (const { marker } of gmapMarkersRef.current) marker.setMap(null)
      gmapMarkersRef.current = []
      if (gmapPolylineRef.current) gmapPolylineRef.current.setMap(null)
      gmapInstanceRef.current = null
    }

    if (!leafletInstanceRef.current) {
      const initialCenter: [number, number] =
        validPoints.length > 0 ? [validPoints[0].latitude, validPoints[0].longitude] : [16.0544, 108.2022]

      const map = L.map(containerRef.current, {
        center: initialCenter,
        zoom: 13,
        zoomControl: true,
      })

      // OpenStreetMap không cần khóa API nhưng bắt buộc ghi nguồn
      L.tileLayer("https://tile.openstreetmap.org/{z}/{x}/{y}.png", {
        maxZoom: 19,
        attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors',
      }).addTo(map)

      const layerGroup = L.layerGroup().addTo(map)
      leafletLayerGroupRef.current = layerGroup
      leafletInstanceRef.current = map
    }

    const map = leafletInstanceRef.current
    const layerGroup = leafletLayerGroupRef.current
    if (!map || !layerGroup) return

    layerGroup.clearLayers()

    if (validPoints.length === 0) return

    const latLngs: L.LatLngTuple[] = []

    validPoints.forEach((point, index) => {
      const latLng: L.LatLngTuple = [point.latitude, point.longitude]
      latLngs.push(latLng)

      const isSelected = selectedPointId != null && String(selectedPointId) === String(point.id)
      const num = point.orderIndex != null ? point.orderIndex + 1 : index + 1

      const markerHtml = `
        <div class="trip-map-marker ${isSelected ? "selected" : ""}" style="
          display: flex;
          align-items: center;
          justify-content: center;
          width: 32px;
          height: 32px;
          border-radius: 9999px;
          background: ${isSelected ? "#f59e0b" : "#2563eb"};
          color: white;
          font-weight: 800;
          font-size: 13px;
          box-shadow: 0 4px 12px rgba(0,0,0,0.3);
          border: 2.5px solid white;
          cursor: pointer;
          transition: transform 0.2s;
        ">
          ${num}
        </div>
      `

      const customIcon = L.divIcon({
        className: "custom-div-icon",
        html: markerHtml,
        iconSize: [32, 32],
        iconAnchor: [16, 16],
        popupAnchor: [0, -18],
      })

      const marker = L.marker(latLng, { icon: customIcon })
      marker.bindPopup(createInfoWindowHtml(point, num))
      marker.on("click", () => {
        onSelectRef.current?.(point)
      })

      marker.addTo(layerGroup)
    })

    if (showRoute && latLngs.length > 1) {
      const polyline = L.polyline(latLngs, {
        color: "#2563eb",
        weight: 3.5,
        opacity: 0.85,
        dashArray: "6, 8",
        lineCap: "round",
      })
      polyline.addTo(layerGroup)
    }

    if (latLngs.length === 1) {
      map.setView(latLngs[0], 14)
    } else if (latLngs.length > 1) {
      const bounds = L.latLngBounds(latLngs)
      map.fitBounds(bounds, { padding: [45, 45], maxZoom: 16 })
    }

    return () => {
      if (leafletInstanceRef.current) {
        leafletInstanceRef.current.remove()
        leafletInstanceRef.current = null
        leafletLayerGroupRef.current = null
      }
    }
  }, [mapEngine, points, showRoute, selectedPointId])

  // Center / Reset view handler
  const handleResetBounds = () => {
    if (mapEngine === "google" && gmapInstanceRef.current) {
      if (validPoints.length === 1) {
        gmapInstanceRef.current.setCenter({ lat: validPoints[0].latitude, lng: validPoints[0].longitude })
        gmapInstanceRef.current.setZoom(15)
      } else if (validPoints.length > 1) {
        const bounds = new google.maps.LatLngBounds()
        for (const p of validPoints) bounds.extend({ lat: p.latitude, lng: p.longitude })
        gmapInstanceRef.current.fitBounds(bounds, { top: 50, right: 50, bottom: 50, left: 50 })
      }
    } else if (mapEngine === "leaflet" && leafletInstanceRef.current && validPoints.length > 0) {
      const latLngs: L.LatLngTuple[] = validPoints.map((p) => [p.latitude, p.longitude])
      if (latLngs.length === 1) {
        leafletInstanceRef.current.setView(latLngs[0], 14)
      } else {
        leafletInstanceRef.current.fitBounds(L.latLngBounds(latLngs), { padding: [45, 45], maxZoom: 16 })
      }
    }
  }

  return (
    <div className={`relative overflow-hidden rounded-2xl border border-border shadow-sm group ${height} ${className}`}>
      {/* Map Canvas */}
      <div ref={containerRef} className="w-full h-full z-0" />

      {/* Floating Map Controls & Provider Badge */}
      <div className="absolute top-3 right-3 z-10 flex items-center gap-1.5 bg-background/90 backdrop-blur-md px-2 py-1 rounded-xl border border-border/80 shadow-md transition-opacity">
        {/* Provider Indicator & Switch */}
        <button
          type="button"
          onClick={() => setMapEngine((prev) => (prev === "google" ? "leaflet" : "google"))}
          title={
            mapEngine === "google"
              ? "Đang dùng Google Maps. Bấm để đổi sang Leaflet (OSM)"
              : "Đang dùng Leaflet (OSM). Bấm để đổi sang Google Maps"
          }
          className="flex items-center gap-1.5 text-xs font-semibold px-2 py-1 rounded-lg hover:bg-muted transition-colors cursor-pointer"
        >
          {mapEngine === "google" ? (
            <>
              <span className="flex h-2 w-2 rounded-full bg-emerald-500 animate-pulse" />
              <span className="text-[11px] font-bold text-foreground">Google Maps</span>
            </>
          ) : (
            <>
              <Compass className="h-3 w-3 text-primary" />
              <span className="text-[11px] font-medium text-muted-foreground">OpenStreetMap</span>
            </>
          )}
        </button>

        <div className="h-3.5 w-px bg-border/60" />

        {/* Satellite toggle (Google Maps only) */}
        {mapEngine === "google" && (
          <button
            type="button"
            onClick={() => setSatelliteView((prev) => !prev)}
            title={satelliteView ? "Chuyển sang bản đồ đường sá" : "Chuyển sang ảnh vệ tinh"}
            className={`p-1.5 rounded-lg text-xs font-medium transition-colors cursor-pointer ${
              satelliteView
                ? "bg-primary text-primary-foreground shadow-xs"
                : "text-muted-foreground hover:bg-muted hover:text-foreground"
            }`}
          >
            <Layers className="h-3.5 w-3.5" />
          </button>
        )}

        {/* Live Traffic toggle (Google Maps only) */}
        {mapEngine === "google" && (
          <button
            type="button"
            onClick={() => setTrafficView((prev) => !prev)}
            title={trafficView ? "Tắt thông tin tình trạng giao thông" : "Hiển thị mật độ giao thông thực tế"}
            className={`p-1.5 rounded-lg text-xs font-medium transition-colors cursor-pointer ${
              trafficView
                ? "bg-emerald-600 text-white shadow-xs"
                : "text-muted-foreground hover:bg-muted hover:text-foreground"
            }`}
          >
            <Car className="h-3.5 w-3.5" />
          </button>
        )}

        {/* Re-center / Reset Bounds button */}
        {validPoints.length > 0 && (
          <button
            type="button"
            onClick={handleResetBounds}
            title="Căn giữa toàn bộ điểm đến"
            className="p-1.5 rounded-lg text-muted-foreground hover:bg-muted hover:text-foreground transition-colors cursor-pointer"
          >
            <RotateCcw className="h-3.5 w-3.5" />
          </button>
        )}
      </div>

      {/* Loading overlay for Google Maps */}
      {isGMapLoading && (
        <div className="absolute inset-0 bg-background/50 backdrop-blur-xs flex items-center justify-center z-20 pointer-events-none">
          <div className="flex items-center gap-2 bg-background/90 px-3 py-1.5 rounded-full border border-border shadow-md text-xs font-medium text-foreground">
            <Loader2 className="h-4 w-4 animate-spin text-primary" />
            <span>Đang tải Google Maps...</span>
          </div>
        </div>
      )}

      {/* Empty state when no points have GPS coordinates */}
      {points.length === 0 && (
        <div className="absolute inset-0 bg-muted/60 backdrop-blur-xs flex flex-col items-center justify-center p-4 text-center z-10">
          <div className="p-3 rounded-full bg-primary/10 text-primary mb-2">
            <MapPin className="h-6 w-6" />
          </div>
          <p className="text-sm font-semibold text-foreground">Chưa có toạ độ địa điểm</p>
          <p className="text-xs text-muted-foreground mt-0.5">Các địa điểm trong ngày chưa có thông tin toạ độ GPS.</p>
        </div>
      )}
    </div>
  )
}
