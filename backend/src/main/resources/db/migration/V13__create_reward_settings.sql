CREATE TABLE tb_odsy_reward_settings (
    member_id BIGINT NOT NULL REFERENCES tb_odsy_member(member_id) ON DELETE CASCADE,
    month_start DATE NOT NULL CHECK (EXTRACT(DAY FROM month_start) = 1),
    completions_per_reward INTEGER NOT NULL CHECK (completions_per_reward BETWEEN 1 AND 100),
    PRIMARY KEY (member_id, month_start)
);
