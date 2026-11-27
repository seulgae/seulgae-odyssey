import { useState } from 'react'
import MenuBookOutlined from '@mui/icons-material/MenuBookOutlined'
import Box from '@mui/material/Box'
import Card from '@mui/material/Card'
import { createStudy, deleteStudy, fetchStudies, setStudyProgress, updateStudy } from '../api/odyssey.js'
import EmptyState from '../components/common/EmptyState.jsx'
import LoadState from '../components/common/LoadState.jsx'
import PageHeader from '../components/common/PageHeader.jsx'
import StudyCard from '../features/study/StudyCard.jsx'
import StudyFormDialog from '../features/study/StudyFormDialog.jsx'
import Button from '@mui/material/Button'
import { useAuth } from '../auth/authContext.js'
import useMemberData from '../hooks/useMemberData.js'

// 로그인 전(둘러보기)에는 서버에 요청하지 않고 빈 목록을 보여준다.
const EMPTY_LIST = []

export default function StudiesPage() {
  const { requireLogin, openLogin } = useAuth()
  const { data, error, loading, reload, isGuest } = useMemberData(fetchStudies, EMPTY_LIST)
  const [editing, setEditing] = useState(null)

  const step = async (study, delta) => {
    await setStudyProgress(study.id, study.currentAmount + delta)
    reload()
  }

  const save = async (form) => {
    if (editing.id) await updateStudy(editing.id, form)
    else await createStudy(form)
    setEditing(null)
    reload()
  }

  const remove = async () => {
    await deleteStudy(editing.id)
    setEditing(null)
    reload()
  }

  return (
    <>
      <PageHeader
        title="학습 진도"
        description="책·강의별 진도를 + 버튼으로 바로 올릴 수 있습니다."
        addLabel="학습 추가"
        onAdd={() => requireLogin() && setEditing({})}
      />

      <LoadState loading={loading} error={error} data={data} onRetry={reload} />

      {data &&
        (data.length === 0 ? (
          <Card>
            <EmptyState
              icon={MenuBookOutlined}
              title={isGuest ? '로그인하면 학습 진도를 기록할 수 있어요' : '기록한 학습이 없어요'}
              description={isGuest ? undefined : '읽는 책이나 듣는 강의를 추가해 보세요.'}
              action={isGuest ? <Button variant="contained" onClick={openLogin}>로그인하고 시작하기</Button> : null}
            />
          </Card>
        ) : (
          <Box
            sx={{
              display: 'grid',
              gridTemplateColumns: { xs: '1fr', sm: 'repeat(2, 1fr)', lg: 'repeat(3, 1fr)' },
              gap: { xs: 1.5, md: 2.5 },
            }}
          >
            {data.map((study) => (
              <StudyCard key={study.id} study={study} onStep={step} onEdit={setEditing} />
            ))}
          </Box>
        ))}

      {editing && (
        <StudyFormDialog
          study={editing.id ? editing : null}
          onClose={() => setEditing(null)}
          onSave={save}
          onDelete={remove}
        />
      )}
    </>
  )
}
