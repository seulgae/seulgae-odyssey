import { useState } from 'react'
import EventBusyOutlined from '@mui/icons-material/EventBusyOutlined'
import Chip from '@mui/material/Chip'
import Menu from '@mui/material/Menu'
import MenuItem from '@mui/material/MenuItem'
import { JOB_STATUS, JOB_STATUS_KEYS } from './jobMeta.js'

/** 단계 칩을 누르면 새 진행 단계를 선택할 수 있다. */
export default function JobStatusChip({ status, onChange, disabled }) {
  const [anchor, setAnchor] = useState(null)
  const meta = JOB_STATUS[status]

  return (
    <>
      <Chip
        size="small"
        label={meta.label}
        color={meta.color}
        icon={status === 'INTERVIEW_NO_SHOW' ? <EventBusyOutlined /> : undefined}
        disabled={disabled}
        onClick={(event) => setAnchor(event.currentTarget)}
        aria-label={`단계 변경 (현재 ${meta.label})`}
        aria-haspopup="menu"
        aria-expanded={Boolean(anchor)}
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
