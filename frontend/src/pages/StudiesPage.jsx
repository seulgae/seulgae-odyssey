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
import useApiData from '../hooks/useApiData.js'

export default function StudiesPage() {
  const { data, error, loading, reload } = useApiData(fetchStudies)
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
        onAdd={() => setEditing({})}
      />

      <LoadState loading={loading} error={error} data={data} onRetry={reload} />

      {data &&
        (data.length === 0 ? (
          <Card>
            <EmptyState
              icon={MenuBookOutlined}
              title="기록한 학습이 없어요"
              description="읽는 책이나 듣는 강의를 추가해 보세요."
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
