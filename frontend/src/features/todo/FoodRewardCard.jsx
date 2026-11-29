import { useState } from 'react'
import { Alert, Box, Button, Card, LinearProgress, Stack, TextField, Typography } from '@mui/material'
import { apiGet, apiPost } from '../../api/client.js'
import useMemberData from '../../hooks/useMemberData.js'

const fetchReward = () => apiGet('/api/v1/rewards')
const amountLabel = (amount) => `${amount.toLocaleString('ko-KR')}원`

/**
 * 오늘의 달성과 월간 배달 보상 적립·지출을 보여준다.
 * @author seulgae
 * @version 1.0, 달성 적립 및 배달 결제 등록
 * @see "TodosPage"
 */
export default function FoodRewardCard({ todos }) {
  const { data, error, reload, isGuest } = useMemberData(fetchReward, null)
  const [amount, setAmount] = useState('')
  const [busy, setBusy] = useState(false)
  const [submitError, setSubmitError] = useState('')

  /**
   * 보상 변경을 저장하고 잔액을 새로 불러온다.
   * @param {string} path 변경 API 경로
   * @param {object} [body] 변경 요청 값
   */
  const save = async (path, body) => {
    setBusy(true)
    setSubmitError('')
    try {
      await apiPost(path, body)
      if (body) setAmount('')
      reload()
    } catch (problem) {
      setSubmitError(problem.message)
    } finally {
      setBusy(false)
    }
  }

  if (isGuest) return null
  if (error && !data) return (
    <Alert severity="warning" sx={{ mt: 2 }} action={<Button color="inherit" onClick={reload}>다시 시도</Button>}>
      배달 보상을 불러오지 못했어요.
    </Alert>
  )
  if (!data) return null

  const partial = data.days % data.daysPerReward
  const todaysTodos = todos?.filter(({ dueDate }) => dueDate === data.today)
  const total = todaysTodos?.length ?? data.todayTotal
  const done = todaysTodos?.filter(({ completed }) => completed).length ?? data.todayCompleted
  const canAchieve = total > 0 && done === total && !data.achievedToday
  const canSpend = /^\d+$/.test(amount) && Number(amount) > 0 && Number(amount) <= data.available

  return (
    <Card component="section" aria-label="배달 보상" sx={{ mt: 2, p: { xs: 1.5, sm: 2.5 } }}>
      <Stack spacing={2}>
        <Box>
          <Typography component="h2" variant="h6">배달 보상</Typography>
          <Typography variant="body2" color="text.secondary">
            일일 달성 {data.daysPerReward}회마다 {amountLabel(data.rewardAmount)} 적립 · 월 한도 {amountLabel(data.monthlyLimit)}
          </Typography>
        </Box>
        <Stack direction="row" gap={1} justifyContent="space-between" alignItems="center" flexWrap="wrap">
          <Box>
            <Typography fontWeight={700}>오늘 할 일 {done}/{total}개 완료</Typography>
            <Typography variant="body2" color="text.secondary">
              {data.achievedToday ? '오늘 달성을 기록했어요.' : '오늘 마감인 일반 할 일을 모두 완료하면 기록할 수 있어요.'}
            </Typography>
          </Box>
          <Button variant="outlined" disabled={!canAchieve || busy} onClick={() => save('/api/v1/rewards/achievement')}>
            오늘 달성 기록
          </Button>
        </Stack>
        <Box>
          <Typography variant="body2" sx={{ mb: 0.75 }}>
            이번 달 {data.days}회 달성 · 다음 적립까지 {data.daysPerReward - partial}회
          </Typography>
          <LinearProgress variant="determinate" value={partial * 100 / data.daysPerReward} aria-label="다음 보상 적립 진행률" />
        </Box>
        <Box sx={{ bgcolor: '#eef6f3', p: 1.5, borderRadius: 1 }}>
          <Typography fontWeight={700}>사용 가능 {amountLabel(data.available)}</Typography>
          <Typography variant="body2" color="text.secondary">
            이번 달 적립 {amountLabel(data.earned)} · 배달 결제 {amountLabel(data.spent)}
          </Typography>
        </Box>
        <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1} component="form" onSubmit={(event) => {
          event.preventDefault()
          if (canSpend && !busy) void save('/api/v1/rewards/spend', { amount: Number(amount) })
        }}>
          <TextField type="number" label="배달 결제액 (원)" value={amount} onChange={(event) => setAmount(event.target.value)}
            error={Boolean(amount && Number(amount) > data.available)}
            helperText={amount && Number(amount) > data.available ? '사용 가능 금액을 확인해 주세요.' : undefined}
            slotProps={{ htmlInput: { min: 1, step: 1, inputMode: 'numeric' } }} />
          <Button type="submit" disabled={!canSpend || busy} variant="contained" sx={{ flexShrink: 0 }}>결제 기록</Button>
        </Stack>
        {submitError && <Alert severity="error">{submitError}</Alert>}
        {data.entries.length > 0 && (
          <Box>
            <Typography component="h3" fontWeight={700}>이번 달 배달 기록</Typography>
            {data.entries.map((entry) => (
              <Stack key={entry.id} direction="row" justifyContent="space-between" sx={{ py: 0.5 }}>
                <Typography variant="body2">{entry.date}</Typography>
                <Typography variant="body2">{amountLabel(entry.amount)}</Typography>
              </Stack>
            ))}
          </Box>
        )}
      </Stack>
    </Card>
  )
}
