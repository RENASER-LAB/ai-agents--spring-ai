package com.renaser.ai.ai_engine.invitados.service;

import com.renaser.ai.ai_engine.invitados.dto.DtosInvitaciones.EstadoDeLaInvitacion;
import com.renaser.ai.ai_engine.invitados.dto.DtosInvitaciones.InvitacionRecibida;
import com.renaser.ai.ai_engine.invitados.entity.InvitacionDrive;
import com.renaser.ai.ai_engine.invitados.repository.InvitacionDriveRepository;
import com.renaser.ai.ai_engine.invitados.repository.PostulacionDelInvitado;
import com.renaser.ai.ai_engine.vacante.entity.Vacante;
import com.renaser.ai.ai_engine.vacante.repository.VacanteRepository;
import com.renaser.ai.ai_engine.whatsapp.service.Celular;

import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Lo que el script de Drive le cuenta a EX después de cada correo de invitación (V97).
 *
 * <p>Cada invitación va en su propia transacción: una que no vale vuelve como {@code RECHAZADA}
 * con su código y no tumba a las demás de la tanda. Repetir una (mismo archivo, o mismo correo en
 * la misma vacante) no crea otra: responde lo que ya había, sin tocarla. Dos llamadas a la vez con
 * la misma chocan con los únicos de la V97, y la segunda responde lo que dejó la primera.
 *
 * <p>Cómo entra:
 * <ol>
 *   <li>si esa persona ya postuló a esa vacante (correo o celular) → {@code POSTULO};</li>
 *   <li>si viene del historial → {@code HISTORICA}: se tacha si postula, nunca recibe WhatsApp;</li>
 *   <li>si otra invitación de esa vacante ya tiene ese celular → {@code DESCARTADA} por
 *       {@code DUPLICADA}: dos CV de la misma persona no reciben dos WhatsApp;</li>
 *   <li>si no → {@code PENDIENTE}.</li>
 * </ol>
 */
@Service
@Slf4j
public class InvitacionesDesdeDrive {

    public static final String FALTAN_DATOS = "FALTAN_DATOS";
    public static final String ARCHIVO_INVALIDO = "ARCHIVO_INVALIDO";
    public static final String CORREO_INVALIDO = "CORREO_INVALIDO";
    public static final String FECHA_INVALIDA = "FECHA_INVALIDA";
    public static final String VACANTE_INEXISTENTE = "VACANTE_INEXISTENTE";
    public static final String NO_SE_PUDO_GUARDAR = "NO_SE_PUDO_GUARDAR";

    /** Lo máximo por llamada: la carga del historial va en tandas. */
    public static final int MAXIMO_POR_LLAMADA = 200;

    private final InvitacionDriveRepository invitaciones;
    private final VacanteRepository vacantes;
    private final QuienYaPostulo quienYaPostulo;
    private final TransactionTemplate enSuTransaccion;

    public InvitacionesDesdeDrive(InvitacionDriveRepository invitaciones, VacanteRepository vacantes,
                                  QuienYaPostulo quienYaPostulo, PlatformTransactionManager transacciones) {
        this.invitaciones = invitaciones;
        this.vacantes = vacantes;
        this.quienYaPostulo = quienYaPostulo;
        this.enSuTransaccion = new TransactionTemplate(transacciones);
        this.enSuTransaccion.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    /** Apunta la tanda y dice cómo quedó cada una, en el mismo orden. */
    public List<EstadoDeLaInvitacion> apuntar(List<InvitacionRecibida> tanda) {
        List<EstadoDeLaInvitacion> estados = new ArrayList<>(tanda.size());
        for (InvitacionRecibida una : tanda) {
            estados.add(apuntarUna(una));
        }
        return estados;
    }

    private EstadoDeLaInvitacion apuntarUna(InvitacionRecibida recibida) {
        String archivoId = recibida == null || recibida.archivoId() == null ? null : recibida.archivoId().trim();
        Leida leida = leer(recibida, archivoId);
        if (leida.rechazo() != null) {
            return EstadoDeLaInvitacion.rechazada(archivoId, leida.rechazo());
        }
        try {
            return enSuTransaccion.execute(t -> guardar(leida));
        } catch (DataIntegrityViolationException carrera) {
            // Otra llamada apuntó la misma a la vez: los únicos de la V97 frenaron la segunda, que
            // responde lo que dejó la primera.
            Optional<InvitacionDrive> yaEstaba = enSuTransaccion.execute(t -> laQueYaEstaba(leida));
            return yaEstaba != null && yaEstaba.isPresent()
                    ? EstadoDeLaInvitacion.de(archivoId, yaEstaba.get().getEstado())
                    : EstadoDeLaInvitacion.rechazada(archivoId, NO_SE_PUDO_GUARDAR);
        } catch (RuntimeException fallo) {
            log.error("No se pudo apuntar la invitación del archivo {} a la vacante {}: {}", archivoId,
                    leida.vacanteId(), fallo.getMessage());
            return EstadoDeLaInvitacion.rechazada(archivoId, NO_SE_PUDO_GUARDAR);
        }
    }

    /** Lo recibido, limpio y comprobado sin tocar la base; o el código con que se rechaza. */
    private record Leida(String archivoId, Long vacanteId, String nombre, String correo,
                         String celular, String plataforma, Instant invitadoEn, boolean historica,
                         String rechazo) {

        static Leida rechazada(String codigo) {
            return new Leida(null, null, null, null, null, null, null, false, codigo);
        }
    }

    private static Leida leer(InvitacionRecibida recibida, String archivoId) {
        if (recibida == null || archivoId == null || archivoId.isEmpty() || recibida.vacanteId() == null
                || ReglasDeLaInvitacion.nombre(recibida.nombre()) == null
                || recibida.correo() == null || recibida.correo().isBlank()
                || recibida.invitadoEn() == null || recibida.invitadoEn().isBlank()) {
            return Leida.rechazada(FALTAN_DATOS);
        }
        if (archivoId.length() > ReglasDeLaInvitacion.LARGO_DEL_ARCHIVO) {
            return Leida.rechazada(ARCHIVO_INVALIDO);
        }
        String correo = ReglasDeLaInvitacion.correo(recibida.correo());
        if (!ReglasDeLaInvitacion.esCorreo(correo)) {
            return Leida.rechazada(CORREO_INVALIDO);
        }
        Optional<Instant> invitadoEn = ReglasDeLaInvitacion.instante(recibida.invitadoEn());
        if (invitadoEn.isEmpty()) {
            return Leida.rechazada(FECHA_INVALIDA);
        }
        // Un celular que no se puede normalizar se guarda vacío: la invitación vale igual.
        String celular = Celular.comoE164(recibida.celular()).orElse(null);
        return new Leida(archivoId, recibida.vacanteId(), ReglasDeLaInvitacion.nombre(recibida.nombre()),
                correo, celular, ReglasDeLaInvitacion.plataforma(recibida.plataforma()), invitadoEn.get(),
                Boolean.TRUE.equals(recibida.historica()), null);
    }

    private EstadoDeLaInvitacion guardar(Leida leida) {
        Optional<InvitacionDrive> yaEstaba = laQueYaEstaba(leida);
        if (yaEstaba.isPresent()) {
            return EstadoDeLaInvitacion.de(leida.archivoId(), yaEstaba.get().getEstado());
        }
        Vacante vacante = vacantes.findById(leida.vacanteId()).orElse(null);
        if (vacante == null) {
            return EstadoDeLaInvitacion.rechazada(leida.archivoId(), VACANTE_INEXISTENTE);
        }
        Instant ahora = Instant.now();
        InvitacionDrive nueva = InvitacionDrive.builder()
                .vacanteId(vacante.getId())
                .organizacionId(vacante.getOrganizacionId())
                .archivoDriveId(leida.archivoId())
                .nombre(leida.nombre())
                .correo(leida.correo())
                .celular(leida.celular())
                .plataforma(leida.plataforma())
                .invitadoEn(leida.invitadoEn())
                .historica(leida.historica())
                .estado(InvitacionDrive.PENDIENTE)
                .intentos(0)
                .creadoEn(ahora)
                .actualizadoEn(ahora)
                .build();
        Optional<PostulacionDelInvitado> suPostulacion =
                quienYaPostulo.de(vacante.getId(), leida.correo(), leida.celular());
        if (suPostulacion.isPresent()) {
            nueva.postulo(suPostulacion.get().id(), suPostulacion.get().creadoEn(), ahora);
        } else if (leida.historica()) {
            nueva.setEstado(InvitacionDrive.HISTORICA);
        } else if (leida.celular() != null
                && invitaciones.existsByVacanteIdAndCelularAndHistoricaFalse(vacante.getId(), leida.celular())) {
            nueva.descartar(InvitacionDrive.DUPLICADA, ahora);
        }
        // saveAndFlush: el choque con los únicos tiene que saltar aquí, dentro del try de quien
        // llama, y no al confirmar.
        invitaciones.saveAndFlush(nueva);
        return EstadoDeLaInvitacion.de(leida.archivoId(), nueva.getEstado());
    }

    private Optional<InvitacionDrive> laQueYaEstaba(Leida leida) {
        return invitaciones.findByVacanteIdAndArchivoDriveId(leida.vacanteId(), leida.archivoId())
                .or(() -> invitaciones.findByVacanteIdAndCorreo(leida.vacanteId(), leida.correo()));
    }
}
