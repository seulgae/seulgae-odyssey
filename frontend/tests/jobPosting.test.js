import assert from 'node:assert/strict'
import test from 'node:test'
import { formatPostingSummary, postingKey, readPostingDraft, splitJobMemo } from '../src/features/job/jobPosting.js'

test('잡코리아 상시채용 공고는 구조화 데이터에 날짜가 있어도 마감일을 채우지 않는다', () => {
  const draft = readPostingDraft([
    '기업 — 유브갓프렌즈㈜',
    '공고 — Java 경력개발자',
    '마감 표기 — 2027-11-12 15:00',
    '조건 — 경력 3년 이상, 마감일 : 상시채용',
  ].join('\n'), 'https://www.jobkorea.co.kr/Recruit/GI_Read/50360075')
  assert.deepEqual(draft, {
    companyName: '유브갓프렌즈㈜',
    positionTitle: 'Java 경력개발자',
    channel: '잡코리아',
    deadlineDate: '',
    memo: '기업 — 유브갓프렌즈㈜\n공고 — Java 경력개발자\n조건 — 경력 3년 이상, 마감일 : 상시채용',
  })
})

test('공급처의 날짜를 검증해서 지원 폼에 채운다', () => {
  const url = 'https://www.saramin.co.kr/zf_user/jobs/view?rec_idx=55718258'
  assert.equal(readPostingDraft('마감 — 2026.12.31 23:59', url).deadlineDate, '2026-12-31')
  assert.equal(readPostingDraft('마감 — 2026.02.30 23:59', url).deadlineDate, '')
})

test('추적 주소와 모바일 주소가 달라도 같은 공고를 찾는다', () => {
  assert.equal(
    postingKey('https://m.jobkorea.co.kr/Recruit/GI_Read/50360075?sc=225'),
    postingKey('https://www.jobkorea.co.kr/Recruit/GI_Read/50360075?Oem_Code=C1'),
  )
  assert.equal(
    postingKey('https://m.saramin.co.kr/job-search/view?rec_idx=55718258&foo=bar'),
    postingKey('https://www.saramin.co.kr/zf_user/jobs/relay/view?rec_idx=55718258#seq=0'),
  )
})

test('기존 AI 공고 정리와 새 공고 정보를 개인 메모와 함께 읽는다', () => {
  const legacy = '----- AI 공고 정리 -----\r\n업무 — 개발\r\n----- AI 공고 정리 끝 -----'
  const memo = `면접 준비\n\n${legacy}\n\n${formatPostingSummary('조건 — 정규직')}`
  assert.deepEqual(splitJobMemo(memo), [
    { label: '메모', text: '면접 준비' },
    { label: '공고 정보', text: '업무 — 개발\n\n조건 — 정규직' },
  ])
  assert.deepEqual(splitJobMemo('기존 메모'), [{ label: '메모', text: '기존 메모' }])
})
