const SUMMARY_START = '----- 공고 정보 -----'
const SUMMARY_END = '----- 공고 정보 끝 -----'

/** 추적 매개변수를 제외하고 채용 사이트의 공고를 식별한다. */
export function postingKey(value) {
  if (!value?.trim()) return null
  try {
    const url = new URL(value)
    if (url.protocol !== 'https:' && url.protocol !== 'http:') return null
    const host = url.hostname.replace(/^(?:www|m)\./, '')
    const jobkoreaId = url.pathname.match(/^\/recruit\/gi_read\/(\d+)\/?$/i)?.[1]
    if (host === 'jobkorea.co.kr' && jobkoreaId) {
      const position = url.searchParams.get('positionId')
      return `jobkorea:${jobkoreaId}${position ? `:${position}` : ''}`
    }
    const saraminId = url.searchParams.get('rec_idx')
    if (host === 'saramin.co.kr' && /^\/(?:zf_user\/jobs\/(?:relay\/)?view|job-search\/view)\/?$/.test(url.pathname)
        && /^\d+$/.test(saraminId ?? '')) return `saramin:${saraminId}`
    url.hash = ''
    return url.href
  } catch {
    return null
  }
}

/** 공고 메모의 확인된 항목으로 신규 등록 폼을 채운다. */
export function readPostingDraft(memo, url) {
  const fields = new Map(memo.split('\n').map((line) => {
    const delimiter = line.indexOf(' — ')
    return delimiter < 0 ? [line, ''] : [line.slice(0, delimiter), line.slice(delimiter + 3).trim()]
  }))
  const conditions = fields.get('조건') ?? ''
  const deadline = fields.get('마감') || fields.get('마감 표기') || conditions.match(/마감일\s*:\s*([^,]+)/)?.[1] || ''
  const openEnded = /상시\s*채용|채용\s*시\s*마감/.test(`${deadline} ${conditions}`)
  const parts = deadline.match(/(?<!\d)(\d{4})[.-]\s*(\d{1,2})[.-]\s*(\d{1,2})(?!\d)/)
  let deadlineDate = ''
  if (parts && !openEnded) {
    const candidate = [parts[1], parts[2].padStart(2, '0'), parts[3].padStart(2, '0')].join('-')
    const date = new Date(`${candidate}T00:00:00Z`)
    if (!Number.isNaN(date.getTime()) && date.toISOString().slice(0, 10) === candidate) deadlineDate = candidate
  }
  const provider = postingKey(url)?.split(':')[0]
  return {
    companyName: fields.get('기업') ?? '',
    positionTitle: fields.get('공고') ?? '',
    channel: { jobkorea: '잡코리아', saramin: '사람인' }[provider] ?? '',
    deadlineDate,
    memo: openEnded ? memo.replace(/^마감 표기 — .*\n?/gm, '') : memo,
  }
}

export function formatPostingSummary(text) {
  return `${SUMMARY_START}\n${text}\n${SUMMARY_END}`
}

/** 기존 메모에 포함된 공고 정보도 상세에서 별도 문단으로 표시한다. */
export function splitJobMemo(memo = '') {
  const summaries = []
  const notes = (memo ?? '').replace(
    /^----- (AI 공고 정리|공고 정보) -----\r?\n([\s\S]*?)^----- \1 끝 -----[ \t]*$/gm,
    (_, label, text) => {
      summaries.push(text.trim())
      return ''
    },
  ).trim()
  return [
    { label: '메모', text: notes },
    { label: '공고 정보', text: summaries.filter(Boolean).join('\n\n') },
  ].filter(({ text }) => text)
}

/** 공고에 저장된 항목 제목을 분리하고 다음 줄의 본문도 같은 항목에 둔다. */
export function postingSections(text) {
  const sections = []
  let section = { title: '', lines: [] }
  for (const line of text.split(/\r?\n/)) {
    const heading = line.match(/^\s*(?:\*\*)?([\p{L}\p{N}·/() ]{1,24}?)(?:\*\*)?\s+[—–]\s+(\S.*)$/u)
    if (heading) {
      sections.push(section)
      section = { title: heading[1].trim(), lines: [heading[2]] }
    } else {
      section.lines.push(line)
    }
  }
  sections.push(section)
  return sections
    .map(({ title, lines }) => ({
      title,
      text: lines.join('\n').trim().replace(/(\S\.[”’"'\])]*?)[ \t]+(?=\S)/g, '$1\n'),
    }))
    .filter(({ text }) => text)
}
