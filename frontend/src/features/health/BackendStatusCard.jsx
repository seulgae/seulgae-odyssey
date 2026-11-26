import { useCallback, useEffect, useState } from 'react'
import Button from '@mui/material/Button'
import Card from '@mui/material/Card'
import CardActions from '@mui/material/CardActions'
import CardContent from '@mui/material/CardContent'
import Chip from '@mui/material/Chip'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import { getHealth } from '../../api/health.js'

const STATUS_VIEW = {
  loading: { label: '확인 중', color: 'default' },
  up: { label: '연결됨', color: 'success' },
  error: { label: '연결 실패', color: 'error' },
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
 * GET /api/v1/health 를 호출해 프론트엔드 → 백엔드 HTTP 통신 여부를 표시한다.
 * (DB 상태는 표시하지 않는다.)
 */
export default function BackendStatusCard() {
  const [status, setStatus] = useState('loading')
  const [checkedAt, setCheckedAt] = useState(null)

  const applyResult = useCallback((result) => {
    if (result === null) return // 요청 취소
    setStatus(result)
    setCheckedAt(new Date())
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
    <Card variant="outlined">
      <CardContent>
        <Stack direction="row" spacing={1} sx={{ alignItems: 'center', justifyContent: 'space-between' }}>
          <Typography variant="subtitle1" sx={{ fontWeight: 600 }}>
            백엔드 연결 상태
          </Typography>
          <Chip size="small" label={view.label} color={view.color} />
        </Stack>
        <Typography variant="body2" color="text.secondary" sx={{ mt: 1 }}>
          GET /api/v1/health
        </Typography>
        {checkedAt && (
          <Typography variant="caption" color="text.secondary">
            마지막 확인: {checkedAt.toLocaleTimeString('ko-KR')}
          </Typography>
        )}
      </CardContent>
      <CardActions>
        <Button size="small" onClick={handleRetry} disabled={status === 'loading'}>
          다시 확인
        </Button>
      </CardActions>
    </Card>
  )
}
