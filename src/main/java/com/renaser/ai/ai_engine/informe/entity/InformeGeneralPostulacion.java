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

/**
 * Una persona de un informe general, con el lugar que tenía en la vacante (V101). Aparte del JSON
 * para poder borrar los informes donde aparece alguien que pide el borrado de sus datos.
 */
@Entity
@Table(name = "informe_general_postulacion")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class InformeGeneralPostulacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long informeGeneralId;
    private Long postulacionId;
    private Integer lugar;
}
