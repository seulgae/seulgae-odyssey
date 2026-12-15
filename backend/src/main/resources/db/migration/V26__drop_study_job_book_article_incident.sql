-- 앱(모바일) 기능에 맞춰 할 일·뽀모도로·보상·알림만 남긴다.
-- 없애는 기능: 학습 목록(문제집·오답 노트·메모), 학습 진도, 개발 과제(+장애 과제), 업계 기사, 채용 공고, 회사 지원 현황.
-- 실행 계정: migrator → SET ROLE owner.

-- 문제집 (학습 목록): 자식 테이블부터
DROP TABLE tb_odsy_book_wrong_note;
DROP TABLE tb_odsy_book_memo;
DROP TABLE tb_odsy_book_answer;
DROP TABLE tb_odsy_book_subscription;
DROP TABLE tb_odsy_book_question;
DROP TABLE tb_odsy_book_chapter;
DROP TABLE tb_odsy_book;

-- 학습 진도
DROP TABLE tb_odsy_study;

-- 업계 기사
DROP TABLE tb_odsy_article_message;
DROP TABLE tb_odsy_article;

-- 회사 지원 현황 → 채용 공고 (지원 현황이 공고를 참조하므로 먼저 지운다)
DROP TABLE tb_odsy_job_application;
DROP TABLE tb_odsy_job_search_filter;
DROP TABLE tb_odsy_job_posting;

-- 개발 과제: 장애 과제를 지우고, 개발 과제로 만든 할 일과 기간 컬럼을 없앤다.
DROP TABLE tb_odsy_dev_incident;
DELETE FROM tb_odsy_todo WHERE development_assignment;
ALTER TABLE tb_odsy_todo DROP CONSTRAINT ck_odsy_todo_date_range;
ALTER TABLE tb_odsy_todo DROP COLUMN development_assignment;
ALTER TABLE tb_odsy_todo DROP COLUMN start_date;

-- AI 붙여넣기는 할 일만 남는다. 다른 화면의 기록은 원본 테이블이 없어졌으므로 함께 지운다.
DELETE FROM tb_odsy_import_history WHERE target IS NOT NULL AND target <> 'TODO';
ALTER TABLE tb_odsy_import_history DROP CONSTRAINT ck_odsy_import_history_target;
ALTER TABLE tb_odsy_import_history ADD CONSTRAINT ck_odsy_import_history_target
    CHECK (target IS NULL OR target = 'TODO');
COMMENT ON COLUMN tb_odsy_import_history.target IS '붙여넣기 대상: TODO';
