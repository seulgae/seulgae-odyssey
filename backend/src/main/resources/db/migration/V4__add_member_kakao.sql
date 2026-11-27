-- 카카오 로그인 회원
-- 아이디 회원: login_id + password_hash 가 있고 kakao_id 는 NULL
-- 카카오 회원: kakao_id 가 있고 login_id / password_hash 는 NULL (처음 카카오 로그인할 때 자동 가입)
-- 두 방식의 계정은 서로 연결하지 않는다. (각각 별도 회원)

ALTER TABLE tb_odsy_member ALTER COLUMN login_id DROP NOT NULL;
ALTER TABLE tb_odsy_member ALTER COLUMN password_hash DROP NOT NULL;
ALTER TABLE tb_odsy_member ADD COLUMN kakao_id BIGINT;
ALTER TABLE tb_odsy_member ADD CONSTRAINT uk_odsy_member_kakao_id UNIQUE (kakao_id);

-- 회원은 반드시 한 가지 로그인 수단을 가진다.
ALTER TABLE tb_odsy_member ADD CONSTRAINT ck_odsy_member_login_method CHECK (
    (login_id IS NOT NULL AND password_hash IS NOT NULL) OR kakao_id IS NOT NULL
);

COMMENT ON COLUMN tb_odsy_member.kakao_id IS '카카오 회원번호 (/v2/user/me 의 id). 카카오 토큰과 그 밖의 개인정보는 저장하지 않는다.';
COMMENT ON COLUMN tb_odsy_member.login_id IS '로그인 아이디 (아이디 회원만, 카카오 회원은 NULL)';
