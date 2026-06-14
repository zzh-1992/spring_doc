import type { Citation } from '../types'

export interface CitationGroup {
  source: string
  items: Citation[]
}

export interface SplitCitationsResult {
  visibleGroups: CitationGroup[]
  hiddenGroups: CitationGroup[]
  hiddenCount: number
  hiddenDocCount: number
}

export function isSourceUrl(value: string): boolean {
  return value.startsWith('http://') || value.startsWith('https://')
}

export function normalizeSource(source: string): string {
  const trimmed = source.trim()
  if (!trimmed) {
    return 'unknown'
  }
  if (!isSourceUrl(trimmed)) {
    return trimmed
  }
  try {
    const url = new URL(trimmed)
    const path = url.pathname.replace(/\/$/, '') || '/'
    return `${url.origin.toLowerCase()}${path}${url.hash}`
  } catch {
    return trimmed
  }
}

export function sourcePathLabel(source: string): string {
  if (!isSourceUrl(source)) {
    return source
  }
  try {
    const url = new URL(source)
    const path = url.pathname.replace(/\/$/, '') || '/'
    return `${path}${url.hash}`
  } catch {
    return source
  }
}

export function groupCitationsBySource(citations: Citation[]): CitationGroup[] {
  const groups = new Map<string, Citation[]>()
  const order: string[] = []

  for (const citation of citations) {
    const key = normalizeSource(citation.source)
    if (!groups.has(key)) {
      order.push(key)
      groups.set(key, [])
    }
    groups.get(key)!.push(citation)
  }

  return order.map((source) => ({
    source,
    items: groups.get(source) ?? []
  }))
}

export function splitCitations(citations: Citation[], visibleCount: number): SplitCitationsResult {
  const visible = citations.slice(0, visibleCount)
  const hidden = citations.slice(visibleCount)

  return {
    visibleGroups: groupCitationsBySource(visible),
    hiddenGroups: groupCitationsBySource(hidden),
    hiddenCount: hidden.length,
    hiddenDocCount: groupCitationsBySource(hidden).length
  }
}
