-- 카카오 로그인과 모바일 푸시(Outbox → Kafka → FCM)를 없앤다. 웹 벨 알림(tb_odsy_notification)과 아침 요약 설정은 남긴다.
-- 실행 계정: migrator → SET ROLE owner.

-- 모바일 푸시
DROP TABLE tb_odsy_push_delivery;
DROP TABLE tb_odsy_push_device;
DROP TABLE tb_odsy_outbox_event;
ALTER TABLE tb_odsy_notification_setting DROP COLUMN push_enabled;
COMMENT ON TABLE tb_odsy_notification_setting IS '알림 설정 (아침 요약 사용 여부·시각)';
COMMENT ON TABLE tb_odsy_notification IS '알림 (웹 벨 목록)';

-- 카카오 로그인: 카카오 회원이 있으면 아래 NOT NULL 에서 실패하므로 먼저 확인한다.
ALTER TABLE tb_odsy_member DROP CONSTRAINT ck_odsy_member_login_method;
ALTER TABLE tb_odsy_member DROP COLUMN kakao_id;
ALTER TABLE tb_odsy_member ALTER COLUMN login_id SET NOT NULL;
ALTER TABLE tb_odsy_member ALTER COLUMN password_hash SET NOT NULL;
COMMENT ON COLUMN tb_odsy_member.login_id IS '로그인 아이디';

-- 세션에 저장된 로그인 정보(LoginMember) 형식이 바뀌어 기존 세션은 읽을 수 없다. 모두 다시 로그인한다.
DELETE FROM tb_odsy_session;
