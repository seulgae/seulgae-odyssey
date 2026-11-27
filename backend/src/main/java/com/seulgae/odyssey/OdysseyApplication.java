package com.seulgae.odyssey;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Seulgae Odyssey 백엔드 애플리케이션 시작점.
 *
 * @author seulgae
 * @version 1.0, Phase 01 초기 환경 구성
 * @see "application.yml"
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class OdysseyApplication {

	/**
	 * 스프링 부트 애플리케이션을 실행한다.
	 *
	 * @param args (String[]) 실행 인자 (예: --spring.profiles.active=local)
	 */
	public static void main(String[] args) {
		SpringApplication.run(OdysseyApplication.class, args);
	}

}
