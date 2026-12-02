import { useCallback, useEffect, useState } from 'react'
import Box from '@mui/material/Box'
import ButtonBase from '@mui/material/ButtonBase'
import Typography from '@mui/material/Typography'
import { alpha } from '@mui/material/styles'
import { getHealth } from '../../api/health.js'
import { tokens } from '../../app/theme.js'

const STATUS_VIEW = {
  loading: { label: '확인 중', color: tokens.muted },
  up: { label: '정상 연결', color: tokens.success },
  error: { label: '연결 실패', color: tokens.danger },
}

// 'up' | 'error' | null(취소됨). 상태 변경 없이 결과만 반환한다.
async function fetchStatus(signal) {
  try {
    const body = await getHealth({ signal })
    return body.status === 'UP' ? 'up' : 'error'
  } catch (error) {
    return error.name === 'AbortError' ? null : 'error'
  }
}

/**
 * 사이드바 하단의 서버 연결 표시. (GET /api/v1/health, DB 상태는 포함하지 않음)
 * 누르면 다시 확인한다.
 */
export default function BackendStatusCard() {
  const [status, setStatus] = useState('loading')

  const applyResult = useCallback((result) => {
    if (result === null) return // 요청 취소
    setStatus(result)
  }, [])

  useEffect(() => {
    // 컴포넌트가 사라지면(또는 StrictMode 재실행 시) 진행 중인 요청을 취소한다.
    const controller = new AbortController()
    fetchStatus(controller.signal).then(applyResult)
    return () => controller.abort()
  }, [applyResult])

  const handleRetry = () => {
    setStatus('loading')
    fetchStatus().then(applyResult)
  }

  const view = STATUS_VIEW[status]

  return (
    <ButtonBase
      onClick={handleRetry}
      disabled={status === 'loading'}
      sx={{
        width: '100%',
        justifyContent: 'flex-start',
        gap: 1.5,
        p: 2,
        borderRadius: `${tokens.radiusBlock}px`,
        bgcolor: alpha(tokens.accent, 0.06),
        textAlign: 'left',
      }}
    >
      <Box sx={{ width: 10, height: 10, borderRadius: '50%', bgcolor: view.color, flexShrink: 0 }} />
      <Box>
        <Typography variant="subtitle2">서버 {view.label}</Typography>
        <Typography variant="caption" color="text.secondary">
          눌러서 다시 확인
        </Typography>
      </Box>
    </ButtonBase>
  )
}
