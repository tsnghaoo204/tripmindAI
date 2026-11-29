import { request } from "../client"
import type { BudgetSummary, Expense, ExpenseCategory } from "../types"

export interface ExpenseInput {
  amount: number
  currency?: string
  category: ExpenseCategory
  description?: string
  expenseDate: string
  activityId?: string
}

export const budgetApi = {
  getBudgetSummary: (tripId: string) => request<BudgetSummary>(`/api/trips/${tripId}/budget`),

  getExpenses: (tripId: string) => request<Expense[]>(`/api/trips/${tripId}/expenses`),

  createExpense: (tripId: string, data: ExpenseInput) =>
    request<Expense>(`/api/trips/${tripId}/expenses`, { method: "POST", data }),

  updateExpense: (expenseId: string, data: ExpenseInput) =>
    request<Expense>(`/api/expenses/${expenseId}`, { method: "PUT", data }),

  deleteExpense: (expenseId: string) => request<void>(`/api/expenses/${expenseId}`, { method: "DELETE" }),
}
