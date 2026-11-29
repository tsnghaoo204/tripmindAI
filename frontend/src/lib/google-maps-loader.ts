import { APP_CONFIG } from "@/config/app.config"

let googleMapsPromise: Promise<typeof google.maps> | null = null

/**
 * Dynamically loads Google Maps JavaScript SDK using the provided or configured API key.
 * Resolves with the google.maps namespace.
 * Caches the loading promise to prevent duplicate script tags.
 */
export function loadGoogleMaps(apiKey?: string): Promise<typeof google.maps> {
  const key = apiKey || APP_CONFIG.googleMapsApiKey

  if (typeof window === "undefined") {
    return Promise.reject(new Error("Google Maps cannot be loaded in a server environment"))
  }

  // Already loaded
  if (window.google?.maps) {
    return Promise.resolve(window.google.maps)
  }

  // Re-use ongoing loading promise
  if (googleMapsPromise) {
    return googleMapsPromise
  }

  if (!key) {
    return Promise.reject(new Error("Google Maps API Key is missing"))
  }

  googleMapsPromise = new Promise((resolve, reject) => {
    // Check if script tag already exists in document
    const existingScript = document.querySelector('script[src*="maps.googleapis.com/maps/api/js"]')
    if (existingScript) {
      if (window.google?.maps) {
        resolve(window.google.maps)
        return
      }
      existingScript.addEventListener("load", () => {
        if (window.google?.maps) {
          resolve(window.google.maps)
        } else {
          reject(new Error("Google Maps SDK failed to initialize"))
        }
      })
      existingScript.addEventListener("error", (e) => reject(e))
      return
    }

    const script = document.createElement("script")
    script.type = "text/javascript"
    script.src = `https://maps.googleapis.com/maps/api/js?key=${encodeURIComponent(
      key,
    )}&libraries=places,geometry&language=vi`
    script.async = true
    script.defer = true

    const timeoutId = window.setTimeout(() => {
      reject(new Error("Timeout loading Google Maps SDK"))
    }, 12000)

    script.onload = () => {
      window.clearTimeout(timeoutId)
      if (window.google?.maps) {
        resolve(window.google.maps)
      } else {
        reject(new Error("Google Maps SDK loaded but google.maps namespace is missing"))
      }
    }

    script.onerror = (err) => {
      window.clearTimeout(timeoutId)
      googleMapsPromise = null // allow retry on network change
      reject(new Error(`Failed to load Google Maps script: ${err}`))
    }

    document.head.appendChild(script)
  })

  return googleMapsPromise
}

export function isGoogleMapsLoaded(): boolean {
  return typeof window !== "undefined" && Boolean(window.google?.maps)
}
