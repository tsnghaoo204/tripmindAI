import { authApi } from "@/client/api/auth-api"
import { getErrorMessage } from "@/client/errors"
import { AuthShell } from "@/components/pages/auth/AuthShell"
import { Button } from "@/components/ui/button"
import { Input } from "@/components/ui/input"
import { getToken } from "@/lib/auth-storage"
import { MIN_PASSWORD_LENGTH } from "@/lib/validation"
import { Link, createFileRoute, redirect, useNavigate } from "@tanstack/react-router"
import { AlertCircle, ArrowRight, Eye, EyeOff, Lock, Mail, User } from "lucide-react"
import { useState } from "react"
import { toast } from "sonner"

export const Route = createFileRoute("/register")({
  beforeLoad: () => {
    if (getToken()) throw redirect({ to: "/" })
  },
  component: RegisterPage,
})

const EMAIL_RE = /^[^\s@]+@[^\s@]+\.[^\s@]+$/

type RegisterErrors = {
  name?: string
  email?: string
  password?: string
  confirmPassword?: string
}

function RegisterPage() {
  const navigate = useNavigate()
  const [name, setName] = useState("")
  const [email, setEmail] = useState("")
  const [password, setPassword] = useState("")
  const [confirmPassword, setConfirmPassword] = useState("")
  const [showPassword, setShowPassword] = useState(false)
  const [showConfirmPassword, setShowConfirmPassword] = useState(false)
  const [loading, setLoading] = useState(false)
  const [fieldErrors, setFieldErrors] = useState<RegisterErrors>({})
  const [formError, setFormError] = useState<string | null>(null)

  const validate = () => {
    const next: RegisterErrors = {}
    const trimmedName = name.trim()
    const trimmedEmail = email.trim()
    if (!trimmedName) {
      next.name = "Vui lòng nhập họ và tên"
    } else if (trimmedName.length > 120) {
      next.name = "Họ và tên không được vượt quá 120 ký tự"
    }
    if (!trimmedEmail) {
      next.email = "Vui lòng nhập email"
    } else if (!EMAIL_RE.test(trimmedEmail)) {
      next.email = "Email không đúng định dạng"
    }
    if (!password) {
      next.password = "Vui lòng nhập mật khẩu"
    } else if (password.length < MIN_PASSWORD_LENGTH || password.length > 72) {
      next.password = `Mật khẩu phải từ ${MIN_PASSWORD_LENGTH} đến 72 ký tự`
    }
    if (!confirmPassword) {
      next.confirmPassword = "Vui lòng nhập xác nhận mật khẩu"
    } else if (confirmPassword !== password) {
      next.confirmPassword = "Mật khẩu xác nhận không khớp"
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
      await authApi.register({
        name: name.trim(),
        email: email.trim(),
        password,
        confirmPassword,
      })
      toast.success("Đăng ký thành công! Vui lòng đăng nhập.")
      // Điền sẵn email ở trang đăng nhập; để trong sessionStorage chứ không đưa lên URL.
      try {
        sessionStorage.setItem("tripmind-register-email", email.trim())
      } catch {
        // sessionStorage bị chặn: người dùng tự gõ lại email
      }
      navigate({ to: "/login" })
    } catch (err) {
      const msg = getErrorMessage(err, "Đăng ký thất bại, vui lòng thử lại")
      setFormError(msg)
      toast.error(msg)
    } finally {
      setLoading(false)
    }
  }

  return (
    <AuthShell title="Tạo tài khoản" subtitle="Khởi tạo hành trình đầu tiên chỉ trong vài bước.">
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
          <label htmlFor="register-name" className="text-sm font-semibold text-foreground">
            Họ và tên
          </label>
          <div className="relative">
            <User className="pointer-events-none absolute left-3.5 top-1/2 -translate-y-1/2 h-4 w-4 text-muted-foreground" />
            <Input
              id="register-name"
              type="text"
              autoComplete="name"
              placeholder="Nguyễn Văn An"
              className="pl-10"
              value={name}
              onChange={(e) => {
                setName(e.target.value)
                if (fieldErrors.name) setFieldErrors((prev) => ({ ...prev, name: undefined }))
                if (formError) setFormError(null)
              }}
              aria-invalid={!!fieldErrors.name}
            />
          </div>
          {fieldErrors.name && <p className="text-xs font-medium text-destructive">{fieldErrors.name}</p>}
        </div>

        <div className="space-y-1.5">
          <label htmlFor="register-email" className="text-sm font-semibold text-foreground">
            Email
          </label>
          <div className="relative">
            <Mail className="pointer-events-none absolute left-3.5 top-1/2 -translate-y-1/2 h-4 w-4 text-muted-foreground" />
            <Input
              id="register-email"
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
          <label htmlFor="register-password" className="text-sm font-semibold text-foreground">
            Mật khẩu
          </label>
          <div className="relative">
            <Lock className="pointer-events-none absolute left-3.5 top-1/2 -translate-y-1/2 h-4 w-4 text-muted-foreground" />
            <Input
              id="register-password"
              type={showPassword ? "text" : "password"}
              autoComplete="new-password"
              placeholder={`Tối thiểu ${MIN_PASSWORD_LENGTH} ký tự`}
              className="pl-10 pr-10"
              value={password}
              onChange={(e) => {
                const nextPass = e.target.value
                setPassword(nextPass)
                if (fieldErrors.password || (fieldErrors.confirmPassword && confirmPassword === nextPass)) {
                  setFieldErrors((prev) => ({
                    ...prev,
                    password: undefined,
                    confirmPassword: confirmPassword === nextPass ? undefined : prev.confirmPassword,
                  }))
                }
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

        <div className="space-y-1.5">
          <label htmlFor="register-confirm-password" className="text-sm font-semibold text-foreground">
            Xác nhận mật khẩu
          </label>
          <div className="relative">
            <Lock className="pointer-events-none absolute left-3.5 top-1/2 -translate-y-1/2 h-4 w-4 text-muted-foreground" />
            <Input
              id="register-confirm-password"
              type={showConfirmPassword ? "text" : "password"}
              autoComplete="new-password"
              placeholder="Nhập lại mật khẩu"
              className="pl-10 pr-10"
              value={confirmPassword}
              onChange={(e) => {
                setConfirmPassword(e.target.value)
                if (fieldErrors.confirmPassword) {
                  setFieldErrors((prev) => ({ ...prev, confirmPassword: undefined }))
                }
                if (formError) setFormError(null)
              }}
              aria-invalid={!!fieldErrors.confirmPassword}
            />
            <button
              type="button"
              onClick={() => setShowConfirmPassword((prev) => !prev)}
              className="absolute right-3 top-1/2 -translate-y-1/2 text-muted-foreground hover:text-foreground cursor-pointer"
              aria-label={showConfirmPassword ? "Ẩn mật khẩu xác nhận" : "Hiện mật khẩu xác nhận"}
            >
              {showConfirmPassword ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
            </button>
          </div>
          {fieldErrors.confirmPassword && (
            <p className="text-xs font-medium text-destructive">{fieldErrors.confirmPassword}</p>
          )}
        </div>

        <Button type="submit" size="lg" className="w-full mt-2" disabled={loading}>
          {loading ? "Đang tạo tài khoản..." : "Đăng ký tài khoản"}
          {!loading && <ArrowRight className="h-4 w-4" />}
        </Button>

        <p className="pt-2 text-center text-xs text-muted-foreground">
          Đã có tài khoản?{" "}
          <Link to="/login" className="font-semibold text-primary hover:underline">
            Đăng nhập ngay
          </Link>
        </p>
      </form>
    </AuthShell>
  )
}
