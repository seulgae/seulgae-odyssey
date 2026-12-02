import RateReviewOutlined from '@mui/icons-material/RateReviewOutlined'
import StickyNote2Outlined from '@mui/icons-material/StickyNote2Outlined'
import Badge from '@mui/material/Badge'
import Fab from '@mui/material/Fab'
import Stack from '@mui/material/Stack'
import { tokens } from '../../app/theme.js'

/**
 * 한 버튼: 휴대폰은 동그란 아이콘 + 숫자 배지, 넓은 화면은 글자까지 보이는 긴 버튼.
 * @param {object} props
 * @param {import('react').ElementType} props.icon 아이콘
 * @param {string} props.label 버튼 이름
 * @param {number} props.count 기다리는 건수 (0 이면 숫자 숨김)
 * @param {'primary'|'default'} props.color 버튼 색
 * @param {() => void} props.onClick 눌렀을 때
 */
function StudyFab({ icon: Icon, label, count, color, onClick }) {
  const title = count > 0 ? `${label} (${count})` : label
  return (
    <>
      <Badge badgeContent={count} color="error" sx={{ display: { xs: 'inline-flex', md: 'none' } }}>
        <Fab size="medium" color={color} aria-label={title} onClick={onClick}>
          <Icon />
        </Fab>
      </Badge>
      <Fab variant="extended" color={color} onClick={onClick} sx={{ display: { xs: 'none', md: 'inline-flex' }, gap: 1 }}>
        <Icon fontSize="small" />
        {title}
      </Fab>
    </>
  )
}

/**
 * 문제집을 풀 때 화면 오른쪽 아래에 떠 있는 메모·AI 채점 버튼.
 * 스크롤 위치와 상관없이 바로 누를 수 있다. 휴대폰에서는 아래 메뉴 위에 뜬다.
 * @author seulgae
 * @version 1.0, 떠 있는 메모·AI 채점 버튼
 * @see "BookReaderPage"
 * @param {object} props
 * @param {number} props.memoCount 아직 설명을 못 받은 메모 수
 * @param {number} props.gradeCount 채점을 기다리는 서술형 답 + 메모 수
 * @param {() => void} props.onMemo 메모 열기
 * @param {() => void} props.onGrade AI 채점 열기
 */
export default function StudyFabs({ memoCount, gradeCount, onMemo, onGrade }) {
  return (
    <Stack
      spacing={1.25}
      sx={{
        position: 'fixed',
        right: { xs: 16, md: 28 },
        bottom: { xs: `calc(${tokens.bottomNavHeight + 16}px + env(safe-area-inset-bottom))`, md: 28 },
        zIndex: (theme) => theme.zIndex.appBar - 1,
        alignItems: 'flex-end',
      }}
    >
      <StudyFab icon={StickyNote2Outlined} label="메모" count={memoCount} color="default" onClick={onMemo} />
      <StudyFab icon={RateReviewOutlined} label="AI 채점" count={gradeCount} color="primary" onClick={onGrade} />
    </Stack>
  )
}
