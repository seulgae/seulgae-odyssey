import AddRounded from '@mui/icons-material/AddRounded'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Fab from '@mui/material/Fab'
import Typography from '@mui/material/Typography'
import { tokens } from '../../app/theme.js'

/**
 * 목록 제목과 추가 버튼을 표시한다. 아이콘이 있는 제목 영역에는 모바일에서도 버튼의 이름을 보여준다.
 * @author seulgae
 * @version 1.1, 아이콘 없는 머리말에서도 추가 동작(extraAction) 표시
 * @see "None"
 */
export default function PageHeader({ title, description, addLabel, onAdd, icon: Icon, actionIcon: ActionIcon = AddRounded, extraAction }) {
  if (Icon) {
    return (
      <Box component="header" sx={{
        display: 'flex', flexWrap: 'wrap', alignItems: 'center', justifyContent: 'space-between',
        gap: { xs: 1.5, sm: 2 }, mb: 2.5, p: { xs: 2, sm: 3 },
        border: `1px solid ${tokens.accentLine}`, borderRadius: 1.5,
        background: `linear-gradient(115deg, ${tokens.accentSoft}, ${tokens.surface} 78%)`,
      }}>
        <Box sx={{ display: 'flex', gap: 1.5, alignItems: 'center', minWidth: 0 }}>
          <Box sx={{
            width: { xs: 38, sm: 48 }, height: { xs: 38, sm: 48 }, flexShrink: 0,
            borderRadius: 1, bgcolor: tokens.surface, border: `1px solid ${tokens.accentLine}`, color: 'primary.main', display: 'grid', placeItems: 'center',
          }}>
            <Icon />
          </Box>
          <Box>
            <Typography variant="h5" component="h1" sx={{ fontSize: { xs: '1.3rem', sm: '1.55rem' } }}>
              {title}
            </Typography>
            {description && <Typography variant="body2" color="text.secondary" sx={{ mt: 0.25 }}>{description}</Typography>}
          </Box>
        </Box>
        {(onAdd || extraAction) && <Box sx={{ display: 'flex', flexWrap: 'wrap', gap: 1 }}>
          {onAdd && (
            <Button variant="contained" startIcon={<ActionIcon />} onClick={onAdd} sx={{ minHeight: 44, flexShrink: 0 }}>
              {addLabel}
            </Button>
          )}
          {extraAction}
        </Box>}
      </Box>
    )
  }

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
      {(onAdd || extraAction) && (
        <Box sx={{ display: 'flex', flexWrap: 'wrap', justifyContent: 'flex-end', gap: 1, flexShrink: 0 }}>
          {extraAction}
          {onAdd && (
            <Button
              variant="contained"
              startIcon={<AddRounded />}
              onClick={onAdd}
              sx={{ display: { xs: 'none', md: 'inline-flex' }, flexShrink: 0 }}
            >
              {addLabel}
            </Button>
          )}
        </Box>
      )}
      {onAdd && (
        <>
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
