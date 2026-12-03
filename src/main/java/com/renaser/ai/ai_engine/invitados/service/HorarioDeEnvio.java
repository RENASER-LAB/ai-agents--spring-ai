package com.renaser.ai.ai_engine.invitados.service;

import java.time.DateTimeException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;

/**
 * Cuándo se puede mandar el WhatsApp de las 24 horas y qué es «hoy» para el tope diario (V97).
 *
 * <p>Por defecto de 9:00 a 20:00 de Lima: lo que cumple sus 24 horas de noche espera al primer
 * barrido desde las 9:00. El día del tope también es el de Lima: a las 20:00 de Lima ya es mañana
 * en UTC, y con el día del servidor el tope se reiniciaría cinco horas antes.
 *
 * @param zona   la zona del horario y del día
 * @param inicio la hora desde la que se puede, incluida (0 a 23)
 * @param fin    la hora hasta la que se puede, sin incluirla (1 a 24; 24 es hasta medianoche)
 */
public record HorarioDeEnvio(ZoneId zona, int inicio, int fin) {

    private static final ZoneId LIMA = ZoneId.of("America/Lima");

    /** El de la configuración; una zona que no existe cuenta como Lima y un tramo raro, como 9–20. */
    public static HorarioDeEnvio de(PropiedadesInvitaciones.Whatsapp configuracion) {
        ZoneId zona = LIMA;
        String escrita = configuracion.getZonaHoraria();
        if (escrita != null && !escrita.isBlank()) {
            try {
                zona = ZoneId.of(escrita.trim());
            } catch (DateTimeException noExiste) {
                zona = LIMA;
            }
        }
        int inicio = configuracion.getHoraDeInicio();
        int fin = configuracion.getHoraDeFin();
        if (inicio < 0 || inicio > 23 || fin < 1 || fin > 24 || inicio >= fin) {
            inicio = 9;
            fin = 20;
        }
        return new HorarioDeEnvio(zona, inicio, fin);
    }

    /** Si a esa hora se puede mandar. */
    public boolean permite(Instant momento) {
        int hora = momento.atZone(zona).getHour();
        return hora >= inicio && hora < fin;
    }

    /** El principio del día (de la zona) en que cae ese momento. */
    public Instant inicioDelDia(Instant momento) {
        return momento.atZone(zona).toLocalDate().atStartOfDay(zona).toInstant();
    }

    /** El principio del día siguiente: el tramo del tope es [inicio, este). */
    public Instant inicioDelDiaSiguiente(Instant momento) {
        ZonedDateTime hoy = momento.atZone(zona).toLocalDate().atStartOfDay(zona);
        return hoy.plusDays(1).toInstant();
    }
}
