import { Fragment, type ReactNode, useState } from "react"

const COLLAPSE_AT = 600
const INLINE = /(\*\*[^*]+\*\*|\*[^*\s][^*]*\*)/g
const RULE = /^([-*_])\1{2,}$/

/** Inline **đậm** / *nghiêng*, dựng bằng phần tử React (không dùng innerHTML nên không lo XSS). */
function inline(text: string): ReactNode[] {
  // Nội dung tĩnh: khoá theo vị trí ký tự là ổn định
  const nodes: ReactNode[] = []
  let pos = 0
  for (const part of text.split(INLINE)) {
    if (!part) continue
    const key = `${pos}`
    pos += part.length
    if (part.length > 4 && part.startsWith("**") && part.endsWith("**")) {
      nodes.push(<strong key={key}>{part.slice(2, -2)}</strong>)
    } else if (part.length > 2 && part.startsWith("*") && part.endsWith("*")) {
      nodes.push(<em key={key}>{part.slice(1, -1)}</em>)
    } else {
      nodes.push(<Fragment key={key}>{part}</Fragment>)
    }
  }
  return nodes
}

const norm = (t: string) =>
  t
    .replace(/[#*\s]+/g, " ")
    .trim()
    .toLowerCase()

function render(content: string, title?: string): ReactNode[] {
  const out: ReactNode[] = []
  let list: string[] = []
  let line = 0
  const flush = () => {
    if (list.length) {
      const items = list
      out.push(
        <ul key={`ul${line}`} className="list-disc pl-5 space-y-0.5">
          {items.map((li, n) => (
            <li key={`${line}-${n}-${li}`}>{inline(li)}</li>
          ))}
        </ul>,
      )
      list = []
    }
  }
  for (const raw of content.split(/\r?\n/)) {
    line++
    const text = raw.trim()
    const bullet = text.match(/^[-*+]\s+(.*)$/)
    if (bullet && !RULE.test(text)) {
      list.push(bullet[1])
      continue
    }
    flush()
    if (!text) continue
    if (RULE.test(text)) {
      out.push(<hr key={`hr${line}`} className="border-border/60" />)
      continue
    }
    const heading = text.match(/^#{1,6}\s+(.*)$/)
    // Bài AI viết hay lặp lại tiêu đề ở dòng đầu: bỏ đi
    if (heading && out.length === 0 && title && norm(heading[1]) === norm(title)) continue
    if (heading) {
      out.push(
        <p key={`h${line}`} className="font-semibold text-foreground pt-1">
          {inline(heading[1].replace(/\*\*/g, ""))}
        </p>,
      )
      continue
    }
    out.push(<p key={`p${line}`}>{inline(text)}</p>)
  }
  flush()
  return out
}

/** Nội dung bài cộng đồng: markdown cơ bản + thu gọn bài dài. */
export function PostContent({ content, title }: { content: string; title?: string }) {
  const [expanded, setExpanded] = useState(false)
  const long = content.length > COLLAPSE_AT
  return (
    <div className="text-xs sm:text-sm text-muted-foreground leading-relaxed">
      <div
        className={`space-y-1.5 break-words ${
          long && !expanded
            ? "max-h-48 overflow-hidden [mask-image:linear-gradient(to_bottom,black_70%,transparent)]"
            : ""
        }`}
      >
        {render(content, title)}
      </div>
      {long && (
        <button
          type="button"
          onClick={() => setExpanded((v) => !v)}
          className="mt-1 text-xs font-semibold text-primary hover:underline"
        >
          {expanded ? "Thu gọn" : "Xem thêm"}
        </button>
      )}
    </div>
  )
}
