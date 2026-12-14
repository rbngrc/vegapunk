package com.somacyl.vegapunk.application.seguridad;

import com.somacyl.vegapunk.application.auth.Sesion;
import com.somacyl.vegapunk.domain.model.usuario.App;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.seguridad.AuditoriaDbo;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.seguridad.AuditoriaJpaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Registro de auditoria de operaciones administrativas. Nunca guarda
 * contrasenas, tokens ni secretos. Un fallo al auditar se anota en el log
 * pero no debe impedir la operacion de negocio ya validada.
 */
@Service
public class AuditoriaService {

    private static final Logger log = LoggerFactory.getLogger(AuditoriaService.class);

    private final AuditoriaJpaRepository auditoria;

    public AuditoriaService(AuditoriaJpaRepository auditoria) {
        this.auditoria = auditoria;
    }

    public record AuditoriaDto(Long id, LocalDateTime momento, String actorUsername, String accion,
                               String entidad, String entidadId, String app, String detalle) {
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registrar(Sesion sesion, String accion, String entidad, String entidadId,
                          App app, String detalle) {
        registrarInterno(sesion == null ? null : sesion.usuarioId(),
                sesion == null ? null : sesion.username(), accion, entidad, entidadId, app, detalle);
    }

    /** Auditoria de operaciones hechas con credencial tecnica (sin sesion de usuario). */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registrarTecnica(String actorIdentificador, String accion, String entidad,
                                 String entidadId, App app, String detalle) {
        registrarInterno(null, actorIdentificador, accion, entidad, entidadId, app, detalle);
    }

    private void registrarInterno(Long actorUsuarioId, String actorUsername, String accion,
                                  String entidad, String entidadId, App app, String detalle) {
        try {
            AuditoriaDbo dbo = new AuditoriaDbo();
            dbo.setMomento(LocalDateTime.now());
            dbo.setActorUsuarioId(actorUsuarioId);
            dbo.setActorUsername(actorUsername);
            dbo.setAccion(accion);
            dbo.setEntidad(entidad);
            dbo.setEntidadId(entidadId);
            dbo.setApp(app == null ? null : app.name());
            dbo.setDetalle(detalle == null ? null : detalle.substring(0, Math.min(detalle.length(), 1000)));
            auditoria.save(dbo);
        } catch (RuntimeException e) {
            log.warn("No se ha podido registrar auditoria {} sobre {}: {}", accion, entidad, e.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public Page<AuditoriaDto> listar(Sesion sesion, App app, int pagina, int tamano) {
        if (!sesion.esPlataforma() && !sesion.esAdminDeAlgunaApp()) {
            throw new com.somacyl.vegapunk.application.auth.AutorizacionDenegadaException(
                    "La sesion " + sesion.descripcion() + " no puede consultar la auditoria");
        }
        App alcance = sesion.esPlataforma() ? app : sesion.app();
        int tamanoSeguro = Math.min(Math.max(1, tamano), 100);
        PageRequest paginable = PageRequest.of(Math.max(0, pagina), tamanoSeguro);
        Page<AuditoriaDbo> resultado = (alcance == null)
                ? auditoria.findAllByOrderByMomentoDesc(paginable)
                : auditoria.findByAppOrderByMomentoDesc(alcance.name(), paginable);
        List<AuditoriaDto> items = resultado.getContent().stream()
                .map(d -> new AuditoriaDto(d.getId(), d.getMomento(), d.getActorUsername(), d.getAccion(),
                        d.getEntidad(), d.getEntidadId(), d.getApp(), d.getDetalle()))
                .toList();
        return new org.springframework.data.domain.PageImpl<>(
                items, paginable, resultado.getTotalElements());
    }
}
