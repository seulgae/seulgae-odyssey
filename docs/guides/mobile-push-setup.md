# 모바일 푸시 알림 설정 가이드 (직접 하실 일)

코드는 설정이 없어도 정상 동작합니다. (벨 알림·아침 요약은 동작, 푸시만 꺼짐)
`ODYSSEY_PUSH_KAFKA_ENABLED=false` 인 동안에는 푸시 요청(Outbox)을 쌓지 않으므로, 나중에 켜도 지난 알림이 한꺼번에 가지 않습니다.
아래 순서대로 **개발(`seulgae-lab-dev`) → 확인 → 운영(`seulgae-lab`)** 으로 켭니다. 두 서버는 **Firebase 프로젝트·Kafka 계정을 따로** 씁니다.

> 비밀값(서비스 계정 키, Kafka 비밀번호)은 채팅·Git·로그에 남기지 마세요. 서버의 `secrets/` 파일로만 둡니다.

## 1. Firebase 프로젝트 (무료, 개발·운영 각각)

1. https://console.firebase.google.com → **프로젝트 추가** → 이름 예: `seulgae-odyssey-dev`, `seulgae-odyssey-prd` (Google 애널리틱스는 꺼도 됨)
2. 프로젝트 설정(톱니) → **일반** → 내 앱 → **웹(</>)** 추가 → 앱 닉네임 `odyssey-web` (호스팅 체크 안 함)
   - 나오는 설정에서 `apiKey`, `projectId`, `messagingSenderId`, `appId` 를 적어 둡니다. (공개값)
3. 프로젝트 설정 → **클라우드 메시징** → **웹 구성 > 웹 푸시 인증서 > 키 쌍 생성** → 공개키(VAPID)를 적어 둡니다.
4. 프로젝트 설정 → **서비스 계정** → **새 비공개 키 생성** → JSON 파일 다운로드
   - 이 파일이 **비밀값**입니다. 바로 서버로 옮기고 PC 에서는 지우세요.

FCM(Cloud Messaging)은 무료이며, 다른 Firebase 서비스(인증·DB)는 켜지 않습니다.

## 2. Kafka 계정·권한·토픽 (서버 관리자, 각 서버에서)

브로커는 `SASL_SSL + SCRAM-SHA-512`, ACL 기본 거부, 토픽 자동 생성 꺼짐입니다. 관리자 계정(`kafka_admin`) 접속 설정 파일(예: `admin.properties`)은 기존 슬개 연구소 방식대로 쓰세요.

```bash
# kafka 컨테이너 안에서 (예: sudo docker exec -it kafka bash), admin.properties 는 관리자 접속 설정
B=kafka:29092; C=/path/to/admin.properties

# 1) 오디세이 전용 SCRAM 계정 (비밀번호는 직접 생성, 화면 기록에 남지 않게)
/opt/kafka/bin/kafka-configs.sh --bootstrap-server $B --command-config $C --alter \
  --entity-type users --entity-name odyssey_push --add-config 'SCRAM-SHA-512=[password=<생성한 비밀번호>]'

# 2) 토픽 (자동 생성이 꺼져 있음)
/opt/kafka/bin/kafka-topics.sh --bootstrap-server $B --command-config $C --create \
  --topic notification.push.requested --partitions 1 --replication-factor 1 --config retention.ms=604800000
/opt/kafka/bin/kafka-topics.sh --bootstrap-server $B --command-config $C --create \
  --topic notification.push.dlt --partitions 1 --replication-factor 1 --config retention.ms=2592000000

# 3) ACL: 발행(요청·DLT), 소비(요청), 소비자 그룹
/opt/kafka/bin/kafka-acls.sh --bootstrap-server $B --command-config $C --add --allow-principal User:odyssey_push \
  --operation Write --operation Describe --topic notification.push.requested
/opt/kafka/bin/kafka-acls.sh --bootstrap-server $B --command-config $C --add --allow-principal User:odyssey_push \
  --operation Read --operation Describe --topic notification.push.requested
/opt/kafka/bin/kafka-acls.sh --bootstrap-server $B --command-config $C --add --allow-principal User:odyssey_push \
  --operation Write --operation Describe --topic notification.push.dlt
/opt/kafka/bin/kafka-acls.sh --bootstrap-server $B --command-config $C --add --allow-principal User:odyssey_push \
  --operation Read --group odyssey-push
```

## 3. 서버 비밀 파일 (각 서버의 오디세이 앱 디렉터리 `secrets/`)

`control/compose.yaml` 기준 `../secrets/` 입니다. 기존 `odyssey_app.password` 와 같은 소유자·권한으로 둡니다.

| 파일 | 내용 | 설정 전 |
|---|---|---|
| `kafka-odyssey.password` | 2-1에서 만든 Kafka 비밀번호 (개행 없이) | 빈 파일 |
| `kafka-ca.crt` | `/opt/seulgae-lab/infra/kafka/config/ca.crt` 복사본 | 빈 파일 |
| `firebase-service-account.json` | 1-4의 서비스 계정 JSON | 빈 파일 (FCM 꺼짐) |

```bash
cd <오디세이 앱 디렉터리>/secrets
sudo install -m 0400 /dev/null kafka-odyssey.password          # 설정 전 빈 파일
printf '%s' '<Kafka 비밀번호>' | sudo tee kafka-odyssey.password >/dev/null   # 설정할 때
sudo install -m 0400 /opt/seulgae-lab/infra/kafka/config/ca.crt kafka-ca.crt
sudo install -m 0400 <받은 JSON 경로> firebase-service-account.json
```
(소유자는 기존 secret 파일과 맞추세요: `ls -l` 로 확인)

## 4. 환경변수 (`.env`) 와 compose 반영

`.env` 에 추가 (`deploy/prd/production.env.example` 참고):
```
ODYSSEY_NOTIFICATION_SCHEDULER_ENABLED=true
ODYSSEY_PUSH_KAFKA_ENABLED=true
KAFKA_USERNAME=odyssey_push
FIREBASE_WEB_API_KEY=...        # 1-2 값 (서버별 Firebase 프로젝트)
FIREBASE_WEB_PROJECT_ID=...
FIREBASE_WEB_MESSAGING_SENDER_ID=...
FIREBASE_WEB_APP_ID=...
FIREBASE_WEB_VAPID_KEY=...      # 1-3 공개키
```
저장소의 `deploy/prd/compose.yaml` 이 바뀌었으므로, 서버의 `control/compose.yaml` 을 새 버전으로 설치한 뒤(기존 `bootstrap-prod-host.sh` 절차) 다음 배포 또는 백엔드 재생성으로 반영합니다.
**3번의 secret 파일이 없으면 compose 가 시작되지 않으니, 반드시 먼저 (빈 파일이라도) 만들어 두세요.**

확인: 로그인 후 `GET /api/v1/push/config` → `{"fcmAvailable":true,"kafkaEnabled":true,"web":{...}}`

## 5. 안드로이드 실기기 확인 (수동)

1. 크롬으로 `https://<서버 주소>` 접속 → 로그인 → (권장) 홈 화면에 설치
2. 사용자 메뉴 → **알림 설정** → **이 기기에서 알림 받기** → 권한 **허용** → "등록됨"
3. **테스트 알림 보내기** → 몇 초 안에 알림창에 "테스트 알림" 이 오면 성공
4. 앱을 **완전히 닫고**(최근 앱에서 지움) 화면을 끈 뒤 다른 기기(PC)에서 같은 계정으로 테스트 알림 → **잠금 화면**에 표시되는지
5. 알림을 눌러 앱이 열리고 해당 화면으로 이동하는지
6. 아침 요약: 알림 설정에서 요약 시각을 몇 분 뒤로 바꾸고, 오늘 마감 할 일을 하나 만든 뒤 기다림 (스케줄러는 10분 간격)

| 증상 | 확인할 것 |
|---|---|
| "지원 안 함" | 크롬 최신 버전인지, 시크릿 모드가 아닌지 |
| 권한 "거부됨" | 휴대폰 설정 > 앱 > 크롬(또는 설치한 앱) > 알림 허용. 앱은 다시 묻지 않습니다 |
| 등록됐는데 안 옴 | `push/config` 의 `fcmAvailable`·`kafkaEnabled`, 백엔드 로그의 Outbox 발행 실패, Kafka ACL |
| 늦게 옴 | 배터리 최적화(절전)·방해 금지. FCM 은 기기 상태에 따라 지연될 수 있음 |

## 6. 장애 대응

| 상황 | 동작 | 할 일 |
|---|---|---|
| Kafka 중단 | 알림 저장·벨은 정상, Outbox 가 PENDING 으로 쌓임 (30초→최대 1시간 간격 재시도, 10회 후 FAILED). 늦게 발행된 알림은 푸시하지 않음(아침 요약은 당일만, 그 밖은 6시간) | Kafka 복구 후 자동 발행. FAILED 는 `UPDATE tb_odsy_outbox_event SET status='PENDING', retry_count=0, next_retry_at=now() WHERE status='FAILED';` 로 재시도 |
| FCM 일시 장애 | 소비자가 1·2·4초 간격으로 3번 재시도 후 `notification.push.dlt` | DLT 메시지 확인 후 필요하면 원 토픽으로 다시 보냄 (이미 보낸 기기는 건너뜀) |
| 무효 토큰 | 해당 기기 비활성화 | 사용자가 다시 "이 기기에서 알림 받기" |
| 서버가 꺼져 있었음 | 켜지면 쌓인 Outbox 부터 발행. 아침 요약은 당일 22시 전이면 한 번 보충, 지난 날짜는 안 보냄 | 없음 |
