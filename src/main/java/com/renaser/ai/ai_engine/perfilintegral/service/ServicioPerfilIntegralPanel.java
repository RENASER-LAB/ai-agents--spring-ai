package com.renaser.ai.ai_engine.perfilintegral.service;

import com.renaser.ai.ai_engine.perfilintegral.dto.DtosPerfilIntegral.CalificacionEncoladaResponse;
import com.renaser.ai.ai_engine.perfilintegral.dto.DtosPerfilIntegral.CriterioDeLaRubrica;
import com.renaser.ai.ai_engine.perfilintegral.dto.DtosPerfilIntegral.PerfilIntegralResponse;
import com.renaser.ai.ai_engine.perfilintegral.dto.DtosPerfilIntegral.PasadaEncolada;
import com.renaser.ai.ai_engine.perfilintegral.dto.DtosPerfilIntegral.EvaluacionReabierta;
import com.renaser.ai.ai_engine.perfilintegral.dto.DtosPerfilIntegral.RankingVacante;
import com.renaser.ai.ai_engine.seguridad.dto.ContextoUsuario;

import java.util.List;

/**
 * El Perfil Integral visto desde el panel del equipo.
 *
 * <p>Existe porque hasta ahora la calificación con IA no se podía ni mirar ni relanzar
 * desde fuera: se disparaba sola al entregar la evaluación y el resultado solo se veía
 * consultando la base. Sin estos dos verbos, ningún frontend puede enseñar el retrato de un
 * candidato ni recuperar una calificación que falló.
 *
 * <p>Vive en {@code perfilintegral} y no en {@code postulacion} porque las tablas que lee
 * son de este dominio. El controlador que lo publica es el de postulaciones, que ya está
 * declarado en las dos clases frontera.
 */
public interface ServicioPerfilIntegralPanel {

    /**
     * El retrato de un candidato: notas del currículum, hallazgos y alertas.
     *
     * <p>Nunca falla porque falte el perfil. Si la IA aún no ha corrido devuelve el
     * cascarón con {@code estadoCalificacion} explicando en qué punto está, que es lo que
     * necesita una pantalla para saber si pintar el resultado o el reloj de espera.
     */
    PerfilIntegralResponse ver(ContextoUsuario quien, Long postulacionId);

    /**
     * Pide que se califique, o que se vuelva a calificar.
     *
     * <p>Es idempotente y no bloquea: encola y responde al momento. La llamada al modelo
     * tarda decenas de segundos y no puede colgar una petición HTTP.
     *
     * <p>Sirve para dos cosas distintas: arrancar la calificación de una postulación que
     * se quedó atrás, y recuperar una que falló después de agotar sus reintentos.
     */
    CalificacionEncoladaResponse recalificar(ContextoUsuario quien, Long postulacionId);

    /**
     * Criba: que la IA lea el currículum y arme el retrato con solo eso.
     *
     * <p>Es la primera decisión de una convocatoria: llegan cien currículums y hay que
     * saber a quién invitar a la evaluación. Hasta ahora no había forma de pedirlo, porque
     * {@link #recalificar} exige una evaluación entregada y aquí justamente no la hay.
     *
     * <p>Lo único que hace falta es el currículum. Mueve la postulación a
     * {@code PERFIL_CALIFICANDO} para que el embudo diga la verdad mientras corre, y el
     * agente la deja en {@code PERFIL_POR_CONFIRMAR} con su grupo de prioridad.
     */
    CalificacionEncoladaResponse cribarCv(ContextoUsuario quien, Long postulacionId);

    /**
     * «Volver a buscar» (V80): encola solo la búsqueda de «Qué buscar en el CV» de esa persona,
     * como rebúsqueda: al llegar recalcula su nota sin moverla de etapa. Pide {@code ajustar_nota}.
     *
     * @throws IllegalStateException (409) con la vacante cerrada o archivada, o sin líneas
     */
    CalificacionEncoladaResponse volverABuscarEnElCv(ContextoUsuario quien, Long postulacionId);

    /**
     * La tanda entera de una convocatoria, ordenada de más apto a menos.
     *
     * <p>Es lo que contesta «¿a quién invito primero?», y no se puede armar desde fuera
     * pidiendo un perfil por candidato: el orden depende del grupo de prioridad, que sale
     * de comparar a todos entre sí.
     *
     * <p>Incluye a quien todavía no tiene nota. Un candidato cuya calificación falló no
     * puede desaparecer de la lista: desaparecería también el problema.
     */
    /**
     * Vuelve a abrir la evaluación de un candidato y le devuelve el turno.
     *
     * <p>Hace falta porque hay 249 evaluaciones <b>vencidas y sin responder</b>: la migración
     * del banco v3 les venció el plazo a propósito —el motor nuevo no sabía puntuar las
     * preguntas del banco viejo y les habría puesto un 0.00 de verdad—. Esos candidatos
     * tienen cuenta, tienen currículum y tienen nota de criba, pero si entran al portal se
     * encuentran con «el plazo para responder ya pasó» y no hay forma de darles otro.
     *
     * <p>Mueve también la postulación a {@code PERFIL_TURNO_CANDIDATO}, y no es un extra: si
     * se le reabre la evaluación pero el estado sigue diciendo que se espera algo de Renaser,
     * el candidato aparece en la bandeja del equipo y su pantalla no le ofrece nada que hacer.
     * El estado contesta «de quién se espera algo», y a partir de aquí se espera de él.
     *
     * <p>Lo que NO hace: tocar una evaluación ya entregada. Reabrir esa borraría el sentido de
     * una nota que alguien ya usó para decidir.
     *
     * <p><b>Sin días desde la V78.</b> La evaluación queda abierta sin fecha, como nace, hasta
     * que la vacante se cierre. Con la vacante ya cerrada se rechaza: «La vacante está cerrada:
     * su evaluación ya no se puede reabrir».
     */
    EvaluacionReabierta reabrirEvaluacion(ContextoUsuario quien, Long postulacionId,
                                          String motivo);

    RankingVacante ranking(ContextoUsuario quien, Long vacanteId);

    /**
     * El mismo ranking, pero con la nota de otra etapa.
     *
     * <p>Las ocho notas del currículum no cambian con la etapa: son del Perfil
     * Integral siempre. Lo que cambia es {@code notaEtapa}, que pasa a ser la de
     * la etapa pedida — quien no la tiene queda al final, como hasta ahora.
     */
    RankingVacante ranking(ContextoUsuario quien, Long vacanteId, String etapaCodigo);

    /**
     * El ponderado de lo ya rendido (RF-155) de cada postulación de la vacante que lo tiene: la
     * nota del Perfil Integral y la de la prueba del puesto, reescaladas sobre la suma de sus
     * pesos. Es la misma cuenta que la columna del ranking de la prueba del puesto.
     *
     * <p>Solo entran las que tienen las dos notas, en una vacante cuyos dos pesos son mayores que
     * cero: sin pesos de etapa no hay ponderado y el mapa sale vacío. No mira qué notas puede ver
     * quien pregunta: sirve para ordenar el visor de informes, no para enseñarse.
     */
    java.util.Map<Long, java.math.BigDecimal> ponderadosDeLoRendido(ContextoUsuario quien, Long vacanteId);

    /**
     * Cuánto pesa cada etapa del recorrido de la vacante, en su orden y tal como está en su versión
     * de pesos, sin repartir. Solo salen las que pesan algo: la Decisión no, ni una etapa que la
     * versión no tiene. Vacío si la vacante no tiene pesos de etapa.
     */
    java.util.Map<String, java.math.BigDecimal> pesosDeLasEtapas(ContextoUsuario quien, Long vacanteId);

    /**
     * La rúbrica de la prueba que la vacante tiene puesta HOY, en el orden en que se
     * escribió.
     *
     * <p>No es la de cada candidato: quien abrió su prueba antes de que la vacante cambiara
     * de versión sigue atado a la suya (RF-90), y el ranking le pinta esa. Esta es la de la
     * ficha de la vacante, y la usa el Excel de la prueba del puesto para decidir sus
     * columnas de criterio.
     *
     * <p>Pasa por el mismo guardián que el ranking —organización y alcance de
     * {@code ver_embudo}—: una rúbrica no se le enseña a quien no puede ver la vacante.
     *
     * <p>Vacía, y no es un error, cuando la vacante no tiene prueba puesta o rinde el
     * cuestionario técnico, que no reparte puntos entre criterios. <b>No escribe nada.</b>
     */
    List<CriterioDeLaRubrica> rubricaVigente(ContextoUsuario quien, Long vacanteId);

    /**
     * Calificar a todos los de la tanda a los que todavía les falta su nota.
     *
     * <p>Recorre la vacante entera y encola a quien no tiene nota definitiva, con el
     * modelo cuidadoso —el único que se usa ya— que en la misma corrida saca los datos del
     * candidato y lo puntúa. Se salta a quien ya la tiene y a quien está cerrado: retirado,
     * no continúa o contratado.
     *
     * <p><b>Hasta la V53 esto eran dos botones.</b> Había una primera pasada barata para
     * ordenar y una segunda, cara, solo sobre la parte alta. En la práctica nadie miraba
     * las notas de la primera, y obligar a lanzarla antes era un paso de más que además
     * enseñaba conceptos internos —«provisional», «el modelo que razona»— a quien solo
     * quiere ver quién es el más apto. Se perdió la posibilidad de ordenar barato una tanda
     * enorme; se ganó un botón que hace lo que dice.
     *
     * <p><b>Quien solo tenga una nota vieja de aquella primera pasada entra igual</b>: esa
     * nota era provisional, y aquí cuenta como no tenerla.
     *
     * <p>No devuelve ninguna nota: encola. Lo único cierto al volver de aquí es qué se
     * pidió y para cuánta gente.
     */
    PasadaEncolada calificarTanda(ContextoUsuario quien, Long vacanteId);

    /**
     * Reemplaza el currículum de una postulación que ya existe, desde el panel.
     *
     * <p>Hace falta porque hasta ahora el currículum solo entraba por el portal, al
     * postular. Sin esto no se puede corregir el de alguien que subió el archivo
     * equivocado, ni el de quien mandó un PDF escaneado del que no sale texto —que es
     * justo el caso en que la IA se planta y no puede calificar.
     *
     * <p>Borra el texto ya extraído y el anonimizado: son de otro archivo y dejarlos sería
     * calificar un currículum con el texto de otro. Se vuelven a sacar en la próxima
     * calificación.
     */
    void reemplazarCv(ContextoUsuario quien, Long postulacionId,
                      org.springframework.web.multipart.MultipartFile archivo);
}
