import { useState } from 'react'
import CheckRounded from '@mui/icons-material/CheckRounded'
import ContentCopyRounded from '@mui/icons-material/ContentCopyRounded'
import OpenInNewRounded from '@mui/icons-material/OpenInNewRounded'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Card from '@mui/material/Card'
import CardActionArea from '@mui/material/CardActionArea'
import Chip from '@mui/material/Chip'
import Dialog from '@mui/material/Dialog'
import DialogActions from '@mui/material/DialogActions'
import DialogContent from '@mui/material/DialogContent'
import DialogTitle from '@mui/material/DialogTitle'
import Link from '@mui/material/Link'
import MenuItem from '@mui/material/MenuItem'
import Radio from '@mui/material/Radio'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import Typography from '@mui/material/Typography'
import useMediaQuery from '@mui/material/useMediaQuery'
import { useTheme } from '@mui/material/styles'
import { fetchArticleFindPrompt, pickArticle, previewArticles } from '../../api/odyssey.js'
import { tokens } from '../../app/theme.js'

const KEYWORDS_KEY = 'odyssey.articleKeywords'
const DEFAULT_KEYWORDS = 'Java, Spring, AI 백엔드 개발, 개발자 채용 시장'
const PERIODS = [
  { value: 7, label: '최근 1주' },
  { value: 30, label: '최근 1달' },
  { value: 90, label: '최근 3달' },
]

/**
 * 오류 메시지와 상세 목록을 보여 준다.
 * @param {object} props
 * @param {Error & { details?: string[] }} props.error 오류
 */
function ErrorAlert({ error }) {
  return (
    <Alert severity="error">
      {error.message}
      {error.details?.length > 0 && (
        <Box component="ul" sx={{ m: 0, mt: 0.5, pl: 2.5 }}>
          {error.details.map((detail) => <li key={detail}>{detail}</li>)}
        </Box>
      )}
    </Alert>
  )
}

/**
 * "AI 로 기사 찾기" 팝업 (ChatGPT·Gemini·Claude 등 웹 검색이 되는 AI 든)
 * ① 관심 키워드·기간으로 만든 프롬프트 복사 → AI 에 붙여넣기
 * ② AI 가 준 결과(```json, 기사 후보 5건) 붙여넣기 → 후보 보기
 * ③ 후보 중 하나를 골라 스크랩 → 상세 화면에서 코멘트·토론
 * @author seulgae
 * @version 1.0, 업계 기사 스크랩·토론
 * @see "ArticlesPage"
 * @param {object} props
 * @param {() => void} props.onClose 닫기
 * @param {(article: object) => void} props.onPicked 스크랩한 뒤 (상세 데이터)
 */
export default function FindArticlesDialog({ onClose, onPicked }) {
  const theme = useTheme()
  const fullScreen = useMediaQuery(theme.breakpoints.down('sm'))
  const [keywords, setKeywords] = useState(() => localStorage.getItem(KEYWORDS_KEY) ?? DEFAULT_KEYWORDS)
  const [days, setDays] = useState(30)
  const [copied, setCopied] = useState(false)
  const [rawText, setRawText] = useState('')
  const [preview, setPreview] = useState(null)
  const [picked, setPicked] = useState(null)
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

  const copy = () =>
    run(async () => {
      const list = keywords.split(',').map((k) => k.trim()).filter(Boolean)
      localStorage.setItem(KEYWORDS_KEY, list.join(', '))
      const { prompt } = await fetchArticleFindPrompt(list, days)
      await navigator.clipboard.writeText(prompt)
      setCopied(true)
    })

  const showCandidates = () =>
    run(async () => {
      const result = await previewArticles(rawText)
      setPreview(result)
      setPicked(result.candidates.find((c) => !c.duplicate)?.number ?? null)
    })

  const save = () =>
    run(async () => {
      const article = await pickArticle(rawText, picked)
      onPicked(article)
    })

  return (
    <Dialog open onClose={busy ? undefined : onClose} fullScreen={fullScreen} fullWidth maxWidth="md">
      <DialogTitle>AI로 업계 기사 찾기</DialogTitle>
      <DialogContent dividers>
        <Stack spacing={2.5}>
          {error && <ErrorAlert error={error} />}

          {!preview && (
            <>
              <Stack spacing={1.25}>
                <Typography variant="subtitle2">① 프롬프트 복사 → 웹 검색이 되는 AI(ChatGPT·Gemini·Claude 등)에 붙여넣기</Typography>
                <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1.25}>
                  <TextField size="small" label="관심 키워드 (쉼표로 구분)" value={keywords} sx={{ flex: 1 }}
                    onChange={(event) => {
                      setKeywords(event.target.value)
                      setCopied(false)
                    }} />
                  <TextField select size="small" label="기간" value={days} sx={{ minWidth: 120 }}
                    onChange={(event) => {
                      setDays(Number(event.target.value))
                      setCopied(false)
                    }}>
                    {PERIODS.map((p) => <MenuItem key={p.value} value={p.value}>{p.label}</MenuItem>)}
                  </TextField>
                </Stack>
                <Box>
                  <Button variant="contained" size="small" startIcon={copied ? <CheckRounded /> : <ContentCopyRounded />}
                    onClick={copy} disabled={busy}>
                    {copied ? '복사했습니다' : '프롬프트 복사'}
                  </Button>
                </Box>
                <Typography variant="caption" color="text.secondary">
                  AI 가 서로 다른 주제의 기사 후보 5건을 찾아 줘요. 이미 스크랩한 기사는 빼 달라고 함께 적어 보내요.
                </Typography>
              </Stack>
              <Stack spacing={1}>
                <Typography variant="subtitle2">② AI 가 준 결과 붙여넣기</Typography>
                <TextField multiline minRows={5} maxRows={12} value={rawText}
                  placeholder={'```json\n{"version": 1, "articles": [...]}\n```'}
                  onChange={(event) => setRawText(event.target.value)}
                  slotProps={{ htmlInput: { style: { fontFamily: tokens.fontMono, fontSize: 13 } } }} />
              </Stack>
            </>
          )}

          {preview && (
            <Stack spacing={1.25}>
              <Typography variant="subtitle2">③ 스크랩할 기사 하나 고르기</Typography>
              {preview.errors.length > 0 && (
                <Alert severity="warning">
                  읽지 못한 후보가 있어요.
                  <Box component="ul" sx={{ m: 0, mt: 0.5, pl: 2.5 }}>
                    {preview.errors.map((e) => <li key={e}>{e}</li>)}
                  </Box>
                </Alert>
              )}
              {preview.candidates.length === 0 && (
                <Typography color="text.secondary">고를 수 있는 후보가 없어요. AI 에게 다시 찾아 달라고 해 보세요.</Typography>
              )}
              {preview.candidates.map((c) => {
                const selected = picked === c.number
                return (
                  <Card key={c.number} variant="outlined"
                    sx={{ borderColor: selected ? 'primary.main' : undefined, opacity: c.duplicate ? 0.55 : 1 }}>
                    <CardActionArea disabled={c.duplicate || busy} onClick={() => setPicked(c.number)}
                      sx={{ p: 1.5, display: 'flex', alignItems: 'flex-start', gap: 1 }}>
                      <Radio checked={selected} disabled={c.duplicate} size="small" sx={{ p: 0.5 }}
                        slotProps={{ input: { 'aria-label': `${c.title} 고르기` } }} />
                      <Box sx={{ minWidth: 0, flex: 1 }}>
                        <Typography sx={{ fontWeight: 700, overflowWrap: 'anywhere' }}>{c.title}</Typography>
                        <Typography variant="caption" color="text.secondary" component="div">
                          {[c.source, c.publishedOn].filter(Boolean).join(' · ')}
                        </Typography>
                        {c.summary && (
                          <Typography variant="body2" sx={{ mt: 0.75, whiteSpace: 'pre-line' }}>{c.summary}</Typography>
                        )}
                        {c.whyItMatters && (
                          <Typography variant="body2" color="primary.dark" sx={{ mt: 0.75 }}>💡 {c.whyItMatters}</Typography>
                        )}
                        <Stack direction="row" useFlexGap sx={{ mt: 0.75, gap: 0.5, flexWrap: 'wrap', alignItems: 'center' }}>
                          {c.duplicate && <Chip size="small" label="이미 스크랩함" />}
                          {c.tags.map((tag) => <Chip key={tag} size="small" variant="outlined" label={tag} />)}
                        </Stack>
                      </Box>
                    </CardActionArea>
                    <Box sx={{ px: 1.5, pb: 1 }}>
                      <Link href={c.url} target="_blank" rel="noopener noreferrer" variant="caption"
                        sx={{ display: 'inline-flex', alignItems: 'center', gap: 0.25 }}>
                        원문 열기 <OpenInNewRounded sx={{ fontSize: 14 }} />
                      </Link>
                    </Box>
                  </Card>
                )
              })}
            </Stack>
          )}
        </Stack>
      </DialogContent>
      <DialogActions>
        {preview && (
          <Button color="inherit" onClick={() => setPreview(null)} disabled={busy} sx={{ mr: 'auto' }}>
            다시 붙여넣기
          </Button>
        )}
        <Button color="inherit" onClick={onClose} disabled={busy}>닫기</Button>
        {!preview && (
          <Button variant="contained" onClick={showCandidates} disabled={busy || !rawText.trim()}>후보 보기</Button>
        )}
        {preview && (
          <Button variant="contained" onClick={save} disabled={busy || picked == null}>이 기사 스크랩</Button>
        )}
      </DialogActions>
    </Dialog>
  )
}
