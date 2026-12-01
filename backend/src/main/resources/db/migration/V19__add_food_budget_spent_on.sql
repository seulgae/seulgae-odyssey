-- 기존 사용 금액(이달 합계)을 언제 썼는지 기록한다. 예전 행은 날짜가 없다 (NULL).
ALTER TABLE tb_odsy_food_budget ADD COLUMN spent_on DATE;
COMMENT ON COLUMN tb_odsy_food_budget.spent_on IS '기존 사용 금액을 쓴 날 (해당 월 안, 오늘 이전)';
