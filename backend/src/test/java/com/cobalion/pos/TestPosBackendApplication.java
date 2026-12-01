package com.cobalion.pos;

import org.springframework.boot.SpringApplication;

/** Arranca la app con un Postgres desechable (Testcontainers), sin docker-compose. */
public class TestPosBackendApplication {

	public static void main(String[] args) {
		SpringApplication.from(PosBackendApplication::main).with(TestcontainersConfiguration.class).withAdditionalProfiles("dev").run(args);
	}

}
