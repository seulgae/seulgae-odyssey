import { useCallback, useEffect, useState } from 'react'
import CardGiftcardOutlined from '@mui/icons-material/CardGiftcardOutlined'
import ChevronLeftRounded from '@mui/icons-material/ChevronLeftRounded'
import ChevronRightRounded from '@mui/icons-material/ChevronRightRounded'
import DeleteOutlineRounded from '@mui/icons-material/DeleteOutlineRounded'
import EditOutlined from '@mui/icons-material/EditOutlined'
import SettingsOutlined from '@mui/icons-material/SettingsOutlined'
import { Alert, Box, Button, Card, Dialog, DialogActions, DialogContent, DialogTitle, IconButton, LinearProgress, Stack, TextField, Typography } from '@mui/material'
import { apiDelete, apiGet, apiPost, apiPut } from '../../api/client.js'
import useMemberData from '../../hooks/useMemberData.js'
import { todayString } from '../../utils/date.js'
import { tokens } from '../../app/theme.js'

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
 * 월간 완료 실적과 계획 달성 보상, 사용 내역을 보여준다.
 * @author seulgae
 * @version 1.2, 이달 사용 기록 수정·삭제
 * @see "TodosPage"
 */
export default function FoodRewardCard({ todos }) {
  const [month, setMonth] = useState('')
  const [amount, setAmount] = useState('')
  const [foodAmount, setFoodAmount] = useState('')
  const [foodDate, setFoodDate] = useState('')
  const [editingBudget, setEditingBudget] = useState(false)
  const [busy, setBusy] = useState(false)
  const [submitError, setSubmitError] = useState('')
  const [settings, setSettings] = useState(null)
  const [settingsError, setSettingsError] = useState('')
  const [editingEntry, setEditingEntry] = useState(null) // { id, amount, date } 고치는 중인 결제 기록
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
        await apiPut(`/api/v1/rewards/food-budget?month=${data.month}`, { amount: Number(foodAmount), spentOn: foodDate || null })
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

  /**
   * 요청을 보내고 잔액을 다시 불러온다. 실패하면 오류를 보여 준다.
   * @param {() => Promise<unknown>} action 요청
   * @returns {Promise<boolean>} 성공했는지
   */
  const run = async (action) => {
    setBusy(true)
    setSubmitError('')
    try {
      await action()
      reload()
      return true
    } catch (problem) {
      setSubmitError(problem.message)
      return false
    } finally {
      setBusy(false)
    }
  }

  /** 고친 결제 기록을 저장한다. */
  const saveEntry = async () => {
    const ok = await run(() => apiPut(`/api/v1/rewards/spend/${editingEntry.id}`,
      { amount: Number(editingEntry.amount), spentOn: editingEntry.date }))
    if (ok) setEditingEntry(null)
  }

  /**
   * 사용 기록 한 줄을 지운다. 기존 사용 금액은 0원으로 저장해 지운다.
   * @param {{ id: number|string, kind: string, amount: number, date: string }} entry 사용 기록
   */
  const removeEntry = (entry) => {
    if (!window.confirm(`${entry.date ?? ''} ${amountLabel(entry.amount)} 사용 기록을 삭제할까요?`)) return
    void run(() => entry.kind === 'PREVIOUS'
      ? apiPut(`/api/v1/rewards/food-budget?month=${data.month}`, { amount: 0, spentOn: null })
      : apiDelete(`/api/v1/rewards/spend/${entry.id}`))
  }

  /** 현재 월부터 적용할 완료 건수와 적립 금액을 저장한다. */
  const saveSettings = async () => {
    setBusy(true)
    setSettingsError('')
    try {
      await apiPut('/api/v1/rewards/settings', {
        completionsPerReward: Number(settings.completions),
        rewardAmount: Number(settings.amount),
      })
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
      계획 달성 보상을 불러오지 못했어요.
    </Alert>
  )
  if (!data) return null

  const changingMonth = loading || Boolean(month && month !== data.month)
  const partial = data.completed % data.completionsPerReward
  const canSpend = /^\d+$/.test(amount) && Number(amount) > 0 && Number(amount) <= data.available
  const today = todayString()
  const monthEnd = shiftMonth(data.month, 1) + '-01' > today ? today
    : new Date(Date.UTC(Number(data.month.slice(0, 4)), Number(data.month.slice(5, 7)), 0)).toISOString().slice(0, 10)
  const canSaveBudget = /^\d+$/.test(foodAmount) && Number(foodAmount) <= data.monthlyLimit - data.spent
    && (!foodDate || (foodDate.slice(0, 7) === data.month && foodDate <= today))
  const canSaveSettings = settings
    && /^\d+$/.test(settings.completions) && Number(settings.completions) >= 1 && Number(settings.completions) <= 100
    && /^\d+$/.test(settings.amount) && Number(settings.amount) >= 1 && Number(settings.amount) <= data.monthlyLimit
  const [year, number] = data.month.split('-')
  const editingOriginal = editingEntry && data.entries.find((e) => e.id === editingEntry.id)
  const canSaveEntry = editingEntry && /^\d+$/.test(editingEntry.amount) && Number(editingEntry.amount) >= 1
    && Number(editingEntry.amount) - (editingOriginal?.amount ?? 0) <= data.available
    && editingEntry.date?.slice(0, 7) === data.month && editingEntry.date <= today

  return (
    <Card component="section" aria-label="계획 달성 보상" sx={{ mt: 2, p: { xs: 2, sm: 3 } }}>
      <Stack spacing={2.5}>
        <Stack direction="row" sx={{ gap: 1.25, alignItems: 'center', flexWrap: 'wrap', justifyContent: 'space-between' }}>
          <Stack direction="row" spacing={1} sx={{ alignItems: 'center' }}>
            <CardGiftcardOutlined color="primary" />
            <Box>
              <Typography component="h2" variant="h6">계획 달성 보상</Typography>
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
            <Typography variant="body2" sx={{ fontWeight: 700, lineHeight: 1.2 }}>{year}년 {Number(number)}월</Typography>
            <IconButton aria-label="다음 달 보상" disabled={data.currentMonth || busy || changingMonth} onClick={() => {
              setEditingBudget(false)
              setMonth(shiftMonth(data.month, 1))
            }}><ChevronRightRounded /></IconButton>
            {data.currentMonth && <IconButton aria-label="보상 설정" disabled={busy || changingMonth} onClick={() => {
              setSettingsError('')
              setSettings({ completions: String(data.completionsPerReward), amount: String(data.rewardAmount) })
            }}><SettingsOutlined /></IconButton>}
          </Stack>
        </Stack>
        <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: 'repeat(2, minmax(0, 1fr))' }, gap: 1 }}>
          <Box sx={{ bgcolor: tokens.accentInk, color: '#fff', p: 1.5, borderRadius: 1 }}>
            <Typography variant="body2">보상 사용 가능액</Typography>
            <Typography variant="h5">{amountLabel(data.available)}</Typography>
            <Typography variant="body2">적립 {amountLabel(data.earned)} · 사용 {amountLabel(data.spent)}</Typography>
          </Box>
          <Box sx={{ bgcolor: tokens.accentSoft, p: 1.5, borderRadius: 1 }}>
            <Typography variant="body2">이달 예산 잔액</Typography>
            <Typography variant="h5">{amountLabel(data.budgetRemaining)}</Typography>
            <Typography variant="body2">
              사용 {amountLabel(data.previousSpend + data.spent)} / {amountLabel(data.monthlyLimit)}
            </Typography>
          </Box>
        </Box>
        <Box>
          <Stack direction="row" sx={{ gap: 1, justifyContent: 'space-between', flexWrap: 'wrap', mb: 0.75 }}>
            <Typography sx={{ fontWeight: 700 }} variant="body2">이달 할 일 {data.completed}건 완료</Typography>
            <Typography variant="body2" color="text.secondary">다음 적립까지 {data.completionsPerReward - partial}건</Typography>
          </Stack>
          <LinearProgress variant="determinate" value={partial * 100 / data.completionsPerReward} aria-label="다음 보상 적립 진행률" />
        </Box>
        {data.currentMonth && (
          <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1} component="form" onSubmit={(event) => {
            event.preventDefault()
            if (canSpend && !busy && !changingMonth) void save(false)
          }}>
            <TextField type="number" label="사용 결제액 (원)" value={amount} onChange={(event) => setAmount(event.target.value)}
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
            <TextField type="number" label="기존 사용 금액 (원)" value={foodAmount}
              helperText="이미 기록한 결제액을 제외한 이달 사용 금액의 합계예요."
              onChange={(event) => setFoodAmount(event.target.value)}
              slotProps={{ htmlInput: { min: 0, max: data.monthlyLimit - data.spent, step: 1, inputMode: 'numeric' } }} />
            <TextField type="date" label="사용한 날" value={foodDate}
              onChange={(event) => setFoodDate(event.target.value)}
              helperText="이달 사용 기록에 이 날짜로 빨간색 표시돼요."
              slotProps={{ inputLabel: { shrink: true }, htmlInput: { min: `${data.month}-01`, max: monthEnd } }} />
            <Stack direction="row" spacing={1} sx={{ justifyContent: 'flex-end' }}>
              <Button disabled={busy || changingMonth} onClick={() => setFoodAmount(String(data.monthlyLimit - data.spent))}>
                한도 모두 사용
              </Button>
              <Button onClick={() => setEditingBudget(false)} disabled={busy}>취소</Button>
              <Button type="submit" variant="outlined" disabled={!canSaveBudget || busy || changingMonth}>기존 사용 금액 저장</Button>
            </Stack>
          </Stack>
        ) : (
          <Button sx={{ alignSelf: 'flex-start' }} disabled={busy || changingMonth} onClick={() => {
            setFoodAmount(String(data.previousSpend))
            setFoodDate(data.previousSpendOn ?? monthEnd)
            setEditingBudget(true)
          }}>기존 사용 금액 기록</Button>
        )}
        {submitError && <Alert severity="error">{submitError}</Alert>}
        {data.entries.length > 0 && (
          <Box>
            <Typography sx={{ fontWeight: 700 }} component="h3">이달 사용 기록</Typography>
            {data.entries.map((entry) => {
              // 기존 사용 금액(미리 쓴 돈)은 빨간색으로 구분한다
              const previous = entry.kind === 'PREVIOUS'
              const color = previous ? 'error.main' : 'text.primary'
              if (editingEntry?.id === entry.id) {
                return (
                  <Stack key={entry.id} component="form" direction={{ xs: 'column', sm: 'row' }}
                    sx={{ gap: 1, py: 1, alignItems: { sm: 'center' } }} onSubmit={(event) => {
                      event.preventDefault()
                      if (canSaveEntry && !busy) void saveEntry()
                    }}>
                    <TextField type="date" label="사용한 날" value={editingEntry.date}
                      onChange={(event) => setEditingEntry({ ...editingEntry, date: event.target.value })}
                      slotProps={{ inputLabel: { shrink: true }, htmlInput: { min: `${data.month}-01`, max: monthEnd } }} />
                    <TextField type="number" label="결제액 (원)" value={editingEntry.amount}
                      onChange={(event) => setEditingEntry({ ...editingEntry, amount: event.target.value })}
                      error={Boolean(editingEntry.amount) && !canSaveEntry}
                      helperText={Boolean(editingEntry.amount) && !canSaveEntry ? '사용 가능 금액·날짜를 확인해 주세요.' : undefined}
                      slotProps={{ htmlInput: { min: 1, step: 1, inputMode: 'numeric' } }} />
                    <Stack direction="row" spacing={1} sx={{ flexShrink: 0, justifyContent: 'flex-end' }}>
                      <Button onClick={() => setEditingEntry(null)} disabled={busy}>취소</Button>
                      <Button type="submit" variant="contained" disabled={!canSaveEntry || busy}>저장</Button>
                    </Stack>
                  </Stack>
                )
              }
              return (
                <Stack key={entry.id} direction="row" sx={{ justifyContent: 'space-between', alignItems: 'center', py: 0.25, gap: 1 }}>
                  <Typography variant="body2" sx={{ color, flex: 1 }}>
                    {entry.date ?? '날짜 미기록'}{previous && ' · 기존 사용'}
                  </Typography>
                  <Typography variant="body2" sx={{ color, fontWeight: previous ? 700 : 400 }}>
                    {amountLabel(entry.amount)}
                  </Typography>
                  <IconButton size="small" aria-label={`${entry.date ?? ''} 사용 기록 수정`} disabled={busy || changingMonth}
                    onClick={() => {
                      setSubmitError('')
                      if (previous) {
                        setEditingEntry(null)
                        setFoodAmount(String(data.previousSpend))
                        setFoodDate(data.previousSpendOn ?? monthEnd)
                        setEditingBudget(true)
                      } else {
                        setEditingBudget(false)
                        setEditingEntry({ id: entry.id, amount: String(entry.amount), date: entry.date })
                      }
                    }}>
                    <EditOutlined fontSize="small" />
                  </IconButton>
                  <IconButton size="small" aria-label={`${entry.date ?? ''} 사용 기록 삭제`} disabled={busy || changingMonth}
                    onClick={() => removeEntry(entry)}>
                    <DeleteOutlineRounded fontSize="small" />
                  </IconButton>
                </Stack>
              )
            })}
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
              <Stack spacing={2}>
                <TextField type="number" label="적립에 필요한 할 일 완료 건수" value={settings.completions}
                  onChange={(event) => setSettings({ ...settings, completions: event.target.value })}
                  slotProps={{ htmlInput: { min: 1, max: 100, step: 1, inputMode: 'numeric' } }} />
                <TextField type="number" label="기준 달성 시 적립 금액 (원)" value={settings.amount}
                  onChange={(event) => setSettings({ ...settings, amount: event.target.value })}
                  slotProps={{ htmlInput: { min: 1, max: data.monthlyLimit, step: 1, inputMode: 'numeric' } }}
                  helperText="변경하면 이번 달 적립액을 다시 계산해요." />
                {settingsError && <Alert severity="error">{settingsError}</Alert>}
              </Stack>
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
