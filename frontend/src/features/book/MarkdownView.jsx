import Box from '@mui/material/Box'
import ReactMarkdown from 'react-markdown'
import remarkGfm from 'remark-gfm'
import { tokens } from '../../app/theme.js'

// 남이 올린 md 도 보여주므로 HTML 은 그리지 않는다(skipHtml). 링크는 새 탭으로 연다.
const components = {
  a: ({ href, children }) => (
    <a href={href} target="_blank" rel="noopener noreferrer">
      {children}
    </a>
  ),
}

/**
 * 문제집 본문 md 렌더러 (GFM: 표·체크리스트·취소선 지원, raw HTML 무시)
 * @author seulgae
 * @version 1.0, 문제집 서재
 */
export default function MarkdownView({ source }) {
  if (!source) return null
  return (
    <Box
      sx={{
        fontSize: 15,
        lineHeight: 1.75,
        color: 'text.primary',
        wordBreak: 'keep-all',
        overflowWrap: 'anywhere',
        '& > :first-of-type': { mt: 0 },
        '& h3, & h4': { mt: 3, mb: 1, fontWeight: 800, lineHeight: 1.4 },
        '& p': { my: 1.25 },
        '& ul, & ol': { pl: 3, my: 1.25 },
        '& li + li': { mt: 0.5 },
        '& a': { color: 'primary.main' },
        '& blockquote': { m: 0, my: 1.5, pl: 2, borderLeft: 3, borderColor: 'divider', color: 'text.secondary' },
        '& code': {
          fontFamily: tokens.fontMono,
          fontSize: '0.88em',
          px: 0.5,
          py: 0.25,
          borderRadius: 1,
          bgcolor: tokens.surfaceSoft,
        },
        '& pre': {
          my: 1.5,
          p: 1.5,
          borderRadius: `${tokens.radiusBlock}px`,
          bgcolor: tokens.navy,
          color: '#e2e8f0',
          overflowX: 'auto',
        },
        '& pre code': { p: 0, bgcolor: 'transparent', color: 'inherit', fontSize: 13 },
        '& table': { display: 'block', overflowX: 'auto', borderCollapse: 'collapse', my: 1.5, fontSize: 14 },
        '& th, & td': { border: 1, borderColor: 'divider', px: 1.25, py: 0.75, textAlign: 'left' },
        '& th': { bgcolor: tokens.surfaceSoft, fontWeight: 700 },
        '& img': { maxWidth: '100%' },
      }}
    >
      <ReactMarkdown remarkPlugins={[remarkGfm]} skipHtml components={components}>
        {source}
      </ReactMarkdown>
    </Box>
  )
}
