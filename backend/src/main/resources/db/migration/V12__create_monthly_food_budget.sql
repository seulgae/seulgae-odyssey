CREATE TABLE tb_odsy_food_budget (
    member_id BIGINT NOT NULL REFERENCES tb_odsy_member(member_id) ON DELETE CASCADE,
    month_start DATE NOT NULL CHECK (EXTRACT(DAY FROM month_start) = 1),
    previous_spend INTEGER NOT NULL CHECK (previous_spend BETWEEN 0 AND 250000),
    PRIMARY KEY (member_id, month_start)
);
