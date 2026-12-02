-- 기존 사용 금액을 "달마다 한 칸(덮어쓰기)" 에서 "사용 기록 한 줄씩(누적)" 으로 바꾼다.
-- 배달 결제(SPEND)와 같은 표에 kind 로 구분해 쌓는다. 기존 값은 그 달의 한 줄로 옮긴 뒤 옛 표를 지운다.
ALTER TABLE tb_odsy_reward_spend ADD COLUMN kind VARCHAR(10) NOT NULL DEFAULT 'SPEND';
ALTER TABLE tb_odsy_reward_spend
    ADD CONSTRAINT ck_odsy_reward_spend_kind CHECK (kind IN ('SPEND', 'PREVIOUS'));
COMMENT ON COLUMN tb_odsy_reward_spend.kind IS 'SPEND 보상으로 쓴 배달 결제 / PREVIOUS 보상 밖에서 미리 쓴 식비 (예산에서만 빠짐)';

INSERT INTO tb_odsy_reward_spend(member_id, spent_on, amount, kind)
SELECT member_id,
       COALESCE(spent_on, (month_start + INTERVAL '1 month' - INTERVAL '1 day')::date),
       previous_spend,
       'PREVIOUS'
FROM tb_odsy_food_budget
WHERE previous_spend > 0;

DROP TABLE tb_odsy_food_budget;
