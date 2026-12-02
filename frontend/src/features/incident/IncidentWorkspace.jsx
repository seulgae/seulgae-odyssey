import { useCallback, useState } from 'react'
import ContentCopyRounded from '@mui/icons-material/ContentCopyRounded'
import LightbulbOutlined from '@mui/icons-material/LightbulbOutlined'
import VerifiedOutlined from '@mui/icons-material/VerifiedOutlined'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Card from '@mui/material/Card'
import Chip from '@mui/material/Chip'
import IconButton from '@mui/material/IconButton'
import Stack from '@mui/material/Stack'
import Step from '@mui/material/Step'
import StepButton from '@mui/material/StepButton'
import Stepper from '@mui/material/Stepper'
import TextField from '@mui/material/TextField'
import Typography from '@mui/material/Typography'
import { Link } from 'react-router-dom'
import { fetchIncidentByTodo, moveIncidentStage, openIncidentHint, saveIncidentReport } from '../../api/odyssey.js'
import { tokens } from '../../app/theme.js'
import LoadState from '../../components/common/LoadState.jsx'
import useMemberData from '../../hooks/useMemberData.js'
import IncidentVerifyDialog from './IncidentVerifyDialog.jsx'
import { INCIDENT_STAGES } from './incidentMeta.js'

const REPORT_FIELDS = [
  { key: 'symptom', label: '현상 (재현 결과)', placeholder: 'Swagger 로 재현한 결과. 호출한 API·파라미터, 응답 시간, 틀린 값 등' },
  { key: 'cause', label: '원인', placeholder: '디버깅으로 찾은 원인과 찾은 방법 (중단점, SQL 로그, EXPLAIN 등)' },
  { key: 'fix', label: '조치', placeholder: '무엇을 어떻게 고쳤는지, 왜 그 방법을 골랐는지' },
  { key: 'measure', label: '전후 수치', placeholder: '조치 전/후 응답 시간·조회 행 수·쿼리 수, 증상 테스트 결과' },
]

/**
 * 제목이 있는 한 칸.
 * @param {object} props
 * @param {string} props.title 제목
 * @param {import('react').ReactNode} props.children 내용
 */
function Section({ title, children }) {
  return (
    <Box>
      <Typography variant="subtitle2" color="text.secondary" sx={{ mb: 0.5 }}>{title}</Typography>
      {children}
    </Box>
  )
}

/**
 * 복사 버튼이 붙은 명령·코드 한 줄.
 * @param {object} props
 * @param {string} props.text 내용
 */
function CodeLine({ text }) {
  return (
    <Stack direction="row" sx={{ alignItems: 'center', gap: 0.5, bgcolor: tokens.surfaceSoft, borderRadius: 1, pl: 1.25 }}>
      <Typography component="code" sx={{ flex: 1, fontFamily: tokens.fontMono, fontSize: 13, overflowWrap: 'anywhere', py: 0.75 }}>
        {text}
      </Typography>
      <IconButton size="small" aria-label="복사" onClick={() => navigator.clipboard.writeText(text)}>
        <ContentCopyRounded fontSize="small" />
      </IconButton>
    </Stack>
  )
}

/**
 * 개발 과제에 붙은 장애 과제를 불러와 작업 화면을 보여 준다.
 * @author seulgae
 * @version 1.1, 바탕이 된 개발 과제 링크
 * @see "DevAssignmentDetailPage"
 * @param {object} props
 * @param {number} props.todoId 개발 과제(할 일) ID
 * @param {() => void} props.onCompleted 검증 통과로 과제가 완료됐을 때
 */
export default function IncidentLoader({ todoId, onCompleted }) {
  const load = useCallback(() => fetchIncidentByTodo(todoId), [todoId])
  const { data, error, loading, reload } = useMemberData(load, null)
  if (!data) return <LoadState data={data} error={error} loading={loading} onRetry={reload} />
  return <IncidentWorkspace key={data.id} initial={data} onCompleted={onCompleted} />
}

/**
 * 장애 처리 화면: 민원 티켓 → 단계 → 힌트 → 장애 보고서 → 검증 → (통과 후) 해설.
 * @param {object} props
 * @param {object} props.initial 처음 불러온 장애 과제 상세
 * @param {() => void} props.onCompleted 검증 통과로 과제가 완료됐을 때
 */
function IncidentWorkspace({ initial, onCompleted }) {
  const [incident, setIncident] = useState(initial)
  const [report, setReport] = useState(() => ({
    symptom: initial.report.symptom ?? '',
    cause: initial.report.cause ?? '',
    fix: initial.report.fix ?? '',
    measure: initial.report.measure ?? '',
  }))
  const [verifying, setVerifying] = useState(false)
  const [busy, setBusy] = useState(false)
  const [actionError, setActionError] = useState('')
  const [savedReport, setSavedReport] = useState(false)

  const stageIndex = INCIDENT_STAGES.findIndex((s) => s.value === incident.stage)
  const done = incident.stage === 'DONE'
  const reportChanged = REPORT_FIELDS.some(({ key }) => report[key] !== (incident.report[key] ?? ''))

  /**
   * 요청을 보내고 돌려받은 상세로 화면을 바꾼다.
   * @param {() => Promise<object>} action 요청
   * @returns {Promise<boolean>} 성공했는지
   */
  const change = async (action) => {
    setBusy(true)
    setActionError('')
    try {
      setIncident(await action())
      return true
    } catch (problem) {
      setActionError(problem.message)
      return false
    } finally {
      setBusy(false)
    }
  }

  const saveReport = async () => {
    if (await change(() => saveIncidentReport(incident.id, report))) setSavedReport(true)
  }

  const openHint = () => {
    if (!window.confirm(`힌트 ${incident.hints.length + 1}을 열까요? 연 힌트는 다시 닫을 수 없어요.`)) return
    void change(() => openIncidentHint(incident.id))
  }

  return (
    <Stack spacing={2}>
      {actionError && <Alert severity="error">{actionError}</Alert>}

      <Card component="section" aria-label="민원 티켓" sx={{ p: { xs: 2, sm: 3 } }}>
        <Stack direction="row" useFlexGap sx={{ gap: 0.75, flexWrap: 'wrap', mb: 1.5 }}>
          <Chip size="small" color="error" variant="outlined" label={incident.typeLabel} />
          <Chip size="small" variant="outlined" label={`난이도 ${incident.difficultyLabel}`} />
          <Chip size="small" variant="outlined" label={`브랜치 ${incident.branch}`} />
        </Stack>
        {incident.sourceTodoId != null && (
          <Box component={Link} to={`/dev-assignments/${incident.sourceTodoId}`} sx={{
            display: 'flex', alignItems: 'center', gap: 0.75, mb: 1.5, px: 1.25, py: 0.75, borderRadius: 1,
            bgcolor: tokens.accentSoft, color: 'primary.dark', textDecoration: 'none', typography: 'body2', fontWeight: 600,
            '&:hover': { textDecoration: 'underline' },
          }}>
            📘 바탕이 된 개발 과제: {incident.sourceTitle ?? '(삭제된 과제)'} →
          </Box>
        )}
        <Stack spacing={2}>
          <Section title="민원">
            <Box sx={{ borderLeft: `3px solid ${tokens.line}`, pl: 1.5, whiteSpace: 'pre-line', typography: 'body2' }}>
              {incident.complaint}
            </Box>
          </Section>
          <Section title="기능">
            <Typography variant="body2" sx={{ whiteSpace: 'pre-line' }}>{incident.feature}</Typography>
          </Section>
          <Section title="재현 순서">
            <Box component="ol" sx={{ m: 0, pl: 2.5, typography: 'body2' }}>
              {incident.reproduce.map((step) => <li key={step} style={{ whiteSpace: 'pre-line' }}>{step}</li>)}
            </Box>
          </Section>
          <Section title="데이터 준비">
            <Typography variant="body2" sx={{ whiteSpace: 'pre-line', overflowWrap: 'anywhere' }}>{incident.dataSetup}</Typography>
          </Section>
          <Section title="처리 목표">
            <Typography variant="body2" sx={{ fontWeight: 700, color: 'primary.dark' }}>{incident.target}</Typography>
          </Section>
          <Section title="조치 후 확인할 항목">
            <Box component="ul" sx={{ m: 0, pl: 2.5, typography: 'body2' }}>
              {incident.checklist.map((item) => <li key={item}>{item}</li>)}
            </Box>
          </Section>
          <Section title="증상 테스트 (고치기 전엔 실패, 고치면 통과)">
            <CodeLine text={incident.symptomTest} />
          </Section>
        </Stack>
      </Card>

      <Card component="section" aria-label="처리 단계" sx={{ p: { xs: 2, sm: 3 } }}>
        <Typography variant="subtitle1" sx={{ fontWeight: 700, mb: 1.5 }}>처리 단계</Typography>
        <Stepper nonLinear activeStep={stageIndex} alternativeLabel>
          {INCIDENT_STAGES.map((s, index) => (
            <Step key={s.value} completed={index < stageIndex}>
              <StepButton disabled={busy || done || s.value === 'DONE'}
                onClick={() => change(() => moveIncidentStage(incident.id, s.value))}>
                {s.label}
              </StepButton>
            </Step>
          ))}
        </Stepper>
        <Typography variant="caption" color="text.secondary" component="div" sx={{ mt: 1, textAlign: 'center' }}>
          {done ? '검증을 통과해 완료됐어요.' : '진행한 단계를 눌러 표시하세요. 완료는 검증을 통과하면 자동으로 돼요.'}
        </Typography>
      </Card>

      <Card component="section" aria-label="힌트" sx={{ p: { xs: 2, sm: 3 } }}>
        <Stack direction="row" sx={{ alignItems: 'center', justifyContent: 'space-between', gap: 1 }}>
          <Typography variant="subtitle1" sx={{ fontWeight: 700 }}>
            힌트 <Typography component="span" variant="body2" color="text.secondary">{incident.hints.length}/{incident.hintTotal}</Typography>
          </Typography>
          <Button size="small" variant="outlined" startIcon={<LightbulbOutlined />} onClick={openHint}
            disabled={busy || done || incident.hints.length >= incident.hintTotal}>
            힌트 열기
          </Button>
        </Stack>
        {incident.hints.length === 0 ? (
          <Typography variant="body2" color="text.secondary" sx={{ mt: 1 }}>
            막히면 하나씩 열어 보세요. 뒤로 갈수록 구체적이에요.
          </Typography>
        ) : (
          <Stack spacing={0.75} sx={{ mt: 1 }}>
            {incident.hints.map((hint, index) => (
              <Typography key={hint} variant="body2">💡 {index + 1}. {hint}</Typography>
            ))}
          </Stack>
        )}
      </Card>

      <Card component="section" aria-label="장애 보고서" sx={{ p: { xs: 2, sm: 3 } }}>
        <Typography variant="subtitle1" sx={{ fontWeight: 700, mb: 1.5 }}>장애 보고서</Typography>
        <Stack spacing={1.5}>
          {REPORT_FIELDS.map(({ key, label, placeholder }) => (
            <TextField key={key} label={label} placeholder={placeholder} multiline minRows={2} maxRows={10} fullWidth
              value={report[key]} disabled={done}
              onChange={(event) => {
                setReport({ ...report, [key]: event.target.value })
                setSavedReport(false)
              }} />
          ))}
        </Stack>
        <Stack direction="row" sx={{ mt: 1.25, gap: 1, alignItems: 'center', justifyContent: 'flex-end' }}>
          {savedReport && <Typography variant="caption" color="text.secondary">저장했어요</Typography>}
          <Button variant="contained" size="small" onClick={saveReport} disabled={busy || done || !reportChanged}>
            보고서 저장
          </Button>
        </Stack>
      </Card>

      <Card component="section" aria-label="검증" sx={{ p: { xs: 2, sm: 3 } }}>
        <Stack direction="row" sx={{ alignItems: 'center', justifyContent: 'space-between', gap: 1 }}>
          <Typography variant="subtitle1" sx={{ fontWeight: 700 }}>검증</Typography>
          {!done && (
            <Button size="small" variant="contained" startIcon={<VerifiedOutlined />} disabled={busy}
              onClick={() => setVerifying(true)}>
              검증 받기
            </Button>
          )}
        </Stack>
        {!incident.verification && (
          <Typography variant="body2" color="text.secondary" sx={{ mt: 1 }}>
            고친 뒤 증상 테스트가 통과하면 검증을 받으세요. 코딩 AI 가 원인을 정말 없앴는지, 빌드·테스트·수치를 확인해 판정해요.
          </Typography>
        )}
        {incident.verification && (
          <Stack spacing={1.25} sx={{ mt: 1.25 }}>
            <Alert severity={incident.verification.verdict === 'PASS' ? 'success' : 'warning'}>
              <b>{incident.verification.verdict === 'PASS' ? '통과' : '보완 필요'}</b> · {incident.verification.summary}
            </Alert>
            <Box component="ul" sx={{ m: 0, pl: 2.5, typography: 'body2' }}>
              {incident.verification.checks.map((c) => (
                <li key={c.item}>
                  {c.passed ? '✅' : '❌'} {c.item}
                  {c.evidence && <Typography variant="caption" color="text.secondary" component="div">{c.evidence}</Typography>}
                </li>
              ))}
            </Box>
            {(incident.verification.before || incident.verification.after) && (
              <Typography variant="body2">
                전: {incident.verification.before ?? '-'} → 후: {incident.verification.after ?? '-'}
              </Typography>
            )}
            {incident.verification.review && (
              <Section title="팀장 리뷰">
                <Typography variant="body2" sx={{ whiteSpace: 'pre-line' }}>{incident.verification.review}</Typography>
              </Section>
            )}
            {incident.verification.nextStudy && (
              <Section title="이어서 공부할 것">
                <Typography variant="body2" sx={{ whiteSpace: 'pre-line' }}>{incident.verification.nextStudy}</Typography>
              </Section>
            )}
          </Stack>
        )}
      </Card>

      {incident.answer && (
        <Card component="section" aria-label="해설" sx={{ p: { xs: 2, sm: 3 }, bgcolor: tokens.surfaceSoft, boxShadow: 'none' }}>
          <Typography variant="subtitle1" sx={{ fontWeight: 700, mb: 1.5 }}>해설 (출제 의도)</Typography>
          <Stack spacing={1.5}>
            {incident.answer.rootCauses.map((c) => (
              <Box key={c.location}>
                <Typography variant="body2" sx={{ fontFamily: tokens.fontMono, overflowWrap: 'anywhere' }}>{c.location}</Typography>
                <Typography variant="body2" sx={{ whiteSpace: 'pre-line' }}>{c.cause}</Typography>
                {c.howToFind && <Typography variant="caption" color="text.secondary" component="div">찾는 법: {c.howToFind}</Typography>}
              </Box>
            ))}
            {incident.answer.fixDirection && (
              <Section title="개선 방향">
                <Typography variant="body2" sx={{ whiteSpace: 'pre-line' }}>{incident.answer.fixDirection}</Typography>
              </Section>
            )}
            {incident.answer.learning && (
              <Section title="배운 개념"><Typography variant="body2">{incident.answer.learning}</Typography></Section>
            )}
            {incident.answer.interviewPoint && (
              <Section title="면접 포인트"><Typography variant="body2">{incident.answer.interviewPoint}</Typography></Section>
            )}
          </Stack>
        </Card>
      )}

      {verifying && (
        <IncidentVerifyDialog incidentId={incident.id} onClose={() => setVerifying(false)} onSaved={(next) => {
          setIncident(next)
          setVerifying(false)
          if (next.stage === 'DONE') onCompleted()
        }} />
      )}
    </Stack>
  )
}
