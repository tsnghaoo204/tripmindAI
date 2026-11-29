import { budgetApi } from "@/client/api/budget-api"
import { getErrorMessage } from "@/client/errors"
import type { DailyAllowance, ExpenseCategory } from "@/client/types"
import { Badge } from "@/components/ui/badge"
import { Button } from "@/components/ui/button"
import { Card } from "@/components/ui/card"
import { queryKeys } from "@/hooks/query-keys"
import { formatCurrency } from "@/lib/utils"
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query"
import { AlertTriangle, Calendar, DollarSign, PieChart, Receipt, ShieldCheck, Trash2, TrendingUp, Wallet } from "lucide-react"
import { toast } from "sonner"
import { ExpenseForm } from "./ExpenseForm"
import { EXPENSE_CATEGORIES, categoryLabel } from "./budget-categories"

interface BudgetViewProps {
  tripId: string
}

function DailyAllowanceCard({ daily, currency }: { daily: DailyAllowance; currency: string }) {
  const isToday = daily.mode === "TODAY"
  const amount = isToday ? (daily.todayLeft ?? daily.allowance) : daily.allowance
  return (
    <Card className="bg-gradient-to-r from-[#dee7e2] via-[#ebe7dd] to-[#e7dfd2] dark:from-teal-700/15 dark:via-emerald-600/10 dark:to-amber-500/10 border-border p-5">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div className="space-y-1">
          <div className="flex items-center gap-2">
            <Wallet className="h-4 w-4 text-primary" aria-hidden />
            <h4 className="font-bold text-sm text-foreground">
              {isToday ? "Ngân sách khả dụng hôm nay" : "Định mức chi tiêu mỗi ngày"}
            </h4>
          </div>
          <p className="text-xs text-muted-foreground">
            Tính theo múi giờ địa phương &bull; Còn {daily.remainingDays} ngày
            {daily.status === "OVER" && daily.overBy ? ` • Vượt ${formatCurrency(daily.overBy, currency)}` : ""}
          </p>
        </div>
        <div className="sm:text-right">
          <span
            className={`text-2xl font-extrabold tabular-nums ${daily.status === "OVER" ? "text-destructive" : "text-primary"}`}
          >
            {formatCurrency(amount, currency)}
          </span>
          {isToday && (
            <div className="text-xs text-muted-foreground tabular-nums mt-0.5">
              Hạn mức ngày: {formatCurrency(daily.allowance, currency)} &bull; Đã chi hôm nay:{" "}
              {formatCurrency(daily.spentToday ?? 0, currency)}
            </div>
          )}
        </div>
      </div>
    </Card>
  )
}

export function BudgetView({ tripId }: BudgetViewProps) {
  const queryClient = useQueryClient()
  const summaryQuery = useQuery({
    queryKey: queryKeys.budget(tripId),
    queryFn: () => budgetApi.getBudgetSummary(tripId),
  })
  const expensesQuery = useQuery({
    queryKey: queryKeys.expenses(tripId),
    queryFn: () => budgetApi.getExpenses(tripId),
  })

  const refresh = () => {
    queryClient.invalidateQueries({ queryKey: queryKeys.budget(tripId) })
    queryClient.invalidateQueries({ queryKey: queryKeys.expenses(tripId) })
  }

  const deleteMutation = useMutation({
    mutationFn: (expenseId: string) => budgetApi.deleteExpense(expenseId),
    onSuccess: () => {
      toast.success("Đã xoá khoản chi")
      refresh()
    },
    onError: (err) => toast.error(getErrorMessage(err, "Lỗi khi xoá khoản chi")),
  })

  if (summaryQuery.isPending) {
    return <div className="py-12 text-center text-xs text-muted-foreground">Đang tải ngân sách...</div>
  }
  if (summaryQuery.isError) {
    return (
      <div className="py-12 text-center text-xs text-muted-foreground">
        {getErrorMessage(summaryQuery.error, "Không thể tải thông tin ngân sách")}
      </div>
    )
  }

  const summary = summaryQuery.data
  const expenses = expensesQuery.data ?? []
  const currency = summary.currency

  const budgetTarget = summary.budget ?? 0
  const spentPct = budgetTarget > 0 ? Math.min(100, Math.round((summary.actualTotal / budgetTarget) * 100)) : 0
  const estPct = budgetTarget > 0 ? Math.min(100, Math.round((summary.estimatedTotal / budgetTarget) * 100)) : 0

  const byCategory = EXPENSE_CATEGORIES.map((c) => {
    const sum = expenses
      .filter((e) => e.category === c.id)
      .reduce((acc, e) => acc + (e.amount || 0), 0)
    return { id: c.id as ExpenseCategory, label: c.label, total: sum }
  }).filter((row) => row.total > 0)

  const maxCatTotal = Math.max(1, ...byCategory.map((r) => r.total))

  return (
    <div className="space-y-6">
      {/* 4 KPI Cards */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <Card className="p-4.5 space-y-2 border-t-2 border-t-primary">
          <div className="flex items-center justify-between text-xs text-muted-foreground">
            <span>Tổng ngân sách</span>
            <Wallet className="h-4 w-4 text-primary" />
          </div>
          <div className="text-2xl font-extrabold tabular-nums text-foreground">
            {formatCurrency(summary.budget, currency)}
          </div>
          <div className="text-[11px] text-muted-foreground">Mục tiêu đề ra</div>
        </Card>

        <Card className="p-4.5 space-y-2 border-t-2 border-t-amber-500">
          <div className="flex items-center justify-between text-xs text-muted-foreground">
            <span>Ước tính lịch trình</span>
            <TrendingUp className="h-4 w-4 text-amber-500" />
          </div>
          <div className="text-2xl font-extrabold tabular-nums text-foreground">
            {formatCurrency(summary.estimatedTotal, currency)}
          </div>
          <div className="text-[11px] text-muted-foreground">Tổng dự toán các hoạt động</div>
        </Card>

        <Card className="p-4.5 space-y-2 border-t-2 border-t-rose-500">
          <div className="flex items-center justify-between text-xs text-muted-foreground">
            <span>Thực tế đã chi</span>
            <Receipt className="h-4 w-4 text-rose-500" />
          </div>
          <div className="text-2xl font-extrabold tabular-nums text-rose-600 dark:text-rose-400">
            {formatCurrency(summary.actualTotal, currency)}
          </div>
          <div className="text-[11px] text-muted-foreground">{expenses.length} giao dịch ghi nhận</div>
        </Card>

        <Card className="p-4.5 space-y-2 border-t-2 border-t-emerald-500">
          <div className="flex items-center justify-between text-xs text-muted-foreground">
            <span>Cân đối còn lại</span>
            <ShieldCheck className="h-4 w-4 text-emerald-500" />
          </div>
          <div
            className={`text-2xl font-extrabold tabular-nums ${
              summary.remaining != null && summary.remaining < 0 ? "text-destructive" : "text-emerald-600 dark:text-emerald-400"
            }`}
          >
            {formatCurrency(summary.remaining, currency)}
          </div>
          <div className="text-[11px]">
            {summary.warningLevel === "OVER" && (
              <span className="text-destructive font-semibold inline-flex items-center gap-1">
                <AlertTriangle className="h-3 w-3" aria-hidden /> Đã vượt ngân sách
              </span>
            )}
            {summary.warningLevel === "NEAR_LIMIT" && (
              <span className="text-amber-600 dark:text-amber-400 font-semibold inline-flex items-center gap-1">
                <AlertTriangle className="h-3 w-3" aria-hidden /> Sắp chạm ngưỡng
              </span>
            )}
            {summary.warningLevel === "NONE" && <span className="text-muted-foreground">Trong ngưỡng an toàn</span>}
          </div>
        </Card>
      </div>

      {/* Budget Visualization + Category Breakdown */}
      {(budgetTarget > 0 || byCategory.length > 0) && (
        <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">
          {budgetTarget > 0 && (
            <Card className="p-5 space-y-4">
              <div className="flex items-center justify-between">
                <h4 className="font-bold text-sm">Mức sử dụng ngân sách</h4>
                <span className="text-xs font-mono text-muted-foreground tabular-nums">{spentPct}% đã chi</span>
              </div>

              <div className="space-y-3 text-xs">
                <div className="space-y-1.5">
                  <div className="flex justify-between">
                    <span className="text-muted-foreground">Chi tiêu thực tế</span>
                    <span className="font-semibold tabular-nums">{formatCurrency(summary.actualTotal, currency)}</span>
                  </div>
                  <div className="h-2.5 w-full rounded-full bg-muted overflow-hidden">
                    <div
                      className={`h-full rounded-full transition-all duration-500 ${
                        summary.actualTotal > budgetTarget ? "bg-rose-500" : "bg-primary"
                      }`}
                      style={{ width: `${spentPct}%` }}
                    />
                  </div>
                </div>

                <div className="space-y-1.5">
                  <div className="flex justify-between">
                    <span className="text-muted-foreground">Dự toán theo lịch trình</span>
                    <span className="font-semibold tabular-nums">{formatCurrency(summary.estimatedTotal, currency)}</span>
                  </div>
                  <div className="h-2.5 w-full rounded-full bg-muted overflow-hidden">
                    <div
                      className={`h-full rounded-full transition-all duration-500 ${
                        summary.estimatedTotal > budgetTarget ? "bg-amber-500" : "bg-emerald-500"
                      }`}
                      style={{ width: `${estPct}%` }}
                    />
                  </div>
                </div>
              </div>
            </Card>
          )}

          {byCategory.length > 0 && (
            <Card className="p-5 space-y-4">
              <div className="flex items-center justify-between">
                <h4 className="font-bold text-sm flex items-center gap-2">
                  <PieChart className="h-4 w-4 text-primary" /> Cơ cấu chi tiêu thực tế
                </h4>
                <span className="text-xs text-muted-foreground">{byCategory.length} hạng mục</span>
              </div>
              <div className="space-y-2.5 text-xs">
                {byCategory.map((cat) => (
                  <div key={cat.id} className="space-y-1">
                    <div className="flex justify-between">
                      <span className="font-medium text-foreground">{cat.label}</span>
                      <span className="font-semibold tabular-nums text-muted-foreground">
                        {formatCurrency(cat.total, currency)}
                      </span>
                    </div>
                    <div className="h-2 w-full rounded-full bg-muted overflow-hidden">
                      <div
                        className="h-full rounded-full bg-teal-600 dark:bg-teal-400"
                        style={{ width: `${Math.round((cat.total / maxCatTotal) * 100)}%` }}
                      />
                    </div>
                  </div>
                ))}
              </div>
            </Card>
          )}
        </div>
      )}

      {summary.daily ? (
        <DailyAllowanceCard daily={summary.daily} currency={currency} />
      ) : (
        summary.dailyReason && <p className="text-xs text-muted-foreground">{summary.dailyReason}</p>
      )}

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <ExpenseForm tripId={tripId} currency={currency} onCreated={refresh} />

        <Card className="lg:col-span-2 p-5 flex flex-col">
          <div className="flex items-center justify-between border-b border-border/70 pb-3 mb-4">
            <h4 className="font-bold text-sm">Lịch sử chi tiêu ({expenses.length})</h4>
            <span className="text-xs text-muted-foreground">Mới nhất lên đầu</span>
          </div>

          {expenses.length === 0 ? (
            <div className="py-12 text-center text-xs text-muted-foreground flex-1 flex flex-col items-center justify-center">
              <DollarSign className="h-8 w-8 text-muted-foreground/40 mb-2" aria-hidden />
              {expensesQuery.isPending ? "Đang tải..." : "Chưa có khoản chi tiêu thực tế."}
            </div>
          ) : (
            <ul className="divide-y divide-border/60 overflow-y-auto max-h-[420px]">
              {expenses.map((exp) => (
                <li key={exp.id} className="py-3 flex items-center justify-between gap-3 text-xs">
                  <div className="space-y-1">
                    <div className="font-semibold text-foreground flex items-center gap-2 flex-wrap">
                      <span>{exp.description || exp.activityTitle || "Chi tiêu khác"}</span>
                      <Badge variant="outline" className="text-[10px]">
                        {categoryLabel(exp.category)}
                      </Badge>
                    </div>
                    <div className="text-[11px] text-muted-foreground flex items-center gap-2">
                      <span className="inline-flex items-center gap-1">
                        <Calendar className="h-3 w-3" aria-hidden />
                        {exp.expenseDate}
                      </span>
                      <span className="font-mono text-[10px] text-muted-foreground/80">{exp.id}</span>
                    </div>
                  </div>

                  <div className="flex items-center gap-3">
                    <span className="font-bold text-sm tabular-nums text-foreground">
                      {formatCurrency(exp.amount, exp.currency)}
                    </span>
                    <Button
                      size="icon"
                      variant="ghost"
                      disabled={deleteMutation.isPending}
                      onClick={() => deleteMutation.mutate(exp.id)}
                      className="h-7 w-7 text-muted-foreground hover:text-destructive rounded-lg"
                      aria-label={`Xoá khoản chi ${exp.description || categoryLabel(exp.category)}`}
                    >
                      <Trash2 className="h-3.5 w-3.5" />
                    </Button>
                  </div>
                </li>
              ))}
            </ul>
          )}
        </Card>
      </div>
    </div>
  )
}
