import { type ReactNode, createContext, useCallback, useContext, useEffect, useMemo, useState } from "react"

/**
 * Giao diện sáng/tối tự quản (thay next-themes). next-themes chèn thẻ <script> vào cây React để
 * chống nháy màu, React 19 cảnh báo thẻ này trên mọi trang; ở đây đoạn chống nháy nằm sẵn trong
 * index.html, còn provider chỉ đồng bộ class "dark" trên <html> và localStorage.
 */
export type Theme = "light" | "dark"

const STORAGE_KEY = "tripmind-theme"

type ThemeContextValue = {
  theme: Theme
  resolvedTheme: Theme
  setTheme: (theme: Theme) => void
}

const ThemeContext = createContext<ThemeContextValue | null>(null)

function readStoredTheme(fallback: Theme): Theme {
  try {
    const stored = localStorage.getItem(STORAGE_KEY)
    return stored === "dark" || stored === "light" ? stored : fallback
  } catch {
    return fallback
  }
}

export function ThemeProvider({ children, defaultTheme = "light" }: { children: ReactNode; defaultTheme?: Theme }) {
  const [theme, setThemeState] = useState<Theme>(() => readStoredTheme(defaultTheme))

  useEffect(() => {
    const root = document.documentElement
    root.classList.toggle("dark", theme === "dark")
    root.style.colorScheme = theme
  }, [theme])

  const setTheme = useCallback((next: Theme) => {
    setThemeState(next)
    try {
      localStorage.setItem(STORAGE_KEY, next)
    } catch {
      // localStorage bị chặn (chế độ riêng tư): vẫn đổi giao diện trong phiên này
    }
  }, [])

  const value = useMemo(() => ({ theme, resolvedTheme: theme, setTheme }), [theme, setTheme])
  return <ThemeContext.Provider value={value}>{children}</ThemeContext.Provider>
}

export function useTheme(): ThemeContextValue {
  const ctx = useContext(ThemeContext)
  if (!ctx) {
    throw new Error("useTheme must be used inside ThemeProvider")
  }
  return ctx
}
