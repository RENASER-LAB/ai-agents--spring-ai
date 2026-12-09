package com.renaser.ai.ai_engine.notificacion.dto;

import java.time.LocalDate;

/**
 * Lo que viaja entre el portal y sus ajustes de avisos (V92; la tuerca de la campana). Ver
 * specs/Ready/notificaciones-del-candidato/spec.md, «Estados de WhatsApp que devuelve el backend».
 */
public final class DtosNotificaciones {

    private DtosNotificaciones() {}

    /**
     * Los estados de WhatsApp de la cuenta, en el orden en que se deciden. Desde el 09/12/2026
     * (specs/Ready/whatsapp-con-un-interruptor.md) no hay mensaje que esperar: ni ESPERANDO ni
     * NO_LLEGO.
     */
    public static final String SIN_NUMERO = "SIN_NUMERO";
    public static final String ACTIVO = "ACTIVO";
    public static final String APAGADO = "APAGADO";

    /** Las tres situaciones del mensaje flotante, cada una con su título y su línea. */
    public static final String PRIMERA_VEZ = "PRIMERA_VEZ";
    public static final String TRAS_BAJA = "TRAS_BAJA";
    public static final String CAMBIO_DE_NUMERO = "CAMBIO_DE_NUMERO";

    /** Lo que contesta activar WhatsApp: con un clic, siempre. */
    public static final String ACTIVADO = "ACTIVADO";

    /**
     * {@code GET /api/v1/portal/notificaciones}: los tres canales, el mensaje flotante y si ya vio
     * la guía de los avisos ({@code guiaVista}, V93: sale una vez por cuenta la primera vez que
     * entra en «Mis procesos» con alguna postulación).
     */
    public record Notificaciones(WhatsappDeLaCuenta whatsapp, CorreoDeLaCuenta correo,
                                 PortalDeLaCuenta portal, MensajeFlotante mensaje,
                                 boolean guiaVista) {}

    /**
     * WhatsApp para toda la cuenta.
     *
     * <p>{@code disponible}: la beta está encendida y hay bot; sin eso el portal oculta la fila y
     * el mensaje flotante. {@code estado}: {@value #SIN_NUMERO}, {@value #APAGADO} o
     * {@value #ACTIVO}. {@code numero}: el de la cuenta para mostrar, entero («+51 987 654 321»):
     * encendido es el que recibe los avisos («Te llegan al…»); nulo sin número.
     * {@code comprobado}: esta cuenta ya tuvo WhatsApp vinculado alguna vez con ese número (ya no
     * cambia cómo se activa: siempre es un clic). {@code porBaja} y {@code bajaEn}: el número
     * escribió BAJA y cuándo (día de Lima). {@code cambioDeNumero}: tuvo WhatsApp en otro número y
     * el de ahora nunca se vinculó. {@code chatDeDudas}: el chat del bot ({@code wa.me}) con «Hola,
     * tengo una duda sobre mi postulación» ya escrito, solo en {@value #ACTIVO}: «¿Tienes dudas?»
     * sale solo con WhatsApp encendido.
     */
    public record WhatsappDeLaCuenta(boolean disponible, String estado, String numero,
                                     boolean comprobado, boolean porBaja, LocalDate bajaEn,
                                     boolean cambioDeNumero, String chatDeDudas) {}

    /** El correo de sus procesos, y a dónde le llega. */
    public record CorreoDeLaCuenta(boolean activo, String destino) {}

    /** La campana de arriba, para sus procesos. */
    public record PortalDeLaCuenta(boolean activo) {}

    /**
     * El mensaje flotante que invita a activar WhatsApp: si sale ahora y con cuál de los tres
     * textos ({@value #PRIMERA_VEZ}, {@value #TRAS_BAJA} o {@value #CAMBIO_DE_NUMERO}).
     */
    public record MensajeFlotante(boolean mostrar, String situacion) {}

    /** {@code PATCH /api/v1/portal/notificaciones}: lo que no viene se queda como estaba. */
    public record CambiarNotificaciones(Boolean correo, Boolean portal) {}

    /**
     * {@code POST /api/v1/portal/notificaciones/whatsapp}.
     *
     * <p>{@code resultado}: siempre {@value #ACTIVADO}, con un clic: ya recibe sus avisos. El
     * portal no abre ningún chat. {@code confirmacionEnviada}: el bot dice que en esta activación
     * le mandó un WhatsApp para confirmarlo; no lo repite en 24 h por número, y sin procesos vivos
     * no se le manda nada.
     */
    public record ActivacionWhatsapp(String resultado, boolean confirmacionEnviada,
                                     Notificaciones notificaciones) {}
}
