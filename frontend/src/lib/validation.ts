// Client-side mirrors of backend validation limits
export const MIN_PASSWORD_LENGTH = 8
export const MAX_BLOG_PHOTOS = 10
export const PROMPT_MAX_LENGTH = 1000

export function isHttpsUrl(value: string): boolean {
  try {
    return new URL(value).protocol === "https:"
  } catch {
    return false
  }
}

/** Chấp nhận đường dẫn đối tượng MinIO hoặc liên kết HTTPS */
export function isMinioPathOrUrl(value: string): boolean {
  if (!value) return false
  if (value.startsWith("https://")) return true
  // MinIO object path (vd: users/USER0000001/avatar.jpg, posts/cover.jpg)
  return /^[a-zA-Z0-9_\-\.\/]+$/.test(value) && !value.includes("..")
}

/** Returns an error message for invalid blog photo URLs/paths, or null when valid. */
export function validatePhotoUrls(urls: string[]): string | null {
  if (urls.length > MAX_BLOG_PHOTOS) return `Tối đa ${MAX_BLOG_PHOTOS} hình ảnh`
  const bad = urls.find((u) => !isMinioPathOrUrl(u))
  return bad ? `Đường dẫn MinIO hoặc URL ảnh không hợp lệ: ${bad}` : null
}

/** avatarUrl must be valid MinIO path or https, or an empty string to clear it. */
export function validateAvatarUrl(url: string): string | null {
  return url === "" || isMinioPathOrUrl(url) ? null : "Ảnh đại diện phải là đường dẫn MinIO hoặc URL hợp lệ"
}
