import { useState } from 'react'
import MoreVertRounded from '@mui/icons-material/MoreVertRounded'
import Alert from '@mui/material/Alert'
import Button from '@mui/material/Button'
import Dialog from '@mui/material/Dialog'
import DialogActions from '@mui/material/DialogActions'
import DialogContent from '@mui/material/DialogContent'
import DialogContentText from '@mui/material/DialogContentText'
import DialogTitle from '@mui/material/DialogTitle'
import IconButton from '@mui/material/IconButton'
import Menu from '@mui/material/Menu'
import MenuItem from '@mui/material/MenuItem'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import { deleteBook, updateBook } from '../../api/odyssey.js'

/**
 * 등록자 전용 메뉴: 정보 수정 · 숨김/숨김 해제 · 삭제
 * 구독자가 있으면 삭제 대신 숨김으로 처리된다. (서버 규칙)
 * @author seulgae
 * @version 1.0, 문제집 서재
 */
export default function BookManageMenu({ book, onChanged, onDeleted }) {
  const [anchor, setAnchor] = useState(null)
  const [dialog, setDialog] = useState(null)
  const [form, setForm] = useState({ title: '', description: '', tags: '' })
  const [error, setError] = useState(null)
  const [busy, setBusy] = useState(false)

  const run = async (action) => {
    setBusy(true)
    setError(null)
    try {
      await action()
      setDialog(null)
    } catch (e) {
      setError(e)
    } finally {
      setBusy(false)
    }
  }

  const open = (name) => {
    setAnchor(null)
    setError(null)
    if (name === 'edit') {
      setForm({ title: book.title, description: book.description ?? '', tags: book.tags.join(', ') })
    }
    setDialog(name)
  }

  const saveInfo = () =>
    run(async () => {
      await updateBook(book.id, {
        title: form.title,
        description: form.description,
        tags: form.tags.split(',').map((tag) => tag.trim()).filter(Boolean),
      })
      onChanged()
    })

  const toggleHidden = () =>
    run(async () => {
      await updateBook(book.id, { hidden: !book.hidden })
      onChanged()
    })

  const remove = () =>
    run(async () => {
      await deleteBook(book.id)
      if (book.subscriberCount > 0) onChanged()
      else onDeleted()
    })

  return (
    <>
      <IconButton aria-label="문제집 관리" onClick={(event) => setAnchor(event.currentTarget)}>
        <MoreVertRounded />
      </IconButton>
      <Menu anchorEl={anchor} open={Boolean(anchor)} onClose={() => setAnchor(null)}>
        <MenuItem onClick={() => open('edit')}>정보 수정</MenuItem>
        <MenuItem onClick={() => open('hide')}>{book.hidden ? '숨김 해제' : '숨기기'}</MenuItem>
        <MenuItem onClick={() => open('delete')} sx={{ color: 'error.main' }}>
          삭제
        </MenuItem>
      </Menu>

      <Dialog open={dialog === 'edit'} onClose={busy ? undefined : () => setDialog(null)} fullWidth maxWidth="xs">
        <DialogTitle>문제집 정보 수정</DialogTitle>
        <DialogContent>
          <Stack spacing={2} sx={{ pt: 1 }}>
            {error && <Alert severity="error">{error.message}</Alert>}
            <TextField
              label="제목"
              value={form.title}
              onChange={(event) => setForm({ ...form, title: event.target.value })}
              slotProps={{ htmlInput: { maxLength: 200 } }}
            />
            <TextField
              label="설명"
              multiline
              minRows={2}
              value={form.description}
              onChange={(event) => setForm({ ...form, description: event.target.value })}
              slotProps={{ htmlInput: { maxLength: 1000 } }}
            />
            <TextField
              label="태그 (쉼표로 구분)"
              value={form.tags}
              onChange={(event) => setForm({ ...form, tags: event.target.value })}
            />
          </Stack>
        </DialogContent>
        <DialogActions>
          <Button color="inherit" onClick={() => setDialog(null)} disabled={busy}>
            취소
          </Button>
          <Button variant="contained" onClick={saveInfo} disabled={busy || !form.title.trim()}>
            저장
          </Button>
        </DialogActions>
      </Dialog>

      <Dialog open={dialog === 'hide' || dialog === 'delete'} onClose={busy ? undefined : () => setDialog(null)}>
        <DialogTitle>{dialog === 'delete' ? '문제집 삭제' : book.hidden ? '숨김 해제' : '문제집 숨기기'}</DialogTitle>
        <DialogContent>
          {error && <Alert severity="error" sx={{ mb: 1 }}>{error.message}</Alert>}
          <DialogContentText>
            {dialog === 'delete'
              ? book.subscriberCount > 0
                ? `구독 중인 회원이 ${book.subscriberCount}명 있어 삭제하지 않고 숨깁니다. 새 구독과 검색에서 빠지고, 마지막 구독자가 취소하면 삭제됩니다.`
                : '문제집과 모든 문제가 삭제됩니다. 되돌릴 수 없습니다.'
              : book.hidden
                ? '다시 서재 검색과 새 구독에 보이게 합니다.'
                : '서재 검색과 새 구독에서 빠집니다. 이미 구독한 회원은 계속 풀 수 있습니다.'}
          </DialogContentText>
        </DialogContent>
        <DialogActions>
          <Button color="inherit" onClick={() => setDialog(null)} disabled={busy}>
            취소
          </Button>
          <Button
            variant="contained"
            color={dialog === 'delete' ? 'error' : 'primary'}
            onClick={dialog === 'delete' ? remove : toggleHidden}
            disabled={busy}
          >
            {dialog === 'delete' ? (book.subscriberCount > 0 ? '숨기기' : '삭제') : '확인'}
          </Button>
        </DialogActions>
      </Dialog>
    </>
  )
}
