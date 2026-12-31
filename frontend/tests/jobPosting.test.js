import assert from 'node:assert/strict'
import test from 'node:test'
import { formatPostingSummary, postingKey, postingSections, readPostingDraft, splitJobMemo } from '../src/features/job/jobPosting.js'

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

test('공고의 구분자를 제목으로 바꾸고 여러 줄 본문과 일반 문장을 유지한다', () => {
  const summary = [
    '상시채용',
    '기업·사업 — 소프트웨어 개발·공급',
    '업무 — Java/Spring 시스템 설계',
    '금융권 SI 프로젝트 수행',
    '',
    '기술·요건 — 개발 경력 3년 이상',
    '근무 — 평일 09:00–18:00',
  ].join('\n')
  assert.deepEqual(postingSections(summary), [
    { title: '', text: '상시채용' },
    { title: '기업·사업', text: '소프트웨어 개발·공급' },
    { title: '업무', text: 'Java/Spring 시스템 설계\n금융권 SI 프로젝트 수행' },
    { title: '기술·요건', text: '개발 경력 3년 이상' },
    { title: '근무', text: '평일 09:00–18:00' },
  ])
  assert.deepEqual(postingSections('항목 구분 없이 작성한 내용'), [{ title: '', text: '항목 구분 없이 작성한 내용' }])
})

test('공고 본문에서 마침표 뒤에 줄을 바꾸되 날짜와 URL 내부의 점을 보존한다', () => {
  const summary = '기술·요건 — 경력 3년 이상(졸업예정자 가능). Java 웹 개발 경험 필요. Spring 우대.\n'
    + '근무 — 2026.12.31 마감. [공고](https://www.saramin.co.kr/zf_user/jobs/view?rec_idx=1)\n'
    + '서울 근무'
  assert.deepEqual(postingSections(summary), [
    { title: '기술·요건', text: '경력 3년 이상(졸업예정자 가능).\nJava 웹 개발 경험 필요.\nSpring 우대.' },
    { title: '근무', text: '2026.12.31 마감.\n[공고](https://www.saramin.co.kr/zf_user/jobs/view?rec_idx=1)\n서울 근무' },
  ])
})
