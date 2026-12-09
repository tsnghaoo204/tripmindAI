import { Fragment, type ReactNode } from "react"

/**
 * Markdown tối giản cho tin nhắn trợ lý: **đậm**, *nghiêng*, `code`, khối ```code```, danh sách
 * "- " / "1. " và đoạn văn. Dựng thành phần tử React (không dùng innerHTML) nên không có rủi ro XSS.
 */
export function ChatMarkdown({ text }: { text: string }) {
  const blocks: ReactNode[] = []
  const lines = text.replace(/\r\n/g, "\n").split("\n")
  let i = 0
  let key = 0

  while (i < lines.length) {
    const line = lines[i]

    if (line.trim().startsWith("```")) {
      const code: string[] = []
      i++
      while (i < lines.length && !lines[i].trim().startsWith("```")) {
        code.push(lines[i])
        i++
      }
      i++
      blocks.push(
        <pre key={key++} className="my-1.5 overflow-x-auto rounded-md bg-background/60 p-2 font-mono text-xs">
          {code.join("\n")}
        </pre>,
      )
      continue
    }

    const bullet = /^\s*[-*•]\s+(.*)$/
    const numbered = /^\s*\d+[.)]\s+(.*)$/
    if (bullet.test(line) || numbered.test(line)) {
      const ordered = numbered.test(line)
      const pattern = ordered ? numbered : bullet
      const items: string[] = []
      while (i < lines.length && pattern.test(lines[i])) {
        items.push(lines[i].replace(pattern, "$1"))
        i++
      }
      const ListTag = ordered ? "ol" : "ul"
      blocks.push(
        <ListTag key={key++} className={`my-1 space-y-0.5 pl-5 ${ordered ? "list-decimal" : "list-disc"}`}>
          {items.map((item, idx) => (
            // biome-ignore lint/suspicious/noArrayIndexKey: danh sách tĩnh trong một tin nhắn
            <li key={idx}>{inline(item)}</li>
          ))}
        </ListTag>,
      )
      continue
    }

    if (line.trim() === "") {
      i++
      continue
    }

    const paragraph: string[] = []
    while (
      i < lines.length &&
      lines[i].trim() !== "" &&
      !lines[i].trim().startsWith("```") &&
      !bullet.test(lines[i]) &&
      !numbered.test(lines[i])
    ) {
      paragraph.push(lines[i])
      i++
    }
    blocks.push(
      <p key={key++} className="my-1 first:mt-0 last:mb-0">
        {paragraph.map((p, idx) => (
          // biome-ignore lint/suspicious/noArrayIndexKey: dòng tĩnh trong một đoạn
          <Fragment key={idx}>
            {idx > 0 && <br />}
            {inline(p.replace(/^#{1,6}\s+/, ""))}
          </Fragment>
        ))}
      </p>,
    )
  }

  return <>{blocks}</>
}

/** Định dạng trong dòng: `code`, **đậm**, *nghiêng*. */
function inline(text: string): ReactNode[] {
  const out: ReactNode[] = []
  const pattern = /(`[^`]+`|\*\*[^*]+\*\*|__[^_]+__|\*[^*\s][^*]*\*)/g
  let last = 0
  let k = 0
  for (const match of text.matchAll(pattern)) {
    const token = match[0]
    const at = match.index ?? 0
    if (at > last) out.push(text.slice(last, at))
    if (token.startsWith("`")) {
      out.push(
        <code key={k++} className="rounded bg-background/60 px-1 font-mono text-[0.85em]">
          {token.slice(1, -1)}
        </code>,
      )
    } else if (token.startsWith("**") || token.startsWith("__")) {
      out.push(<strong key={k++}>{token.slice(2, -2)}</strong>)
    } else {
      out.push(<em key={k++}>{token.slice(1, -1)}</em>)
    }
    last = at + token.length
  }
  if (last < text.length) out.push(text.slice(last))
  return out
}
