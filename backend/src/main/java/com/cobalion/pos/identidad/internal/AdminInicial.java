package com.cobalion.pos.identidad.internal;

import com.cobalion.pos.organizacion.Sucursales;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Si la base no tiene usuarios, crea el administrador inicial con las credenciales de
 * {@code app.bootstrap.admin.*} (variables ADMIN_USERNAME / ADMIN_PASSWORD en producción).
 * Si no están configuradas, no hace nada.
 */
@Component
class AdminInicial implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminInicial.class);

    private final UsuarioRepository usuarios;
    private final RolRepository roles;
    private final Sucursales sucursales;
    private final PasswordEncoder encoder;
    private final String username;
    private final String password;

    AdminInicial(UsuarioRepository usuarios, RolRepository roles, Sucursales sucursales, PasswordEncoder encoder,
            @Value("${app.bootstrap.admin.username:}") String username,
            @Value("${app.bootstrap.admin.password:}") String password) {
        this.usuarios = usuarios;
        this.roles = roles;
        this.sucursales = sucursales;
        this.encoder = encoder;
        this.username = username;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (usuarios.count() > 0 || username.isBlank() || password.isBlank()) {
            return;
        }
        Usuario admin = new Usuario(username, "Administrador", encoder.encode(password));
        admin.asignarRol(roles.findByCodigo("ADMIN").orElseThrow());
        sucursales.activas().forEach(s -> admin.asignarSucursal(s.id()));
        usuarios.save(admin);
        log.warn("Se creó el usuario administrador inicial '{}'. Cambia su contraseña.", username);
    }
}
