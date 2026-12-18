package com.cobalion.pos.catalogo;

import static org.assertj.core.api.Assertions.assertThat;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** V7 sobre una base con códigos de proveedor sueltos (V5): se siguen encontrando como referencia. */
@Testcontainers
class MigracionV7Tests {

    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

    @Test
    void losCodigosDeProveedorPasanAReferenciaSinRepetirse() {
        var datos = new DriverManagerDataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
        JdbcTemplate jdbc = new JdbcTemplate(datos);
        Flyway.configure().dataSource(datos).target("6").load().migrate();
        jdbc.execute("""
                INSERT INTO producto (id, sku, nombre, unidad_id, precio_menudeo, texto_busqueda)
                VALUES ('0193f2a0-0000-7000-8000-000000000901', 'FER-1', 'Martillo',
                        '0193f2a0-0000-7000-8000-000000000201', 10, 'fer-1 martiyo');
                INSERT INTO producto_codigo VALUES
                    ('0193f2a0-0000-7000-8000-000000000901', 'BARRAS', '111'),
                    ('0193f2a0-0000-7000-8000-000000000901', 'REFERENCIA', 'MAR-16'),
                    ('0193f2a0-0000-7000-8000-000000000901', 'PROVEEDOR', 'mar-16'),
                    ('0193f2a0-0000-7000-8000-000000000901', 'PROVEEDOR', 'T-900');
                """);

        Flyway.configure().dataSource(datos).target("7").load().migrate();

        assertThat(jdbc.queryForList("SELECT tipo || ':' || codigo FROM producto_codigo ORDER BY tipo, codigo",
                String.class)).containsExactly("BARRAS:111", "REFERENCIA:MAR-16", "REFERENCIA:T-900");
    }
}
