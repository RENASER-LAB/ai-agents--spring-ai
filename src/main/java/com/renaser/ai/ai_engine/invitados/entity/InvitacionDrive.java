package com.renaser.ai.ai_engine.invitados.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

/**
 * Una invitación por correo que mandó el script de Drive (V97), con lo que EX decide sobre ella:
 * si la persona postuló, si toca el WhatsApp de las 24 horas y cómo fue el envío.
 *
 * <p>Una invitación recibe como mucho un WhatsApp en toda su vida: ningún estado vuelve a
 * {@link #PENDIENTE}, y {@link #POSTULO} no sale nunca. Ver
 * docs/CONTRATO-RECORDATORIOS-A-INVITADOS.md.
 */
@Entity
@Table(name = "invitacion_drive")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class InvitacionDrive {

    public static final String PENDIENTE = "PENDIENTE";
    public static final String POSTULO = "POSTULO";
    public static final String POR_ENVIAR = "POR_ENVIAR";
    public static final String ENVIADO = "ENVIADO";
    public static final String FALLIDO = "FALLIDO";
    public static final String SIMULADA = "SIMULADA";
    public static final String DESCARTADA = "DESCARTADA";
    public static final String HISTORICA = "HISTORICA";

    /** La vacante ya no acepta postulaciones (el mismo colador del tablón). */
    public static final String VACANTE_CERRADA = "VACANTE_CERRADA";
    /** No hay un celular válido al que escribir. */
    public static final String SIN_CELULAR = "SIN_CELULAR";
    /** El número escribió BAJA al bot. */
    public static final String BAJA = "BAJA";
    /** Pasaron más de las horas de vencimiento desde su hora de envío. */
    public static final String VENCIDA = "VENCIDA";
    /** Otra invitación de la misma vacante tiene el mismo celular: no recibe dos WhatsApp. */
    public static final String DUPLICADA = "DUPLICADA";
    /** Se agotaron los reintentos sin que el CRM respondiera como debe. */
    public static final String SIN_RESPUESTA = "SIN_RESPUESTA";

    /** Los motivos con que una invitación queda {@link #DESCARTADA}. */
    public static final Set<String> MOTIVOS_DE_DESCARTE =
            Set.of(VACANTE_CERRADA, SIN_CELULAR, BAJA, VENCIDA, DUPLICADA);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long vacanteId;
    private Long organizacionId;
    private String archivoDriveId;
    private String nombre;
    private String correo;
    private String celular;
    private String plataforma;
    private Instant invitadoEn;
    @Column(name = "historica")
    private boolean deHistorial;

    private String estado;
    private String motivo;
    private Long postulacionId;
    private Instant postuloEn;

    private UUID recordatorioId;
    private String tituloVacante;
    private Instant encoladaEn;
    private int intentos;
    private Instant proximoIntentoEn;
    private Instant enviadoEn;
    private String ultimoError;

    private String resultadoCrm;
    private String resultadoCodigo;
    private Instant resultadoEn;

    private Instant creadoEn;
    private Instant actualizadoEn;

    /**
     * Postuló a esta vacante: pasa a {@link #POSTULO} venga de donde venga. Conserva la hora del
     * WhatsApp, si ya se le había mandado: así se mide si funcionó.
     */
    public void marcarPostulo(Long suPostulacionId, Instant cuando, Instant ahora) {
        this.estado = POSTULO;
        this.postulacionId = suPostulacionId;
        this.postuloEn = cuando == null ? ahora : cuando;
        this.proximoIntentoEn = null;
        this.actualizadoEn = ahora;
    }

    /** No se le escribe, con su motivo. */
    public void descartar(String suMotivo, Instant ahora) {
        this.estado = DESCARTADA;
        this.motivo = suMotivo;
        this.proximoIntentoEn = null;
        this.actualizadoEn = ahora;
    }

    /** El envío no salió y ya no se reintenta: el código del CRM, {@link #SIN_RESPUESTA} o {@link #VENCIDA}. */
    public void fallar(String suMotivo, Instant ahora) {
        this.estado = FALLIDO;
        this.motivo = suMotivo;
        this.proximoIntentoEn = null;
        this.actualizadoEn = ahora;
    }

    /** Ya no es una que se pueda tachar: lo único que no pasa a {@link #POSTULO} es lo que ya lo es. */
    public boolean yaPostulo() {
        return POSTULO.equals(estado);
    }
}
