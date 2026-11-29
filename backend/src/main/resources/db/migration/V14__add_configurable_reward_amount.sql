ALTER TABLE tb_odsy_reward_settings
    ADD COLUMN reward_amount INTEGER NOT NULL DEFAULT 5000
        CHECK (reward_amount BETWEEN 1 AND 250000);
