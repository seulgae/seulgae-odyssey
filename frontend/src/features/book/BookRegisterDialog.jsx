import { useRef, useState } from 'react'
import CheckRounded from '@mui/icons-material/CheckRounded'
import ContentCopyRounded from '@mui/icons-material/ContentCopyRounded'
import UploadFileRounded from '@mui/icons-material/UploadFileRounded'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Checkbox from '@mui/material/Checkbox'
import Dialog from '@mui/material/Dialog'
import DialogActions from '@mui/material/DialogActions'
import DialogContent from '@mui/material/DialogContent'
import DialogTitle from '@mui/material/DialogTitle'
import FormControlLabel from '@mui/material/FormControlLabel'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import Typography from '@mui/material/Typography'
import useMediaQuery from '@mui/material/useMediaQuery'
import { alpha, useTheme } from '@mui/material/styles'
import { DATA_CHANGED_EVENT } from '../../api/client.js'
import { createBook, fetchBookPrompt, previewBook } from '../../api/odyssey.js'
import { tokens } from '../../app/theme.js'
import useApiData from '../../hooks/useApiData.js'
import { BOOK_CATEGORY } from './bookMeta.js'

const MAX_FILE_BYTES = 500 * 1024

function Step({ number, title, children }) {
  return (
    <Stack spacing={1.25} sx={{ p: 2, borderRadius: `${tokens.radiusBlock}px`, bgcolor: alpha(tokens.accent, 0.05) }}>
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
            flexShrink: 0,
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
 * 문제집 등록 팝업
 * ① "문제집 만들기" 프롬프트 복사 → GPT 에게 주제를 말한다
 * ② GPT 가 준 md 를 붙여넣거나 .md 파일을 고른다
 * ③ 미리보기(챕터·문제 수, 오류)를 확인하고 등록한다
 * @author seulgae
 * @version 1.0, 문제집 서재
 */
export default function BookRegisterDialog({ onClose, onCreated }) {
  const theme = useTheme()
  const fullScreen = useMediaQuery(theme.breakpoints.down('sm'))
  const prompt = useApiData(fetchBookPrompt)
  const fileInput = useRef(null)
  const [copied, setCopied] = useState(false)
  const [markdown, setMarkdown] = useState('')
  const [fileName, setFileName] = useState('')
  const [preview, setPreview] = useState(null)
  const [subscribe, setSubscribe] = useState(true)
  const [error, setError] = useState(null)
  const [busy, setBusy] = useState(false)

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

  const changeMarkdown = (text) => {
    setMarkdown(text)
    setPreview(null)
  }

  const copyPrompt = () =>
    run(async () => {
      await navigator.clipboard.writeText(prompt.data.prompt)
      setCopied(true)
    })

  const pickFile = (event) => {
    const file = event.target.files?.[0]
    event.target.value = ''
    if (!file) return
    if (file.size > MAX_FILE_BYTES) {
      setError(new Error('md 파일은 500KB 이하여야 합니다.'))
      return
    }
    run(async () => {
      changeMarkdown(await file.text())
      setFileName(file.name)
    })
  }

  const check = () => run(async () => setPreview(await previewBook(markdown)))

  const register = () =>
    run(async () => {
      const result = await createBook(markdown, subscribe)
      window.dispatchEvent(new Event(DATA_CHANGED_EVENT))
      onCreated(result.bookId)
    })

  const ready = preview && preview.errors.length === 0

  return (
    <Dialog open onClose={busy ? undefined : onClose} fullScreen={fullScreen} fullWidth maxWidth="sm">
      <DialogTitle>문제집 등록</DialogTitle>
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

          <Step number={1} title="문제집 만들기 프롬프트를 GPT 에 붙여넣기">
            <Typography variant="body2" color="text.secondary">
              GPT 가 주제·분야·분량을 물어본 뒤 정해진 양식의 md 를 만들어 줍니다.
            </Typography>
            <Box>
              <Button
                variant="contained"
                size="small"
                startIcon={copied ? <CheckRounded /> : <ContentCopyRounded />}
                onClick={copyPrompt}
                disabled={!prompt.data || busy}
              >
                {copied ? '복사했습니다' : '프롬프트 복사'}
              </Button>
            </Box>
            {prompt.error && <Alert severity="error">{prompt.error.message}</Alert>}
          </Step>

          <Step number={2} title="GPT 가 준 md 붙여넣기 (또는 .md 파일)">
            <TextField
              multiline
              minRows={6}
              maxRows={14}
              placeholder={'# 책 제목\n\n## 1장. ...\n```question\n{"type": "choice", ...}\n```'}
              value={markdown}
              onChange={(event) => {
                changeMarkdown(event.target.value)
                setFileName('')
              }}
              slotProps={{ htmlInput: { style: { fontFamily: tokens.fontMono, fontSize: 13 } } }}
            />
            <Stack direction="row" spacing={1} sx={{ alignItems: 'center' }}>
              <Button size="small" startIcon={<UploadFileRounded />} onClick={() => fileInput.current?.click()} disabled={busy}>
                .md 파일 선택
              </Button>
              {fileName && (
                <Typography variant="caption" color="text.secondary" noWrap>
                  {fileName}
                </Typography>
              )}
              <input ref={fileInput} type="file" accept=".md,.markdown,text/markdown,text/plain" hidden onChange={pickFile} />
            </Stack>
          </Step>

          <Step number={3} title="미리보기 확인">
            {!preview && (
              <Box>
                <Button variant="outlined" size="small" onClick={check} disabled={busy || !markdown.trim()}>
                  미리보기
                </Button>
              </Box>
            )}
            {preview && (
              <Stack spacing={1}>
                <Typography variant="subtitle1" sx={{ fontWeight: 700 }}>
                  {preview.title ?? '(제목 없음)'}
                </Typography>
                <Typography variant="body2" color="text.secondary">
                  {BOOK_CATEGORY[preview.category]?.label} · 챕터 {preview.chapterCount}개 · 문제 {preview.questionCount}개
                </Typography>
                {preview.chapterTitles.length > 0 && (
                  <Box component="ol" sx={{ m: 0, pl: 2.5, color: 'text.secondary', fontSize: 14 }}>
                    {preview.chapterTitles.slice(0, 12).map((title, index) => (
                      <li key={`${index}-${title}`}>{title}</li>
                    ))}
                    {preview.chapterTitles.length > 12 && <li>…</li>}
                  </Box>
                )}
                {preview.errors.length > 0 && (
                  <Alert severity="error">
                    양식 오류 {preview.errors.length}건 — GPT 에게 아래 내용을 알려 주고 다시 만들어 달라고 하세요.
                    <Box component="ul" sx={{ m: 0, mt: 0.5, pl: 2.5 }}>
                      {preview.errors.map((message) => (
                        <li key={message}>{message}</li>
                      ))}
                    </Box>
                  </Alert>
                )}
                {ready && (
                  <FormControlLabel
                    control={<Checkbox checked={subscribe} onChange={(event) => setSubscribe(event.target.checked)} />}
                    label="등록하고 바로 구독 (학습 진도에 추가)"
                  />
                )}
              </Stack>
            )}
          </Step>
        </Stack>
      </DialogContent>
      <DialogActions>
        <Button color="inherit" onClick={onClose} disabled={busy}>
          취소
        </Button>
        <Button variant="contained" onClick={register} disabled={busy || !ready}>
          등록
        </Button>
      </DialogActions>
    </Dialog>
  )
}
