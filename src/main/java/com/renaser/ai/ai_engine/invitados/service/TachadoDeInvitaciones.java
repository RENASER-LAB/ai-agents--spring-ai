package com.renaser.ai.ai_engine.invitados.service;

import com.renaser.ai.ai_engine.invitados.repository.InvitacionDriveRepository;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.Collection;

/**
 * Lo que la postulación y el borrado de datos le cuentan a las invitaciones de Drive (V97).
 *
 * <ul>
 *   <li><b>Alguien postuló</b>: después del commit de la postulación y en su propia transacción,
 *       toda invitación de esa vacante con el correo de su cuenta o el celular de su persona que
 *       aún no estaba tachada pasa a {@code POSTULO}, esté como esté (pendiente, en la cola,
 *       enviada, fallida, simulada, descartada o histórica). Si ya se le había mandado el
 *       WhatsApp, conserva su hora. Si esto falla, la postulación no se cae: el barrido y el
 *       envío vuelven a comprobar antes de mandar nada.</li>
 *   <li><b>El borrado de datos</b> se lleva sus invitaciones: las de sus postulaciones y las de su
 *       correo o su celular. Dentro de la transacción del borrado, para que vaya todo o nada.</li>
 * </ul>
 */
@Component
@Slf4j
public class TachadoDeInvitaciones {

    private final InvitacionDriveRepository invitaciones;
    private final TransactionTemplate enSuTransaccion;

    public TachadoDeInvitaciones(InvitacionDriveRepository invitaciones,
                                 PlatformTransactionManager transacciones) {
        this.invitaciones = invitaciones;
        this.enSuTransaccion = new TransactionTemplate(transacciones);
        this.enSuTransaccion.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    /**
     * Esta postulación acaba de nacer: cuando se confirme, tacha sus invitaciones. Sin transacción
     * en curso, ya. Nunca lanza.
     *
     * @param correo   el de la cuenta que postula
     * @param celular  el de su persona, en E.164; nulo si no tiene
     * @param postuloEn cuándo postuló
     */
    public void alPostular(Long postulacionId, Long vacanteId, String correo, String celular,
                           Instant postuloEn) {
        if (postulacionId == null || vacanteId == null) {
            return;
        }
        String suCorreo = ReglasDeLaInvitacion.correo(correo);
        Runnable tachar = () -> {
            try {
                Integer tachadas = enSuTransaccion.execute(t -> invitaciones.tachar(vacanteId,
                        suCorreo == null ? "" : suCorreo,
                        celular == null ? InvitacionDriveRepository.NINGUN_CELULAR : celular,
                        postulacionId, postuloEn == null ? Instant.now() : postuloEn, Instant.now()));
                if (tachadas != null && tachadas > 0) {
                    log.info("La postulación {} tachó {} invitación(es) de Drive de la vacante {}",
                            postulacionId, tachadas, vacanteId);
                }
            } catch (RuntimeException e) {
                // La postulación ya está confirmada y no se toca: el barrido vuelve a mirar.
                log.error("No se pudieron tachar las invitaciones de Drive de la postulación {}: {}",
                        postulacionId, e.getMessage());
            }
        };
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    tachar.run();
                }
            });
        } else {
            tachar.run();
        }
    }

    /**
     * El borrado de datos de una persona: sus invitaciones se van enteras —llevan su nombre, su
     * correo y su celular—. Dentro de la transacción del borrado.
     *
     * @param postulaciones las suyas, de cualquier vacante
     * @param correo        el de su cuenta, si lo tiene
     * @param celular       el de su persona, si lo tiene
     */
    public int alBorrarLosDatos(Collection<Long> postulaciones, String correo, String celular) {
        int borradas = 0;
        if (postulaciones != null && !postulaciones.isEmpty()) {
            borradas += invitaciones.borrarDeLasPostulaciones(postulaciones);
        }
        String suCorreo = ReglasDeLaInvitacion.correo(correo);
        if (suCorreo != null && !suCorreo.isEmpty()) {
            borradas += invitaciones.borrarDelCorreo(suCorreo);
        }
        if (celular != null && !celular.isBlank()) {
            borradas += invitaciones.borrarDelCelular(celular);
        }
        return borradas;
    }
}
