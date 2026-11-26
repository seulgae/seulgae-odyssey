import Alert from '@mui/material/Alert'
import Button from '@mui/material/Button'
import CircularProgress from '@mui/material/CircularProgress'
import Stack from '@mui/material/Stack'

/** 처음 불러오는 중이거나 불러오기에 실패했을 때 보여줄 내용. 정상이면 null */
export default function LoadState({ loading, error, data, onRetry }) {
  if (loading && !data) {
    return (
      <Stack sx={{ alignItems: 'center', py: 8 }}>
        <CircularProgress size={28} />
      </Stack>
    )
  }
  if (error && !data) {
    return (
      <Alert
        severity="error"
        action={
          <Button color="inherit" size="small" onClick={onRetry}>
            다시 시도
          </Button>
        }
      >
        {error.message}
      </Alert>
    )
  }
  return null
}
