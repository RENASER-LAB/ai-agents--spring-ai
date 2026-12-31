package com.renaser.ai.ai_engine.informe.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * Una generación del informe general de una vacante (V101): quiénes se compararon, con qué datos y
 * qué textos salieron. Sin nombres. Lo guardado no se modifica solo: si algo cambia, se genera otra.
 */
@Entity
@Table(name = "informe_general")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class InformeGeneralGuardado {

    public static final String ESCRIBIENDO = "ESCRIBIENDO";
    public static final String GENERADO = "GENERADO";
    public static final String FALLIDO = "FALLIDO";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long organizacionId;
    private Long vacanteId;
    /** Los ids de las postulaciones, ordenados y unidos por guiones: identifica al grupo. */
    private String clavePersonas;
    /** Si eran las primeras de la vacante al pedirlo, y no una selección hecha a mano. */
    private boolean eranLosPrimeros;
    /** ESCRIBIENDO · GENERADO · FALLIDO. */
    private String estado;
    /** El resumen de los datos comparados: con la misma no se vuelve a pagar a la IA. */
    private String huella;
    /** JSON de {@code DtosInformeGeneral.Comparacion}. */
    private String datos;
    /** JSON de {@code DtosInformeGeneral.Textos}; nulo mientras no estén escritos. */
    private String textos;
    private Integer descartados;
    /** Qué pasó, si falló. */
    private String motivo;
    private Long pedidoPorUsuarioId;
    private Long ejecucionIaId;
    private Instant pedidoEn;
    private Instant generadoEn;
    private Instant creadoEn;
}
