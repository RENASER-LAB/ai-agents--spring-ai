package com.renaser.ai.ai_engine.invitados.service;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * La configuración de las invitaciones desde Drive y su WhatsApp de las 24 horas (V97).
 *
 * <p>El secreto va en las variables del despliegue, nunca en el repositorio. Sin él, toda llamada
 * a {@code /api/v1/integraciones/drive/**} es 401. Ver
 * docs/CONTRATO-RECORDATORIOS-A-INVITADOS.md.
 */
@Component
@ConfigurationProperties(prefix = "app.invitaciones")
@Getter @Setter
public class PropiedadesInvitaciones {

    /**
     * Con lo que el script de Drive firma lo que manda a EX. Distinto del secreto del bot: la firma
     * del bot no abre la ruta de Drive, ni la de Drive las del bot.
     */
    private String secretoDesdeDrive;

    /** Cuántos días se guardan las invitaciones de una vacante después de su cierre. */
    private int diasDeRetencion = 90;

    private Whatsapp whatsapp = new Whatsapp();

    /** El WhatsApp de las 24 horas: el interruptor, el horario, el tope y los plazos. */
    @Getter @Setter
    public static class Whatsapp {

        /** Se apuntan y se tachan invitaciones, pero el barrido no pasa nada a la cola. */
        public static final String APAGADO = "apagado";
        /** El barrido decide igual y deja la invitación SIMULADA; no se llama al CRM. */
        public static final String SIMULACRO = "simulacro";
        /** Envía, si el bot de WhatsApp ({@code app.whatsapp.modo}) no está apagado. */
        public static final String REAL = "real";

        /** {@value #APAGADO} (por defecto en todo entorno), {@value #SIMULACRO} o {@value #REAL}. */
        private String modo = APAGADO;

        /** Desde qué hora (de la zona) se puede mandar, incluida. */
        private int horaDeInicio = 9;

        /** Hasta qué hora (de la zona) se puede mandar, sin incluirla. 24 es todo el día. */
        private int horaDeFin = 20;

        /** La zona del horario y del día del tope. */
        private String zonaHoraria = "America/Lima";

        /** Cuántos pueden entrar a la cola en un día de la zona. */
        private int topeDiario = 100;

        /** Cuánto se espera desde que salió el correo antes del WhatsApp. */
        private int horasDeEspera = 24;

        /** Pasado este tiempo desde su hora de envío sin poder mandarse, ya no sirve. */
        private int horasDeVencimiento = 72;

        /** Cada cuánto corre el barrido (el valor lo lee {@code SondeoInvitaciones}). */
        private long barridoMs = 300_000;
    }
}
