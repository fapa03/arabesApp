package com.cobalion.pos.auditoria.internal;

import com.cobalion.pos.auditoria.Bitacora;
import com.cobalion.pos.identidad.UsuarioAutenticado;
import jakarta.persistence.EntityManager;
import jakarta.servlet.http.HttpServletRequest;
import java.util.UUID;
import org.springframework.security.authentication.event.AbstractAuthenticationFailureEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Service
class BitacoraJpa implements Bitacora {

    /** Header que mandará cada PC registrada como terminal (mostrador 1, caja...). */
    static final String HEADER_TERMINAL = "X-Terminal";

    private final EntityManager em;
    private final TransactionTemplate aparte;
    private final TransactionTemplate enCurso;

    BitacoraJpa(EntityManager em, PlatformTransactionManager txManager) {
        this.em = em;
        // Transacción propia: el registro queda aunque la operación que se audita falle.
        this.aparte = new TransactionTemplate(txManager);
        this.enCurso = new TransactionTemplate(txManager);
        this.aparte.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @Override
    public void registrar(String accion, UUID usuarioId, String entidad, UUID entidadId, String detalleJson) {
        guardar(aparte, accion, usuarioId, entidad, entidadId, detalleJson);
    }

    @Override
    public void registrarCambio(String accion, UUID usuarioId, String entidad, UUID entidadId, String detalleJson) {
        guardar(enCurso, accion, usuarioId, entidad, entidadId, detalleJson);
    }

    private void guardar(TransactionTemplate tx, String accion, UUID usuarioId, String entidad, UUID entidadId,
            String detalleJson) {
        HttpServletRequest request = requestActual();
        String terminal = request != null ? request.getHeader(HEADER_TERMINAL) : null;
        String ip = request != null ? request.getRemoteAddr() : null;
        RegistroAuditoria registro =
                new RegistroAuditoria(usuarioId, terminal, ip, accion, entidad, entidadId, detalleJson);
        tx.executeWithoutResult(status -> em.persist(registro));
    }

    @EventListener
    void loginExitoso(AuthenticationSuccessEvent event) {
        if (event.getAuthentication().getPrincipal() instanceof UsuarioAutenticado u) {
            registrar("LOGIN", u.getId(), "usuario", u.getId(), null);
        }
    }

    @EventListener
    void loginFallido(AbstractAuthenticationFailureEvent event) {
        String username = String.valueOf(event.getAuthentication().getName());
        String motivo = event.getException().getClass().getSimpleName();
        registrar("LOGIN_FALLIDO", null, null, null,
                "{\"username\":%s,\"motivo\":%s}".formatted(json(username), json(motivo)));
    }

    private static String json(String s) {
        return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }

    private static HttpServletRequest requestActual() {
        return RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs
                ? attrs.getRequest()
                : null;
    }
}
