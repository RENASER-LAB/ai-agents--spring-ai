package com.renaser.ai.ai_engine.whatsapp.service;

import com.renaser.ai.ai_engine.notificacion.dto.DtosNotificaciones.WhatsappDeLaCuenta;
import com.renaser.ai.ai_engine.seguridad.dto.ContextoUsuario;

import java.time.Instant;

/**
 * El interruptor de WhatsApp de la cuenta (V92): uno para todos sus procesos, los de hoy y los que
 * vengan, en la ventana «Ajustes de avisos» (la tuerca de la campana). Sustituye a la tarjeta de cada proceso.
 *
 * <p>Encenderlo es siempre un clic (specs/Ready/whatsapp-con-un-interruptor.md, 09/12/2026), haya
 * escrito o no alguna vez desde ese número: el bot vincula sus procesos vivos sin mensaje
 * ({@code /v1/ex/vinculaciones} con {@code ACTIVACION}), levanta su BAJA si la tenía y le manda la
 * plantilla de confirmación. Ya no hay camino por mensaje: el portal no abre el chat para
 * activarlo, y si el bot falla —también con {@code 404 SIN_CONVERSACION}— no se activa.
 */
public interface InterruptorWhatsapp {

    /**
     * El estado de WhatsApp de la cuenta y lo que el mensaje flotante necesita saber de sus
     * procesos: si tiene alguno vivo de la beta y cuándo postuló por última vez.
     */
    record Estado(WhatsappDeLaCuenta whatsapp, boolean hayProcesoVivo, Instant ultimaPostulacion) {}

    /**
     * Lo que hizo encenderlo: {@code resultado} es siempre {@code ACTIVADO};
     * {@code confirmacionEnviada}, lo que dijo el bot: si en esta activación encoló la plantilla
     * de confirmación. No la repite en 24 h por número (al apagar y volver a encender, por
     * ejemplo), y sin procesos vivos no se le pide nada.
     */
    record Activacion(String resultado, boolean confirmacionEnviada) {}

    Estado estado(Long personaId, Long usuarioId);

    /**
     * Encenderlo: firma {@code WHATSAPP_CUENTA} (una vez por persona y versión) y pide al bot la
     * {@code ACTIVACION} de sus procesos vivos. La fila de sus preferencias queda bloqueada
     * mientras dura.
     *
     * <p>409 ({@link WhatsappNoDisponibleException}) sin celular o con la beta apagada; 503
     * ({@link WhatsappNoActivadoException}) si el bot falla, no contesta o no conoce el número
     * ({@code 404 SIN_CONVERSACION}), y entonces no cambia nada: ni la firma, ni la BAJA, ni los
     * vínculos, ni el interruptor.
     */
    Activacion activar(ContextoUsuario quien, String ip, String userAgent);

    /**
     * Apagarlo: cierra todos sus vínculos vivos con {@code DEJAR_DE_RECIBIR}, omite sus avisos
     * pendientes y se lo cuenta al bot. Volver a encenderlo es un clic, como siempre.
     */
    void apagar(ContextoUsuario quien);

    /**
     * Acaba de postular. Si el interruptor está encendido, la postulación nueva se vincula sola
     * después del commit, sin frenar nada: si el bot falla, queda anunciada para el sondeo de
     * siempre. Recibe la postulación de quien postula tal como quedó (una que se cerró por un
     * requisito ya viene terminada y no se vincula).
     */
    void alPostular(Long personaId, com.renaser.ai.ai_engine.postulacion.entity.Postulacion postulacion);
}
