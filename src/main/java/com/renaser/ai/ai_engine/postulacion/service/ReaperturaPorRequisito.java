package com.renaser.ai.ai_engine.postulacion.service;

import com.renaser.ai.ai_engine.ai.exception.ResourceNotFoundException;
import com.renaser.ai.ai_engine.postulacion.dto.DtosPostulacion.PostulacionReabierta;
import com.renaser.ai.ai_engine.postulacion.entity.EstadoPostulacion;
import com.renaser.ai.ai_engine.postulacion.entity.Postulacion;
import com.renaser.ai.ai_engine.postulacion.repository.EstadoPostulacionRepository;
import com.renaser.ai.ai_engine.postulacion.repository.PostulacionRepository;
import com.renaser.ai.ai_engine.seguridad.dto.ContextoUsuario;
import com.renaser.ai.ai_engine.seguridad.service.Permisos;
import com.renaser.ai.ai_engine.usuario.entity.Usuario;
import com.renaser.ai.ai_engine.usuario.repository.UsuarioRepository;
import com.renaser.ai.ai_engine.vacante.entity.Vacante;
import com.renaser.ai.ai_engine.vacante.repository.VacanteRepository;
import com.renaser.ai.ai_engine.vacante.service.AlcanceSobreLaVacante;
import com.renaser.ai.ai_engine.vacante.service.VacanteArchivada;
import com.renaser.ai.ai_engine.whatsapp.service.InterruptorWhatsapp;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Reabrir desde el panel una postulación que se cerró al postular por un requisito indispensable
 * no marcado.
 *
 * <p>El caso: el portal pide confirmar cada requisito indispensable, y quien no marca uno queda
 * en «no continúa» sin que nadie lo mire. Gente que sí cumple se equivoca de casilla y se queda
 * fuera sin remedio: «no continúa» es final y solo hay una postulación por persona y vacante, así
 * que tampoco puede volver a postular. Aquí el equipo la devuelve al proceso.
 *
 * <p>Al reabrir sigue <b>exactamente</b> como si hubiera marcado bien al postular
 * ({@link TrasLosRequisitos}): con evaluación, se le crea atada a la versión publicada y le toca a
 * ella; sin evaluación, pasa a la bandeja del equipo y, si la vacante califica sola, se le pide la
 * nota del currículum. No se pierde nada de lo que ya dejó: su currículum, la lectura del CV, sus
 * enlaces, su consentimiento y su historial siguen siendo los de su postulación.
 */
@Service
@RequiredArgsConstructor
public class ReaperturaPorRequisito {

    /** Los mismos que pueden mover una postulación a mano: reabrir es un movimiento más. */
    public static final String PERMISO = "mover_postulacion";

    private final PostulacionRepository postulaciones;
    private final VacanteRepository vacantes;
    private final EstadoPostulacionRepository estados;
    private final UsuarioRepository usuarios;
    private final AlcanceSobreLaVacante alcance;
    private final Permisos permisos;
    private final MaquinaEstados maquina;
    private final TrasLosRequisitos trasLosRequisitos;
    private final InterruptorWhatsapp interruptor;

    /**
     * Si esta postulación, con su vacante tal como está, se podría reabrir. Sin mirar permisos:
     * eso lo añade quien pinta la ficha. Es la misma regla que aplica {@link #reabrir}.
     */
    public static boolean cabe(Postulacion postulacion, Vacante vacante) {
        return MaquinaEstados.cerradaPorRequisito(postulacion) && sigueRecibiendo(vacante);
    }

    /**
     * Que la vacante siga publicada: ni eliminada, ni archivada, ni cerrada.
     *
     * <p>Se exige PUBLICADA, la misma condición que para postular, y no solo «que exista». Con la
     * vacante cerrada la evaluación del Perfil Integral ya no tendría hasta cuándo durar —vive
     * hasta el cierre (V78), y al cerrar se vencen todas—, y reabrir mandaría un «te toca» para
     * una convocatoria que ya no recibe a nadie. Es lo mismo que contesta «reabrir la
     * evaluación» con la vacante cerrada.
     */
    private static boolean sigueRecibiendo(Vacante vacante) {
        return vacante != null
                && vacante.getEliminadaEn() == null
                && vacante.getArchivadaEn() == null
                && "PUBLICADA".equals(vacante.getEstado());
    }

    /**
     * Reabre la postulación y la hace seguir como si hubiera cumplido los requisitos al postular.
     *
     * <p>404 si no es de quien pregunta (o su vacante ya no existe), 400 sin motivo, 409 si no
     * está cerrada por un requisito, si su vacante está archivada o ya no está publicada, o si
     * otra petición la acaba de reabrir.
     */
    @Transactional
    public PostulacionReabierta reabrir(ContextoUsuario quien, Long postulacionId, String motivo) {
        if (motivo == null || motivo.isBlank()) {
            throw new IllegalArgumentException("Reabrir una postulación exige un motivo escrito");
        }
        Postulacion postulacion = postulaciones.findByIdAndOrganizacionId(
                        postulacionId, quien.organizacionId())
                .orElseThrow(() -> new ResourceNotFoundException("Postulación", "id", postulacionId));

        // La vacante, bloqueada y como PRIMERA lectura (ver VacanteRepository#bloquear): así el
        // cierre de la vacante y esta reapertura van de una en una, y lo que se mira de ella es
        // lo confirmado. Una eliminada no sale de aquí: 404, como en el resto del panel (V60).
        Vacante vacante = vacantes.bloquear(postulacion.getVacanteId(), postulacion.getOrganizacionId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Vacante", "id", postulacion.getVacanteId()));
        // El alcance, con el guardián de siempre y la vacante ya en la mano: quien solo ve sus
        // vacantes no reabre en las ajenas, y para él no existen (404, no 403).
        if (!alcance.alcanzaALaVacante(quien, permisos.alcanceDe(PERMISO), vacante)) {
            throw new ResourceNotFoundException("Postulación", "id", postulacionId);
        }

        // Primero si ESTA se puede reabrir y después la vacante: «esta no se cerró por un
        // requisito» es más útil que «la vacante está cerrada» sobre una que nunca se podría.
        MaquinaEstados.exigirCerradaPorRequisito(postulacion);
        VacanteArchivada.exigirQueNoLoEste(vacante.getArchivadaEn() != null);
        if (!sigueRecibiendo(vacante)) {
            throw new IllegalStateException("La vacante ya no está publicada: su proceso no "
                    + "recibe a nadie, así que esta postulación no se puede reabrir");
        }

        maquina.reabrirPorRequisito(postulacion, quien, motivo);
        String estado = trasLosRequisitos.seguir(postulacion, vacante);
        // El «no continúa» ya le llegó: ahora tiene que enterarse de que sigue. Si le toca a
        // ella, el aviso de la etapa ya salió al entrar; si no, sale aquí. Ver avisarQueSigue.
        maquina.avisarQueSigue(postulacion);

        // Lo que al postular se le salta a quien queda cerrado: vincularla a su WhatsApp si lo
        // tiene encendido (V92). Después del commit y sin frenar nada. Las invitaciones de Drive
        // no hacen falta: se tacharon al postular, estuviera cerrada o no.
        usuarios.findById(postulacion.getUsuarioId())
                .map(Usuario::getPersonaId)
                .ifPresent(personaId -> interruptor.alPostular(personaId, postulacion));

        String nombre = estados.findById(estado).map(EstadoPostulacion::getNombre).orElse(estado);
        return new PostulacionReabierta(postulacion.getId(), estado, nombre);
    }
}
