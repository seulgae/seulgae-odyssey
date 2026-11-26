import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import BackendStatusCard from '../features/health/BackendStatusCard.jsx'

export default function HomePage() {
  return (
    <Stack spacing={3}>
      <div>
        <Typography variant="h5" component="h1" sx={{ fontWeight: 700 }}>
          SEULGAE ODYSSEY
        </Typography>
        <Typography variant="body1" color="text.secondary">
          Until I find my harbor.
        </Typography>
      </div>
      <BackendStatusCard />
    </Stack>
  )
}
