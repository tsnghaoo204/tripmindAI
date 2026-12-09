import { authApi } from "@/client/api/auth-api"
import { getErrorMessage } from "@/client/errors"
import { AuthShell } from "@/components/pages/auth/AuthShell"
import { Button } from "@/components/ui/button"
import { Input } from "@/components/ui/input"
import { useAuth } from "@/contexts/auth-context"
import { getToken } from "@/lib/auth-storage"
import { Link, createFileRoute, redirect, useRouter } from "@tanstack/react-router"
import { AlertCircle, ArrowRight, Eye, EyeOff, Lock, Mail } from "lucide-react"
import { useState } from "react"
import { toast } from "sonner"

export const Route = createFileRoute("/login")({
  validateSearch: (search: Record<string, unknown>): { redirect?: string } => ({
    redirect: typeof search.redirect === "string" ? search.redirect : undefined,
  }),
  beforeLoad: () => {
    if (getToken()) throw redirect({ to: "/" })
  },
  component: LoginPage,
})

function safeRedirect(target?: string) {
  return target?.startsWith("/") && !target.startsWith("//") ? target : "/"
}

const EMAIL_RE = /^[^\s@]+@[^\s@]+\.[^\s@]+$/

function LoginPage() {
  const router = useRouter()
  const { redirect: redirectTo } = Route.useSearch()
  const { login } = useAuth()
  const [email, setEmail] = useState(() => {
    try {
      const registered = sessionStorage.getItem("tripmind-register-email") ?? ""
      sessionStorage.removeItem("tripmind-register-email")
      return registered
    } catch {
      return ""
    }
  })
  const [password, setPassword] = useState("")
  const [showPassword, setShowPassword] = useState(false)
  const [loading, setLoading] = useState(false)
  const [fieldErrors, setFieldErrors] = useState<{ email?: string; password?: string }>({})
  const [formError, setFormError] = useState<string | null>(null)

  const validate = () => {
    const next: { email?: string; password?: string } = {}
    const trimmedEmail = email.trim()
    if (!trimmedEmail) {
      next.email = "Vui lòng nhập email"
    } else if (!EMAIL_RE.test(trimmedEmail)) {
      next.email = "Email không đúng định dạng"
    }
    if (!password) {
      next.password = "Vui lòng nhập mật khẩu"
    }
    setFieldErrors(next)
    return Object.keys(next).length === 0
  }

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault()
    setFormError(null)
    if (!validate()) return
    setLoading(true)
    try {
      const { accessToken, user } = await authApi.login({ email: email.trim(), password })
      login(accessToken, user)
      toast.success("Đăng nhập thành công!")
      router.history.push(safeRedirect(redirectTo))
    } catch (err) {
      const msg = getErrorMessage(err, "Đăng nhập thất bại, vui lòng thử lại")
      setFormError(msg)
      toast.error(msg)
    } finally {
      setLoading(false)
    }
  }

  return (
    <AuthShell title="Đăng nhập" subtitle="Tiếp tục quản lý lịch trình và ngân sách chuyến đi.">
      <form onSubmit={handleSubmit} noValidate className="space-y-4">
        {formError && (
          <div
            role="alert"
            className="flex items-start gap-2.5 rounded-xl border border-destructive/40 bg-destructive/10 px-3.5 py-2.5 text-sm text-destructive"
          >
            <AlertCircle className="h-4 w-4 mt-0.5 shrink-0" />
            <span>{formError}</span>
          </div>
        )}

        <div className="space-y-1.5">
          <label htmlFor="login-email" className="text-sm font-semibold text-foreground">
            Email
          </label>
          <div className="relative">
            <Mail className="pointer-events-none absolute left-3.5 top-1/2 -translate-y-1/2 h-4 w-4 text-muted-foreground" />
            <Input
              id="login-email"
              type="email"
              autoComplete="email"
              placeholder="ten@example.com"
              className="pl-10"
              value={email}
              onChange={(e) => {
                setEmail(e.target.value)
                if (fieldErrors.email) setFieldErrors((prev) => ({ ...prev, email: undefined }))
                if (formError) setFormError(null)
              }}
              aria-invalid={!!fieldErrors.email}
            />
          </div>
          {fieldErrors.email && <p className="text-xs font-medium text-destructive">{fieldErrors.email}</p>}
        </div>

        <div className="space-y-1.5">
          <label htmlFor="login-password" className="text-sm font-semibold text-foreground">
            Mật khẩu
          </label>
          <div className="relative">
            <Lock className="pointer-events-none absolute left-3.5 top-1/2 -translate-y-1/2 h-4 w-4 text-muted-foreground" />
            <Input
              id="login-password"
              type={showPassword ? "text" : "password"}
              autoComplete="current-password"
              placeholder="Nhập mật khẩu"
              className="pl-10 pr-10"
              value={password}
              onChange={(e) => {
                setPassword(e.target.value)
                if (fieldErrors.password) setFieldErrors((prev) => ({ ...prev, password: undefined }))
                if (formError) setFormError(null)
              }}
              aria-invalid={!!fieldErrors.password}
            />
            <button
              type="button"
              onClick={() => setShowPassword((prev) => !prev)}
              className="absolute right-3 top-1/2 -translate-y-1/2 text-muted-foreground hover:text-foreground cursor-pointer"
              aria-label={showPassword ? "Ẩn mật khẩu" : "Hiện mật khẩu"}
            >
              {showPassword ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
            </button>
          </div>
          {fieldErrors.password && <p className="text-xs font-medium text-destructive">{fieldErrors.password}</p>}
        </div>

        <Button type="submit" size="lg" className="w-full mt-2" disabled={loading}>
          {loading ? "Đang xác thực..." : "Đăng nhập"}
          {!loading && <ArrowRight className="h-4 w-4" />}
        </Button>

        <p className="pt-2 text-center text-xs text-muted-foreground">
          Chưa có tài khoản?{" "}
          <Link to="/register" className="font-semibold text-primary hover:underline">
            Đăng ký tài khoản mới
          </Link>
        </p>
      </form>
    </AuthShell>
  )
}
