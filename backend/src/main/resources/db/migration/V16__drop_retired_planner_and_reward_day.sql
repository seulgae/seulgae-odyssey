-- 플래너 연결과 일일 달성 기록은 현재 기능에서 사용하지 않는다.
DROP TABLE tb_odsy_plan_todo;
DROP TABLE tb_odsy_plan;
DROP TABLE tb_odsy_reward_day;

-- 플래너 연결의 복합 외래 키를 위해 추가했던 제약을 제거한다.
ALTER TABLE tb_odsy_todo DROP CONSTRAINT tb_odsy_todo_member_id_todo_id_key;
