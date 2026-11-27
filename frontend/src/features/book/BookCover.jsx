import Box from '@mui/material/Box'
import ButtonBase from '@mui/material/ButtonBase'
import LinearProgress from '@mui/material/LinearProgress'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import { BOOK_CATEGORY, coverColor } from './bookMeta.js'

/**
 * 서재 목록의 책 표지 한 권 (세로 3:4, 왼쪽 책등)
 * 구독 중이면 아래에 내 진도 막대를 보여준다.
 * @author seulgae
 * @version 1.0, 문제집 서재
 */
export default function BookCover({ book, onClick }) {
  const [light, dark] = coverColor(book.id)

  return (
    <Stack spacing={1} sx={{ minWidth: 0 }}>
      <ButtonBase
        onClick={onClick}
        aria-label={`${book.title} 열기`}
        sx={{
          display: 'block',
          width: '100%',
          aspectRatio: '3 / 4',
          borderRadius: '4px 12px 12px 4px',
          overflow: 'hidden',
          textAlign: 'left',
          color: '#fff',
          background: `linear-gradient(135deg, ${light}, ${dark})`,
          boxShadow: '0 6px 14px rgba(15, 23, 42, 0.18), inset 10px 0 0 rgba(0, 0, 0, 0.18)',
          transition: 'transform 0.15s ease, box-shadow 0.15s ease',
          '&:hover': { transform: 'translateY(-3px)', boxShadow: '0 10px 20px rgba(15, 23, 42, 0.24), inset 10px 0 0 rgba(0, 0, 0, 0.18)' },
          opacity: book.hidden ? 0.6 : 1,
        }}
      >
        <Stack sx={{ height: '100%', p: { xs: 1.5, sm: 2 }, pl: { xs: 2.5, sm: 3 } }}>
          <Stack direction="row" spacing={0.75} sx={{ alignItems: 'center' }}>
            <Box
              component="span"
              sx={{ px: 0.75, py: 0.25, borderRadius: 1, bgcolor: 'rgba(255,255,255,0.18)', fontSize: 11, fontWeight: 700 }}
            >
              {BOOK_CATEGORY[book.category]?.label ?? book.category}
            </Box>
            {book.hidden && (
              <Box component="span" sx={{ fontSize: 11, fontWeight: 700, opacity: 0.85 }}>
                숨김
              </Box>
            )}
          </Stack>
          <Typography
            sx={{
              mt: 1.25,
              fontWeight: 800,
              fontSize: { xs: 15, sm: 17 },
              lineHeight: 1.35,
              wordBreak: 'keep-all',
              display: '-webkit-box',
              WebkitLineClamp: 4,
              WebkitBoxOrient: 'vertical',
              overflow: 'hidden',
            }}
          >
            {book.title}
          </Typography>
          <Box sx={{ mt: 'auto', fontSize: 12, opacity: 0.85 }}>
            {book.chapterCount}챕터 · {book.questionCount}문제
          </Box>
        </Stack>
      </ButtonBase>

      <Box sx={{ px: 0.25 }}>
        <Typography variant="caption" color="text.secondary" component="div" noWrap>
          {book.mine ? '내가 등록' : `구독 ${book.subscriberCount}명`}
          {book.tags.length > 0 && ` · ${book.tags.slice(0, 3).join(', ')}`}
        </Typography>
        {book.subscribed && (
          <Stack direction="row" spacing={1} sx={{ alignItems: 'center', mt: 0.5 }}>
            <LinearProgress variant="determinate" value={book.progressPercent ?? 0} sx={{ flex: 1 }} />
            <Typography variant="caption" color="primary" sx={{ fontWeight: 700 }}>
              {book.progressPercent ?? 0}%
            </Typography>
          </Stack>
        )}
      </Box>
    </Stack>
  )
}
