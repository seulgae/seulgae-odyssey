import { useCallback, useState } from 'react'
import BugReportOutlined from '@mui/icons-material/BugReportOutlined'
import ChevronRightRounded from '@mui/icons-material/ChevronRightRounded'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Card from '@mui/material/Card'
import Chip from '@mui/material/Chip'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import { Link, useNavigate } from 'react-router-dom'
import { fetchIncidentsBySource } from '../../api/odyssey.js'
import { tokens } from '../../app/theme.js'
import LoadState from '../../components/common/LoadState.jsx'
import useMemberData from '../../hooks/useMemberData.js'
import IncidentCreateDialog from './IncidentCreateDialog.jsx'
import { INCIDENT_STAGES } from './incidentMeta.js'

/**
 * 판정·단계를 칩 하나로.
 * @param {object} props
 * @param {{ stage: string, verdict: string|null }} props.incident 장애 과제 한 줄
 */
function StatusChip({ incident }) {
  if (incident.stage === 'DONE') return <Chip size="small" color="success" label="완료" />
  if (incident.verdict === 'REWORK') return <Chip size="small" color="warning" label="보완 필요" />
  const label = INCIDENT_STAGES.find((s) => s.value === incident.stage)?.label ?? incident.stage
  return <Chip size="small" variant="outlined" label={label} />
}

/**
 * 개발 과제 상세의 "장애 과제" 칸: 이 과제 정의서를 바탕으로 장애 과제를 만들고, 만든 장애 과제를 오간다.
 * @author seulgae
 * @version 1.0, 과제 정의서 바탕 장애 과제
 * @see "DevAssignmentDetailPage"
 * @param {object} props
 * @param {{ id: number, title: string }} props.assignment 바탕이 되는 개발 과제
 */
export default function LinkedIncidents({ assignment }) {
  const navigate = useNavigate()
  const load = useCallback(() => fetchIncidentsBySource(assignment.id), [assignment.id])
  const { data, error, loading, reload } = useMemberData(load, null)
  const [creating, setCreating] = useState(false)

  return (
    <Card component="section" aria-labelledby="linked-incidents-title" sx={{ p: { xs: 2, sm: 3 } }}>
      <Stack direction="row" sx={{ alignItems: 'center', justifyContent: 'space-between', gap: 1, flexWrap: 'wrap', mb: 1.5 }}>
        <Box>
          <Typography id="linked-incidents-title" component="h2" variant="h6">장애 과제</Typography>
          <Typography variant="body2" color="text.secondary">
            이 정의서의 기능·개념으로 실습 저장소에 장애를 심고, SM 유지보수처럼 찾아 고쳐요.
          </Typography>
        </Box>
        <Button variant="contained" color="error" startIcon={<BugReportOutlined />} onClick={() => setCreating(true)}>
          장애 과제 만들기
        </Button>
      </Stack>
      {!data && <LoadState data={data} error={error} loading={loading} onRetry={reload} />}
      {data?.length === 0 && (
        <Typography variant="body2" color="text.secondary">아직 이 과제로 만든 장애 과제가 없어요.</Typography>
      )}
      <Stack spacing={1}>
        {data?.map((incident) => (
          <Box key={incident.id} component={Link} to={`/dev-assignments/${incident.todoId}`} sx={{
            display: 'flex', alignItems: 'center', gap: 1, p: 1.25, borderRadius: 1, textDecoration: 'none', color: 'inherit',
            border: `1px solid ${tokens.line}`, '&:hover': { bgcolor: tokens.accentSoft, borderColor: tokens.accentLine },
          }}>
            <BugReportOutlined fontSize="small" color="error" />
            <Box sx={{ flex: 1, minWidth: 0 }}>
              <Typography variant="body2" sx={{ fontWeight: 700, overflowWrap: 'anywhere' }}>{incident.title}</Typography>
              <Typography variant="caption" color="text.secondary">{incident.typeLabel} · 난이도 {incident.difficultyLabel}</Typography>
            </Box>
            <StatusChip incident={incident} />
            <ChevronRightRounded fontSize="small" color="action" />
          </Box>
        ))}
      </Stack>
      {creating && (
        <IncidentCreateDialog source={assignment} onClose={() => setCreating(false)} onCreated={(incident) => {
          setCreating(false)
          navigate(`/dev-assignments/${incident.todoId}`)
        }} />
      )}
    </Card>
  )
}
