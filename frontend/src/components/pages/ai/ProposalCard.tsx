import { Button } from "@/components/ui/button"
import { Card, CardContent } from "@/components/ui/card"
import { formatCurrency } from "@/lib/utils"
import { CheckCircle2, Clock, TrendingDown, TrendingUp, XCircle } from "lucide-react"
import type { ChatProposal } from "./chat-state"

const STATUS_LABEL: Record<ChatProposal["status"], string> = {
  PENDING: "Chờ xác nhận",
  APPLIED: "Đã áp dụng",
  REJECTED: "Đã từ chối",
  EXPIRED: "Đã hết hạn",
  REVERTED: "Đã hoàn tác",
}

interface ProposalCardProps {
  proposal: ChatProposal
  busy: boolean
  onApply: (proposalId: string) => void
  onReject: (proposalId: string) => void
}

export function ProposalCard({ proposal, busy, onApply, onReject }: ProposalCardProps) {
  const { estimatedCostDelta: cost, travelTimeDelta: travel } = proposal
  return (
    <Card className="border-border/80 shadow-xs bg-card rounded-2xl overflow-hidden card-hover-effect">
      <div className="bg-primary/5 px-3.5 py-2 text-xs font-semibold text-primary flex items-center justify-between gap-2 border-b border-primary/10">
        <span className="flex items-center gap-1.5">
          <Clock className="h-3.5 w-3.5" /> Đề xuất cập nhật
        </span>
        <div className="flex items-center gap-1.5">
          <span className="text-[10px] font-medium px-2 py-0.5 rounded-full bg-background text-muted-foreground border border-border/60">
            {proposal.changeCount} thay đổi
          </span>
          {proposal.status !== "PENDING" && (
            <span className="text-[10px] font-semibold px-2 py-0.5 rounded-full bg-muted text-foreground">
              {STATUS_LABEL[proposal.status]}
            </span>
          )}
        </div>
      </div>
      <CardContent className="p-3.5 space-y-2.5 text-xs">
        <p className="font-semibold text-foreground leading-snug">{proposal.summary}</p>

        <div className="flex items-center gap-3 text-[11px] text-muted-foreground">
          {cost != null && (
            <div className="flex items-center gap-1 font-medium">
              {cost >= 0 ? (
                <TrendingUp className="h-3.5 w-3.5 text-rose-500" aria-hidden />
              ) : (
                <TrendingDown className="h-3.5 w-3.5 text-emerald-500" aria-hidden />
              )}
              <span>
                {cost >= 0 ? "+" : ""}
                {formatCurrency(cost)}
              </span>
            </div>
          )}
          {travel != null && travel !== 0 && (
            <div className="flex items-center gap-1 font-medium">
              <Clock className="h-3.5 w-3.5 text-primary" aria-hidden />
              <span>
                {travel > 0 ? "+" : ""}
                {travel} phút di chuyển
              </span>
            </div>
          )}
        </div>

        {proposal.status === "PENDING" && (
          <div className="flex gap-2 pt-2 border-t border-border/50">
            <Button
              size="sm"
              disabled={busy}
              className="flex-1 h-8 text-xs gap-1.5 bg-primary hover:bg-primary/90 text-primary-foreground font-semibold rounded-xl cursor-pointer shadow-xs"
              onClick={() => onApply(proposal.proposalId)}
            >
              <CheckCircle2 className="h-3.5 w-3.5" /> Áp dụng
            </Button>
            <Button
              size="sm"
              variant="outline"
              disabled={busy}
              className="h-8 text-xs gap-1.5 text-muted-foreground hover:text-destructive hover:bg-destructive/10 rounded-xl cursor-pointer"
              onClick={() => onReject(proposal.proposalId)}
            >
              <XCircle className="h-3.5 w-3.5" /> Từ chối
            </Button>
          </div>
        )}
      </CardContent>
    </Card>
  )
}
