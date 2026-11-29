import { useState } from 'react'
import CheckRounded from '@mui/icons-material/CheckRounded'
import ContentCopyRounded from '@mui/icons-material/ContentCopyRounded'
import ExpandLessRounded from '@mui/icons-material/ExpandLessRounded'
import ExpandMoreRounded from '@mui/icons-material/ExpandMoreRounded'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Collapse from '@mui/material/Collapse'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import Typography from '@mui/material/Typography'
import { alpha } from '@mui/material/styles'
import { DATA_CHANGED_EVENT } from '../../api/client.js'
import { applyImport, fetchImportPrompt, previewImport } from '../../api/odyssey.js'
import { tokens } from '../../app/theme.js'
import useApiData from '../../hooks/useApiData.js'
import ImportPreview from './ImportPreview.jsx'
import { IMPORT_TYPE } from './importMeta.js'

/** useApiData 는 참조가 바뀌지 않는 함수를 받아야 하므로 화면별 로더를 미리 만들어 둔다. */
const PROMPT_LOADERS = {
  TODO: () => fetchImportPrompt('TODO'),
  STUDY: () => fetchImportPrompt('STUDY'),
  JOB_APPLICATION: () => fetchImportPrompt('JOB_APPLICATION'),
}
const skipPrompt = () => Promise.resolve(null)

function StepTitle({ number, children }) {
  return (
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
      <Typography variant="subtitle2">{children}</Typography>
    </Stack>
  )
}

/**
 * 추가 팝업의 "ChatGPT로 입력" 탭 내용 (화면별 전용)
 * ① 이 화면 전용 프롬프트 복사 → ChatGPT 에 붙여넣고 자유롭게 말하기
 * ② 받은 답변 붙여넣기 → 미리보기 → 저장
 * @author seulgae
 * @version 1.0, 외부에서 프롬프트를 만든 경우 붙여넣기부터 진행
 * @see ImportPreview
 */
export default function ChatGptImportPanel({ target, onDone, pasteOnly = false, doneLabel = '해야 할 일 보기' }) {
  const { label, table } = IMPORT_TYPE[target]
  const prompt = useApiData(pasteOnly ? skipPrompt : PROMPT_LOADERS[target])
  const [showPrompt, setShowPrompt] = useState(false)
  const [copied, setCopied] = useState(false)
  const [step, setStep] = useState('paste')
  const [rawText, setRawText] = useState('')
  const [preview, setPreview] = useState(null)
  const [result, setResult] = useState(null)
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

  const copyPrompt = () =>
    run(async () => {
      await navigator.clipboard.writeText(prompt.data.prompt)
      setCopied(true)
    })

  const pasteFromClipboard = () =>
    run(async () => {
      setRawText(await navigator.clipboard.readText())
    })

  const showPreview = () =>
    run(async () => {
      setPreview(await previewImport(target, rawText))
      setStep('preview')
    })

  const save = () =>
    run(async () => {
      setResult(await applyImport(target, rawText))
      setStep('done')
      window.dispatchEvent(new Event(DATA_CHANGED_EVENT))
    })

  const canSave = preview && preview.errors.length === 0 && preview.createCount + preview.updateCount > 0

  const errorAlert = error && (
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
  )

  if (step === 'done' && result) {
    return (
      <Stack spacing={2} sx={{ py: 4, alignItems: 'center', textAlign: 'center' }}>
        <Box
          sx={{
            width: 56,
            height: 56,
            borderRadius: '50%',
            display: 'grid',
            placeItems: 'center',
            bgcolor: alpha(tokens.accent, 0.12),
            color: 'primary.main',
          }}
        >
          <CheckRounded />
        </Box>
        <Typography variant="h6">저장했습니다</Typography>
        <Typography color="text.secondary">
          {label}: 신규 {result.createdCount}건 · 수정 {result.updatedCount}건
        </Typography>
        <Button variant="contained" onClick={onDone}>
          {pasteOnly ? doneLabel : '확인'}
        </Button>
      </Stack>
    )
  }

  if (step === 'preview' && preview) {
    return (
      <Stack spacing={2}>
        {errorAlert}
        <ImportPreview preview={preview} />
        <Stack direction="row" spacing={1} sx={{ justifyContent: 'space-between', pt: 1 }}>
          <Button color="inherit" onClick={() => setStep('paste')} disabled={busy}>
            다시 붙여넣기
          </Button>
          <Button variant="contained" onClick={save} disabled={busy || !canSave}>
            {canSave
              ? `${preview.createCount + preview.updateCount}건 저장`
              : preview.errors.length > 0
                ? `오류 ${preview.errors.length}건 수정 필요`
                : '바뀌는 내용 없음'}
          </Button>
        </Stack>
      </Stack>
    )
  }

  return (
    <Stack spacing={2.5}>
      {errorAlert}

      {!pasteOnly && <Stack spacing={1.25} sx={{ p: 2, borderRadius: `${tokens.radiusBlock}px`, bgcolor: alpha(tokens.accent, 0.05) }}>
        <StepTitle number={1}>{label} 전용 프롬프트를 ChatGPT 에 붙여넣기</StepTitle>
        <Typography variant="body2" color="text.secondary">
          ChatGPT 프로젝트 지침(또는 대화 첫 메시지)에 한 번 붙여넣어 두면, 그 다음부터는 자유롭게 말하기만 하면 됩니다.
        </Typography>
        <Stack direction="row" spacing={1}>
          <Button
            variant="contained"
            size="small"
            startIcon={copied ? <CheckRounded /> : <ContentCopyRounded />}
            onClick={copyPrompt}
            disabled={!prompt.data || busy}
          >
            {copied ? '복사했습니다' : '프롬프트 복사'}
          </Button>
          <Button
            size="small"
            onClick={() => setShowPrompt((open) => !open)}
            endIcon={showPrompt ? <ExpandLessRounded /> : <ExpandMoreRounded />}
            disabled={!prompt.data}
          >
            내용 보기
          </Button>
        </Stack>
        {prompt.error && <Alert severity="error">{prompt.error.message}</Alert>}
        <Collapse in={showPrompt} unmountOnExit>
          <Box
            component="pre"
            sx={{
              m: 0,
              p: 1.5,
              borderRadius: 2,
              bgcolor: 'background.paper',
              border: `1px solid ${tokens.line}`,
              fontFamily: tokens.fontMono,
              fontSize: 12,
              whiteSpace: 'pre-wrap',
              wordBreak: 'break-word',
              maxHeight: 280,
              overflow: 'auto',
            }}
          >
            {prompt.data?.prompt}
          </Box>
        </Collapse>
      </Stack>}

      <Stack spacing={1.25}>
        {pasteOnly ? <Typography variant="body2">AI가 반환한 JSON을 붙여넣고 등록할 항목을 확인하세요.</Typography>
          : <StepTitle number={2}>ChatGPT 답변 붙여넣기</StepTitle>}
        <TextField
          label={pasteOnly ? '개발 과제 JSON' : 'ChatGPT 답변'}
          value={rawText}
          onChange={(event) => setRawText(event.target.value)}
          multiline
          minRows={8}
          maxRows={16}
          placeholder={'```json\n{ "version": 1, ... }\n```'}
          helperText={pasteOnly ? 'AI 답변에서 JSON 코드 블록을 복사해 붙여넣으세요. 미리보기에서 확인한 뒤 저장합니다.'
            : `앞뒤 설명 문장이 섞여 있어도 괜찮습니다. 저장 위치: ${table}`}
          slotProps={{ htmlInput: { style: { fontFamily: 'monospace', fontSize: 13 } } }}
        />
        <Stack direction="row" spacing={1} sx={{ justifyContent: 'space-between' }}>
          <Button size="small" variant="outlined" onClick={pasteFromClipboard} disabled={busy}>
            클립보드에서 붙여넣기
          </Button>
          <Button variant="contained" onClick={showPreview} disabled={busy || rawText.trim() === ''}>
            미리보기
          </Button>
        </Stack>
      </Stack>
    </Stack>
  )
}
