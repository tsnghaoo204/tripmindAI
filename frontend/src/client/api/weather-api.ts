import { request } from "../client"
import type { TripWeather } from "../types"

export const weatherApi = {
  getTripWeather: async (tripId: string): Promise<TripWeather> => {
    return request<TripWeather>(`/api/trips/${tripId}/weather`)
  },
}
