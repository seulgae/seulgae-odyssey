import { useState } from 'react'
import ExpandMoreRounded from '@mui/icons-material/ExpandMoreRounded'
import Chip from '@mui/material/Chip'
import Menu from '@mui/material/Menu'
import MenuItem from '@mui/material/MenuItem'
import { JOB_STATUS, JOB_STATUS_KEYS } from './jobMeta.js'

/** 단계 표시 칩. onChange 가 있으면 눌러서 바로 단계를 바꿀 수 있다. */
export default function JobStatusChip({ status, onChange }) {
  const [anchor, setAnchor] = useState(null)
  const meta = JOB_STATUS[status]

  if (!onChange) return <Chip size="small" label={meta.label} color={meta.color} />

  return (
    <>
      <Chip
        size="small"
        label={meta.label}
        color={meta.color}
        deleteIcon={<ExpandMoreRounded />}
        onDelete={(event) => setAnchor(event.currentTarget.parentElement)}
        onClick={(event) => setAnchor(event.currentTarget)}
        aria-label={`단계 변경 (현재 ${meta.label})`}
      />
      <Menu anchorEl={anchor} open={Boolean(anchor)} onClose={() => setAnchor(null)}>
        {JOB_STATUS_KEYS.map((key) => (
          <MenuItem
            key={key}
            selected={key === status}
            onClick={() => {
              setAnchor(null)
              if (key !== status) onChange(key)
            }}
          >
            {JOB_STATUS[key].label}
          </MenuItem>
        ))}
      </Menu>
    </>
  )
}
