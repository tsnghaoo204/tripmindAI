import { request } from "../client"

export interface FileUploadResult {
  path: string
  url: string
  filename: string
  size: number
  contentType: string
}

export const fileApi = {
  /**
   * Tải tệp hình ảnh lên MinIO object storage và nhận về MinIO path
   */
  upload: (file: File, folder = "uploads"): Promise<FileUploadResult> => {
    const formData = new FormData()
    formData.append("file", file)
    formData.append("folder", folder)
    return request<FileUploadResult>("/api/files/upload", {
      method: "POST",
      data: formData,
      headers: {
        "Content-Type": "multipart/form-data",
      },
    })
  },
}
