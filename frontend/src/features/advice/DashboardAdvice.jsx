import { useEffect, useState } from 'react'
import Box from '@mui/material/Box'
import Typography from '@mui/material/Typography'

const ADVICE_URL = 'https://korean-advice-open-api.vercel.app/api/advice'
const PROVERBS = [
  '천 리 길도 한 걸음부터.',
  '낙숫물이 댓돌을 뚫는다.',
  '시작이 반이다.',
  '티끌 모아 태산.',
  '구슬이 서 말이라도 꿰어야 보배.',
  '가는 말이 고와야 오는 말이 곱다.',
  '급할수록 돌아가라.',
]

/**
 * 대시보드 날짜 아래에 한국어 명언을 표시한다.
 * API 응답을 기다리거나 받아올 수 없을 때는 요일별 한국 속담을 보여준다.
 * @author seulgae
 * @version 1.0, 외부 명언 API와 속담 대체 표시 추가
 * @see https://github.com/gwongibeom/korean-advice-open-api
 */
export default function DashboardAdvice() {
  const [advice, setAdvice] = useState(null)

  useEffect(() => {
    const controller = new AbortController()
    const timeout = window.setTimeout(() => controller.abort(), 4000)

    /** 문장과 저자가 있는 API 응답을 화면에 반영한다. */
    async function loadAdvice() {
      try {
        const response = await fetch(ADVICE_URL, { signal: controller.signal })
        if (!response.ok) return

        const data = await response.json()
        if (controller.signal.aborted) return
        const message = typeof data?.message === 'string' ? data.message.trim() : ''
        const author = typeof data?.author === 'string' ? data.author.trim() : ''
        if (message && author) setAdvice({ message, author })
      } catch {
        // 연결이 끊기거나 응답을 읽을 수 없으면 속담을 계속 표시한다.
      } finally {
        window.clearTimeout(timeout)
      }
    }

    loadAdvice()
    return () => controller.abort()
  }, [])

  const quote = advice ?? { message: PROVERBS[new Date().getDay()], author: '한국 속담' }

  return (
    <Box component="figure" sx={{ m: 0, mt: 1, pl: 1.5, borderLeft: 2, borderColor: 'primary.main' }}>
      <Typography component="blockquote" sx={{
        m: 0,
        fontSize: { xs: '1.125rem', sm: '1.25rem' },
        fontWeight: 650,
        lineHeight: 1.5,
        overflowWrap: 'anywhere',
        wordBreak: 'keep-all',
      }}>
        “{quote.message}”
      </Typography>
      <Typography component="figcaption" variant="body2" color="text.secondary" sx={{ mt: 0.25 }}>
        {quote.author}
      </Typography>
    </Box>
  )
}
