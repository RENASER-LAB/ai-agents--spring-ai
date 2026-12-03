package com.renaser.ai.ai_engine.invitados.repository;

import com.renaser.ai.ai_engine.invitados.entity.InvitacionDrive;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Las invitaciones desde Drive (V97).
 *
 * <p>⚠️ Donde una consulta compara el celular, quien la llama pasa {@link #NINGUN_CELULAR} si no
 * lo hay: un texto vacío nunca casa con un E.164, así que «sin celular» compara solo por correo
 * sin que la consulta tenga que lidiar con un parámetro nulo.
 */
public interface InvitacionDriveRepository extends JpaRepository<InvitacionDrive, Long> {

    /** Lo que se pasa como celular cuando no hay: no casa con ninguno. */
    String NINGUN_CELULAR = "";

    Optional<InvitacionDrive> findByVacanteIdAndArchivoDriveId(Long vacanteId, String archivoDriveId);

    Optional<InvitacionDrive> findByVacanteIdAndCorreo(Long vacanteId, String correo);

    /** ¿Otra invitación de esa vacante, no histórica, tiene ya ese celular? */
    boolean existsByVacanteIdAndCelularAndDeHistorialFalse(Long vacanteId, String celular);

    Optional<InvitacionDrive> findByRecordatorioId(UUID recordatorioId);

    /**
     * Las postulaciones a esa vacante de quien tenga ese correo en su cuenta o ese celular en su
     * persona, la primera primero. Coincidir solo por nombre no cuenta.
     */
    @Query("""
            select new com.renaser.ai.ai_engine.invitados.repository.PostulacionDelInvitado(p.id, p.creadoEn)
              from Postulacion p
              join Usuario u on u.id = p.usuarioId
              left join Persona pe on pe.id = u.personaId
             where p.vacanteId = :vacanteId
               and (lower(u.correo) = :correo or pe.telefono = :celular)
             order by p.creadoEn, p.id
            """)
    List<PostulacionDelInvitado> postulacionesDelInvitado(@Param("vacanteId") Long vacanteId,
                                                          @Param("correo") String correo,
                                                          @Param("celular") String celular,
                                                          Pageable una);

    /** Las pendientes cuyo correo salió antes de {@code limite}: las más antiguas primero. */
    @Query("""
            select i.id from InvitacionDrive i
             where i.estado = 'PENDIENTE' and i.invitadoEn <= :limite
             order by i.invitadoEn, i.id
            """)
    List<Long> pendientesQueCumplieron(@Param("limite") Instant limite, Pageable tanda);

    /** Las de la cola que toca mandar ya, las más viejas primero. */
    @Query("""
            select i.id from InvitacionDrive i
             where i.estado = 'POR_ENVIAR' and i.proximoIntentoEn <= :ahora
             order by i.proximoIntentoEn, i.id
            """)
    List<Long> porEnviar(@Param("ahora") Instant ahora, Pageable tanda);

    /** Una, bloqueada y sin esperar: si otro barrido o envío la tiene, este la salta. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(@jakarta.persistence.QueryHint(name = "jakarta.persistence.lock.timeout", value = "-2"))
    @Query("select i from InvitacionDrive i where i.id = :id")
    Optional<InvitacionDrive> paraEscribir(@Param("id") Long id);

    /**
     * Pone en fila a los barridos que deciden pasar una invitación a la cola: el tope del día y el
     * celular repetido se cuentan de uno en uno, así dos barridos a la vez no se pasan de 100 ni
     * mandan dos WhatsApp al mismo número. Es de transacción: se suelta al confirmar o deshacer.
     */
    @Query(value = "select 1 from (select pg_advisory_xact_lock(:clave)) candado", nativeQuery = true)
    Integer esperarTurno(@Param("clave") long clave);

    /** Cuántas entraron a la cola (o se simularon) en ese tramo: el tope diario. */
    @Query("select count(i) from InvitacionDrive i where i.encoladaEn >= :desde and i.encoladaEn < :hasta")
    long encoladasEntre(@Param("desde") Instant desde, @Param("hasta") Instant hasta);

    /**
     * ¿Otra invitación de esa vacante con ese celular ya entró a la cola (o se simuló), o es una
     * pendiente más antigua que saldrá antes? Entonces esta es la segunda y no recibe otro WhatsApp.
     */
    @Query("""
            select count(i) from InvitacionDrive i
             where i.vacanteId = :vacanteId and i.celular = :celular and i.id <> :id
               and (i.encoladaEn is not null
                    or (i.estado = 'PENDIENTE'
                        and (i.invitadoEn < :invitadoEn or (i.invitadoEn = :invitadoEn and i.id < :id))))
            """)
    long otrasAntes(@Param("vacanteId") Long vacanteId, @Param("celular") String celular,
                         @Param("id") Long id, @Param("invitadoEn") Instant invitadoEn);

    /**
     * Postuló: toda invitación de esa vacante con ese correo o ese celular que aún no estaba
     * tachada pasa a POSTULO. Conserva la hora del WhatsApp, si se le había mandado.
     */
    @Modifying
    @Query("""
            update InvitacionDrive i
               set i.estado = 'POSTULO', i.postulacionId = :postulacionId, i.postuloEn = :postuloEn,
                   i.proximoIntentoEn = null, i.actualizadoEn = :ahora
             where i.vacanteId = :vacanteId and i.estado <> 'POSTULO'
               and (i.correo = :correo or i.celular = :celular)
            """)
    int tachar(@Param("vacanteId") Long vacanteId, @Param("correo") String correo,
               @Param("celular") String celular, @Param("postulacionId") Long postulacionId,
               @Param("postuloEn") Instant postuloEn, @Param("ahora") Instant ahora);

    /** El resultado de Meta que cuenta el CRM: solo se guarda, y nunca uno más viejo encima de otro. */
    @Modifying
    @Query("""
            update InvitacionDrive i
               set i.resultadoCrm = :resultado, i.resultadoCodigo = :codigo, i.resultadoEn = :en
             where i.recordatorioId = :recordatorioId
               and (i.resultadoEn is null or i.resultadoEn <= :en)
            """)
    int guardarResultado(@Param("recordatorioId") UUID recordatorioId, @Param("resultado") String resultado,
                         @Param("codigo") String codigo, @Param("en") Instant en);

    // ============ el borrado de datos y la retención ============

    @Modifying
    @Query("delete from InvitacionDrive i where i.postulacionId in :postulaciones")
    int borrarDeLasPostulaciones(@Param("postulaciones") Collection<Long> postulaciones);

    @Modifying
    @Query("delete from InvitacionDrive i where i.correo = :correo")
    int borrarDelCorreo(@Param("correo") String correo);

    @Modifying
    @Query("delete from InvitacionDrive i where i.celular = :celular")
    int borrarDelCelular(@Param("celular") String celular);

    /**
     * Las de vacantes cerradas o eliminadas antes de {@code limite}: la retención de 90 días. Una
     * vacante reabierta vuelve a PUBLICADA y sus invitaciones se quedan.
     */
    @Modifying
    @Query(value = """
            delete from invitacion_drive i
             using vacante v
             where v.id = i.vacante_id
               and ((v.estado = 'CERRADA' and v.cerrada_en < :limite) or v.eliminada_en < :limite)
            """, nativeQuery = true)
    int borrarDeVacantesCerradasAntesDe(@Param("limite") Instant limite);
}
