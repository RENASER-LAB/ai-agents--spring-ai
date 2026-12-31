package com.renaser.ai.ai_engine.ai.service;

/**
 * La cola que hace que una postulación se califique sola.
 *
 * <p>Cuando el candidato entrega su evaluación, el código puntúa lo cerrado al momento y la
 * postulación queda en {@code PERFIL_CALIFICANDO}. Lo que falta —leer el currículum,
 * calificar lo abierto y armar el Perfil de Talento— tarda decenas de segundos y depende de
 * un servicio externo, así que no puede hacerse dentro de la petición del candidato. De eso
 * se encarga esto.
 *
 * <p><b>Tres corren a la vez y el cuarto espera a los tres.</b> Leer los datos del
 * currículum, puntuarlo y calificar las respuestas de la evaluación son tres cosas
 * independientes: leen fuentes distintas y escriben tablas distintas. El Perfil de Talento sí
 * necesita lo que dejaron los tres, y por eso va después. En fila costaba ocho minutos y
 * medio por candidato; a la vez cuesta lo que cueste el más lento.
 *
 * <p><b>Un paso que falla no para a los demás.</b> Antes sí: un currículum escaneado del que
 * no sale texto cortaba la fila y dejaba al candidato en {@code PERFIL_CALIFICANDO} para
 * siempre, con su examen de cincuenta preguntas ya calificado y sin nadie que lo resumiera.
 * Ahora el retrato se arma igual, con lo que sí se pudo leer, y queda escrito en el registro
 * qué faltaba. Lo único que no se hace es armarlo cuando no salió bien ni un solo paso: sobre
 * la nada no hay retrato que armar.
 *
 * <p><b>Si la IA falla se reintenta y nunca se inventa una nota</b> (Regla 3 del doc 03). Un
 * paso que se agota en reintentos no deja nota ninguna, y lo que dependiera solo de él se
 * queda sin llenar.
 */
public interface ColaCalificacionIa {

    /**
     * Arranca la calificación de una postulación que acaba de entregar su evaluación.
     *
     * <p>Es idempotente: llamarla dos veces no duplica trabajos ni recalifica lo ya hecho.
     *
     * <p><b>No se encola todo siempre.</b> Si el currículum ya se leyó en una criba, esa
     * parte no se repite: se encola solo lo que de verdad falta, que en ese caso es el
     * evaluador. Y si no falta nada pero el retrato se quedó sin hacer, se pide el retrato:
     * antes esos candidatos se calificaban para siempre, porque el primer paso ya estaba
     * hecho y no se encolaba nada.
     *
     * @return true si quedó algo en la cola; false si no había nada pendiente que hacer o si
     *         ya hay un trabajo vivo. Quien lo llame no debe decir «encolado» sin mirarlo.
     */
    boolean encolarPerfilIntegral(Long postulacionId);

    /**
     * Vuelve a calificar las respuestas AUNQUE ya estén calificadas.
     *
     * <p>Es la herramienta de calibración: cuando cambia una señal de 0 o un peso, las
     * calificaciones viejas son las del instrumento viejo, y {@code encolarPerfilIntegral}
     * las vería TERMINADAS y no haría nada. Esto crea el trabajo del evaluador igual; al
     * terminar, la barrera rehace el Perfil de Talento como siempre.
     *
     * @return true si quedó en la cola; false si hay uno vivo ahora mismo (no se paga dos
     *         veces) o la calificación está apagada.
     */
    boolean reencolarEvaluador(Long postulacionId);

    /**
     * Encola al REDACTOR: generar el borrador del cuestionario técnico de una vacante.
     *
     * <p>El único trabajo de la cola que no cuelga de una postulación: su referencia es la
     * vacante. Regenerar es legítimo (cada clic del dueño es un trabajo nuevo), pero uno
     * VIVO frena al siguiente para que dos clics seguidos no paguen dos llamadas.
     *
     * @return true si quedó en la cola (o EN_ESPERA por tope); false si hay uno vivo o la
     *         calificación con IA está apagada.
     */
    boolean encolarRedactor(Long organizacionId, Long vacanteId);

    /**
     * Cómo va la generación del cuestionario de una vacante, contada para el panel:
     * SIN_PEDIR · EN_CURSO (incluye EN_ESPERA por tope: va a salir) · FALLIDA · LISTA.
     */
    String comoVaElRedactor(Long vacanteId);

    /**
     * Arranca la criba: leer el currículum y armar el Perfil de Talento con solo eso.
     *
     * <p>Es el mismo recorrido que el de arriba, pero para quien todavía no ha respondido
     * nada. Sirve para ordenar una tanda de currículums recién llegados y ver a quién vale
     * la pena invitar a la evaluación, que es la primera decisión real de una convocatoria.
     *
     * <p><b>El evaluador se salta solo</b>: sin respuestas no tiene qué puntuar. Y la nota
     * del Perfil Integral sale entonces del currículum a solas, porque el reparto entre
     * componentes reparte solo lo que existe.
     *
     * <p>Igual de idempotente: pedirla dos veces no duplica trabajos. Y si más tarde el
     * candidato entrega su evaluación, {@link #encolarPerfilIntegral} recalifica con todo.
     *
     * @return true si quedó algo en la cola
     */
    boolean encolarCribaCv(Long postulacionId);

    /**
     * La pasada que califica de verdad: cuidadosa, sobre quien haga falta.
     *
     * <p>Puntúa con el modelo que razona y arma el Perfil de Talento. En la misma corrida
     * saca los datos del candidato, así que no hace falta pedirlos antes.
     *
     * <p><b>Hubo una pasada barata, y se retiró en la V53.</b> Contestaba sin razonar y
     * dejaba notas provisionales para ordenar la tanda antes de gastar en la buena. Nadie
     * las miraba, y obligaba a lanzar dos botones para llegar a la única nota que se usa.
     * De ella queda el modo {@code RAPIDA} en los trabajos ya escritos: {@link #pasadaDe}
     * lo sigue devolviendo, y una nota suya <b>no</b> cuenta como definitiva.
     *
     * @return true si quedó algo en la cola
     */
    boolean encolarCribaFina(Long postulacionId);

    /**
     * Pide que la IA califique la prueba del puesto que el candidato ya entregó.
     *
     * <p><b>No se encadena a nada.</b> Corre sola, y no entra ni sale de la fila del Perfil
     * Integral: lo que califica es otra etapa, con otra rúbrica y otra escala. Por eso
     * tampoco cuenta para {@link #comoVa}, que sigue hablando solo del retrato del candidato.
     *
     * <p><b>Se pide, no se dispara sola al entregar.</b> Es la misma decisión que ya se tomó
     * con la criba de currículums: cada llamada al modelo cuesta dinero, y quién y cuándo se
     * califica es de quien lleva la vacante. Entregar la prueba deja la postulación en
     * «calificando», y desde ahí una persona puede pedir esto o calificarla a mano.
     *
     * @return true si quedó algo en la cola; false si ya está calificada o hay un trabajo vivo
     */
    /**
     * Pide SOLO la lectura de datos del currículum (agente DATOS_CV), sin calificar nada.
     *
     * <p>Existe para el perfil del candidato: al postular se lee el currículum para
     * proponerle sus datos, y calificar sigue siendo una decisión aparte (y de pago) que
     * toma el panel. Idempotente como los demás: si esa postulación ya tiene su ficha
     * leída, no se paga otra lectura.
     */
    boolean encolarDatosCv(Long postulacionId);

    /**
     * Leer el currículum que el candidato subió a <b>su perfil</b>, sin postulación de por
     * medio.
     *
     * <p>Mismo agente y misma instrucción que {@link #encolarDatosCv}: es el mismo trabajo
     * sobre el mismo tipo de documento. La organización se pasa a mano porque no hay vacante
     * de la que deducirla.
     *
     * @param lecturaId la fila de {@code lectura_cv_perfil} que se va a atender
     */
    boolean encolarDatosCvDelPerfil(Long organizacionId, Long lecturaId);

    boolean encolarPruebaPuesto(Long postulacionId);

    /**
     * Calificar el cuestionario técnico que acaba de entregar el candidato.
     *
     * <p>⚠️ <b>Va por su propio carril y no por el del evaluador del banco</b>, aunque los dos
     * cuenten los mismos cuatro criterios. Reutilizar aquel código rompía tres cosas a la vez,
     * todas en silencio: la cola deduplica por el último trabajo de cada agente —el del perfil
     * integral no volvería a correr—, la barrera que espera a los demás para armar el retrato
     * contaría mal, y el atajo que se salta la calificación cuando no hay evaluación entregada
     * se tragaría este trabajo en las vacantes con la evaluación del banco apagada.
     */
    boolean encolarCuestionarioTecnico(Long postulacionId);

    /**
     * Pide las preguntas de la conversación final de la simulación.
     *
     * <p>No califica nada: prepara el guion de los quince minutos finales de la sesión. Se
     * puede pedir varias veces —después de ajustar una nota, por ejemplo— y las preguntas
     * que ya se hicieron y se contestaron se quedan como estaban.
     *
     * @return true si quedó algo en la cola
     */
    boolean encolarPreguntasSimulacion(Long postulacionId);

    /**
     * Ejecuta un trabajo concreto. Lo llama el listener de la cola, y también el sondeo.
     *
     * <p>No lanza excepción: el resultado —bien, a reintentar o fallido— queda escrito en
     * {@code trabajo_ia} y en {@code ejecucion_ia}.
     */
    void ejecutar(Long trabajoIaId);

    /**
     * Vuelve a empujar lo que se quedó atascado: mensajes que se perdieron y trabajos que
     * alguien tomó y no terminó porque el proceso murió a mitad.
     */
    void reintentarAtascados();

    /**
     * En qué punto va la calificación de una postulación, según sus trabajos.
     *
     * <p>Existe para que quien pregunte no tenga que mirar {@code trabajo_ia} por su cuenta:
     * la cola es la única que sabe cuántos agentes van en fila y cuál toca ahora.
     *
     * <p><b>El estado de la postulación no sirve como señal.</b> Solo pasa a
     * {@code PERFIL_CALIFICANDO} cuando el candidato entrega su evaluación, así que una
     * calificación pedida desde el panel corre sin que ese estado cambie: preguntarle a la
     * postulación diría «no hay nada» mientras los tres agentes están trabajando.
     *
     * <p><b>Se mira solo la última pasada.</b> Una postulación puede tener una pasada rápida
     * terminada y una fina fallida; mirarlas juntas diría «terminada» y presentaría como
     * definitivas unas notas que son provisionales. Lo que vale es cómo fue el último intento.
     *
     * @return {@code EN_CURSO} si queda algún trabajo vivo, {@code FALLIDA} si la última
     *         pasada se agotó en reintentos, {@code TERMINADA} si llegó al final, o
     *         {@code SIN_EMPEZAR} si nadie ha pedido nada todavía.
     */
    String comoVa(Long postulacionId);

    /**
     * Con qué pasada está calificado ahora mismo: {@code FINA}, {@code RAPIDA} o vacío.
     *
     * <p>Lo pide la pantalla para no enseñar como definitivo lo que todavía es provisional.
     * Una nota de la pasada rápida y una de la fina se ven igual —un número— y no valen lo
     * mismo, así que hay que poder distinguirlas.
     */
    String pasadaDe(Long postulacionId);

    /**
     * Lo mismo que {@link #comoVa} y {@link #pasadaDe}, pero de una tanda entera y en una
     * sola consulta.
     *
     * <p><b>Existe por una razón de peso, no por elegancia.</b> El ranking pinta una fila
     * por candidato y preguntaba dos veces por cada uno; con cien postulantes eran
     * doscientas consultas solo para dos columnas, en la pantalla que existe justamente
     * para mirar la tanda completa.
     *
     * @return una entrada por postulación pedida, siempre; nunca falta ninguna
     */
    java.util.Map<Long, Estado> estadoDe(java.util.List<Long> postulacionIds);

    /**
     * En qué punto va <b>solo la lectura del currículum</b> (agente {@code DATOS_CV}) de una
     * postulación.
     *
     * <p>Existe porque {@link #comoVa} contesta otra pregunta: cómo va el RETRATO, mirando
     * los cuatro agentes juntos. Servía para el ranking y no sirve para esto — un evaluador
     * que falla dejaba «FALLIDA» aunque el currículum se hubiera leído perfectamente, y un
     * retrato terminado sin ficha nunca se distinguía de uno en marcha. El perfil del
     * candidato le enseña al dueño en qué punto está SU archivo, y ahí esas dos respuestas
     * no son intercambiables.
     *
     * @return SIN_EMPEZAR (nadie la ha pedido), EN_CURSO, TERMINADA o FALLIDA
     */
    String comoVaLaLectura(Long postulacionId);

    /**
     * En qué punto va la calificación de un candidato.
     *
     * @param comoVa SIN_EMPEZAR, EN_CURSO, TERMINADA o FALLIDA
     * @param pasada FINA, RAPIDA o vacío si todavía no hay retrato
     */
    record Estado(String comoVa, String pasada) {
    }

    // ==================== Las preguntas propias de la vacante (V66) ====================

    /**
     * Por qué no se puede gastar IA ahora mismo en esta organización, o nulo si se puede.
     *
     * <p>Lo pregunta quien va a cambiar la guía de calificación ANTES de guardar: con la IA
     * apagada, la empresa suspendida o su tope del mes agotado no se guarda nada, porque
     * guardarlo sin recalificar dejaría candidatos medidos con dos guías. También quien
     * reintenta una recalificación o pide recomendaciones: el texto no nombra la tarea, así
     * que sirve para las tres y quien llama añade lo que no se hizo.
     */
    String porQueNoSePuedeUsarLaIa(Long organizacionId);

    /**
     * Vuelve a calificar SOLO las abiertas de una postulación, con la guía nueva.
     *
     * <p>Va por su propio carril (modo {@code RECALIFICA}): no arma el retrato al terminar,
     * no mueve a nadie de etapa y no cuenta para {@link #comoVa}. Lo terminado no exime; uno
     * vivo sí frena al siguiente.
     *
     * @return true si quedó en la cola (o en espera por el tope)
     */
    boolean recalificar(Long postulacionId);

    /**
     * Cómo va la última recalificación de cada postulación. Falta la entrada de quien no
     * tiene ninguna.
     */
    java.util.Map<Long, Seguimiento> recalificacionDe(java.util.List<Long> postulacionIds);

    /**
     * Rehace la calificación del CV y el retrato de una postulación (spec
     * la-ia-sabe-que-dia-es-hoy): quien se calificó sin la fecha de hoy o sin ver sus años de
     * experiencia.
     *
     * <p>Mismo carril que {@link #recalificar} (modo {@code RECALIFICA}): los agentes del CV
     * —datos, evidencia y, si la vacante busca algo, «Qué buscar en el CV»— vuelven a correr
     * aunque ya hayan terminado, y al acabar se rehace el retrato <b>sin mover a nadie de etapa</b>
     * ni avisar al pase automático. La evaluación no se rehace: el retrato lee sus notas guardadas.
     * Lo ajustado a mano no se pisa, como siempre.
     *
     * <p>Si la evidencia del CV se agota en reintentos, el retrato no se rehace: la persona
     * conserva su calificación anterior y {@link #recalificacionDelCvDe} la da por detenida.
     *
     * @param tambienLaBusqueda si la vacante tiene líneas de «Qué buscar en el CV» (V80)
     * @return true si quedó en la cola (o en espera por el tope); false si ya hay un trabajo vivo
     *         del retrato de esa persona —confirmar dos veces no paga dos veces— o la IA está
     *         apagada
     */
    boolean recalificarElCv(Long postulacionId, boolean tambienLaBusqueda);

    /**
     * Cómo va la última recalificación del CV de cada postulación: EN_CURSO (en la cola o
     * esperando cupo), DETENIDA (con el porqué: conserva su calificación anterior y se puede
     * reintentar) o TERMINADA. Falta la entrada de quien no tuvo ninguna.
     */
    java.util.Map<Long, Seguimiento> recalificacionDelCvDe(java.util.List<Long> postulacionIds);

    /**
     * Cuáles de estas ejecuciones de la IA ya se hicieron con la fecha de hoy en el mensaje (y,
     * con ella, con el anonimizador que deja ver los años de experiencia). Quien está al día no
     * es un afectado de la spec la-ia-sabe-que-dia-es-hoy aunque un texto suyo hable de una fecha
     * futura: con la fecha correcta, eso ya es juicio de la IA.
     */
    java.util.Set<Long> conLaFechaDeHoy(java.util.Collection<Long> ejecucionIaIds);

    /**
     * Encola al RECOMENDADOR: proponer criterios y preguntas para una vacante. Como el
     * REDACTOR, cuelga de la vacante y uno vivo frena al siguiente.
     *
     * @return true si quedó en la cola (o en espera por el tope)
     */
    boolean encolarRecomendador(Long organizacionId, Long vacanteId);

    /** Cómo va la última recomendación pedida para una vacante. */
    Seguimiento comoVaElRecomendador(Long vacanteId);

    // ==================== «Qué buscar en el CV» (V80) ====================

    /**
     * Vuelve a buscar en el CV de una persona las líneas vigentes de «Qué buscar en el CV».
     *
     * <p>Va por su propio carril (modo {@code REBUSCA}): no pasa por la barrera del Perfil
     * Integral, no mueve a nadie de etapa y no cuenta para {@link #comoVa}. Al llegar, el
     * resultado recalcula la nota del CV, la del Perfil Integral y el grupo sin publicar eventos.
     * Lo usan el cambio de las líneas (para todos) y «Volver a buscar» (para una persona). Lo
     * terminado no exime; uno vivo, en cualquier modo, sí: ya leerá las líneas vigentes.
     *
     * @return true si quedó en la cola (o en espera por el tope); false si ya hay una viva o la
     *         IA está apagada
     */
    boolean buscarDeNuevoEnElCv(Long postulacionId);

    /**
     * En qué punto va el último trabajo de «Qué buscar en el CV» de cada persona: {@code BUSCANDO}
     * (pendiente o corriendo), {@code EN_ESPERA} (la empresa sin cupo de IA o suspendida: para la
     * pantalla sigue «Pendiente»), {@code FALLIDA} o {@code TERMINADA}. Falta la entrada de quien
     * no tiene ninguno. Lo que se encontró no vive aquí: lo guarda la selección.
     */
    java.util.Map<Long, String> comoVaLaBusqueda(java.util.List<Long> postulacionIds);

    // ==================== La prueba técnica escrita en el editor (V67) ====================

    /**
     * Vuelve a calificar SOLO los criterios de IA de la prueba de una postulación, con la
     * guía nueva. Mismo carril que {@link #recalificar} pero con el agente de la prueba: no
     * mueve a nadie de etapa. Lo terminado no exime; uno vivo sí frena al siguiente.
     */
    boolean recalificarPrueba(Long postulacionId);

    /** Cómo va la última recalificación de la prueba de cada postulación. */
    java.util.Map<Long, Seguimiento> recalificacionDePrueba(java.util.List<Long> postulacionIds);

    /**
     * Cómo va la última calificación de la prueba (la primera o una recalificación) de cada
     * postulación: para decir por qué un criterio de IA sigue pendiente.
     */
    java.util.Map<Long, Seguimiento> calificacionDePrueba(java.util.List<Long> postulacionIds);

    /**
     * Encola al RECOMENDADOR para la prueba técnica de una vacante. Va por su propio carril
     * (otra referencia): una recomendación del Perfil Integral en curso no la frena ni la
     * mezcla, y al revés.
     */
    boolean encolarRecomendadorDePrueba(Long organizacionId, Long vacanteId);

    /** Cómo va la última recomendación pedida para la prueba técnica de una vacante. */
    Seguimiento comoVaElRecomendadorDePrueba(Long vacanteId);

    /**
     * El estado de un trabajo contado para el panel.
     *
     * @param estado SIN_PEDIR · EN_CURSO · DETENIDA (en espera por el tope o fallida: no
     *               avanza sola) · TERMINADA
     * @param motivo por qué se detuvo, con el texto que ya da el backend; nulo si no aplica
     */
    record Seguimiento(String estado, String motivo) {
    }

    // ==================== El redactor del informe (V84) ====================

    /** El agente que escribe los textos del informe de una etapa. No califica. */
    String AGENTE_REDACTOR_INFORME = "REDACTOR_INFORME";

    /**
     * Encola al redactor del informe para una etapa (CV, EVALUACION o PRUEBA) de una postulación.
     *
     * <p>No cambia ninguna nota ni mueve a nadie: lee lo guardado de esa etapa y escribe sus
     * textos. Uno vivo para la misma etapa frena al siguiente, para no pagar dos veces.
     *
     * @return true si quedó en la cola (o EN_ESPERA por tope); false si hay uno vivo o la IA
     *         está apagada
     */
    boolean encolarRedactorInforme(Long postulacionId, String etapa);

    /** Si hay un redactor del informe vivo (pendiente, en curso o esperando) para esa etapa. */
    boolean redactorDelInformeVivo(Long postulacionId, String etapa);

    // ==================== El seguimiento de pendientes (V94) ====================

    /**
     * El agente que revisa si lo que el candidato respondió en una etapa aclara las dudas del CV
     * (y, en la prueba, lo que dejó la evaluación). No califica.
     */
    String AGENTE_SEGUIMIENTO_PENDIENTES = "SEGUIMIENTO_PENDIENTES";

    /**
     * Encola el seguimiento de pendientes de una etapa (EVALUACION o PRUEBA) de una postulación.
     *
     * <p>No cambia ninguna nota ni mueve a nadie. Al terminar —bien o agotando sus reintentos— pide
     * al redactor del informe de esa etapa, que así escribe una sola vez y ya con los estados. Uno
     * vivo para la misma etapa frena al siguiente.
     *
     * @return true si quedó en la cola (o EN_ESPERA por tope); false si hay uno vivo o la IA está
     *         apagada
     */
    boolean encolarSeguimientoPendientes(Long postulacionId, String etapa);

    /** Si hay un seguimiento de pendientes vivo (pendiente, en curso o esperando) para esa etapa. */
    boolean seguimientoPendientesVivo(Long postulacionId, String etapa);

    // ==================== El informe general de la vacante (V101) ====================

    /** El agente que explica las diferencias entre los postulantes comparados. No califica. */
    String AGENTE_INFORME_GENERAL = "INFORME_GENERAL";

    /**
     * Encola la escritura de un informe general ya abierto. No cambia ninguna nota ni mueve a nadie.
     *
     * <p>El trabajo cuelga de su fila de {@code informe_general}, no de una postulación: es una sola
     * llamada para todo el grupo.
     *
     * @return true si quedó en la cola (o EN_ESPERA por tope); false si ya había uno vivo o la IA
     *         está apagada
     */
    boolean encolarInformeGeneral(Long organizacionId, Long informeGeneralId);

    /** Cómo va la escritura de un informe general. */
    Seguimiento comoVaElInformeGeneral(Long informeGeneralId);
}
