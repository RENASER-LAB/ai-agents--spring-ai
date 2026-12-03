package com.renaser.ai.ai_engine.invitados.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

/**
 * Los contratos de las invitaciones desde Drive y de su WhatsApp de las 24 horas (V97). Ver
 * docs/CONTRATO-RECORDATORIOS-A-INVITADOS.md.
 *
 * <p>⚠️ Ninguna respuesta lleva nombre, correo, celular ni datos de la postulación: el script de
 * Drive y el CRM ya tienen lo que mandaron, y lo que EX sabe de la persona no sale por aquí.
 */
public final class DtosInvitaciones {

    private DtosInvitaciones() {}

    // ---------- desde Drive ----------

    /**
     * Una invitación tal como la manda el script, justo después del correo.
     *
     * <p>{@code invitadoEn} llega como texto (ISO 8601) y se lee aquí, una por una: una fecha mal
     * escrita rechaza esa invitación, no la tanda entera. {@code plataforma}: {@code INDEED},
     * {@code BUMERAN} u {@code OTRA}. {@code historica}: cargada del historial, nunca recibe
     * WhatsApp.
     */
    public record InvitacionRecibida(String archivoId, Long vacanteId, String nombre, String correo,
                                     String celular, String plataforma, String invitadoEn,
                                     Boolean historica) {}

    /** {@code POST /api/v1/integraciones/drive/invitaciones}: de 1 a 200 por llamada. */
    public record PeticionInvitaciones(List<InvitacionRecibida> invitaciones) {}

    /**
     * Cómo quedó cada una: solo el estado. {@code codigo} va solo en {@code RECHAZADA}
     * ({@code FALTAN_DATOS}, {@code ARCHIVO_INVALIDO}, {@code CORREO_INVALIDO},
     * {@code FECHA_INVALIDA}, {@code VACANTE_INEXISTENTE} o {@code NO_SE_PUDO_GUARDAR}).
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record EstadoDeLaInvitacion(String archivoId, String estado, String codigo) {

        public static final String RECHAZADA = "RECHAZADA";

        public static EstadoDeLaInvitacion de(String archivoId, String estado) {
            return new EstadoDeLaInvitacion(archivoId, estado, null);
        }

        public static EstadoDeLaInvitacion conRechazo(String archivoId, String codigo) {
            return new EstadoDeLaInvitacion(archivoId, RECHAZADA, codigo);
        }
    }

    /** 200: una por cada invitación recibida, en el mismo orden. */
    public record RespuestaInvitaciones(List<EstadoDeLaInvitacion> invitaciones) {}

    // ---------- desde el CRM ----------

    /**
     * {@code POST /api/v1/integraciones/whatsapp/recordatorios/resultado}: lo que dijo Meta de un
     * recordatorio. {@code resultado}: {@code ENTREGADO}, {@code LEIDO} o {@code RECHAZADO}.
     * {@code en} en ISO 8601.
     */
    public record ResultadoDelRecordatorio(String recordatorioId, String resultado, String codigo,
                                           String en) {}

    /** Un error de EX hacia Drive o el CRM, en el formato de la integración: {@code {codigo, texto}}. */
    public record Rechazo(String codigo, String texto) {}
}
