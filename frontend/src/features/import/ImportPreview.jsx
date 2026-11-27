import ArrowForwardRounded from '@mui/icons-material/ArrowForwardRounded'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Chip from '@mui/material/Chip'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import { tokens } from '../../app/theme.js'
import { fieldLabel, fieldValue, IMPORT_ACTION, IMPORT_TYPE } from './importMeta.js'

/** 제목 필드는 카드 제목으로 쓰므로 목록에서 뺀다. */
const HIDDEN_FIELDS = new Set(['title', 'companyName', 'memo'])

function Row({ row }) {
  const action = IMPORT_ACTION[row.action]
  const fields = Object.entries(row.fields).filter(([field]) => !HIDDEN_FIELDS.has(field))

  return (
    <Box
      sx={{
        p: 1.5,
        borderRadius: `${tokens.radiusBlock}px`,
        border: `1px solid ${tokens.line}`,
        opacity: row.action === 'UNCHANGED' || row.action === 'SKIPPED' ? 0.6 : 1,
      }}
    >
      <Stack direction="row" spacing={1} sx={{ alignItems: 'center', mb: 0.75 }}>
        <Chip size="small" label={action.label} color={action.color} />
        <Typography sx={{ fontWeight: 700, minWidth: 0 }} noWrap>
          {row.label}
        </Typography>
      </Stack>

      {row.action === 'UPDATE' ? (
        <Stack spacing={0.5}>
          {row.changes.map((change) => (
            <Stack key={change.field} direction="row" spacing={0.75} sx={{ alignItems: 'center', flexWrap: 'wrap' }}>
              <Typography variant="body2" color="text.secondary" sx={{ minWidth: 64 }}>
                {fieldLabel(change.field)}
              </Typography>
              <Typography variant="body2" sx={{ textDecoration: 'line-through', color: 'text.secondary' }}>
                {fieldValue(change.field, change.before)}
              </Typography>
              <ArrowForwardRounded sx={{ fontSize: 14, color: 'text.secondary' }} />
              <Typography variant="body2" sx={{ fontWeight: 700, color: 'primary.main' }}>
                {fieldValue(change.field, change.after)}
              </Typography>
            </Stack>
          ))}
        </Stack>
      ) : (
        <Stack direction="row" sx={{ flexWrap: 'wrap', columnGap: 2, rowGap: 0.25 }}>
          {fields.map(([field, value]) => (
            <Typography key={field} variant="body2">
              <Box component="span" sx={{ color: 'text.secondary', mr: 0.5 }}>
                {fieldLabel(field)}
              </Box>
              {fieldValue(field, value)}
            </Typography>
          ))}
        </Stack>
      )}
      {row.action !== 'UPDATE' && row.fields.memo && (
        <Typography variant="caption" color="text.secondary" sx={{ display: 'block', mt: 0.5 }}>
          메모: {row.fields.memo}
        </Typography>
      )}
    </Box>
  )
}

/** 붙여넣기 결과를 테이블(종류)별로 묶어 신규/수정 여부와 함께 보여준다. */
export default function ImportPreview({ preview }) {
  const groups = Object.keys(IMPORT_TYPE)
    .map((type) => ({ type, rows: preview.rows.filter((row) => row.type === type) }))
    .filter((group) => group.rows.length > 0)
  const unchanged = preview.rows.filter((row) => row.action === 'UNCHANGED').length

  return (
    <Stack spacing={2.5}>
      <Stack direction="row" spacing={1} sx={{ flexWrap: 'wrap', rowGap: 1 }}>
        <Chip label={`신규 ${preview.createCount}`} color="primary" variant="outlined" />
        <Chip label={`수정 ${preview.updateCount}`} color="warning" variant="outlined" />
        {unchanged > 0 && <Chip label={`변경 없음 ${unchanged}`} variant="outlined" />}
        {preview.errors.length > 0 && <Chip label={`오류 ${preview.errors.length}`} color="error" />}
      </Stack>

      {preview.errors.length > 0 && (
        <Alert severity="error">
          <Typography variant="body2" sx={{ fontWeight: 700, mb: 0.5 }}>
            아래 오류를 고쳐야 저장할 수 있습니다. (ChatGPT 에게 오류 내용을 알려주고 다시 받으세요)
          </Typography>
          <Box component="ul" sx={{ m: 0, pl: 2.5 }}>
            {preview.errors.map((error) => (
              <li key={error}>{error}</li>
            ))}
          </Box>
        </Alert>
      )}

      {groups.map((group) => (
        <Box key={group.type}>
          <Stack direction="row" spacing={1} sx={{ alignItems: 'baseline', mb: 1 }}>
            <Typography variant="subtitle1" sx={{ fontWeight: 700 }}>
              {IMPORT_TYPE[group.type].label}
            </Typography>
            <Typography variant="caption" color="text.secondary" sx={{ fontFamily: tokens.fontMono }}>
              {IMPORT_TYPE[group.type].table}
            </Typography>
          </Stack>
          <Stack spacing={1}>
            {group.rows.map((row, index) => (
              <Row key={`${row.label}-${index}`} row={row} />
            ))}
          </Stack>
        </Box>
      ))}
    </Stack>
  )
}
