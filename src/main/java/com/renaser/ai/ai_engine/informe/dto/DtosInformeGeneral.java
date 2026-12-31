package com.renaser.ai.ai_engine.informe.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * El informe general de una vacante: de 2 a 5 postulantes comparados.
 *
 * <p>Hay dos grupos de datos. <b>Lo que se guarda</b> ({@link Comparacion} y {@link Textos}) va sin
 * nombres: las personas son «Postulante A», «Postulante B»…, con la letra de su lugar en el grupo.
 * <b>Lo que se enseña</b> ({@link InformeGeneral}) es lo mismo con los nombres puestos, y lo leen
 * igual la página del panel y el PDF.
 *
 * <p>Nunca llevan el celular, la foto, la edad, el sexo ni el estado civil. La pretensión salarial
 * va solo en {@link PersonaVista#pretension}, para la página de quien ya puede verla: ni se guarda,
 * ni va a la IA, ni sale en el PDF.
 */
public final class DtosInformeGeneral {

    private DtosInformeGeneral() {
    }

    // ================================================================== lo que se guarda

    /**
     * Lo que se comparó en un momento, sin nombres.
     *
     * @param soloCv     el Perfil Integral de esta vacante es solo el CV: se llama «CV» en todas partes
     * @param calificados cuántos postulantes calificados tenía la vacante
     * @param etapas     las de la vacante que se comparan, en el orden de su recorrido, con el CV
     *                   delante
     * @param personas   en su orden: la primera es la A
     * @param criterios  de cada etapa, primero donde más se diferencian
     */
    public record Comparacion(boolean soloCv, int calificados, List<EtapaComparada> etapas,
                              List<Persona> personas, List<CriterioComparado> criterios,
                              List<PreguntaComun> preguntas) {
    }

    /** @param peso cuánto pesa en la ponderada, sobre 100; nulo si no pesa (el CV ya va en el Perfil) */
    public record EtapaComparada(String codigo, String nombre, BigDecimal peso) {
    }

    /**
     * @param lugar     su puesto real en la vacante, entre quienes continúan
     * @param ponderada la nota de las etapas a las que llegó; nula si la vacante no tiene pesos
     * @param faltan    los códigos de las etapas que cuentan y todavía no tienen nota
     * @param notas     la nota de cada etapa, sobre 100; la que falta no está
     */
    public record Persona(String letra, Long postulacionId, int lugar, BigDecimal ponderada, int hechas,
                          int total, List<String> faltan, Map<String, BigDecimal> notas,
                          ExperienciaComparada experiencia, List<PuntoComparado> fuertes,
                          List<PuntoComparado> fortalecer, List<PuntoComparado> criticos,
                          List<PuntoComparado> porVerificar, List<String> requisitos,
                          List<PuntoComparado> logros, String masFuerte, String masRiesgoso) {
    }

    /** Un dato que falta dice «Sin dato». */
    public record ExperienciaComparada(String total, String ultimoPuesto, String ultimoDetalle,
                                       String formacion) {
    }

    /**
     * @param detalle la pregunta para validarlo o la sugerencia; nulo si no hay
     * @param estado  «Declarada», «Sigue pendiente», «Demostrado»…; nulo si no aplica
     */
    public record PuntoComparado(String texto, String detalle, String estado) {
    }

    /**
     * Un criterio con la nota de cada persona.
     *
     * @param clave      lo identifica dentro de la comparación
     * @param version    cuál de las versiones es, si en el grupo se rindió más de una; nulo si no
     * @param diferencia puntos entre la nota más alta y la más baja, sobre 100
     * @param notas      por letra; quien no tiene esa nota no está
     */
    public record CriterioComparado(String etapa, String clave, String nombre, String version,
                                    int diferencia, Map<String, NotaDeCriterio> notas) {
    }

    /**
     * @param nota       cómo se escribe: «23»
     * @param sobre      «/ 25» cuando no es sobre 100; nulo si lo es
     * @param porcentaje lo mismo sobre 100, para comparar y para la barra
     * @param porque     la explicación con la que se calificó
     */
    public record NotaDeCriterio(String nota, String sobre, int porcentaje, boolean ajustada,
                                 String motivoAjuste, String porque) {
    }

    public record PreguntaComun(String clave, String etapa, String criterio, String enunciado,
                                Map<String, RespuestaComun> respuestas) {
    }

    /** @param demostro lo que demostró con esa respuesta; nulo si nadie lo escribió */
    public record RespuestaComun(String respuesta, String demostro) {
    }

    /**
     * Los textos del informe, sin nombres: lo que escribió la IA donde pasó la comprobación y la
     * frase hecha con los datos donde no.
     *
     * @param lineas      una por letra
     * @param porPersona  las preguntas de entrevista de cada letra
     * @param descartados cuántos textos de la IA no pasaron
     */
    public record Textos(String porQueVaPrimero, Map<String, String> lineas, List<Duelo> duelos,
                         List<Prioridad> prioridades, List<Pregunta> paraTodos,
                         Map<String, List<Pregunta>> porPersona, int descartados) {
    }

    /** @param va y {@code sigue}: las letras de un par seguido */
    public record Duelo(String va, String sigue, String porque, String mejorDelOtro, String cambiaria) {
    }

    public record Prioridad(String necesitas, String quien, String motivo) {
    }

    public record Pregunta(String pregunta, String aclara, String buenaRespuesta) {
    }

    // ================================================================== lo que se enseña

    /** Lo que decide si el botón de entrada sale y si se puede pulsar. */
    public record EntradaAlInforme(boolean puedeVerlo, int calificados) {
    }

    /** Lo que pide la página para generar: sin personas, las primeras de la vacante. */
    public record PedidoDeInforme(List<Long> personas) {
    }

    /**
     * La página entera.
     *
     * @param estado         SIN_GENERAR · ESCRIBIENDO · GENERADO · ERROR
     * @param motivo         qué pasó, cuando la última generación falló; nulo si no falló
     * @param cambios        qué cambió desde que se escribió; vacío si está al día
     * @param sonLosPrimeros si las personas son las primeras de la vacante y no una selección
     * @param primeros       los ids de las primeras de la vacante, hoy
     * @param paraGenerar    con quiénes se genera al pulsar el botón
     * @param vePretension   si quien mira puede ver la pretensión salarial
     * @param titular        hecho con los datos, no con la IA
     * @param avisos         lo que cambia la lectura: etapas sin nota de quien tiene menos que otro
     * @param personas       en su orden; las listas de notas de las demás partes van en este orden
     * @param textos         nulo mientras no se haya generado
     * @param candidatos     todos los calificados de la vacante, para cambiar a alguien
     */
    public record InformeGeneral(Long vacanteId, String vacante, String empresa, String estado,
                                 String motivo, Instant generadoEn, String generadoPor,
                                 List<String> cambios, boolean sonLosPrimeros, List<Long> primeros,
                                 List<Long> paraGenerar, int calificados, boolean vePretension,
                                 boolean soloCv, String titular, List<String> avisos,
                                 List<EtapaVista> etapas, List<PersonaVista> personas,
                                 List<CriterioVista> criterios, List<PreguntaVista> preguntas,
                                 TextosVista textos, List<CandidatoVista> candidatos) {
    }

    /**
     * @param corto cómo se nombra donde hay poco sitio: «Prueba»
     * @param peso  «pesa 40 %», «ya cuenta en Perfil Integral»…
     * @param pesa  si cuenta en la nota ponderada: son las que llevan barra en «Para decidir»
     */
    public record EtapaVista(String codigo, String nombre, String corto, String peso, boolean pesa) {
    }

    /**
     * @param ponderada    con un decimal: «86,1»; nula si la vacante no tiene pesos
     * @param etapasHechas «3 de 4 etapas»; nulo si las tiene todas
     * @param frente       cómo va respecto a quien va justo antes: «Casi empata con Ana, a 2 puntos»
     * @param parejos      si está casi empatada con quien va justo antes
     * @param notas        una por etapa del informe, en su orden; nula la que falta
     * @param sigue        si continúa en el proceso
     */
    public record PersonaVista(Long postulacionId, String nombre, String corto, int lugar,
                               String ponderada, BigDecimal ponderadaValor, String etapasHechas,
                               boolean completa, String frente, boolean parejos, List<Integer> notas,
                               String experiencia, String ultimoPuesto, String ultimoDetalle,
                               String formacion, String masFuerte, String masRiesgoso,
                               List<PuntoComparado> fuertes, List<PuntoComparado> fortalecer,
                               List<PuntoComparado> criticos, List<PuntoComparado> porVerificar,
                               List<String> requisitos, String pretension, boolean sigue) {
    }

    /**
     * @param notas   una por persona, en su orden; nula la que falta
     * @param sinNota por qué falta: «Aún sin nota», «Otra versión»…; nulo donde sí hay nota
     */
    public record CriterioVista(String etapa, String clave, String nombre, String version,
                                int diferencia, List<NotaDeCriterio> notas, List<String> sinNota) {
    }

    /**
     * @param deQue      dónde se respondió: «la prueba» o «la evaluación»
     * @param respuestas una por persona, en su orden; nula la de quien todavía no llegó
     */
    public record PreguntaVista(String clave, String deQue, String criterio, String enunciado,
                                List<RespuestaComun> respuestas) {
    }

    /** Los textos con los nombres puestos. Las listas por persona van en el orden de las personas. */
    public record TextosVista(String porQueVaPrimero, List<String> lineas, List<DueloVista> duelos,
                              List<PrioridadVista> prioridades, List<Pregunta> paraTodos,
                              List<List<Pregunta>> porPersona) {
    }

    /** @param ventaja «Casi empatados · 2,3 puntos», «8 puntos» o qué le falta al siguiente */
    public record DueloVista(Long va, Long sigue, String nombreVa, String nombreSigue, String ventaja,
                             String porque, String mejorDelOtro, String cambiaria) {
    }

    public record PrioridadVista(String necesitas, Long quien, String nombre, int lugar, String motivo) {
    }

    /** @param falta «Le falta la prueba»; nulo si tiene todas las etapas */
    public record CandidatoVista(Long postulacionId, String nombre, int lugar, String ponderada,
                                 String falta) {
    }
}
