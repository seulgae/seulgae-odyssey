import AddRounded from '@mui/icons-material/AddRounded'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Fab from '@mui/material/Fab'
import Typography from '@mui/material/Typography'
import { tokens } from '../../app/theme.js'

/**
 * 목록 화면 상단 제목 + 추가 버튼.
 * 모바일에서는 추가 버튼을 엄지가 닿는 우측 하단 원형 버튼(FAB)으로 띄운다.
 */
export default function PageHeader({ title, description, addLabel, onAdd }) {
  return (
    <Box sx={{ display: 'flex', alignItems: 'flex-end', justifyContent: 'space-between', gap: 2, mb: 2.5 }}>
      <Box>
        <Typography variant="h5" component="h1">
          {title}
        </Typography>
        {description && (
          <Typography variant="body2" color="text.secondary" sx={{ mt: 0.5 }}>
            {description}
          </Typography>
        )}
      </Box>
      {onAdd && (
        <>
          <Button
            variant="contained"
            startIcon={<AddRounded />}
            onClick={onAdd}
            sx={{ display: { xs: 'none', md: 'inline-flex' }, flexShrink: 0 }}
          >
            {addLabel}
          </Button>
          <Fab
            color="primary"
            aria-label={addLabel}
            onClick={onAdd}
            sx={{
              display: { xs: 'inline-flex', md: 'none' },
              position: 'fixed',
              right: 20,
              bottom: `calc(${tokens.bottomNavHeight + 16}px + env(safe-area-inset-bottom))`,
              zIndex: (theme) => theme.zIndex.appBar - 1,
            }}
          >
            <AddRounded />
          </Fab>
        </>
      )}
    </Box>
  )
}
