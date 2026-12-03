package com.renaser.ai.ai_engine.invitados.service;

import com.renaser.ai.ai_engine.invitados.entity.InvitacionDrive;
import com.renaser.ai.ai_engine.invitados.repository.InvitacionDriveRepository;
import com.renaser.ai.ai_engine.invitados.repository.PostulacionDelInvitado;
import com.renaser.ai.ai_engine.invitados.service.ModoDeLasInvitaciones.Modo;
import com.renaser.ai.ai_engine.whatsapp.service.ClienteConversacion;
import com.renaser.ai.ai_engine.whatsapp.service.ClienteConversacion.FalloDelBot;
import com.renaser.ai.ai_engine.whatsapp.service.EnvioAlBot;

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
import java.util.Locale;
import java.util.Optional;

/**
 * La cola hacia el CRM de los WhatsApp de las 24 horas (V97): {@code POST /v1/ex/recordatorios}.
 *
 * <p>El mismo mecanismo que los avisos del bot ({@link EnvioAlBot}): lo llama
 * {@code SondeoWhatsapp} cada pocos segundos; cada envío va en su propia transacción y con su fila
 * bloqueada sin esperar, así uno no sale dos veces aunque dos vueltas corran a la vez; y si EX se
 * reinicia a mitad del envío, el reintento lleva el mismo {@code recordatorioId} y el mismo
 * contenido, y el CRM no lo manda otra vez. Reintenta con la misma espera creciente y el mismo
 * máximo de intentos que los avisos.
 *
 * <p>Justo antes de cada envío, vuelve a mirar si la persona postuló: si postuló entre que entró
 * a la cola y ahora, pasa a {@code POSTULO} y no se manda. Fuera del horario no sale nada, ni
 * siquiera un reintento. Con un 202 queda {@code ENVIADO}; con un 4xx definitivo,
 * {@code FALLIDO} con el código del CRM; agotados los reintentos, {@code FALLIDO} por
 * {@code SIN_RESPUESTA}; y si su hora de envío quedó atrás más de las horas de vencimiento,
 * {@code FALLIDO} por {@code VENCIDA}, sin llamar.
 *
 * <p>Solo envía con el modo {@code real} y el bot encendido. Nada de esto toca la postulación.
 */
@Component
@Slf4j
public class EnvioDeRecordatorios {

    private static final int TANDA = 50;
    private static final int LARGO_DEL_ERROR = 500;
    private static final int LARGO_DEL_MOTIVO = 60;

    private final InvitacionDriveRepository invitaciones;
    private final QuienYaPostulo quienYaPostulo;
    private final ClienteConversacion cliente;
    private final EnvioAlBot envioAlBot;
    private final ModoDeLasInvitaciones modo;
    private final PropiedadesInvitaciones propiedades;
    private final TransactionTemplate enSuTransaccion;
    private final Clock reloj;

    @Autowired
    @SuppressWarnings("java:S107") // Cada uno es una tabla o una pieza del envío.
    public EnvioDeRecordatorios(InvitacionDriveRepository invitaciones, QuienYaPostulo quienYaPostulo,
                                ClienteConversacion cliente, EnvioAlBot envioAlBot,
                                ModoDeLasInvitaciones modo, PropiedadesInvitaciones propiedades,
                                PlatformTransactionManager transacciones) {
        this(invitaciones, quienYaPostulo, cliente, envioAlBot, modo, propiedades, transacciones,
                Clock.systemUTC());
    }

    @SuppressWarnings("java:S107")
    EnvioDeRecordatorios(InvitacionDriveRepository invitaciones, QuienYaPostulo quienYaPostulo,
                         ClienteConversacion cliente, EnvioAlBot envioAlBot, ModoDeLasInvitaciones modo,
                         PropiedadesInvitaciones propiedades, PlatformTransactionManager transacciones,
                         Clock reloj) {
        this.invitaciones = invitaciones;
        this.quienYaPostulo = quienYaPostulo;
        this.cliente = cliente;
        this.envioAlBot = envioAlBot;
        this.modo = modo;
        this.propiedades = propiedades;
        this.enSuTransaccion = new TransactionTemplate(transacciones);
        this.enSuTransaccion.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.reloj = reloj;
    }

    /** Una vuelta: lo que toca mandar ya, las más viejas primero. */
    public void enviarPendientes() {
        if (modo.efectivo() != Modo.REAL) {
            return;
        }
        Instant ahora = reloj.instant();
        if (!HorarioDeEnvio.de(propiedades.getWhatsapp()).permite(ahora)) {
            return;
        }
        for (Long id : invitaciones.porEnviar(ahora, PageRequest.of(0, TANDA))) {
            try {
                enSuTransaccion.executeWithoutResult(t -> enviar(id));
            } catch (RuntimeException e) {
                log.error("Falló el envío al CRM del recordatorio de la invitación {}; se reintenta en "
                        + "la próxima vuelta: {}", id, e.getMessage());
            }
        }
    }

    // ============ cada envío, dentro de su transacción ============

    void enviar(Long id) {
        InvitacionDrive invitacion = invitaciones.paraEscribir(id).orElse(null);
        if (invitacion == null || !InvitacionDrive.POR_ENVIAR.equals(invitacion.getEstado())) {
            return;
        }
        Instant ahora = reloj.instant();
        // La última comprobación: si postuló mientras esperaba en la cola, no se le escribe.
        Optional<PostulacionDelInvitado> suPostulacion = quienYaPostulo.de(invitacion);
        if (suPostulacion.isPresent()) {
            invitacion.marcarPostulo(suPostulacion.get().id(), suPostulacion.get().creadoEn(), ahora);
            invitaciones.save(invitacion);
            return;
        }
        PropiedadesInvitaciones.Whatsapp configuracion = propiedades.getWhatsapp();
        Instant vence = invitacion.getInvitadoEn()
                .plus(Duration.ofHours(configuracion.getHorasDeEspera()))
                .plus(Duration.ofHours(configuracion.getHorasDeVencimiento()));
        if (ahora.isAfter(vence)) {
            invitacion.fallar(InvitacionDrive.VENCIDA, ahora);
            invitaciones.save(invitacion);
            return;
        }
        invitacion.setIntentos(invitacion.getIntentos() + 1);
        invitacion.setActualizadoEn(ahora);
        try {
            cliente.recordar(recordatorioDe(invitacion));
            invitacion.setEstado(InvitacionDrive.ENVIADO);
            invitacion.setEnviadoEn(ahora);
            invitacion.setProximoIntentoEn(null);
            invitacion.setUltimoError(null);
        } catch (FalloDelBot fallo) {
            invitacion.setUltimoError(recortar(fallo.getMessage(), LARGO_DEL_ERROR));
            Instant siguiente = envioAlBot.siguienteIntento(fallo, invitacion.getIntentos(), ahora);
            if (siguiente == null) {
                invitacion.fallar(motivoDelFallo(fallo), ahora);
                log.warn("El recordatorio {} de la invitación {} quedó fallido tras {} intento(s): {}",
                        invitacion.getRecordatorioId(), invitacion.getId(), invitacion.getIntentos(),
                        fallo.getMessage());
            } else {
                invitacion.setProximoIntentoEn(siguiente);
            }
        }
        invitaciones.save(invitacion);
    }

    /** Lo que viaja al CRM: lo guardado al encolar, para que un reintento mande lo mismo. */
    static ClienteConversacion.Recordatorio recordatorioDe(InvitacionDrive invitacion) {
        return new ClienteConversacion.Recordatorio(invitacion.getRecordatorioId(), invitacion.getCelular(),
                ReglasDeLaInvitacion.nombreDePila(invitacion.getNombre()), invitacion.getTituloVacante(),
                invitacion.getVacanteId(), ReglasDeLaInvitacion.plataformaParaElMensaje(invitacion.getPlataforma()));
    }

    /**
     * Por qué no salió: el código del CRM si fue definitivo ({@code RECORDATORIO_DISTINTO},
     * {@code VALIDACION}…), {@code SIN_RESPUESTA} si se agotaron los reintentos.
     */
    static String motivoDelFallo(FalloDelBot fallo) {
        if (fallo.esReintentable()) {
            return InvitacionDrive.SIN_RESPUESTA;
        }
        String codigo = fallo.codigo();
        return codigo == null || codigo.isBlank() ? "RECHAZADO_POR_EL_CRM"
                : recortar(codigo.trim().toUpperCase(Locale.ROOT), LARGO_DEL_MOTIVO);
    }

    private static String recortar(String texto, int largo) {
        if (texto == null) {
            return null;
        }
        return texto.length() > largo ? texto.substring(0, largo) : texto;
    }
}
