import { useState } from 'react'
import Chip from '@mui/material/Chip'
import FormControlLabel from '@mui/material/FormControlLabel'
import MenuItem from '@mui/material/MenuItem'
import Stack from '@mui/material/Stack'
import Switch from '@mui/material/Switch'
import TextField from '@mui/material/TextField'
import Typography from '@mui/material/Typography'
import { CAREER_LEVEL, COMPANY_TYPE, EMPLOYEE_OPTIONS, RATING_OPTIONS } from './postingMeta.js'

const MAX_ITEMS = 10

function Section({ title, children }) {
  return (
    <Stack spacing={0.75}>
      <Typography variant="caption" color="text.secondary" sx={{ fontWeight: 700 }}>
        {title}
      </Typography>
      {children}
    </Stack>
  )
}

// 입력 후 Enter(또는 쉼표)로 칩을 추가하는 칸
function ChipInput({ label, placeholder, values, onChange }) {
  const [text, setText] = useState('')
  const add = () => {
    const parts = text.split(',').map((part) => part.trim()).filter(Boolean)
    if (parts.length === 0) return
    const next = [...values]
    parts.forEach((part) => {
      if (next.length < MAX_ITEMS && !next.some((v) => v.toLowerCase() === part.toLowerCase())) next.push(part.slice(0, 30))
    })
    onChange(next)
    setText('')
  }
  return (
    <Section title={label}>
      <TextField
        size="small"
        placeholder={placeholder}
        value={text}
        onChange={(event) => setText(event.target.value)}
        onKeyDown={(event) => {
          if (event.key === 'Enter' || event.key === ',') {
            event.preventDefault()
            add()
          }
        }}
        onBlur={add}
        disabled={values.length >= MAX_ITEMS}
        helperText={values.length >= MAX_ITEMS ? '최대 10개' : '입력 후 Enter'}
      />
      {values.length > 0 && (
        <Stack direction="row" sx={{ flexWrap: 'wrap', gap: 0.75 }}>
          {values.map((value) => (
            <Chip key={value} label={value} size="small" onDelete={() => onChange(values.filter((v) => v !== value))} />
          ))}
        </Stack>
      )}
    </Section>
  )
}

function ToggleChips({ title, options, values, onChange }) {
  const toggle = (key) => onChange(values.includes(key) ? values.filter((v) => v !== key) : [...values, key])
  return (
    <Section title={title}>
      <Stack direction="row" sx={{ flexWrap: 'wrap', gap: 0.75 }}>
        {Object.entries(options).map(([key, label]) => (
          <Chip
            key={key}
            label={label}
            color={values.includes(key) ? 'primary' : 'default'}
            variant={values.includes(key) ? 'filled' : 'outlined'}
            onClick={() => toggle(key)}
          />
        ))}
      </Stack>
    </Section>
  )
}

/**
 * 채용 공고 검색 조건 폼. GPT 프롬프트 만들기와 목록 필터가 함께 쓴다.
 * @author seulgae
 * @version 1.0, 채용 공고
 * @param {{ value: object, onChange: (filter: object) => void, showCount?: boolean }} props 필터 값·변경 함수·건수 칸 표시 여부
 */
export default function JobFilterForm({ value, onChange, showCount = false }) {
  const set = (key) => (next) => onChange({ ...value, [key]: next })
  const careers = Object.fromEntries(Object.entries(CAREER_LEVEL).filter(([key]) => key !== 'ANY'))

  return (
    <Stack spacing={2}>
      <ChipInput label="직무 키워드" placeholder="예) Java 백엔드, Spring" values={value.keywords} onChange={set('keywords')} />
      <ToggleChips title="경력 (경력 무관 공고는 항상 포함)" options={careers} values={value.careerLevels} onChange={set('careerLevels')} />
      <ToggleChips title="기업 형태" options={COMPANY_TYPE} values={value.companyTypes} onChange={set('companyTypes')} />
      <Stack direction="row" spacing={1.5}>
        <TextField
          select
          size="small"
          label="잡플래닛 평점"
          value={value.minRating != null && value.minRating !== '' ? Number(value.minRating).toFixed(1) : ''}
          onChange={(event) => set('minRating')(event.target.value || null)}
          sx={{ flex: 1 }}
        >
          {RATING_OPTIONS.map((option) => (
            <MenuItem key={option || 'none'} value={option}>
              {option ? `${option} 이상` : '상관없음'}
            </MenuItem>
          ))}
        </TextField>
        <TextField
          select
          size="small"
          label="회사 규모"
          value={value.minEmployees ? String(value.minEmployees) : ''}
          onChange={(event) => set('minEmployees')(event.target.value ? Number(event.target.value) : null)}
          sx={{ flex: 1 }}
        >
          {EMPLOYEE_OPTIONS.map((option) => (
            <MenuItem key={option || 'none'} value={option}>
              {option ? `${Number(option).toLocaleString()}명 이상` : '상관없음'}
            </MenuItem>
          ))}
        </TextField>
      </Stack>
      <ChipInput label="근무 지역" placeholder="예) 서울, 경기 판교" values={value.regions} onChange={set('regions')} />
      <Stack direction="row" spacing={2} sx={{ alignItems: 'center', justifyContent: 'space-between' }}>
        <FormControlLabel
          control={<Switch checked={Boolean(value.remoteOk)} onChange={(event) => set('remoteOk')(event.target.checked)} />}
          label="재택·원격 가능"
        />
        {showCount && (
          <TextField
            select
            size="small"
            label="건수"
            value={value.count ?? 10}
            onChange={(event) => set('count')(Number(event.target.value))}
            sx={{ width: 110 }}
          >
            {[5, 10, 15, 20].map((n) => (
              <MenuItem key={n} value={n}>
                {n}건
              </MenuItem>
            ))}
          </TextField>
        )}
      </Stack>
    </Stack>
  )
}
