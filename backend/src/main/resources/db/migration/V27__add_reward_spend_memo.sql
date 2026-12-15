-- 사용 기록 메모 (앱 내보내기·불러오기용)
ALTER TABLE tb_odsy_reward_spend ADD COLUMN memo VARCHAR(200);
COMMENT ON COLUMN tb_odsy_reward_spend.memo IS '사용 기록 메모 (앱에서 입력, 200자 이하)';
