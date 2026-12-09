package com.renaser.ai.ai_engine.perfilintegral.service;

import com.renaser.ai.ai_engine.perfilintegral.dto.DtosCalificacionIa.InsumoCv;
import com.renaser.ai.ai_engine.perfilintegral.dto.DtosCalificacionIa.InsumoDatos;
import com.renaser.ai.ai_engine.perfilintegral.dto.DtosCalificacionIa.ResultadoDatos;
import com.renaser.ai.ai_engine.perfilintegral.dto.DtosCalificacionIa.InsumoPerfil;
import com.renaser.ai.ai_engine.perfilintegral.dto.DtosCalificacionIa.InsumoPorPuntos;
import com.renaser.ai.ai_engine.perfilintegral.dto.DtosCalificacionIa.InsumoRespuestas;
import com.renaser.ai.ai_engine.perfilintegral.dto.DtosCalificacionIa.ResultadoCv;
import com.renaser.ai.ai_engine.perfilintegral.dto.DtosCalificacionIa.ResultadoEvaluador;
import com.renaser.ai.ai_engine.perfilintegral.dto.DtosCalificacionIa.ResultadoPerfil;
import com.renaser.ai.ai_engine.perfilintegral.dto.DtosCalificacionIa.CandidataPorCriterios;
import com.renaser.ai.ai_engine.perfilintegral.dto.DtosCalificacionIa.RecalificacionAplicada;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * La única puerta entre el motor de agentes y la selección de personal.
 *
 * <p><b>Por qué existe.</b> Los tres agentes de calificación viven bajo {@code ai/} y las
 * tablas que escriben —{@code nota_criterio}, {@code nota_respuesta}, {@code perfil_talento},
 * {@code alerta}, {@code nota_etapa}— son del módulo de selección, que mantiene otra persona.
 * Si cada agente usara los repositorios de selección directamente, la frontera entre los dos
 * módulos desaparecería y cualquier cambio de un lado rompería el otro sin avisar.
 *
 * <p>Con esta interfaz el motor de agentes solo sabe dos verbos: <b>pedir los datos</b> de un
 * candidato y <b>entregar el resultado</b>. Todo lo demás —qué tabla, qué versión de pesos,
 * qué estado sigue— se decide de este lado.
 *
 * <p><b>Reglas que se cumplen aquí y no en el agente</b>, porque son del negocio y no del
 * modelo:
 * <ul>
 *   <li>Una nota sin explicación no se guarda (RF-150).
 *   <li>La nota queda atada a la versión de pesos de la vacante, nunca a la última publicada.
 *   <li>La postulación solo se mueve con {@code MaquinaEstados}, nunca a mano.
 * </ul>
 */
public interface PuenteCalificacionIa {

    /** La organización de una postulación: la necesita cada fila de {@code trabajo_ia}. */
    Long organizacionDe(Long postulacionId);

    /**
     * Si esta postulación tiene una evaluación entregada de la que salgan respuestas.
     *
     * <p>Lo pregunta la cola para saber si el evaluador tiene trabajo. Sin evaluación —una
     * criba en la que solo se leyó el currículum— llamarlo gastaría una petición al modelo
     * para no puntuar nada, así que la fila se lo salta y pasa directo al Perfil de Talento.
     */
    boolean tieneEvaluacionEntregada(Long postulacionId);

    /**
     * Si esta postulación ya tiene la ficha de datos sacada del currículum.
     *
     * <p>Lo pregunta la cola para no volver a pagarla. Son datos copiados —teléfono, último
     * puesto, años de experiencia—, no una nota: una vez sacados no cambian salvo que el
     * currículum cambie, y en ese caso quien lo reemplaza borra la ficha.
     */
    boolean tieneFichaCv(Long postulacionId);

    // ==================== DATOS_CV ====================

    /** El currículum recortado, para el agente que solo saca datos y no puntúa. */
    InsumoDatos insumoDatos(Long postulacionId);

    /**
     * Guarda la ficha de datos del candidato.
     *
     * <p>La rehace entera cada vez. No hay ajuste a mano que respetar aquí: son datos
     * copiados del currículum, no notas.
     */
    void guardarDatos(Long postulacionId, Long ejecucionIaId, ResultadoDatos resultado);

    // ==================== EVIDENCIA_CV ====================

    /**
     * El currículum ya recortado más los ocho criterios con su peso para este nivel.
     *
     * @throws IllegalStateException si no se pudo obtener el texto del currículum. No se
     *                               devuelve un insumo a medias: sin currículum no hay nota.
     */
    InsumoCv insumoCv(Long postulacionId);

    /** Guarda las ocho notas del currículum y las afirmaciones clasificadas. */
    void guardarEvidenciaCv(Long postulacionId, Long ejecucionIaId, ResultadoCv resultado);

    // ==================== EVALUADOR ====================

    /** Las respuestas abiertas que puntúan. Puede venir vacío: no todo el mundo tiene. */
    InsumoRespuestas insumoRespuestas(Long postulacionId);

    void guardarNotasAbiertas(Long postulacionId, Long ejecucionIaId, ResultadoEvaluador resultado);

    // ---------- Las preguntas propias de la vacante (método PUNTOS, V66) ----------

    /**
     * Lo que el evaluador necesita para calificar las abiertas por puntos: las que tienen
     * puntos y algo escrito, sin las ajustadas a mano (esas no se tocan), con su máximo, su
     * criterio y los datos de la vacante.
     *
     * @return nulo si la evaluación de esa postulación no es de este método: el evaluador
     *         sigue entonces por su camino de siempre
     */
    InsumoPorPuntos insumoPorPuntos(Long postulacionId);

    /**
     * Guarda las notas de las abiertas, con la red de seguridad del backend: descarta
     * respuestas que no son de esta evaluación y notas sin explicación, acota cada nota entre
     * 0 y el máximo de su pregunta, y nunca guarda una nota global.
     *
     * @param versionGuia    con qué guía se calcularon (la del insumo)
     * @param recalificacion si viene de corregir la guía: entonces las notas de la persona se
     *                       aplican juntas o ninguna, y al terminar se recalculan sus notas
     *                       sin moverla de etapa
     * @return false si la guía cambió mientras se calificaba: no se guardó nada y hay que
     *         volver a pedirlo con la nueva
     */
    boolean guardarNotasPorPuntos(Long postulacionId, Long ejecucionIaId,
                                  ResultadoEvaluador resultado, int versionGuia,
                                  boolean recalificacion);

    /**
     * Recalcula la nota del Perfil Integral y el grupo de prioridad <b>sin llamar a la IA y
     * sin mover a nadie de etapa</b>: el camino del ajuste a mano, del cambio de puntos y de
     * la recalificación. El grupo se decide con los hallazgos ya guardados del retrato.
     *
     * <p>Al terminar publica {@link NotaDelPerfilRecalculada}: si la postulación espera en «por
     * confirmar» en una vacante que avanza sola y su nota ahora llega a la mínima, el pase
     * automático la mueve después del commit (V72). Aquí dentro no se mueve a nadie.
     */
    void recalcularSinMover(Long postulacionId);

    /**
     * Lo mismo que {@link #recalcularSinMover} —la nota del Perfil Integral con los pesos que
     * la vacante tiene ahora, y el grupo con los hallazgos guardados—, para el cambio de
     * versión de pesos con candidatos dentro (V74).
     *
     * <p>⚠️ <b>Sin publicar {@link NotaDelPerfilRecalculada}</b>, y es la diferencia entera:
     * cambiar los pesos no mueve a nadie de etapa, tampoco por el pase automático de una
     * vacante que avanza sola (decisión 2 de la spec). Quien espera en «por confirmar» con
     * una nota que ahora llega a la mínima lo mueve el equipo, como al cambiar la mínima.
     */
    void recalcularConOtrosPesos(Long postulacionId);

    // ---------- Recalificar los bancos CAZATALENTOS con el formato vigente (08/12/2026) ----------

    /**
     * A quién se puede volver a calificar con el formato vigente de CRITERIOS: postulaciones en
     * curso (ni contratadas, ni descartadas, ni cerradas) de vacantes abiertas, ni archivadas ni
     * eliminadas, que rinden el banco de su nivel, donde todavía no se contrató a nadie; con la
     * evaluación entregada, con retrato y con al menos una nota abierta puesta por la IA.
     *
     * <p>Las vacantes cerradas quedan como historia, con la nota con que se decidió: la misma
     * regla que la recalificación por la fecha y que {@code scripts/recalificar-banco.py}.
     *
     * @param soloVacantes nulo o vacío es todas las abiertas
     */
    List<CandidataPorCriterios> candidatasPorCriterios(Set<Long> soloVacantes);

    /** La misma regla para una sola postulación: vacío si hoy no se puede recalificar. */
    Optional<CandidataPorCriterios> candidataPorCriterios(Long postulacionId);

    /**
     * Guarda las notas nuevas de las abiertas de un banco CRITERIOS y rehace la nota del Perfil
     * Integral y el grupo, <b>sin mover a nadie de etapa y sin avisar al pase automático</b>; y
     * devuelve cómo estaba y cómo queda.
     *
     * <p>Corre en la transacción de quien llama: si esa transacción se deshace, no queda nada
     * escrito. Es lo que usa la simulación para enseñar el «después» con la misma cuenta que se
     * aplicaría de verdad. Las mismas redes que al calificar: lo ajustado a mano no se pisa,
     * media tanda revienta, y la señal de 0 sin su cita no cuenta.
     */
    RecalificacionAplicada recalificarPorCriterios(Long postulacionId, Long ejecucionIaId,
                                                   ResultadoEvaluador resultado);

    // ---------- El cuestionario técnico de la vacante (etapa 2) ----------
    // Lo mismo contra el otro examen de la postulación. El método es siempre CRITERIOS y la
    // guía de cada pregunta viaja igual, porque vive en la propia `pregunta`.

    InsumoRespuestas insumoRespuestasTecnicas(Long postulacionId);

    void guardarNotasTecnicas(Long postulacionId, Long ejecucionIaId, ResultadoEvaluador resultado);

    /**
     * Cerrar la nota del cuestionario técnico sin pasar por el modelo.
     *
     * <p>Para quien entregó sin escribir nada: no hay ninguna respuesta que calificar, pero sí
     * hay nota que poner — todo ceros. Sin esto, esa postulación se quedaría en
     * PRUEBA_CALIFICANDO para siempre.
     */
    void cerrarNotaTecnica(Long postulacionId);

    // ==================== «Qué buscar en el CV» (V80) ====================

    /**
     * Si hay que buscar en el CV de esta persona: su vacante tiene líneas en «Qué buscar en el
     * CV» y todavía no hay una búsqueda guardada con las vigentes. Lo pregunta la cola antes de
     * encolar la búsqueda junto a EVIDENCIA_CV: sin líneas no se encola nada y no se gasta IA.
     */
    boolean hayQueBuscarEnElCv(Long postulacionId);

    /**
     * Rehace la nota del Perfil Integral y el grupo de quien ya los tiene, sin IA, sin mover a
     * nadie de etapa y sin publicar eventos (V80). La llaman la rebúsqueda al llegar y el cambio
     * de las líneas al archivar lo encontrado: en los dos casos la nota del CV cambia y nadie
     * cambia de etapa por eso. A quien todavía no tiene nota no le hace nada: su retrato la
     * calculará con lo que haya.
     */
    void recalcularSiYaTieneNota(Long postulacionId);

    // ==================== POTENCIAL_RIESGO ====================

    /** Todo lo ya calificado, que es de donde sale el Perfil de Talento. */
    InsumoPerfil insumoPerfil(Long postulacionId);

    /**
     * Cierra la etapa: guarda el Perfil de Talento con sus hallazgos, recalcula la nota del
     * Perfil Integral, asigna el grupo de prioridad y mueve la postulación a
     * {@code PERFIL_POR_CONFIRMAR}, que es donde una persona decide.
     */
    void cerrarPerfilIntegral(Long postulacionId, Long ejecucionIaId, ResultadoPerfil resultado);

    /**
     * Lo mismo que {@link #cerrarPerfilIntegral} —el Perfil de Talento con sus hallazgos, la nota
     * del Perfil Integral y el grupo, con su fecha— <b>sin mover a nadie de etapa</b> y sin avisar
     * al pase automático.
     *
     * <p>Es el cierre de la recalificación del CV (spec la-ia-sabe-que-dia-es-hoy): quien quede por
     * encima de la nota mínima no avanza solo; lo decide una persona. Lo ajustado a mano se
     * respeta como siempre, porque la nota se recalcula con las notas guardadas.
     */
    void cerrarPerfilIntegralSinMover(Long postulacionId, Long ejecucionIaId, ResultadoPerfil resultado);
}
