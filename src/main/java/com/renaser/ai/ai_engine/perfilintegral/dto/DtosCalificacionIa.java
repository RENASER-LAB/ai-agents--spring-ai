package com.renaser.ai.ai_engine.perfilintegral.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * El contrato entre el motor de agentes y la selección de personal.
 *
 * <p><b>Qué es esto.</b> El motor de agentes vive bajo {@code ai/} y no conoce ni una sola
 * tabla de selección. Para calificar necesita dos cosas: que alguien le pase los datos del
 * candidato («insumos») y que alguien guarde lo que el modelo devuelva («resultados»). Estos
 * records son ese ida y vuelta, y {@code PuenteCalificacionIa} es la única puerta.
 *
 * <p><b>Un solo juego de records, no dos.</b> Los mismos que se le enseñan al modelo son los
 * que se leen de su respuesta. Así no hay dos definiciones que se puedan desincronizar, y
 * cualquiera puede ver de un vistazo qué se manda y qué se espera de vuelta.
 *
 * <p><b>Las escalas, que son fáciles de confundir:</b>
 * <ul>
 *   <li>Los criterios del currículum van de <b>0 a 100</b> cada uno, y luego se combinan con
 *       su peso por nivel (RF-43), que suma 100.
 *   <li>Las respuestas abiertas van de <b>0 a 4</b>, que es la guía del documento (RF-55) y
 *       lo que la base exige en {@code nota_respuesta}.
 *   <li>La confianza y las tres notas del Perfil de Talento van de <b>0 a 100</b>.
 * </ul>
 */
public final class DtosCalificacionIa {

    private DtosCalificacionIa() {
    }

    // ==================== EVIDENCIA_CV ====================

    /** Lo que se le enseña al agente que lee el currículum. */
    public record InsumoCv(
            String puesto,
            String nivelPuesto,
            String queBuscaLaVacante,
            /* Ya anonimizado: sin foto, edad, sexo ni estado civil (RF-41) */
            String curriculum,
            String resultadoDelQueSeSienteOrgulloso,
            List<String> enlaces,
            List<CriterioConPeso> criterios) {
    }

    /** Lo que se le da al agente que solo extrae datos: el currículum y poco más. */
    public record InsumoDatos(String puesto, String curriculum) {
    }

    /**
     * La ficha que devuelve. Todo puede venir en null y eso es correcto: el currículum de
     * quien no puso su teléfono no tiene teléfono, y ahí no hay nada que adivinar.
     */
    public record ResultadoDatos(
            String nombre,
            String email,
            String telefono,
            String perfilResumen,
            List<String> habilidades,
            Integer experienciaMesesTotal,
            String ultimoPuesto,
            String ultimaEmpresa,
            Integer ultimaMesesDuracion,
            String educacionMaxima,
            // Las listas del perfil (instruccion v2). Un trabajo lanzado con la v1 devuelve
            // JSON sin ellas y llegan null: dato_cv no las necesita y el perfil simplemente
            // no propone listas. Nada se rompe por su ausencia.
            List<ExperienciaLeida> experiencia,
            List<EducacionLeida> educacion,
            List<IdiomaLeido> idiomas,
            List<CertificacionLeida> certificaciones) {
    }

    /** Un empleo tal como lo leyo el modelo. Fechas en texto AAAA-MM: las parsea (y
     * descarta si no cuadran) quien propone al perfil, no el deserializador. */
    public record ExperienciaLeida(String puesto, String empresa, String desde, String hasta,
                                   String descripcion) {
    }

    public record EducacionLeida(String titulo, String institucion, String nivel,
                                 String desde, String hasta) {
    }

    public record IdiomaLeido(String idioma, String nivel) {
    }

    public record CertificacionLeida(String nombre, String entidad, String emitidaEn,
                                     String venceEn) {
    }

    public record CriterioConPeso(String codigo, String nombre, String queMide, BigDecimal peso) {
    }

    /** Lo que devuelve. */
    public record ResultadoCv(
            List<NotaCriterioIa> criterios,
            List<AfirmacionIa> afirmaciones,
            BigDecimal confianza) {
    }

    /** puntaje de 0 a 100. La explicación es obligatoria: sin ella no se guarda (RF-150). */
    public record NotaCriterioIa(String codigo, BigDecimal puntaje, String explicacion,
                                 String evidencia) {
    }

    /** clasificacion: DEMOSTRADA · DECLARADA · CONTRADICHA · FALTA_INFO (RF-45). */
    public record AfirmacionIa(String texto, String clasificacion, String preguntaValidacion) {
    }

    // ==================== EVALUADOR ====================

    /** metodoCalificacion: null = escala 0–4 clásica · CRITERIOS = conteo C1..C4 (CAZATALENTOS). */
    public record InsumoRespuestas(String puesto, String nivelPuesto, String metodoCalificacion,
                                   List<RespuestaAbierta> respuestas) {
    }

    /** c3Esperado, c4Esperado y senalDeCero viajan solo en los bancos CRITERIOS: son la guía
     *  que cada pregunta declara para su evaluador. Nulos en el resto. */
    public record RespuestaAbierta(Long respuestaId, String tipoDePregunta, String pregunta,
                                   String situacion, List<String> queMide, String respuesta,
                                   String c3Esperado, String c4Esperado, String senalDeCero) {
    }

    public record ResultadoEvaluador(List<NotaRespuestaIa> notas) {
    }

    /**
     * puntaje de 0 a 4. explicacion y evidenciaCitada obligatorias (RF-56).
     *
     * <p>En los bancos CRITERIOS el modelo no devuelve puntaje: devuelve los cuatro criterios
     * y la señal, y el número lo cuenta el código ({@code FormulasCazatalentos}). En el resto,
     * los booleanos vienen nulos y manda el puntaje, como siempre.
     */
    public record NotaRespuestaIa(Long respuestaId, BigDecimal puntaje, String explicacion,
                                  String evidenciaCitada, BigDecimal confianza,
                                  Boolean cumpleSenalCero, Boolean c1Episodio, Boolean c2Autoria,
                                  Boolean c3Dato, Boolean c4Incomodidad,
                                  String evidenciaSenalCero) {

        /**
         * Sin la cita de la señal de 0: la de todos los caminos que no son CRITERIOS y la de las
         * notas leídas de la base, donde esa cita no se guarda.
         */
        public NotaRespuestaIa(Long respuestaId, BigDecimal puntaje, String explicacion,
                               String evidenciaCitada, BigDecimal confianza,
                               Boolean cumpleSenalCero, Boolean c1Episodio, Boolean c2Autoria,
                               Boolean c3Dato, Boolean c4Incomodidad) {
            this(respuestaId, puntaje, explicacion, evidenciaCitada, confianza, cumpleSenalCero,
                    c1Episodio, c2Autoria, c3Dato, c4Incomodidad, null);
        }
    }

    // ============ EVALUADOR · recalificar los bancos CAZATALENTOS (08/12/2026) ============

    /**
     * Alguien a quien se puede volver a calificar con el formato vigente de CRITERIOS: sigue en
     * curso en una vacante abierta que rinde el banco de su nivel, entregó la evaluación y ya
     * tiene retrato y notas de la IA.
     *
     * @param ejecucionesDeLaIa las llamadas que pusieron sus notas abiertas, sin las ajustadas a
     *                          mano: dicen si ya se calificó con el formato vigente
     */
    public record CandidataPorCriterios(Long postulacionId, Long organizacionId, Long vacanteId,
                                        String vacante, String estado, boolean sigueEnElPerfil,
                                        BigDecimal notaPerfil, String grupo, int abiertas,
                                        java.util.Set<Long> ejecucionesDeLaIa) {
    }

    /** Una respuesta abierta tal como está calificada. */
    public record RespuestaCalificada(Long respuestaId, String pregunta, BigDecimal puntaje,
                                      Boolean cumpleSenalCero, Boolean c1Episodio,
                                      Boolean c2Autoria, Boolean c3Dato, Boolean c4Incomodidad,
                                      boolean ajustadaAMano) {
    }

    /** La calificación de una postulación en un momento: cada abierta, la nota, el grupo y la etapa. */
    public record FotoPorCriterios(BigDecimal notaPerfil, String grupo, String estado,
                                   List<RespuestaCalificada> respuestas) {
    }

    /** Lo que había y lo que queda tras recalificar (o lo que quedaría, si se simula). */
    public record RecalificacionAplicada(FotoPorCriterios antes, FotoPorCriterios despues) {
    }

    // ==================== EVALUADOR · preguntas propias (método PUNTOS, V66) ====================

    /**
     * Lo que describe el trabajo de la vacante: lo que se llenó al crearla y el puesto, más lo
     * que pidió la solicitud de talento si la hay.
     *
     * <p>⚠️ <b>Lo administrativo no viaja, y es a propósito</b>: modalidad, horario,
     * ubicación, ciudad, remuneración, responsable, forma de cierre, plazas, fechas y el
     * motivo de la solicitud no dicen qué debe saber hacer la persona, y no deben mover una
     * nota. Un campo nuevo que describa el trabajo se suma aquí; uno administrativo, no.
     *
     * <p>Es el mismo conjunto para el evaluador y para las recomendaciones: la IA juzga y
     * propone contra lo mismo.
     */
    public record DatosDeLaVacante(String titulo, String descripcion, String proposito,
                                   String responsabilidades, String requisitos,
                                   String puesto, String nivelPuesto, String familia,
                                   String resultadoPrincipal, String capacidadesIndispensables,
                                   String capacidadesAprendibles) {
    }

    /**
     * Una abierta de las preguntas propias, con todo lo que la IA necesita para ponerle nota
     * entre 0 y {@code puntosMaximos}. El criterio viaja con su nombre y lo que evalúa: es lo
     * que la empresa quiere medir con ella.
     */
    public record AbiertaPorPuntos(Long respuestaId, String pregunta, int puntosMaximos,
                                   String queDebeTenerUnaBuenaRespuesta, String criterio,
                                   String queEvaluaElCriterio, String respuesta) {
    }

    /**
     * El insumo entero del evaluador en el método PUNTOS.
     *
     * <p>La guía y su número NO viajan en el mensaje de datos: la guía va en el {@code system},
     * envuelta con la marca sorteada (ver {@link DatosParaCalificar}), y el número es para
     * descartar un resultado calculado con una guía anterior.
     */
    public record InsumoPorPuntos(int versionGuia, String guiaCalificacion,
                                  DatosDeLaVacante vacante, List<AbiertaPorPuntos> respuestas) {
    }

    /** Lo que de verdad se le manda al modelo como datos: sin la guía. */
    public record DatosParaCalificar(DatosDeLaVacante vacante,
                                     List<AbiertaPorPuntos> respuestas) {
    }

    // ==================== POTENCIAL_RIESGO ====================

    public record InsumoPerfil(
            String puesto,
            String nivelPuesto,
            String queBuscaLaVacante,
            BigDecimal notaCurriculum,
            List<NotaCriterioIa> criteriosDelCurriculum,
            BigDecimal notaPreguntasCerradas,
            int cuantasPreguntasCerradas,
            BigDecimal notaRespuestasAbiertas,
            List<NotaRespuestaIa> respuestasAbiertas,
            List<String> alertasYaDetectadas) {
    }

    public record ResultadoPerfil(
            BigDecimal adecuacion,
            BigDecimal potencial,
            BigDecimal altoRendimiento,
            BigDecimal confianzaEvidencia,
            String resumen,
            List<HallazgoIa> hallazgos,
            List<AlertaIa> alertas) {
    }

    /** tipo: FORTALEZA · RIESGO_CRITICO · RIESGO_DESARROLLABLE · PREFERENCIA · FALTA_EVIDENCIA. */
    public record HallazgoIa(String tipo, String descripcion, String evidencia,
                             Boolean esCanalizable, String sugerencia) {
    }

    /** tipo: CONTRADICCION · DEMASIADO_IDEAL. Una alerta nunca descarta a nadie (RF-64). */
    public record AlertaIa(String tipo, String descripcion) {
    }

    // ==================== BUSQUEDA_CV (V80) ====================

    /**
     * Lo que necesita el agente de «Qué buscar en el CV»: el puesto, el texto anonimizado del CV
     * —el mismo que lee EVIDENCIA_CV— y las líneas vigentes, en su orden.
     *
     * <p>Las líneas NO se le mandan tal cual: el agente las numera y las envuelve como texto de
     * la empresa, y van en el mensaje de datos (ver {@code AgenteBusquedaCv}). La versión viaja
     * para que, al guardar, se descarte un resultado de unas líneas que ya cambiaron.
     */
    public record InsumoBusquedaCv(String puesto, String curriculum, List<String> lineas,
                                   int versionLineas) {
    }

    /** Lo que devuelve el agente: una entrada por línea, con su número. */
    public record ResultadoDeLaBusquedaIa(List<LineaBuscadaIa> lineas) {
    }

    /**
     * estado: TIENE · MENCIONA · NO_APARECE. {@code frase} es obligatoria en TIENE y el servidor
     * la busca en el CV; {@code pregunta}, para la entrevista, en MENCIONA y NO_APARECE.
     */
    public record LineaBuscadaIa(Integer numero, String estado, String frase, String nota,
                                 String pregunta) {
    }
}
