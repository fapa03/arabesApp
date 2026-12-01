package com.cobalion.pos;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * Monolito modular. Cada paquete directo de {@code com.cobalion.pos} es un módulo
 * (Spring Modulith): solo se usan los tipos del paquete raíz de otro módulo, nunca
 * los de su subpaquete {@code internal}. ModularityTests lo verifica en cada build.
 */
@SpringBootApplication
@EnableJpaAuditing(auditorAwareRef = "auditor")
public class PosBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(PosBackendApplication.class, args);
    }
}
