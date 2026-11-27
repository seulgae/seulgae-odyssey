import Box from '@mui/material/Box'
import Typography from '@mui/material/Typography'
import { alpha } from '@mui/material/styles'
import { tokens } from '../../app/theme.js'

export default function EmptyState({ icon: Icon, title, description, action, compact = false }) {
  return (
    <Box sx={{ textAlign: 'center', py: compact ? 3 : 6, px: 2, color: 'text.secondary' }}>
      {Icon && (
        <Box
          sx={{
            width: compact ? 40 : 56,
            height: compact ? 40 : 56,
            mx: 'auto',
            mb: 1.5,
            borderRadius: '50%',
            display: 'grid',
            placeItems: 'center',
            bgcolor: alpha(tokens.accent, 0.08),
            color: 'primary.main',
          }}
        >
          <Icon fontSize={compact ? 'small' : 'medium'} />
        </Box>
      )}
      <Typography variant={compact ? 'body2' : 'subtitle1'} sx={{ color: 'text.primary', fontWeight: 600 }}>
        {title}
      </Typography>
      {description && (
        <Typography variant="body2" sx={{ mt: 0.5 }}>
          {description}
        </Typography>
      )}
      {action && <Box sx={{ mt: 2 }}>{action}</Box>}
    </Box>
  )
}
