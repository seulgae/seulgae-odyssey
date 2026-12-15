# 운영 마이그레이션 이미지 (Flyway CLI + SQL).
# 공식 redgate/flyway 이미지(약 1.9GB) 대신 PostgreSQL 에 필요한 jar 만 Alpine JRE 에 올린다.

# 1단계: Maven(약 9MB, SHA-512 확인)으로 PostgreSQL 용 Flyway CLI jar 만 받는다.
#        최종 이미지와 같은 베이스를 써서 서버에 큰 빌드용 이미지가 남지 않게 한다.
FROM eclipse-temurin:21-jre-alpine AS cli
ARG MAVEN_VERSION=3.9.11
ARG MAVEN_SHA512=bcfe4fe305c962ace56ac7b5fc7a08b87d5abd8b7e89027ab251069faebee516b0ded8961445d6d91ec1985dfe30f8153268843c89aa392733d1a3ec956c9978
WORKDIR /build
RUN wget -q -O maven.tar.gz "https://archive.apache.org/dist/maven/maven-3/${MAVEN_VERSION}/binaries/apache-maven-${MAVEN_VERSION}-bin.tar.gz" \
    && echo "${MAVEN_SHA512}  maven.tar.gz" | sha512sum -c - \
    && tar -xzf maven.tar.gz && rm maven.tar.gz
COPY deploy/prd/migration-cli/pom.xml .
# Maven Central 이 잠깐 느리거나 끊겨도 배포가 실패하지 않게 플러그인을 정확히 지정하고 3번까지 다시 시도한다.
RUN for attempt in 1 2 3; do \
        "apache-maven-${MAVEN_VERSION}/bin/mvn" -B -q \
            -Daether.connector.http.retryHandler.count=3 -Daether.connector.requestTimeout=60000 \
            org.apache.maven.plugins:maven-dependency-plugin:3.11.0:copy-dependencies \
            -DincludeScope=runtime -DoutputDirectory=/flyway/lib && break; \
        [ "$attempt" = 3 ] && exit 1; echo "Maven 재시도 ($attempt)"; sleep 10; \
    done \
    && ls /flyway/lib/postgresql-*.jar /flyway/lib/flyway-database-postgresql-*.jar

# 2단계: 실행 이미지
FROM eclipse-temurin:21-jre-alpine
COPY --from=cli /flyway/lib /flyway/lib
RUN printf '#!/bin/sh\nexec java -cp "/flyway/lib/*" org.flywaydb.commandline.Main "$@"\n' > /usr/local/bin/flyway \
    && chmod 0755 /usr/local/bin/flyway
# 실행 계정(10001)은 홈 디렉터리가 없으므로 Flyway 가 쓰는 사용자 폴더를 /tmp 로 둔다.
ENV HOME=/tmp
COPY backend/src/main/resources/db/migration /odyssey/sql
COPY deploy/prd/migration-callbacks /odyssey/callbacks
COPY deploy/prd/migration.sh /odyssey/migration.sh
ENTRYPOINT ["/bin/sh", "/odyssey/migration.sh"]
