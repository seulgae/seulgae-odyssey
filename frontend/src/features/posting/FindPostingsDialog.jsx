import { useEffect, useState } from 'react'
import CheckRounded from '@mui/icons-material/CheckRounded'
import ContentCopyRounded from '@mui/icons-material/ContentCopyRounded'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Chip from '@mui/material/Chip'
import CircularProgress from '@mui/material/CircularProgress'
import Dialog from '@mui/material/Dialog'
import DialogActions from '@mui/material/DialogActions'
import DialogContent from '@mui/material/DialogContent'
import DialogTitle from '@mui/material/DialogTitle'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import Typography from '@mui/material/Typography'
import useMediaQuery from '@mui/material/useMediaQuery'
import { alpha, useTheme } from '@mui/material/styles'
import { createJobPrompt, fetchJobFilter, importJobPostings, previewJobPostings } from '../../api/odyssey.js'
import { tokens } from '../../app/theme.js'
import JobFilterForm from './JobFilterForm.jsx'
import { EMPTY_FILTER } from './postingMeta.js'

function Step({ number, title, children }) {
  return (
    <Stack spacing={1.5} sx={{ p: 2, borderRadius: `${tokens.radiusBlock}px`, bgcolor: alpha(tokens.accent, 0.05) }}>
      <Stack direction="row" spacing={1} sx={{ alignItems: 'center' }}>
        <Box
          sx={{
            width: 22,
            height: 22,
            borderRadius: '50%',
            display: 'grid',
            placeItems: 'center',
            bgcolor: 'primary.main',
            color: '#fff',
            fontSize: 12,
            fontWeight: 800,
          }}
        >
          {number}
        </Box>
        <Typography variant="subtitle2">{title}</Typography>
      </Stack>
      {children}
    </Stack>
  )
}

/**
 * AI로 공고 찾기 팝업
 * ① 검색 조건 → 조건이 들어간 프롬프트 만들기·복사 (조건은 서버에 저장돼 다음에 그대로 쓴다)
 * ② AI 결과 붙여넣기 → 미리보기(신규·중복·오류) → 신규만 등록
 * @author seulgae
 * @version 1.0, 채용 공고
 */
export default function FindPostingsDialog({ onClose, onImported }) {
  const theme = useTheme()
  const fullScreen = useMediaQuery(theme.breakpoints.down('sm'))
  const [filter, setFilter] = useState(null)
  const [copied, setCopied] = useState(false)
  const [rawText, setRawText] = useState('')
  const [preview, setPreview] = useState(null)
  const [result, setResult] = useState(null)
  const [error, setError] = useState(null)
  const [busy, setBusy] = useState(false)

  useEffect(() => {
    let alive = true
    fetchJobFilter().then(
      (saved) => alive && setFilter({ ...EMPTY_FILTER, ...saved }),
      () => alive && setFilter(EMPTY_FILTER),
    )
    return () => {
      alive = false
    }
  }, [])

  const run = async (action) => {
    setBusy(true)
    setError(null)
    try {
      await action()
    } catch (e) {
      setError(e)
    } finally {
      setBusy(false)
    }
  }

  const copyPrompt = () =>
    run(async () => {
      const { prompt } = await createJobPrompt(filter)
      await navigator.clipboard.writeText(prompt)
      setCopied(true)
    })

  const check = () => run(async () => setPreview(await previewJobPostings(rawText)))

  const register = () =>
    run(async () => {
      setResult(await importJobPostings(rawText))
      onImported()
    })

  return (
    <Dialog open onClose={busy ? undefined : onClose} fullScreen={fullScreen} fullWidth maxWidth="sm">
      <DialogTitle>AI로 공고 찾기</DialogTitle>
      <DialogContent dividers>
        <Stack spacing={2}>
          {error && (
            <Alert severity="error">
              {error.message}
              {error.details?.length > 0 && (
                <Box component="ul" sx={{ m: 0, mt: 0.5, pl: 2.5 }}>
                  {error.details.map((detail) => (
                    <li key={detail}>{detail}</li>
                  ))}
                </Box>
              )}
            </Alert>
          )}
          {result ? (
            <Alert severity="success">
              새 공고 {result.createdCount}건을 등록했습니다.
              {result.duplicateCount > 0 && ` 이미 있던 ${result.duplicateCount}건은 건너뛰었어요.`}
              {result.errorCount > 0 && ` 형식이 틀린 ${result.errorCount}건은 빠졌어요.`}
            </Alert>
          ) : (
            <>
              <Step number={1} title="검색 조건으로 프롬프트 만들기 → AI 에 붙여넣기">
                {!filter ? (
                  <CircularProgress size={22} sx={{ alignSelf: 'center' }} />
                ) : (
                  <>
                    <JobFilterForm value={filter} onChange={(next) => { setFilter(next); setCopied(false) }} showCount />
                    <Box>
                      <Button
                        variant="contained"
                        size="small"
                        startIcon={copied ? <CheckRounded /> : <ContentCopyRounded />}
                        onClick={copyPrompt}
                        disabled={busy}
                      >
                        {copied ? '복사했습니다' : '프롬프트 만들기·복사'}
                      </Button>
                    </Box>
                    <Typography variant="caption" color="text.secondary">
                      웹 검색이 되는 AI(ChatGPT·Gemini·Claude 등)에 붙여넣으세요. 이 조건은 저장돼 다음에도 그대로 쓸 수 있어요.
                    </Typography>
                  </>
                )}
              </Step>

              <Step number={2} title="AI 결과 붙여넣기">
                <TextField
                  multiline
                  minRows={5}
                  maxRows={12}
                  placeholder={'```json\n{"version": 1, "postings": [...]}\n```'}
                  value={rawText}
                  onChange={(event) => {
                    setRawText(event.target.value)
                    setPreview(null)
                  }}
                  slotProps={{ htmlInput: { style: { fontFamily: tokens.fontMono, fontSize: 13 } } }}
                />
                {!preview ? (
                  <Box>
                    <Button variant="outlined" size="small" onClick={check} disabled={busy || !rawText.trim()}>
                      미리보기
                    </Button>
                  </Box>
                ) : (
                  <Stack spacing={1}>
                    <Typography variant="body2" sx={{ fontWeight: 700 }}>
                      신규 {preview.newCount}건 · 이미 있음 {preview.duplicateCount}건
                      {preview.errors.length > 0 && ` · 오류 ${preview.errors.length}건`}
                    </Typography>
                    <Stack spacing={0.75}>
                      {preview.rows.map((row) => (
                        <Stack key={row.index} direction="row" spacing={1} sx={{ alignItems: 'center', opacity: row.action === 'NEW' ? 1 : 0.55 }}>
                          <Chip size="small" label={row.action === 'NEW' ? '신규' : '이미 있음'} color={row.action === 'NEW' ? 'primary' : 'default'} />
                          <Typography variant="body2" noWrap sx={{ minWidth: 0 }}>
                            {row.companyName} · {row.positionTitle}
                          </Typography>
                        </Stack>
                      ))}
                    </Stack>
                    {preview.errors.length > 0 && (
                      <Alert severity="warning">
                        아래 공고는 빼고 등록합니다.
                        <Box component="ul" sx={{ m: 0, mt: 0.5, pl: 2.5 }}>
                          {preview.errors.map((message) => (
                            <li key={message}>{message}</li>
                          ))}
                        </Box>
                      </Alert>
                    )}
                  </Stack>
                )}
              </Step>
            </>
          )}
        </Stack>
      </DialogContent>
      <DialogActions>
        <Button color="inherit" onClick={onClose} disabled={busy}>
          {result ? '닫기' : '취소'}
        </Button>
        {!result && (
          <Button variant="contained" onClick={register} disabled={busy || !preview || preview.newCount === 0}>
            {preview ? `신규 ${preview.newCount}건 등록` : '등록'}
          </Button>
        )}
      </DialogActions>
    </Dialog>
  )
}
