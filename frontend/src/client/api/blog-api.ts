import { request } from "../client"
import type {
  BlogComment,
  BlogPost,
  BlogPostRequest,
  DestinationKnowledge,
  ExtractedKnowledge,
  KnowledgeRequest,
  PageResponse,
} from "../types"

export type { PageResponse }

export interface UpvoteResult {
  upvoteCount: number
  upvoted: boolean
}

export const blogApi = {
  getPosts: (params?: { destination?: string; search?: string; page?: number; size?: number }) => {
    const q = new URLSearchParams()
    if (params?.destination) q.set("destination", params.destination)
    if (params?.search) q.set("search", params.search)
    if (params?.page !== undefined) q.set("page", String(params.page))
    if (params?.size !== undefined) q.set("size", String(params.size))
    return request<PageResponse<BlogPost>>(`/api/blog/posts?${q.toString()}`)
  },

  getPostDetail: (id: string) => request<BlogPost>(`/api/blog/posts/${id}`),

  getDestinations: () => request<string[]>("/api/blog/posts/destinations"),

  createPost: (data: BlogPostRequest) => request<BlogPost>("/api/blog/posts", { method: "POST", data }),

  deletePost: (id: string) => request<void>(`/api/blog/posts/${id}`, { method: "DELETE" }),

  togglePostUpvote: (id: string) => request<UpvoteResult>(`/api/blog/posts/${id}/upvote`, { method: "POST" }),

  getComments: (postId: string) => request<BlogComment[]>(`/api/blog/posts/${postId}/comments`),

  addComment: (postId: string, content: string, parentId?: string) =>
    request<BlogComment>(`/api/blog/posts/${postId}/comments`, {
      method: "POST",
      data: parentId ? { content, parentId } : { content },
    }),

  deleteComment: (commentId: string) => request<void>(`/api/blog/comments/${commentId}`, { method: "DELETE" }),

  toggleCommentUpvote: (commentId: string) =>
    request<UpvoteResult>(`/api/blog/comments/${commentId}/upvote`, { method: "POST" }),

  extractKnowledge: (postId: string) =>
    request<ExtractedKnowledge[]>(`/api/admin/blog/posts/${postId}/extract-knowledge`, { method: "POST" }),

  convertToKnowledge: (postId: string, items: KnowledgeRequest[]) =>
    request<DestinationKnowledge[]>(`/api/admin/blog/posts/${postId}/convert-to-knowledge`, {
      method: "POST",
      data: { items },
    }),

  generateTripRecap: (tripId: string) =>
    request<import("../types").TripRecapResponse>(`/api/blog/trips/${tripId}/recap`, { method: "POST" }),
}
