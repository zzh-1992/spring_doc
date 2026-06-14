import DOMPurify from 'dompurify'
import { marked } from 'marked'

marked.setOptions({
  breaks: true,
  gfm: true
})

export function renderMarkdown(content: string): string {
  const trimmed = content.trim()
  if (!trimmed) {
    return ''
  }
  const html = marked.parse(trimmed, { async: false }) as string
  return DOMPurify.sanitize(html)
}
