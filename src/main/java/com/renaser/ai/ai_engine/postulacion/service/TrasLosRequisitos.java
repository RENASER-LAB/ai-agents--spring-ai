package com.renaser.ai.ai_engine.postulacion.service;

import com.renaser.ai.ai_engine.ai.service.ColaCalificacionIa;
import com.renaser.ai.ai_engine.perfilintegral.service.ServicioEvaluacion;
import com.renaser.ai.ai_engine.postulacion.entity.Postulacion;
import com.renaser.ai.ai_engine.postulacion.repository.PostulacionRepository;
import com.renaser.ai.ai_engine.vacante.entity.Puesto;
import com.renaser.ai.ai_engine.vacante.entity.Vacante;
import com.renaser.ai.ai_engine.vacante.repository.PuestoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Lo que le pasa a una postulación que <b>cumple los requisitos indispensables</b>: entra al
 * Perfil Integral.
 *
 * <p>Vive aparte, y no dentro de postular, porque hay dos caminos que llegan aquí y tienen que
 * llegar al mismo sitio: postular marcando todos los requisitos, y que el equipo reabra desde el
 * panel a quien marcó mal uno (la reapertura por requisito, {@link ReaperturaPorRequisito}). Si
 * cada uno tuviera su copia, el día que postular cambie —otra forma de crear la evaluación, otra
 * regla para la criba— la persona reabierta seguiría un camino que ya no existe para nadie más.
 *
 * <p>Las transiciones salen como del sistema y sin motivo: es la regla de siempre la que mueve,
 * no una persona. Quién reabrió y por qué queda en la transición de la reapertura, que va antes.
 */
@Service
@RequiredArgsConstructor
public class TrasLosRequisitos {

    private final MaquinaEstados maquina;
    private final ServicioEvaluacion evaluaciones;
    private final PuestoRepository puestos;
    private final PostulacionRepository postulaciones;
    private final ColaCalificacionIa colaIa;

    /**
     * Mueve la postulación, que está en POSTULADA, a su primer paso del Perfil Integral según su
     * vacante tal como está hoy.
     *
     * @return el estado al que entró
     */
    public String seguir(Postulacion postulacion, Vacante vacante) {
        if (!vacante.isAplicaEvaluacion()) {
            // Esta vacante no lleva banco de preguntas: no hay nada que el candidato deba
            // responder en el Perfil Integral. Va directo a la bandeja del equipo, que
            // decide a quién invitar a la prueba del puesto — su única evaluación.
            maquina.transicionar(postulacion, "PERFIL_POR_CONFIRMAR", null, null, true, false, null);

            /*
             * Y si además la vacante califica sola, se le pide la nota del currículum ya.
             *
             * ⚠️ **Solo aquí, en la rama sin banco, y hay dos razones.**
             *
             * La primera es que aquí no hay nada que esperar: el candidato ya hizo todo lo
             * que tenía que hacer. En una vacante CON banco le toca responderlo, y calificar
             * ahora le armaría el retrato con el currículum a solas y lo mandaría a «por
             * confirmar» antes de que contestara una sola pregunta.
             *
             * La segunda es que solo se llega aquí DESPUÉS de comprobar los requisitos
             * indispensables. A quien no los cumple se le cierra la postulación antes, y
             * calificarle el currículum sería pagar el modelo por alguien que ya está fuera.
             */
            if (vacante.isCalificacionAutomatica()) {
                // Y aquí se queda, en «por confirmar», hasta que esa nota termine: el pase a la
                // prueba la mira y exige que llegue a la mínima de la vacante (V72). Lo da
                // PaseAutomatico al cerrarse el Perfil Integral.
                colaIa.encolarCribaCv(postulacion.getId());
            }
            return "PERFIL_POR_CONFIRMAR";
        }

        // Su evaluación se crea aquí, no cuando entre a responderla: así queda atada a la
        // versión del banco que estaba publicada el día que entró. Sin esto la postulación
        // quedaría esperando algo que el candidato no tendría cómo hacer.
        //
        // Si ya tuviera una no se crea otra: una postulación apunta a UNA evaluación, y una
        // segunda dejaría a la primera huérfana, contando como abandonada al cerrar la vacante.
        if (postulacion.getEvaluacionId() == null) {
            postulacion.setEvaluacionId(crearSuEvaluacion(postulacion, vacante));
            postulaciones.save(postulacion);
        }

        maquina.transicionar(postulacion, "PERFIL_TURNO_CANDIDATO", null, null, true, false, null);
        return "PERFIL_TURNO_CANDIDATO";
    }

    private Long crearSuEvaluacion(Postulacion postulacion, Vacante vacante) {
        // La organización y el usuario salen de la postulación, no de quien pide: al postular
        // coinciden con los del candidato, y al reabrir quien pide es alguien del equipo.
        if (vacante.tienePreguntasPropias()) {
            // Las preguntas propias de la vacante (V66): se le fija la versión publicada
            // de la vacante y queda atado a ella (RF-138).
            return evaluaciones.crearDePreguntasPropias(
                    postulacion.getOrganizacionId(), postulacion.getUsuarioId(), vacante.getId());
        }
        Puesto puesto = puestos.findById(vacante.getPuestoId())
                .orElseThrow(() -> new IllegalStateException(
                        "La vacante apunta a un puesto que no existe"));
        // Con la versión fija de la vacante, si es una vieja que leía el banco de
        // RENASER (V74): rinde la misma que los de antes.
        return evaluaciones.crearAlPostular(
                postulacion.getOrganizacionId(), postulacion.getUsuarioId(),
                vacante.getPlantillaEvaluacionId(), puesto.getNivelPuestoCodigo(),
                vacante.getVersionBancoFijaId());
    }
}
