package com.cobalion.pos;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;
import org.springframework.modulith.docs.Documenter;

/** Falla el build si un módulo usa el paquete internal de otro o si hay ciclos entre módulos. */
class ModularityTests {

    private final ApplicationModules modules = ApplicationModules.of(PosBackendApplication.class);

    @Test
    void verificaLimitesEntreModulos() {
        modules.verify();
    }

    @Test
    void generaDocumentacionDeModulos() {
        // Diagramas PlantUML en target/spring-modulith-docs
        new Documenter(modules).writeDocumentation();
    }
}
