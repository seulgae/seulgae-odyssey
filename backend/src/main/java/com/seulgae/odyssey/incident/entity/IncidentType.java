package com.seulgae.odyssey.incident.entity;

/**
 * 장애 과제 유형. 출제 프롬프트에 그대로 들어가는 설명을 함께 가진다.
 *
 * @author seulgae
 * @version 1.0, 장애 과제 (SM 유지보수 실습)
 * @see DevIncident
 */
public enum IncidentType {

    /** 유형을 AI 가 고른다 */
    ANY("아무거나", "아래 유형 중 이전 과제와 겹치지 않는 것을 네가 고른다: 느린 목록 조회, N+1 조회, 느린 검색, 동시성 갱신 손실, 예외·트랜잭션 처리 누락, 조회 결과 정합성 오류"),
    /** 느린 목록·페이지 조회 */
    SLOW_QUERY("느린 목록 조회", "목록·페이지 조회가 데이터가 쌓이면서 매우 느려진 장애 (예: 깊은 페이지 OFFSET, 인덱스를 못 타는 조건·정렬, 불필요한 전체 조회)"),
    /** 반복 조회 */
    N_PLUS_ONE("N+1 조회", "목록의 각 행마다 추가 조회가 반복돼 느려진 장애 (예: 서비스 반복문 안의 매퍼 호출, 행마다 집계 쿼리)"),
    /** 느린 검색 */
    SLOW_SEARCH("느린 검색", "검색 조건을 넣으면 매우 느려지는 장애 (예: 앞뒤 % LIKE, 컬럼에 함수 적용, 형 변환으로 인덱스 무력화)"),
    /** 동시성 */
    LOST_UPDATE("동시성 갱신 손실", "동시에 요청하면 값이 틀어지는 장애 (예: 조회 후 계산해서 덮어쓰기, 재고·포인트·조회수 갱신 손실)"),
    /** 예외·트랜잭션 */
    ERROR_HANDLING("예외·트랜잭션 처리 누락", "특정 조건에서 오류가 나거나 일부만 저장되는 장애 (예: 롤백되지 않는 예외, 트랜잭션 경계 누락, null·빈 값 처리 누락)"),
    /** 정합성 */
    DATA_MISMATCH("조회 결과 정합성 오류", "특정 조건에서 조회 결과가 틀리는 장애 (예: 경계값·날짜·시간대 조건, 중복·누락되는 조인, 페이지 사이 중복·누락)");

    private final String label;
    private final String description;

    IncidentType(String label, String description) {
        this.label = label;
        this.description = description;
    }

    public String label() {
        return label;
    }

    public String description() {
        return description;
    }
}
