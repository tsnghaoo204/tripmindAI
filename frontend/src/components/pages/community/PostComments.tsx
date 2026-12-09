import { blogApi } from "@/client/api/blog-api"
import { getErrorMessage } from "@/client/errors"
import type { BlogComment } from "@/client/types"
import { Button } from "@/components/ui/button"
import { ConfirmDialog } from "@/components/ui/confirm-dialog"
import { Input } from "@/components/ui/input"
import { useAuth } from "@/contexts/auth-context"
import { queryKeys } from "@/hooks/query-keys"
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query"
import { CornerDownRight, Heart, Loader2, MessageSquare, Reply, Send, Trash2, X } from "lucide-react"
import { useMemo, useState } from "react"
import { toast } from "sonner"
import { formatTimeAgo, updateCachedPosts } from "./blog-cache"

interface PostCommentsProps {
  postId: string
  canInteract: boolean
}

/** Bình luận gốc đang được trả lời; trả lời vào một câu trả lời cũng gắn về bình luận gốc (một cấp). */
interface ReplyTarget {
  rootId: string
  name: string
}

export function PostComments({ postId, canInteract }: PostCommentsProps) {
  const queryClient = useQueryClient()
  const key = queryKeys.blogComments(postId)
  const { user } = useAuth()
  const isAdmin = user?.role === "ADMIN"
  const [text, setText] = useState("")
  const [replyTo, setReplyTo] = useState<ReplyTarget | null>(null)
  const [replyText, setReplyText] = useState("")
  const [deleting, setDeleting] = useState<BlogComment | null>(null)

  const {
    data: comments = [],
    isLoading,
    isError,
    error,
  } = useQuery({
    queryKey: key,
    queryFn: () => blogApi.getComments(postId),
  })

  const { roots, repliesByRoot } = useMemo(() => {
    const ids = new Set(comments.map((c) => c.id))
    const byRoot = new Map<string, BlogComment[]>()
    const top: BlogComment[] = []
    for (const c of comments) {
      // Trả lời mồ côi (gốc không còn trong danh sách) vẫn hiện như bình luận gốc
      if (c.parentId && ids.has(c.parentId)) {
        const list = byRoot.get(c.parentId) ?? []
        list.push(c)
        byRoot.set(c.parentId, list)
      } else {
        top.push(c)
      }
    }
    return { roots: top, repliesByRoot: byRoot }
  }, [comments])

  const addMutation = useMutation({
    mutationFn: ({ content, parentId }: { content: string; parentId?: string }) =>
      blogApi.addComment(postId, content, parentId),
    onSuccess: (created, vars) => {
      if (vars.parentId) {
        setReplyText("")
        setReplyTo(null)
      } else {
        setText("")
      }
      queryClient.setQueryData<BlogComment[]>(key, (prev) => [...(prev ?? []), created])
      updateCachedPosts(queryClient, (p) => (p.id === postId ? { ...p, commentCount: p.commentCount + 1 } : p))
      toast.success(vars.parentId ? "Đã gửi trả lời" : "Đã gửi bình luận")
    },
    onError: (err) => toast.error(getErrorMessage(err, "Không thể gửi bình luận")),
  })

  const deleteMutation = useMutation({
    mutationFn: (comment: BlogComment) => blogApi.deleteComment(comment.id),
    onSuccess: (_, comment) => {
      // Xóa bình luận gốc thì các trả lời bị xóa theo ở backend
      const removed = new Set([comment.id, ...(repliesByRoot.get(comment.id) ?? []).map((r) => r.id)])
      queryClient.setQueryData<BlogComment[]>(key, (prev) => prev?.filter((c) => !removed.has(c.id)))
      updateCachedPosts(queryClient, (p) =>
        p.id === postId ? { ...p, commentCount: Math.max(0, p.commentCount - removed.size) } : p,
      )
      if (replyTo && removed.has(replyTo.rootId)) setReplyTo(null)
      setDeleting(null)
      toast.success("Đã xóa bình luận")
    },
    onError: (err) => toast.error(getErrorMessage(err, "Không thể xóa bình luận")),
  })

  const upvoteMutation = useMutation({
    mutationFn: (commentId: string) => blogApi.toggleCommentUpvote(commentId),
    onSuccess: (updated, commentId) =>
      queryClient.setQueryData<BlogComment[]>(key, (prev) =>
        prev?.map((c) =>
          c.id === commentId ? { ...c, upvoteCount: updated.upvoteCount, isUpvoted: updated.upvoted } : c,
        ),
      ),
    onError: (err) => toast.error(getErrorMessage(err, "Không thể bình chọn bình luận")),
  })

  const requireLogin = (message: string) => {
    if (canInteract) return true
    toast.error(message)
    return false
  }

  const submit = () => {
    if (!requireLogin("Vui lòng đăng nhập để bình luận!")) return
    const content = text.trim()
    if (content && !addMutation.isPending) addMutation.mutate({ content })
  }

  const submitReply = () => {
    if (!replyTo || !requireLogin("Vui lòng đăng nhập để trả lời!")) return
    const content = replyText.trim()
    if (content && !addMutation.isPending) addMutation.mutate({ content, parentId: replyTo.rootId })
  }

  const startReply = (rootId: string, name: string) => {
    if (!requireLogin("Vui lòng đăng nhập để trả lời!")) return
    setReplyTo({ rootId, name })
    setReplyText("")
  }

  const renderComment = (comment: BlogComment, rootId: string, isReply: boolean) => {
    const canDelete = user != null && (user.id === comment.user.id || isAdmin)
    return (
      <div
        className={`p-3 rounded-xl border text-xs space-y-1.5 ${
          isReply ? "bg-muted/40 border-border/60" : "bg-background border-border/80"
        }`}
      >
        <div className="flex items-center justify-between gap-2">
          <div className="flex items-center gap-1.5 min-w-0">
            {isReply && <CornerDownRight className="h-3 w-3 text-muted-foreground shrink-0" aria-hidden />}
            <span className="font-bold text-foreground truncate">{comment.user.name}</span>
            <span className="text-[10px] text-muted-foreground shrink-0">
              &bull; {formatTimeAgo(comment.createdAt)}
            </span>
          </div>
          <div className="flex items-center gap-0.5 shrink-0">
            <Button
              variant="ghost"
              size="sm"
              aria-pressed={comment.isUpvoted}
              aria-label={`Thích bình luận của ${comment.user.name}`}
              disabled={upvoteMutation.isPending}
              onClick={() =>
                requireLogin("Vui lòng đăng nhập để thích bình luận!") && upvoteMutation.mutate(comment.id)
              }
              className={`h-6 px-1.5 text-[11px] gap-1 ${
                comment.isUpvoted ? "text-rose-500 font-semibold" : "text-muted-foreground hover:text-rose-500"
              }`}
            >
              <Heart className={`h-3 w-3 ${comment.isUpvoted ? "fill-current" : ""}`} />
              <span>{comment.upvoteCount}</span>
            </Button>
            <Button
              variant="ghost"
              size="sm"
              aria-label={`Trả lời bình luận của ${comment.user.name}`}
              onClick={() => startReply(rootId, comment.user.name)}
              className="h-6 px-1.5 text-[11px] gap-1 text-muted-foreground hover:text-primary"
            >
              <Reply className="h-3 w-3" />
              <span className="hidden sm:inline">Trả lời</span>
            </Button>
            {canDelete && (
              <Button
                variant="ghost"
                size="icon"
                aria-label={`Xóa bình luận của ${comment.user.name}`}
                title="Xóa bình luận"
                onClick={() => setDeleting(comment)}
                className="h-6 w-6 text-muted-foreground hover:text-rose-500"
              >
                <Trash2 className="h-3 w-3" />
              </Button>
            )}
          </div>
        </div>
        <p className="text-muted-foreground leading-relaxed whitespace-pre-line text-xs break-words">
          {comment.content}
        </p>
      </div>
    )
  }

  const deletingReplies = deleting ? (repliesByRoot.get(deleting.id)?.length ?? 0) : 0

  return (
    <div className="pt-4 border-t space-y-3 bg-muted/20 -mx-5 -mb-5 sm:-mx-6 sm:-mb-6 p-4 sm:p-5 rounded-b-xl">
      <h4 className="text-xs font-bold text-foreground flex items-center gap-1.5">
        <MessageSquare className="h-3.5 w-3.5 text-primary" aria-hidden />
        <span>Thảo luận cộng đồng ({comments.length})</span>
      </h4>

      <form
        className="flex gap-2"
        onSubmit={(e) => {
          e.preventDefault()
          submit()
        }}
      >
        <Input
          aria-label="Nội dung bình luận"
          placeholder="Viết cảm nghĩ hoặc chia sẻ thêm mẹo của bạn..."
          value={text}
          maxLength={2000}
          onChange={(e) => setText(e.target.value)}
          className="h-8.5 text-xs bg-background"
        />
        <Button
          type="submit"
          size="sm"
          disabled={!text.trim() || addMutation.isPending}
          className="h-8.5 gap-1 text-xs font-semibold shrink-0"
        >
          <Send className="h-3 w-3" /> Gửi
        </Button>
      </form>

      {isLoading ? (
        <div className="py-4 text-center text-xs text-muted-foreground flex items-center justify-center gap-2">
          <Loader2 className="h-3.5 w-3.5 animate-spin text-primary" aria-hidden />
          <span>Đang tải bình luận...</span>
        </div>
      ) : isError ? (
        <p className="text-xs text-muted-foreground text-center py-2">
          {getErrorMessage(error, "Không thể tải bình luận")}
        </p>
      ) : comments.length === 0 ? (
        <p className="text-xs text-muted-foreground text-center py-2 italic">
          Chưa có bình luận nào. Hãy bắt đầu cuộc trò chuyện!
        </p>
      ) : (
        <ul className="space-y-2.5 pt-1">
          {roots.map((root) => {
            const replies = repliesByRoot.get(root.id) ?? []
            const replying = replyTo?.rootId === root.id
            return (
              <li key={root.id} className="space-y-2">
                {renderComment(root, root.id, false)}
                {(replies.length > 0 || replying) && (
                  <ul className="ml-4 sm:ml-6 pl-3 border-l-2 border-border/70 space-y-2">
                    {replies.map((reply) => (
                      <li key={reply.id}>{renderComment(reply, root.id, true)}</li>
                    ))}
                    {replying && (
                      <li>
                        <form
                          className="flex gap-2"
                          onSubmit={(e) => {
                            e.preventDefault()
                            submitReply()
                          }}
                        >
                          <Input
                            autoFocus
                            aria-label={`Trả lời ${replyTo.name}`}
                            placeholder={`Trả lời ${replyTo.name}...`}
                            value={replyText}
                            maxLength={2000}
                            onChange={(e) => setReplyText(e.target.value)}
                            onKeyDown={(e) => e.key === "Escape" && setReplyTo(null)}
                            className="h-8 text-xs bg-background"
                          />
                          <Button
                            type="submit"
                            size="sm"
                            disabled={!replyText.trim() || addMutation.isPending}
                            className="h-8 gap-1 text-xs font-semibold shrink-0"
                          >
                            <Send className="h-3 w-3" /> Gửi
                          </Button>
                          <Button
                            type="button"
                            variant="ghost"
                            size="icon"
                            aria-label="Hủy trả lời"
                            onClick={() => setReplyTo(null)}
                            className="h-8 w-8 shrink-0 text-muted-foreground"
                          >
                            <X className="h-3.5 w-3.5" />
                          </Button>
                        </form>
                      </li>
                    )}
                  </ul>
                )}
              </li>
            )
          })}
        </ul>
      )}

      <ConfirmDialog
        open={deleting != null}
        onOpenChange={(open) => !open && setDeleting(null)}
        title="Xóa bình luận?"
        description={
          deletingReplies > 0
            ? `Bình luận này và ${deletingReplies} câu trả lời bên dưới sẽ bị xóa vĩnh viễn.`
            : "Bình luận sẽ bị xóa vĩnh viễn."
        }
        confirmText="Xóa"
        variant="destructive"
        isLoading={deleteMutation.isPending}
        onConfirm={() => deleting && deleteMutation.mutate(deleting)}
      />
    </div>
  )
}
