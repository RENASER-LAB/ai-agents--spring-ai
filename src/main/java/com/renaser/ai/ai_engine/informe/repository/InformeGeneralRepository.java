package com.renaser.ai.ai_engine.informe.repository;

import com.renaser.ai.ai_engine.informe.entity.InformeGeneralGuardado;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.Optional;

public interface InformeGeneralRepository extends JpaRepository<InformeGeneralGuardado, Long> {

    /** La que se está escribiendo en la vacante: como mucho una (índice único de la V101). */
    Optional<InformeGeneralGuardado> findFirstByVacanteIdAndEstadoOrderByIdDesc(Long vacanteId, String estado);

    /** La última de ese grupo en ese estado. */
    Optional<InformeGeneralGuardado> findFirstByVacanteIdAndClavePersonasAndEstadoOrderByIdDesc(
            Long vacanteId, String clavePersonas, String estado);

    /** La última de ese grupo con esos mismos datos: sus textos valen sin volver a pagar. */
    Optional<InformeGeneralGuardado> findFirstByVacanteIdAndClavePersonasAndHuellaAndEstadoOrderByIdDesc(
            Long vacanteId, String clavePersonas, String huella, String estado);

    /** La última que comparó a los que entonces eran los primeros de la vacante. */
    Optional<InformeGeneralGuardado> findFirstByVacanteIdAndEranLosPrimerosTrueAndEstadoOrderByIdDesc(
            Long vacanteId, String estado);

    /** El último intento con ese grupo, acabara como acabara. */
    Optional<InformeGeneralGuardado> findFirstByVacanteIdAndClavePersonasOrderByIdDesc(Long vacanteId, String clavePersonas);

    /**
     * Borra los informes donde aparece alguna de esas postulaciones; sus filas por persona se van con
     * ellos. El informe entero, aunque compare a otras cuatro personas: sus textos hablan de todas.
     */
    @Modifying
    @Query("""
            delete from InformeGeneralGuardado i
             where i.id in (select p.informeGeneralId
                              from InformeGeneralPostulacion p
                             where p.postulacionId in :postulaciones)
            """)
    int borrarLosDe(@Param("postulaciones") Collection<Long> postulaciones);
}
