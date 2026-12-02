import { useState } from 'react'
import CheckRounded from '@mui/icons-material/CheckRounded'
import ContentCopyRounded from '@mui/icons-material/ContentCopyRounded'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import Typography from '@mui/material/Typography'
import { tokens } from '../../app/theme.js'

/**
 * 오류 메시지와 상세 목록.
 * @param {object} props
 * @param {Error & { details?: string[] }} props.error 오류
 */
export function ProblemAlert({ error }) {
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
 * "① 프롬프트 복사 → ② 결과 붙여넣기" 두 단계 공통 화면.
 * @author seulgae
 * @version 1.1, 공통 컴포넌트로 이동 (장애 과제·오답 노트)
 * @param {object} props
 * @param {string} props.copyTitle ① 제목
 * @param {string} [props.copyHelp] ① 설명
 * @param {() => Promise<string>} props.loadPrompt 프롬프트를 만들어 돌려주는 함수
 * @param {boolean} props.disabled 진행 중
 * @param {string} props.rawText 붙여넣은 결과
 * @param {(text: string) => void} props.onRawText 결과 바뀜
 * @param {string} props.placeholder 붙여넣기 칸 예시
 * @param {(error: Error) => void} props.onError 복사 실패
 * @param {string} [props.pasteTitle] ② 제목
 */
export default function PromptPasteSteps({
  copyTitle, copyHelp, loadPrompt, disabled, rawText, onRawText, placeholder, onError, pasteTitle = '코딩 AI 가 준 결과 붙여넣기',
}) {
  const [copied, setCopied] = useState(false)
  const [copying, setCopying] = useState(false)

  const copy = async () => {
    setCopying(true)
    try {
      await navigator.clipboard.writeText(await loadPrompt())
      setCopied(true)
    } catch (e) {
      onError(e)
    } finally {
      setCopying(false)
    }
  }

  return (
    <>
      <Stack spacing={1}>
        <Typography variant="subtitle2">① {copyTitle}</Typography>
        {copyHelp && <Typography variant="body2" color="text.secondary">{copyHelp}</Typography>}
        <Box>
          <Button variant="contained" size="small" startIcon={copied ? <CheckRounded /> : <ContentCopyRounded />}
            onClick={copy} disabled={disabled || copying}>
            {copied ? '복사했습니다' : '프롬프트 복사'}
          </Button>
        </Box>
      </Stack>
      <Stack spacing={1}>
        <Typography variant="subtitle2">② {pasteTitle}</Typography>
        <TextField multiline minRows={5} maxRows={12} value={rawText} placeholder={placeholder}
          onChange={(event) => onRawText(event.target.value)}
          slotProps={{ htmlInput: { style: { fontFamily: tokens.fontMono, fontSize: 13 } } }} />
      </Stack>
    </>
  )
}
