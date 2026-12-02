import { useState } from 'react'
import CheckRounded from '@mui/icons-material/CheckRounded'
import ContentCopyRounded from '@mui/icons-material/ContentCopyRounded'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Dialog from '@mui/material/Dialog'
import DialogActions from '@mui/material/DialogActions'
import DialogContent from '@mui/material/DialogContent'
import DialogTitle from '@mui/material/DialogTitle'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import Typography from '@mui/material/Typography'
import useMediaQuery from '@mui/material/useMediaQuery'
import { useTheme } from '@mui/material/styles'
import { addArticleAiReply, fetchArticleDiscussionPrompt } from '../../api/odyssey.js'
import { tokens } from '../../app/theme.js'

/**
 * 기사 토론 AI 답변 받기 팝업.
 * ① 기사·내 코멘트·지금까지의 토론으로 만든 프롬프트 복사 → AI 에 붙여넣기
 * ② AI 가 준 결과(```json)를 붙여넣으면 토론에 이어진다
 * 첫 답변에서는 AI 가 기사 요약을 원문과 대조하고 논점 5가지를 정리한다.
 * @author seulgae
 * @version 1.0, 업계 기사 스크랩·토론
 * @see "ArticleDetailPage"
 * @param {object} props
 * @param {number} props.articleId 기사 ID
 * @param {boolean} props.first 아직 AI 답변이 없는지
 * @param {() => void} props.onClose 닫기
 * @param {(article: object) => void} props.onSaved 저장한 뒤 (상세 데이터)
 */
export default function DiscussionReplyDialog({ articleId, first, onClose, onSaved }) {
  const theme = useTheme()
  const fullScreen = useMediaQuery(theme.breakpoints.down('sm'))
  const [copied, setCopied] = useState(false)
  const [rawText, setRawText] = useState('')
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
      const { prompt } = await fetchArticleDiscussionPrompt(articleId)
      await navigator.clipboard.writeText(prompt)
      setCopied(true)
    })

  const save = () => run(async () => onSaved(await addArticleAiReply(articleId, rawText)))

  return (
    <Dialog open onClose={busy ? undefined : onClose} fullScreen={fullScreen} fullWidth maxWidth="sm">
      <DialogTitle>AI 와 토론하기</DialogTitle>
      <DialogContent dividers>
        <Stack spacing={2}>
          {error && (
            <Alert severity="error">
              {error.message}
              {error.details?.length > 0 && (
                <Box component="ul" sx={{ m: 0, mt: 0.5, pl: 2.5 }}>
                  {error.details.map((detail) => <li key={detail}>{detail}</li>)}
                </Box>
              )}
            </Alert>
          )}
          <Stack spacing={1}>
            <Typography variant="subtitle2">① 프롬프트 복사 → 웹 검색이 되는 AI 에 붙여넣기</Typography>
            <Typography variant="body2" color="text.secondary">
              {first
                ? 'AI 가 기사 원문을 확인해 요약이 맞는지 보고, 논점 5가지를 정리한 뒤 내 코멘트에 의견을 줘요.'
                : 'AI 가 내 마지막 메시지에 답하고, 생각을 넓힐 질문을 하나 던져요.'}
            </Typography>
            <Box>
              <Button variant="contained" size="small" startIcon={copied ? <CheckRounded /> : <ContentCopyRounded />}
                onClick={copy} disabled={busy}>
                {copied ? '복사했습니다' : '프롬프트 복사'}
              </Button>
            </Box>
          </Stack>
          <Stack spacing={1}>
            <Typography variant="subtitle2">② AI 가 준 결과 붙여넣기</Typography>
            <TextField multiline minRows={5} maxRows={12} value={rawText}
              placeholder={'```json\n{"version": 1, "reply": "..."}\n```'}
              onChange={(event) => setRawText(event.target.value)}
              slotProps={{ htmlInput: { style: { fontFamily: tokens.fontMono, fontSize: 13 } } }} />
          </Stack>
        </Stack>
      </DialogContent>
      <DialogActions>
        <Button color="inherit" onClick={onClose} disabled={busy}>닫기</Button>
        <Button variant="contained" onClick={save} disabled={busy || !rawText.trim()}>토론에 붙이기</Button>
      </DialogActions>
    </Dialog>
  )
}
