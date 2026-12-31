package com.renaser.ai.ai_engine.administracion.service.impl;

import com.renaser.ai.ai_engine.administracion.dto.DtosAdministracion.SolicitudBorradoPanel;
import com.renaser.ai.ai_engine.administracion.service.ServicioBorradoDatos;
import com.renaser.ai.ai_engine.ai.exception.ResourceNotFoundException;
import com.renaser.ai.ai_engine.archivo.repository.ArchivoRepository;
import com.renaser.ai.ai_engine.archivo.service.AlmacenArchivos;
import com.renaser.ai.ai_engine.auditoria.service.ServicioAuditoria;
import com.renaser.ai.ai_engine.consentimiento.entity.SolicitudBorrado;
import com.renaser.ai.ai_engine.consentimiento.repository.ConsentimientoRepository;
import com.renaser.ai.ai_engine.consentimiento.repository.SolicitudBorradoRepository;
import com.renaser.ai.ai_engine.notificacion.repository.CorreoEnviadoRepository;
import com.renaser.ai.ai_engine.notificacion.service.ServicioCorreo;
import com.renaser.ai.ai_engine.organizacion.entity.Organizacion;
import com.renaser.ai.ai_engine.organizacion.repository.OrganizacionRepository;
import com.renaser.ai.ai_engine.postulacion.entity.EstadoPostulacion;
import com.renaser.ai.ai_engine.postulacion.entity.Postulacion;
import com.renaser.ai.ai_engine.postulacion.repository.CvRepository;
import com.renaser.ai.ai_engine.postulacion.repository.EnlaceCvRepository;
import com.renaser.ai.ai_engine.postulacion.repository.EstadoPostulacionRepository;
import com.renaser.ai.ai_engine.postulacion.repository.PostulacionRepository;
import com.renaser.ai.ai_engine.postulacion.service.MaquinaEstados;
import com.renaser.ai.ai_engine.seguridad.dto.ContextoUsuario;
import com.renaser.ai.ai_engine.usuario.entity.Persona;
import com.renaser.ai.ai_engine.usuario.entity.Usuario;
import com.renaser.ai.ai_engine.usuario.repository.PersonaRepository;
import com.renaser.ai.ai_engine.usuario.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Ver {@link ServicioBorradoDatos}.
 *
 * <p>El borrado de la ley 29733 es DE LA PLATAFORMA: los candidatos son cuentas de la
 * plataforma y sus postulaciones cruzan empresas, así que la anonimización toca datos
 * de varias. Una empresa que pudiera ejecutarlo estaría borrando candidatos ajenos —
 * era la peor de las fugas: destructiva, no de lectura.
 */
@Service
@RequiredArgsConstructor
public class ServicioBorradoDatosImpl implements ServicioBorradoDatos {

    private final SolicitudBorradoRepository solicitudesBorrado;
    private final PersonaRepository personas;
    private final com.renaser.ai.ai_engine.perfil.service.ServicioCicloVidaPerfil cicloVidaPerfil;
    private final UsuarioRepository usuarios;
    private final OrganizacionRepository organizaciones;
    private final ConsentimientoRepository consentimientos;
    private final PostulacionRepository postulaciones;
    private final EstadoPostulacionRepository estados;
    private final CvRepository cvs;
    private final EnlaceCvRepository enlaces;
    private final ArchivoRepository archivos;
    private final CorreoEnviadoRepository correosEnviados;
    private final com.renaser.ai.ai_engine.notificacion.repository.AvisoPortalRepository avisosPortal;
    private final com.renaser.ai.ai_engine.resena.service.ServicioResenasPortal resenas;
    private final AlmacenArchivos almacen;
    private final MaquinaEstados maquina;
    private final ServicioCorreo correo;
    private final ServicioAuditoria auditoria;
    // Su celular y sus vínculos de WhatsApp (V73) se van con el resto de sus datos.
    private final com.renaser.ai.ai_engine.whatsapp.service.AvisosPorWhatsapp whatsapp;
    // Las invitaciones de Drive (V97) llevan su nombre, su correo y su celular: se van enteras.
    private final com.renaser.ai.ai_engine.invitados.service.TachadoDeInvitaciones invitacionesDeDrive;
    // Los informes generales (V101) donde se le compara con otras personas: se borran enteros.
    private final com.renaser.ai.ai_engine.informe.service.general.GuardadoDelInformeGeneral informesGenerales;

    @Override
    public List<SolicitudBorradoPanel> solicitudesBorradoPendientes(ContextoUsuario quien) {
        exigirPlataforma(quien);
        return solicitudesBorrado.findByEjecutadoEnIsNullOrderBySolicitadoEnAsc().stream()
                .map(s -> new SolicitudBorradoPanel(s.getId(), s.getPersonaId(), s.getMotivo(),
                        s.getSolicitadoEn(), s.getEjecutadoEn()))
                .toList();
    }

    // La anonimización completa, en el orden que importa: primero el aviso (todavía hay
    // correo), después el vaciado, y la trazabilidad queda intacta pero sin nombre.
    @Override
    @Transactional
    public void ejecutarBorrado(ContextoUsuario quien, Long solicitudId) {
        exigirPlataforma(quien);
        SolicitudBorrado solicitud = solicitudesBorrado.findById(solicitudId)
                .orElseThrow(() -> new ResourceNotFoundException("Solicitud de borrado", "id", solicitudId));
        if (solicitud.getEjecutadoEn() != null) {
            throw new IllegalStateException("Esta solicitud ya fue ejecutada");
        }
        Persona persona = personas.findById(solicitud.getPersonaId())
                .orElseThrow(() -> new ResourceNotFoundException("Persona", "id", solicitud.getPersonaId()));
        Usuario usuario = usuarios.findFirstByPersonaId(persona.getId()).orElse(null);

        // 1 · El aviso sale antes del vaciado, mientras el correo todavía existe
        if (usuario != null && usuario.getCorreo() != null) {
            correo.enviar(quien.organizacionId(), usuario.getId(), usuario.getCorreo(),
                    "BORRADO_EJECUTADO", Map.of());
        }

        // 1b · WhatsApp (V73): sus vínculos, sus avisos y la baja de su número se borran, y al bot
        // se le cuenta después del commit. Antes de cerrar las postulaciones: así el cierre de
        // cada una ya no encuentra un vínculo que cerrar por «proceso terminado».
        whatsapp.alBorrarLosDatos(persona.getId(), persona.getTelefono());

        // 1c · Las invitaciones de Drive (V97): las de sus postulaciones y las de su correo o su
        // celular. Antes de vaciar la persona y la cuenta, que es con lo que se reconocen.
        List<Long> suyas = usuario == null ? List.of()
                : postulaciones.findByUsuarioIdOrderByCreadoEnDesc(usuario.getId()).stream()
                        .map(Postulacion::getId).toList();
        invitacionesDeDrive.alBorrarLosDatos(suyas, usuario == null ? null : usuario.getCorreo(),
                persona.getTelefono());

        // 1d · Los informes generales (V101) donde aparece: aunque no llevan su nombre, sus textos y
        // sus respuestas hablan de ella. Quien quiera volver a comparar a los demás genera otro.
        informesGenerales.borrarLosDe(suyas);

        // 2 · Las postulaciones activas se cierran con su motivo
        if (usuario != null) {
            for (Postulacion p : postulaciones.findByUsuarioIdOrderByCreadoEnDesc(usuario.getId())) {
                boolean esFinal = estados.findById(p.getEstadoCodigo())
                        .map(EstadoPostulacion::isEsFinal).orElse(true);
                if (!esFinal) {
                    maquina.transicionar(p, "CERRADA", quien,
                            "La persona pidió el borrado de sus datos", false, false, "BORRADO_DATOS");
                }
                // 3 · El CV: el archivo físico se borra, el texto y los enlaces se vacían
                cvs.findByPostulacionId(p.getId()).ifPresent(cv -> {
                    if (cv.getArchivoOriginalId() != null) {
                        archivos.findById(cv.getArchivoOriginalId()).ifPresent(almacen::borrarContenido);
                    }
                    cv.setTextoExtraido(null);
                    cv.setResultadoOrgulloso(null);
                    cvs.save(cv);
                    enlaces.findByCvId(cv.getId()).forEach(e -> {
                        e.setUrl("[eliminado por solicitud de borrado]");
                        enlaces.save(e);
                    });
                });
            }
        }

        // 4 · Los correos enviados conservan la fila pero pierden el contenido personal
        if (usuario != null) {
            correosEnviados.findByUsuarioIdOrderByEnviadoEnDesc(usuario.getId()).forEach(c -> {
                c.setAsunto("[eliminado por solicitud de borrado]");
                c.setCuerpo("[eliminado por solicitud de borrado]");
                correosEnviados.save(c);
            });
        }

        // 5 · El consentimiento pierde el nombre registrado
        consentimientos.findByPersonaId(persona.getId()).forEach(c -> {
            c.setNombreRegistrado(null);
            consentimientos.save(c);
        });

        /*
         * 4b · La pretensión declarada en cada postulación, y los avisos de su campana.
         *
         * Las dos llegaron con la V55 y la V56, y las dos son el mismo dato que ya se
         * borraba por otro lado contado de otra forma:
         *
         *   - `postulacion.pretension_monto` es la cifra exacta que dijo, y vive en una
         *     fila que NO se borra —la postulación se conserva para la trazabilidad del
         *     proceso—. Sin esto, la banda de su perfil desaparecía en el paso 5b y la
         *     cifra concreta seguía viva en el ranking de cada empresa. Es el dato más
         *     sensible que este sistema guarda de una persona y no puede sobrevivir a su
         *     propio borrado por estar en otra columna.
         *   - `aviso_portal` guarda el texto ya armado, igual que `correo_enviado` del paso
         *     4. Los dos salen del mismo hecho; que uno se vacíe y el otro no sería un
         *     olvido, no una decisión.
         *
         * ⚠️ Las tres columnas de la pretensión se limpian JUNTAS: el CHECK
         * `postulacion_pretension_coherente` (V55) rechaza dejar una puesta y las otras no.
         */
        if (usuario != null) {
            for (Postulacion p : postulaciones.findByUsuarioIdOrderByCreadoEnDesc(usuario.getId())) {
                if (p.getPretensionMonto() != null) {
                    p.setPretensionMonto(null);
                    p.setPretensionMoneda(null);
                    p.setPretensionDeclaradaEn(null);
                    postulaciones.save(p);
                }
            }
            // Los avisos se borran enteros y no se vacían: a diferencia del correo, aquí no
            // hay nada que probar. `correo_enviado` conserva su fila porque demuestra que se
            // avisó; un aviso del portal no es prueba de nada frente a nadie.
            avisosPortal.deleteByUsuarioId(usuario.getId());
        }

        /*
         * 5a · Sus reseñas de empresas (V63), con sus respuestas y los reportes, dejan de
         * existir: son opiniones sobre una persona concreta y, con su nombre fuera, el texto
         * seguiría señalándola. Se borran de verdad, no se vacían. Lo que queda es la
         * auditoría de cada publicación —sin texto, que nunca se copió allí— y esta fila con
         * cuántas había.
         */
        Map<String, Integer> sinResenas = resenas.borrarDeLaPersona(persona.getId());
        if (sinResenas.values().stream().anyMatch(n -> n > 0)) {
            auditoria.registrar(quien.organizacionId(), quien, "borrar_resenas_por_borrado_datos",
                    "persona", persona.getId(), sinResenas, null, solicitud.getMotivo());
        }

        // 5b · El perfil del candidato se borra entero, y de verdad — no se anonimiza.
        // No sostiene ninguna decisión (no puntúa), así que no hay nada que conservar.
        // Antes de vaciar la persona, porque se localiza por persona_id.
        cicloVidaPerfil.borrarPorPersona(persona.getId());

        // 6 · La persona queda vacía, la cuenta sin correo y desactivada
        persona.setNombre(null);
        persona.setApellidos(null);
        persona.setTelefono(null);
        persona.setDocumento(null);
        persona.setFechaNacimiento(null);
        // La ciudad también: dice dónde vive alguien, y eso es dato personal aunque venga de
        // una lista cerrada. Con la provincia y el resto del expediente —vacante, fechas,
        // notas— se vuelve a señalar a una persona concreta, que es justo lo que anonimizar
        // tiene que impedir.
        persona.setCiudadUbigeo(null);
        persona.setAnonimizadoEn(Instant.now());
        personas.save(persona);
        if (usuario != null) {
            usuario.setCorreo(null);
            usuario.setEsActivo(false);
            usuarios.save(usuario);
        }

        solicitud.setEjecutadoEn(Instant.now());
        solicitud.setEjecutadoPorUsuarioId(quien.usuarioId());
        solicitudesBorrado.save(solicitud);

        auditoria.registrar(quien.organizacionId(), quien, "ejecutar_borrado_datos",
                "persona", persona.getId(), null, Map.of("anonimizada", true), solicitud.getMotivo());
    }

    // 403 y no 404: estos endpoints no piden un recurso concreto que fingir inexistente,
    // piden una capacidad — y la capacidad es de la dueña de la plataforma.
    private void exigirPlataforma(ContextoUsuario quien) {
        Organizacion plataforma = organizaciones.findByEsPlataformaTrue()
                .orElseThrow(() -> new IllegalStateException(
                        "Ninguna organización está marcada como plataforma"));
        if (!plataforma.getId().equals(quien.organizacionId())) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "El borrado de datos de candidatos lo ejecuta la plataforma");
        }
    }
}
