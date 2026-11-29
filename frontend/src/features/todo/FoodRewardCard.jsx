import { useCallback, useEffect, useState } from 'react'
import CardGiftcardOutlined from '@mui/icons-material/CardGiftcardOutlined'
import ChevronLeftRounded from '@mui/icons-material/ChevronLeftRounded'
import ChevronRightRounded from '@mui/icons-material/ChevronRightRounded'
import SettingsOutlined from '@mui/icons-material/SettingsOutlined'
import { Alert, Box, Button, Card, Dialog, DialogActions, DialogContent, DialogTitle, IconButton, LinearProgress, Stack, TextField, Typography } from '@mui/material'
import { apiGet, apiPost, apiPut } from '../../api/client.js'
import useMemberData from '../../hooks/useMemberData.js'

const amountLabel = (amount) => `${amount.toLocaleString('ko-KR')}원`

/**
 * 월간 조회 기준을 이전 또는 다음 달로 이동한다.
 * @param {string} month YYYY-MM 형식의 조회 월
 * @param {number} offset 이동할 달 수
 * @returns {string} 이동한 월
 */
function shiftMonth(month, offset) {
  const [year, number] = month.split('-').map(Number)
  return new Date(Date.UTC(year, number - 1 + offset, 1)).toISOString().slice(0, 7)
}

/**
 * 월간 완료 실적과 배달 보상, 식비 잔액을 보여준다.
 * @author seulgae
 * @version 1.0, 보상 적립 완료 건수 설정과 월 이동 정렬
 * @see "TodosPage"
 */
export default function FoodRewardCard({ todos }) {
  const [month, setMonth] = useState('')
  const [amount, setAmount] = useState('')
  const [foodAmount, setFoodAmount] = useState('')
  const [editingBudget, setEditingBudget] = useState(false)
  const [busy, setBusy] = useState(false)
  const [submitError, setSubmitError] = useState('')
  const [settings, setSettings] = useState(null)
  const [settingsError, setSettingsError] = useState('')
  const fetchReward = useCallback(() => apiGet(month ? `/api/v1/rewards?month=${month}` : '/api/v1/rewards'), [month])
  const { data, error, loading, reload, isGuest } = useMemberData(fetchReward, null)

  useEffect(() => {
    if (!isGuest && todos) reload()
  }, [todos, reload, isGuest])

  useEffect(() => {
    if (isGuest || month) return undefined
    const id = window.setInterval(reload, 60_000)
    window.addEventListener('focus', reload)
    return () => {
      window.clearInterval(id)
      window.removeEventListener('focus', reload)
    }
  }, [month, reload, isGuest])

  /**
   * 배달 결제 또는 기존 식비를 저장하고 잔액을 갱신한다.
   * @param {boolean} existing 기존 식비 합계를 저장하는지 여부
   */
  const save = async (existing) => {
    setBusy(true)
    setSubmitError('')
    try {
      if (existing) {
        await apiPut(`/api/v1/rewards/food-budget?month=${data.month}`, { amount: Number(foodAmount) })
        setEditingBudget(false)
      } else {
        await apiPost('/api/v1/rewards/spend', { amount: Number(amount) })
        setAmount('')
      }
      reload()
    } catch (problem) {
      setSubmitError(problem.message)
    } finally {
      setBusy(false)
    }
  }

  /** 현재 월부터 적용할 적립 기준을 저장한다. */
  const saveSettings = async () => {
    setBusy(true)
    setSettingsError('')
    try {
      await apiPut('/api/v1/rewards/settings', { completionsPerReward: Number(settings) })
      setSettings(null)
      reload()
    } catch (problem) {
      setSettingsError(problem.message)
    } finally {
      setBusy(false)
    }
  }

  if (isGuest) return null
  if (error && (!data || (month && month !== data.month))) return (
    <Alert severity="warning" sx={{ mt: 2 }} action={<Button color="inherit" onClick={reload}>다시 시도</Button>}>
      배달 보상을 불러오지 못했어요.
    </Alert>
  )
  if (!data) return null

  const changingMonth = loading || Boolean(month && month !== data.month)
  const partial = data.completed % data.completionsPerReward
  const canSpend = /^\d+$/.test(amount) && Number(amount) > 0 && Number(amount) <= data.available
  const canSaveBudget = /^\d+$/.test(foodAmount) && Number(foodAmount) <= data.monthlyLimit - data.spent
  const canSaveSettings = /^\d+$/.test(settings ?? '') && Number(settings) >= 1 && Number(settings) <= 100
  const [year, number] = data.month.split('-')

  return (
    <Card component="section" aria-label="배달 보상" sx={{ mt: 2, p: { xs: 2, sm: 3 } }}>
      <Stack spacing={2.5}>
        <Stack direction="row" sx={{ gap: 1.25, alignItems: 'center', flexWrap: 'wrap', justifyContent: 'space-between' }}>
          <Stack direction="row" spacing={1} sx={{ alignItems: 'center' }}>
            <CardGiftcardOutlined color="primary" />
            <Box>
              <Typography component="h2" variant="h6">배달 보상</Typography>
              <Typography variant="body2" color="text.secondary">
                할 일 {data.completionsPerReward}건 완료마다 {amountLabel(data.rewardAmount)} 적립
              </Typography>
            </Box>
          </Stack>
          <Stack direction="row" sx={{ alignItems: 'center' }}>
            <IconButton aria-label="이전 달 보상" disabled={busy || changingMonth} onClick={() => {
              setEditingBudget(false)
              setMonth(shiftMonth(data.month, -1))
            }}><ChevronLeftRounded /></IconButton>
            <Typography variant="body2" fontWeight={700} sx={{ lineHeight: 1.2 }}>{year}년 {Number(number)}월</Typography>
            <IconButton aria-label="다음 달 보상" disabled={data.currentMonth || busy || changingMonth} onClick={() => {
              setEditingBudget(false)
              setMonth(shiftMonth(data.month, 1))
            }}><ChevronRightRounded /></IconButton>
            {data.currentMonth && <IconButton aria-label="보상 설정" disabled={busy || changingMonth} onClick={() => {
              setSettingsError('')
              setSettings(String(data.completionsPerReward))
            }}><SettingsOutlined /></IconButton>}
          </Stack>
        </Stack>
        <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: 'repeat(2, minmax(0, 1fr))' }, gap: 1 }}>
          <Box sx={{ bgcolor: '#14594f', color: '#fff', p: 1.5, borderRadius: 1 }}>
            <Typography variant="body2">배달 보상 사용 가능</Typography>
            <Typography variant="h5">{amountLabel(data.available)}</Typography>
            <Typography variant="body2">적립 {amountLabel(data.earned)} · 배달 결제 {amountLabel(data.spent)}</Typography>
          </Box>
          <Box sx={{ bgcolor: '#eef6f3', p: 1.5, borderRadius: 1 }}>
            <Typography variant="body2">이달 식비 잔액</Typography>
            <Typography variant="h5">{amountLabel(data.budgetRemaining)}</Typography>
            <Typography variant="body2">
              사용 {amountLabel(data.previousSpend + data.spent)} / {amountLabel(data.monthlyLimit)}
            </Typography>
          </Box>
        </Box>
        <Box>
          <Stack direction="row" sx={{ gap: 1, justifyContent: 'space-between', flexWrap: 'wrap', mb: 0.75 }}>
            <Typography variant="body2" fontWeight={700}>이달 할 일 {data.completed}건 완료</Typography>
            <Typography variant="body2" color="text.secondary">다음 적립까지 {data.completionsPerReward - partial}건</Typography>
          </Stack>
          <LinearProgress variant="determinate" value={partial * 100 / data.completionsPerReward} aria-label="다음 보상 적립 진행률" />
        </Box>
        {data.currentMonth && (
          <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1} component="form" onSubmit={(event) => {
            event.preventDefault()
            if (canSpend && !busy && !changingMonth) void save(false)
          }}>
            <TextField type="number" label="배달 결제액 (원)" value={amount} onChange={(event) => setAmount(event.target.value)}
              error={Boolean(amount && Number(amount) > data.available)}
              helperText={amount && Number(amount) > data.available ? '사용 가능 금액을 확인해 주세요.' : undefined}
              slotProps={{ htmlInput: { min: 1, step: 1, inputMode: 'numeric' } }} />
            <Button type="submit" disabled={!canSpend || busy || changingMonth} variant="contained" sx={{ flexShrink: 0 }}>결제 기록</Button>
          </Stack>
        )}
        {editingBudget ? (
          <Stack spacing={1} component="form" onSubmit={(event) => {
            event.preventDefault()
            if (canSaveBudget && !busy && !changingMonth) void save(true)
          }}>
            <TextField type="number" label="기존 식비 합계 (원)" value={foodAmount}
              helperText="위에 기록된 배달 결제액을 제외한 이달 식비 합계예요."
              onChange={(event) => setFoodAmount(event.target.value)}
              slotProps={{ htmlInput: { min: 0, max: data.monthlyLimit - data.spent, step: 1, inputMode: 'numeric' } }} />
            <Stack direction="row" spacing={1} sx={{ justifyContent: 'flex-end' }}>
              <Button disabled={busy || changingMonth} onClick={() => setFoodAmount(String(data.monthlyLimit - data.spent))}>
                한도 모두 사용
              </Button>
              <Button onClick={() => setEditingBudget(false)} disabled={busy}>취소</Button>
              <Button type="submit" variant="outlined" disabled={!canSaveBudget || busy || changingMonth}>식비 합계 저장</Button>
            </Stack>
          </Stack>
        ) : (
          <Button sx={{ alignSelf: 'flex-start' }} disabled={busy || changingMonth} onClick={() => {
            setFoodAmount(String(data.previousSpend))
            setEditingBudget(true)
          }}>기존 식비 기록</Button>
        )}
        {submitError && <Alert severity="error">{submitError}</Alert>}
        {data.entries.length > 0 && (
          <Box>
            <Typography component="h3" fontWeight={700}>이달 배달 기록</Typography>
            {data.entries.map((entry) => (
              <Stack key={entry.id} direction="row" sx={{ justifyContent: 'space-between', py: 0.5 }}>
                <Typography variant="body2">{entry.date}</Typography>
                <Typography variant="body2">{amountLabel(entry.amount)}</Typography>
              </Stack>
            ))}
          </Box>
        )}
      </Stack>
      {settings !== null && (
        <Dialog open fullWidth maxWidth="xs" onClose={() => !busy && setSettings(null)} aria-labelledby="food-reward-settings-title">
          <DialogTitle id="food-reward-settings-title">보상 설정</DialogTitle>
          <Box component="form" onSubmit={(event) => {
            event.preventDefault()
            if (canSaveSettings && !busy) void saveSettings()
          }}>
            <DialogContent>
              <TextField type="number" label="적립에 필요한 할 일 완료 건수" value={settings}
                onChange={(event) => setSettings(event.target.value)}
                slotProps={{ htmlInput: { min: 1, max: 100, step: 1, inputMode: 'numeric' } }}
                helperText={`완료 기준마다 ${amountLabel(data.rewardAmount)} 적립됩니다. 변경 시 이번 달 적립액을 다시 계산합니다.`} />
              {settingsError && <Alert severity="error" sx={{ mt: 1 }}>{settingsError}</Alert>}
            </DialogContent>
            <DialogActions>
              <Button onClick={() => setSettings(null)} disabled={busy}>취소</Button>
              <Button type="submit" variant="contained" disabled={!canSaveSettings || busy}>저장</Button>
            </DialogActions>
          </Box>
        </Dialog>
      )}
    </Card>
  )
}
