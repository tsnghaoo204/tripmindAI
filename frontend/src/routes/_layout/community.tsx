import { blogApi } from "@/client/api/blog-api"
import { tripApi } from "@/client/api/trip-api"
import { getErrorMessage } from "@/client/errors"
import type { BlogPost } from "@/client/types"
import { CreatePostDialog } from "@/components/pages/community/CreatePostDialog"
import { ExtractKnowledgeModal } from "@/components/pages/community/ExtractKnowledgeModal"
import { PostCard } from "@/components/pages/community/PostCard"
import { flattenPosts, nextPageParam, updateCachedPosts } from "@/components/pages/community/blog-cache"
import { DuplicateTripModal } from "@/components/pages/trips/DuplicateTripModal"
import { Button } from "@/components/ui/button"
import { Card } from "@/components/ui/card"
import { ConfirmDialog } from "@/components/ui/confirm-dialog"
import { Input } from "@/components/ui/input"
import { useAuth } from "@/contexts/auth-context"
import { queryKeys } from "@/hooks/query-keys"
import { useInfiniteQuery, useMutation, useQuery, useQueryClient } from "@tanstack/react-query"
import { createFileRoute, useNavigate } from "@tanstack/react-router"
import { BookOpen, Compass, Loader2, MapPin, Plus, Search } from "lucide-react"
import { useState } from "react"
import { toast } from "sonner"

export const Route = createFileRoute("/_layout/community")({
  component: CommunityPage,
})

const PAGE_SIZE = 10

function CommunityPage() {
  const { user } = useAuth()
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const isAdmin = user?.role === "ADMIN"

  const [selectedDest, setSelectedDest] = useState<string>("ALL")
  const [searchInput, setSearchInput] = useState("")
  const [search, setSearch] = useState("")
  const [isCreateOpen, setIsCreateOpen] = useState(false)
  const [extractingPost, setExtractingPost] = useState<BlogPost | null>(null)
  const [deletingPost, setDeletingPost] = useState<BlogPost | null>(null)
  const [cloningPost, setCloningPost] = useState<BlogPost | null>(null)

  const cloneMutation = useMutation({
    mutationFn: ({ tripId, startDate, name }: { tripId: string; startDate: string; name?: string }) =>
      tripApi.duplicateTrip(tripId, { startDate, name }),
    onSuccess: (res) => {
      toast.success(`Đã sao chép ${res.activitiesCopied || 0} hoạt động sang chuyến đi mới`)
      setCloningPost(null)
      queryClient.invalidateQueries({ queryKey: ["trips"] })
      navigate({ to: "/trips/$tripId", params: { tripId: String(res.trip.id) } })
    },
    onError: (err) => toast.error(getErrorMessage(err, "Không thể sao chép lịch trình")),
  })

  const handleCloneTrip = (post: BlogPost) => {
    if (!user) {
      toast.error("Vui lòng đăng nhập để sao chép lịch trình")
      return
    }
    setCloningPost(post)
  }

  const filters = { destination: selectedDest === "ALL" ? undefined : selectedDest, search: search || undefined }

  const { data: destinations = [] } = useQuery({
    queryKey: queryKeys.blogDestinations,
    queryFn: blogApi.getDestinations,
  })

  const postsQuery = useInfiniteQuery({
    queryKey: queryKeys.blogPosts(filters),
    queryFn: ({ pageParam }) => blogApi.getPosts({ ...filters, page: pageParam, size: PAGE_SIZE }),
    initialPageParam: 0,
    getNextPageParam: nextPageParam,
  })
  const posts = flattenPosts(postsQuery.data)

  const upvoteMutation = useMutation({
    mutationFn: (post: BlogPost) => blogApi.togglePostUpvote(post.id),
    onSuccess: (updated, post) =>
      updateCachedPosts(queryClient, (p) =>
        p.id === post.id ? { ...p, upvoteCount: updated.upvoteCount, isUpvoted: updated.upvoted } : p,
      ),
    onError: (err) => toast.error(getErrorMessage(err, "Không thể thực hiện bình chọn")),
  })

  const deleteMutation = useMutation({
    mutationFn: (post: BlogPost) => blogApi.deletePost(post.id),
    onSuccess: (_res, post) => {
      setDeletingPost(null)
      updateCachedPosts(queryClient, (p) => (p.id === post.id ? null : p))
      queryClient.invalidateQueries({ queryKey: queryKeys.blogDestinations })
      toast.success("Đã xoá bài viết")
    },
    onError: (err) => toast.error(getErrorMessage(err, "Lỗi khi xoá bài viết")),
  })

  const openCreate = () => {
    if (!user) {
      toast.error("Vui lòng đăng nhập để viết bài")
      return
    }
    setIsCreateOpen(true)
  }

  const handleSearch = (e: React.FormEvent) => {
    e.preventDefault()
    setSearch(searchInput.trim())
  }

  return (
    <div className="container mx-auto max-w-7xl px-4 sm:px-6 py-8 space-y-8 animate-fade-in">
      {/* Matte Warm Journal Community Banner */}
      <section className="relative overflow-hidden rounded-3xl bg-gradient-to-br from-[#e0e8e3] via-[#efece4] to-[#e9e1d4] dark:from-[#1d2833] dark:via-[#133b42] dark:to-[#0d2c30] p-6 sm:p-10 shadow-xs border border-border">
        <div className="pointer-events-none absolute -right-24 -top-24 h-72 w-72 rounded-full bg-[#c9b492]/20 dark:bg-amber-400/15 blur-3xl" />
        <div className="relative z-10 flex flex-col md:flex-row md:items-center justify-between gap-6">
          <div className="space-y-2 max-w-2xl">
            <span className="inline-flex items-center gap-1.5 text-xs font-semibold uppercase tracking-wider text-primary">
              <BookOpen className="h-3.5 w-3.5" aria-hidden />
              Nhật ký cộng đồng
            </span>
            <h1 className="font-display text-3xl sm:text-4xl font-semibold tracking-tight text-foreground">
              Kinh nghiệm &amp; Lịch trình thực tế
            </h1>
            <p className="text-sm text-muted-foreground leading-relaxed">
              Tham khảo hành trình đã trải nghiệm thực tế và sao chép nhanh sang chuyến đi mới.
            </p>
          </div>

          <Button size="lg" onClick={openCreate} className="gap-2 font-bold shrink-0 self-start md:self-auto shadow-sm">
            <Plus className="h-4 w-4" /> Viết bài chia sẻ
          </Button>
        </div>
      </section>

      {/* Main Content + Destination Sidebar */}
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-8 items-start">
        {/* Feed Column */}
        <div className="lg:col-span-8 space-y-6">
          <form onSubmit={handleSearch} className="flex gap-2">
            <div className="relative flex-1">
              <Search className="pointer-events-none absolute left-3.5 top-1/2 -translate-y-1/2 h-4 w-4 text-muted-foreground" />
              <Input
                aria-label="Tìm kiếm bài viết"
                value={searchInput}
                onChange={(e) => setSearchInput(e.target.value)}
                placeholder="Tìm bài viết, quán ăn, điểm đến..."
                className="pl-10"
              />
            </div>
            <Button type="submit" variant="secondary" className="gap-1.5">
              Tìm
            </Button>
          </form>

          {/* Mobile Destination Filter */}
          <div className="flex lg:hidden items-center gap-2 overflow-x-auto pb-1 no-scrollbar text-xs">
            {["ALL", ...destinations].map((dest) => (
              <button
                type="button"
                key={dest}
                aria-pressed={selectedDest === dest}
                onClick={() => setSelectedDest(dest)}
                className={`px-3.5 py-1.5 rounded-full font-semibold transition-all whitespace-nowrap flex items-center gap-1 cursor-pointer ${
                  selectedDest === dest
                    ? "bg-primary text-primary-foreground shadow-xs"
                    : "bg-muted text-muted-foreground hover:text-foreground"
                }`}
              >
                {dest === "ALL" ? "Tất cả" : dest}
              </button>
            ))}
          </div>

          {postsQuery.isPending ? (
            <div className="py-20 flex flex-col items-center justify-center text-muted-foreground space-y-3">
              <Loader2 className="h-7 w-7 animate-spin text-primary" aria-hidden />
              <p className="text-sm">Đang tải bài viết...</p>
            </div>
          ) : postsQuery.isError ? (
            <Card className="p-12 text-center text-sm text-muted-foreground">
              {getErrorMessage(postsQuery.error, "Không thể tải danh sách bài viết")}
            </Card>
          ) : posts.length === 0 ? (
            <Card className="p-12 text-center space-y-3 border-dashed">
              <Compass className="h-9 w-9 text-muted-foreground mx-auto opacity-60" aria-hidden />
              <h3 className="font-bold text-base">Chưa có bài viết nào</h3>
              <Button size="sm" onClick={openCreate} className="gap-1.5 mt-2">
                <Plus className="h-3.5 w-3.5" /> Viết bài đầu tiên
              </Button>
            </Card>
          ) : (
            <div className="space-y-5">
              {posts.map((post) => (
                <PostCard
                  key={post.id}
                  post={post}
                  canInteract={!!user}
                  canDelete={user?.id === post.user.id || isAdmin}
                  isAdmin={isAdmin}
                  upvoting={upvoteMutation.isPending && upvoteMutation.variables?.id === post.id}
                  onUpvote={(p) => upvoteMutation.mutate(p)}
                  onDelete={(p) => setDeletingPost(p)}
                  onExtract={setExtractingPost}
                  onCloneTrip={handleCloneTrip}
                />
              ))}

              {postsQuery.hasNextPage && (
                <div className="text-center pt-2">
                  <Button
                    variant="outline"
                    onClick={() => postsQuery.fetchNextPage()}
                    disabled={postsQuery.isFetchingNextPage}
                    className="gap-2 text-xs"
                  >
                    {postsQuery.isFetchingNextPage && <Loader2 className="h-3.5 w-3.5 animate-spin" aria-hidden />}
                    Xem thêm bài viết
                  </Button>
                </div>
              )}
            </div>
          )}
        </div>

        {/* Sticky Sidebar on Desktop */}
        <aside className="hidden lg:block lg:col-span-4 space-y-5 sticky top-20">
          <Card className="p-5 space-y-4">
            <div className="flex items-center justify-between border-b border-border/70 pb-3">
              <h2 className="font-bold text-sm text-foreground flex items-center gap-2">
                <MapPin className="h-4 w-4 text-primary" /> Lọc theo điểm đến
              </h2>
              <span className="text-xs text-muted-foreground tabular-nums">{destinations.length} điểm</span>
            </div>
            <div className="flex flex-wrap gap-1.5">
              {["ALL", ...destinations].map((dest) => (
                <button
                  type="button"
                  key={dest}
                  aria-pressed={selectedDest === dest}
                  onClick={() => setSelectedDest(dest)}
                  className={`px-3 py-1.5 rounded-xl text-xs font-semibold transition-all cursor-pointer border ${
                    selectedDest === dest
                      ? "bg-primary text-primary-foreground border-primary shadow-xs"
                      : "bg-muted/50 border-border/60 text-muted-foreground hover:text-foreground hover:bg-muted"
                  }`}
                >
                  {dest === "ALL" ? "Tất cả điểm đến" : dest}
                </button>
              ))}
            </div>
          </Card>

          <Card className="p-5 space-y-2.5 bg-accent/40 border-primary/20">
            <h3 className="font-bold text-sm text-foreground">Chia sẻ hành trình</h3>
            <p className="text-xs text-muted-foreground leading-relaxed">
              Mỗi bài viết gắn chuyến đi đều hỗ trợ sao chép trực tiếp lịch trình sang kế hoạch mới.
            </p>
            <Button size="sm" variant="outline" onClick={openCreate} className="w-full mt-1">
              <Plus className="h-3.5 w-3.5" /> Đăng bài mới
            </Button>
          </Card>
        </aside>
      </div>

      <CreatePostDialog
        isOpen={isCreateOpen}
        onClose={() => setIsCreateOpen(false)}
        onCreated={() => queryClient.invalidateQueries({ queryKey: ["blog"] })}
      />

      <DuplicateTripModal
        open={cloningPost != null}
        onOpenChange={(open) => !open && setCloningPost(null)}
        defaultDate={new Date(Date.now() + 7 * 86400000).toISOString().split("T")[0]}
        isLoading={cloneMutation.isPending}
        onDuplicate={(startDate) => {
          if (cloningPost?.tripId) {
            cloneMutation.mutate({
              tripId: cloningPost.tripId,
              startDate,
              name: `Lịch trình ${cloningPost.destinationName} (${cloningPost.user.name})`,
            })
          }
        }}
      />

      {extractingPost && (
        <ExtractKnowledgeModal
          post={extractingPost}
          isOpen
          onClose={() => setExtractingPost(null)}
          onSuccess={(convertedId) => {
            const id = extractingPost.id
            queryClient.invalidateQueries({ queryKey: ["admin", "knowledge"] })
            updateCachedPosts(queryClient, (p) =>
              p.id === id ? { ...p, isConvertedToKnowledge: true, convertedKnowledgeId: convertedId } : p,
            )
          }}
        />
      )}

      <ConfirmDialog
        open={deletingPost !== null}
        onOpenChange={(open) => !open && setDeletingPost(null)}
        title="Xoá bài viết"
        description="Bạn có chắc chắn muốn xoá bài viết này không? Hành động này không thể hoàn tác."
        confirmText="Xoá bài viết"
        variant="destructive"
        isLoading={deleteMutation.isPending}
        onConfirm={() => {
          if (deletingPost) deleteMutation.mutate(deletingPost)
        }}
      />
    </div>
  )
}
