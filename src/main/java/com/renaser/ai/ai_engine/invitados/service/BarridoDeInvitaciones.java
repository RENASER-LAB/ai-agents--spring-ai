package com.renaser.ai.ai_engine.invitados.service;

import com.renaser.ai.ai_engine.invitados.entity.InvitacionDrive;
import com.renaser.ai.ai_engine.invitados.repository.InvitacionDriveRepository;
import com.renaser.ai.ai_engine.invitados.repository.PostulacionDelInvitado;
import com.renaser.ai.ai_engine.invitados.service.ModoDeLasInvitaciones.Modo;
import com.renaser.ai.ai_engine.portal.service.ServicioTablonPortal;
import com.renaser.ai.ai_engine.vacante.entity.Vacante;
import com.renaser.ai.ai_engine.vacante.repository.VacanteRepository;
import com.renaser.ai.ai_engine.whatsapp.repository.BajaWhatsappRepository;
import com.renaser.ai.ai_engine.whatsapp.service.UuidV7;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/**
 * El barrido de las 24 horas (V97): decide, una por una, qué pasa con cada invitación pendiente
 * cuyo correo salió hace 24 horas o más. Las más antiguas primero, así lo acumulado de la noche
 * pasa antes que lo nuevo.
 *
 * <p>Cada una en su propia transacción, con su fila bloqueada sin esperar: si otro barrido la
 * tiene, este la salta. Y dentro, todo vuelve a mirarse:
 * <ol>
 *   <li>si ya postuló (correo o celular, misma vacante) → {@code POSTULO};</li>
 *   <li>si la vacante ya no acepta postulaciones (el colador del tablón) → {@code DESCARTADA}
 *       por {@code VACANTE_CERRADA};</li>
 *   <li>sin celular → {@code SIN_CELULAR}; con el número dado de baja → {@code BAJA};</li>
 *   <li>con su hora de envío pasada hace más de las horas de vencimiento → {@code VENCIDA};</li>
 *   <li>si otra de la misma vacante con el mismo celular ya entró a la cola, o sale antes →
 *       {@code DUPLICADA};</li>
 *   <li>fuera del horario o con el tope del día cumplido → se queda pendiente para el siguiente
 *       barrido válido;</li>
 *   <li>si pasa todo → {@code POR_ENVIAR} (o {@code SIMULADA} en simulacro).</li>
 * </ol>
 * Los pasos 5 a 7 van en fila entre barridos ({@link InvitacionDriveRepository#esperarTurno}):
 * dos a la vez no se pasan del tope ni mandan dos WhatsApp al mismo número.
 *
 * <p>Con el modo apagado no decide nada. Las históricas nunca están pendientes, así que nunca
 * pasan por aquí.
 */
@Component
@Slf4j
public class BarridoDeInvitaciones {

    /** Cuántas se miran en cada barrido: de sobra para un tope de 100 al día. */
    static final int TANDA = 500;

    /** La clave del candado de transacción del tope diario (arbitraria, pero fija). */
    static final long CLAVE_DEL_TOPE = 9_700_000_001L;

    private final InvitacionDriveRepository invitaciones;
    private final VacanteRepository vacantes;
    private final BajaWhatsappRepository bajas;
    private final ServicioTablonPortal tablon;
    private final QuienYaPostulo quienYaPostulo;
    private final ModoDeLasInvitaciones modo;
    private final PropiedadesInvitaciones propiedades;
    private final TransactionTemplate enSuTransaccion;
    private final Clock reloj;

    @Autowired
    @SuppressWarnings("java:S107") // Cada uno es una tabla o una regla que la decisión consulta.
    public BarridoDeInvitaciones(InvitacionDriveRepository invitaciones, VacanteRepository vacantes,
                                 BajaWhatsappRepository bajas, ServicioTablonPortal tablon,
                                 QuienYaPostulo quienYaPostulo, ModoDeLasInvitaciones modo,
                                 PropiedadesInvitaciones propiedades,
                                 PlatformTransactionManager transacciones) {
        this(invitaciones, vacantes, bajas, tablon, quienYaPostulo, modo, propiedades,
                transacciones, Clock.systemUTC());
    }

    @SuppressWarnings("java:S107")
    BarridoDeInvitaciones(InvitacionDriveRepository invitaciones, VacanteRepository vacantes,
                          BajaWhatsappRepository bajas, ServicioTablonPortal tablon,
                          QuienYaPostulo quienYaPostulo, ModoDeLasInvitaciones modo,
                          PropiedadesInvitaciones propiedades, PlatformTransactionManager transacciones,
                          Clock reloj) {
        this.invitaciones = invitaciones;
        this.vacantes = vacantes;
        this.bajas = bajas;
        this.tablon = tablon;
        this.quienYaPostulo = quienYaPostulo;
        this.modo = modo;
        this.propiedades = propiedades;
        this.enSuTransaccion = new TransactionTemplate(transacciones);
        this.enSuTransaccion.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.reloj = reloj;
    }

    /**
     * Una vuelta del barrido.
     *
     * @return cuántas cambiaron de estado
     */
    public int barrer() {
        Modo ahoraMismo = modo.efectivo();
        if (ahoraMismo == Modo.APAGADO) {
            return 0;
        }
        Instant ahora = reloj.instant();
        Instant limite = ahora.minus(Duration.ofHours(propiedades.getWhatsapp().getHorasDeEspera()));
        int cambiaron = 0;
        for (Long id : invitaciones.pendientesQueCumplieron(limite, PageRequest.of(0, TANDA))) {
            try {
                if (Boolean.TRUE.equals(enSuTransaccion.execute(t -> decidir(id, ahoraMismo)))) {
                    cambiaron++;
                }
            } catch (RuntimeException e) {
                log.error("No se pudo decidir la invitación de Drive {}; se reintenta en el próximo "
                        + "barrido: {}", id, e.getMessage());
            }
        }
        if (cambiaron > 0) {
            log.info("Barrido de invitaciones de Drive ({}): {} cambiaron de estado", ahoraMismo, cambiaron);
        }
        return cambiaron;
    }

    /**
     * La retención: las invitaciones de vacantes cerradas o eliminadas hace más de
     * {@code app.invitaciones.dias-de-retencion} días se borran. Corre con cualquier modo.
     *
     * @return cuántas se borraron
     */
    public int borrarLasViejas() {
        Instant limite = reloj.instant().minus(Duration.ofDays(Math.max(1, propiedades.getDiasDeRetencion())));
        Integer borradas = enSuTransaccion.execute(t -> invitaciones.borrarDeVacantesCerradasAntesDe(limite));
        if (borradas != null && borradas > 0) {
            log.info("Retención: {} invitaciones de Drive de vacantes cerradas antes de {} borradas",
                    borradas, limite);
        }
        return borradas == null ? 0 : borradas;
    }

    // ============ cada una, dentro de su transacción ============

    boolean decidir(Long id, Modo conModo) {
        InvitacionDrive invitacion = invitaciones.paraEscribir(id).orElse(null);
        if (invitacion == null || !InvitacionDrive.PENDIENTE.equals(invitacion.getEstado())
                || invitacion.isDeHistorial()) {
            return false;
        }
        Instant ahora = reloj.instant();
        PropiedadesInvitaciones.Whatsapp configuracion = propiedades.getWhatsapp();
        Instant horaDeEnvio = invitacion.getInvitadoEn().plus(Duration.ofHours(configuracion.getHorasDeEspera()));
        if (horaDeEnvio.isAfter(ahora)) {
            // Menos de 24 horas: nunca pasa a la cola.
            return false;
        }
        Optional<PostulacionDelInvitado> suPostulacion = quienYaPostulo.de(invitacion);
        if (suPostulacion.isPresent()) {
            invitacion.marcarPostulo(suPostulacion.get().id(), suPostulacion.get().creadoEn(), ahora);
            invitaciones.save(invitacion);
            return true;
        }
        String descarte = motivoDeDescarte(invitacion, horaDeEnvio, ahora, configuracion);
        if (descarte != null) {
            invitacion.descartar(descarte, ahora);
            invitaciones.save(invitacion);
            return true;
        }
        HorarioDeEnvio horario = HorarioDeEnvio.de(configuracion);
        if (!horario.permite(ahora)) {
            return false;
        }
        // Desde aquí, de uno en uno entre barridos: el celular repetido y el tope se cuentan con
        // lo que los demás ya confirmaron.
        invitaciones.esperarTurno(CLAVE_DEL_TOPE);
        if (invitaciones.otrasAntes(invitacion.getVacanteId(), invitacion.getCelular(), invitacion.getId(),
                invitacion.getInvitadoEn()) > 0) {
            invitacion.descartar(InvitacionDrive.DUPLICADA, ahora);
            invitaciones.save(invitacion);
            return true;
        }
        long deHoy = invitaciones.encoladasEntre(horario.inicioDelDia(ahora), horario.inicioDelDiaSiguiente(ahora));
        if (deHoy >= configuracion.getTopeDiario()) {
            return false;
        }
        invitacion.setEncoladaEn(ahora);
        invitacion.setActualizadoEn(ahora);
        if (conModo == Modo.SIMULACRO) {
            // La hora en que se habría enviado: encolada_en. No se llama al CRM.
            invitacion.setEstado(InvitacionDrive.SIMULADA);
        } else {
            invitacion.setEstado(InvitacionDrive.POR_ENVIAR);
            invitacion.setRecordatorioId(UuidV7.nuevo());
            invitacion.setTituloVacante(ReglasDeLaInvitacion.tituloParaElMensaje(tituloDe(invitacion)));
            invitacion.setIntentos(0);
            invitacion.setProximoIntentoEn(ahora);
        }
        invitaciones.save(invitacion);
        return true;
    }

    /** El primer motivo por el que no se le escribe, o nulo si no hay ninguno. */
    private String motivoDeDescarte(InvitacionDrive invitacion, Instant horaDeEnvio, Instant ahora,
                                    PropiedadesInvitaciones.Whatsapp configuracion) {
        if (!tablon.aceptaPostulaciones(invitacion.getVacanteId(), ahora)) {
            return InvitacionDrive.VACANTE_CERRADA;
        }
        if (invitacion.getCelular() == null) {
            return InvitacionDrive.SIN_CELULAR;
        }
        if (bajas.existsById(invitacion.getCelular())) {
            return InvitacionDrive.BAJA;
        }
        if (ahora.isAfter(horaDeEnvio.plus(Duration.ofHours(configuracion.getHorasDeVencimiento())))) {
            return InvitacionDrive.VENCIDA;
        }
        return null;
    }

    private String tituloDe(InvitacionDrive invitacion) {
        return vacantes.findById(invitacion.getVacanteId()).map(Vacante::getTitulo).orElse("");
    }
}
