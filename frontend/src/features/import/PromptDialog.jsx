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
import Typography from '@mui/material/Typography'
import useMediaQuery from '@mui/material/useMediaQuery'
import { useTheme } from '@mui/material/styles'
import { fetchImportPrompt } from '../../api/odyssey.js'
import { tokens } from '../../app/theme.js'
import LoadState from '../../components/common/LoadState.jsx'
import useApiData from '../../hooks/useApiData.js'

/** ChatGPT 에 한 번 학습시켜 둘 지시문 (서버의 prompts/chatgpt-import-prompt.md) */
export default function PromptDialog({ onClose }) {
  const theme = useTheme()
  const fullScreen = useMediaQuery(theme.breakpoints.down('sm'))
  const { data, error, loading, reload } = useApiData(fetchImportPrompt)
  const [copied, setCopied] = useState(false)

  const copy = async () => {
    await navigator.clipboard.writeText(data.prompt)
    setCopied(true)
  }

  return (
    <Dialog open onClose={onClose} fullScreen={fullScreen} fullWidth maxWidth="md">
      <DialogTitle sx={{ fontWeight: 700 }}>ChatGPT 프롬프트</DialogTitle>
      <DialogContent dividers>
        <Alert severity="info" sx={{ mb: 2 }}>
          ChatGPT 의 <b>프로젝트 지침</b>(또는 GPTs 지침)에 아래 내용을 한 번 붙여넣어 두세요. 그 다음부터는 그 대화에서
          자유롭게 말하고, 받은 답변을 앱의 <b>ChatGPT 붙여넣기</b>에 그대로 붙여넣으면 됩니다.
        </Alert>
        <LoadState loading={loading} error={error} data={data} onRetry={reload} />
        {data && (
          <Box
            component="pre"
            sx={{
              m: 0,
              p: 2,
              borderRadius: `${tokens.radiusBlock}px`,
              bgcolor: tokens.surfaceSoft,
              fontFamily: tokens.fontMono,
              fontSize: 12.5,
              whiteSpace: 'pre-wrap',
              wordBreak: 'break-word',
              maxHeight: { sm: 420 },
              overflow: 'auto',
            }}
          >
            {data.prompt}
          </Box>
        )}
      </DialogContent>
      <DialogActions sx={{ px: 3, py: 2 }}>
        {copied && (
          <Typography variant="body2" color="primary" sx={{ mr: 'auto' }}>
            복사했습니다.
          </Typography>
        )}
        <Button onClick={onClose} color="inherit">
          닫기
        </Button>
        <Button
          variant="contained"
          onClick={copy}
          disabled={!data}
          startIcon={copied ? <CheckRounded /> : <ContentCopyRounded />}
        >
          프롬프트 복사
        </Button>
      </DialogActions>
    </Dialog>
  )
}
