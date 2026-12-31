package com.renaser.ai.ai_engine.ai.service.impl;

import com.renaser.ai.ai_engine.ai.messaging.TrabajoIaPublisher;
import com.renaser.ai.ai_engine.ai.model.TrabajoIa;
import com.renaser.ai.ai_engine.ai.repository.TrabajoIaRepository;
import com.renaser.ai.ai_engine.ai.service.AgenteSeleccion;
import com.renaser.ai.ai_engine.ai.service.ColaCalificacionIa;
import com.renaser.ai.ai_engine.informe.service.SeguimientoTrasCalificar;
import com.renaser.ai.ai_engine.organizacion.repository.OrganizacionRepository;
import com.renaser.ai.ai_engine.perfilintegral.service.PuenteCalificacionIa;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Ver {@link ColaCalificacionIa}. */
@Service
@Slf4j
public class ColaCalificacionIaImpl implements ColaCalificacionIa {

    /**
     * Los tres que arman el retrato y <b>no dependen unos de otros</b>, así que van a la vez.
     *
     * <p>Se comprobó mirando qué lee y qué escribe cada uno: la ficha de datos y las notas
     * del currículum salen las dos del mismo texto recortado y se guardan en tablas
     * distintas —{@code dato_cv} y {@code nota_criterio}—, y el evaluador ni siquiera abre el
     * currículum: lee las respuestas de la evaluación y escribe {@code nota_respuesta}.
     * Ninguno de los tres mira lo que dejó otro.
     *
     * <p>En fila cada uno esperaba a que el anterior terminara de hablar con el proveedor, y
     * calificar a un candidato costaba ocho minutos y medio. A la vez cuesta lo que cueste el
     * más lento.
     *
     * <p>Es una lista y no un campo en la base porque es una decisión de diseño, no de
     * configuración: quién depende de quién no lo cambia nadie desde un panel.
     *
     * <p><b>La búsqueda de «Qué buscar en el CV» (V80) va con ellos</b>: lee el mismo texto y
     * escribe sus propias tablas, y el retrato la espera para que el pase automático decida con
     * la nota del CV completa. En una vacante sin líneas se salta sola.
     */
    private static final List<String> A_LA_VEZ = List.of(
            AgenteDatosCv.CODIGO_AGENTE, AgenteEvidenciaCv.CODIGO_AGENTE,
            AgenteEvaluador.CODIGO_AGENTE, AgenteBusquedaCv.CODIGO_AGENTE);

    /**
     * Los que van a la vez en la primera pasada. No entra el evaluador, porque en una criba
     * nadie ha respondido todavía.
     */
    private static final List<String> A_LA_VEZ_RAPIDA = List.of(
            AgenteDatosCv.CODIGO_AGENTE, AgenteEvidenciaCv.CODIGO_AGENTE);

    /**
     * El que cierra la etapa, y por eso el que dice si la calificación llegó al final.
     *
     * <p>Es el único que sí depende de los demás: arma el Perfil de Talento con lo que ellos
     * dejaron. Es el mismo en las dos pasadas y tiene que seguir siéndolo, porque además es
     * quien mueve la postulación a {@code PERFIL_POR_CONFIRMAR} <b>si al terminar sigue en el
     * Perfil Integral</b>: a quien ya avanzaron desde el panel mientras esto calificaba no se
     * le mueve, y el trabajo se da por terminado igual — la tanda se mide por las filas de
     * {@code trabajo_ia}, nunca por el estado de la postulación.
     */
    private static final String ULTIMO = AgentePotencialRiesgo.CODIGO_AGENTE;

    /**
     * Los cuatro del retrato: los que van a la vez más el que cierra.
     *
     * <p>Sirve para una sola cosa —saber qué trabajos hablan del retrato y cuáles son de otra
     * etapa— y por eso incluye al evaluador aunque la pasada rápida no lo use.
     */
    private static final List<String> DEL_RETRATO = List.of(
            AgenteDatosCv.CODIGO_AGENTE, AgenteEvidenciaCv.CODIGO_AGENTE,
            AgenteEvaluador.CODIGO_AGENTE, AgentePotencialRiesgo.CODIGO_AGENTE,
            AgenteBusquedaCv.CODIGO_AGENTE);

    /**
     * Los del CV que rehace la recalificación del CV (spec la-ia-sabe-que-dia-es-hoy), en el
     * carril RECALIFICA. Son los que leen el texto del currículum; el evaluador no lo abre, y su
     * carril RECALIFICA (el de las preguntas propias) no arma retrato.
     */
    private static final List<String> DEL_CV = List.of(
            AgenteEvidenciaCv.CODIGO_AGENTE, AgenteDatosCv.CODIGO_AGENTE, AgenteBusquedaCv.CODIGO_AGENTE);

    public static final String RAPIDA = "RAPIDA";
    public static final String FINA = "FINA";
    /**
     * La recalificación de las preguntas propias (V66): solo el evaluador, con la guía
     * nueva. Es un carril aparte a propósito: no entra en la barrera del retrato (que al
     * terminar movería a la persona de etapa) ni en el «cómo va» del retrato.
     */
    public static final String RECALIFICA = "RECALIFICA";
    /**
     * La rebúsqueda de «Qué buscar en el CV» (V80): solo la búsqueda, con las líneas vigentes.
     * Como la recalificación, va por su carril: no entra en la barrera del retrato ni en su «cómo
     * va», y al llegar recalcula sin mover a nadie.
     */
    public static final String REBUSCA = "REBUSCA";

    /** Qué hacer con un paso concreto cuando se mira la tanda. */
    private enum Situacion {
        /** Nunca se hizo, falló, o quedó viejo: hay que ponerlo en la cola. */
        HAY_QUE_ENCOLARLO,
        /** Está pendiente o corriendo. Ni se toca ni se da por terminado. */
        ESTA_VIVO,
        /** Ya está al día, o no tenía nada que hacer y se salta. */
        NO_HACE_FALTA
    }

    private final TrabajoIaRepository trabajos;
    private final RegistroTrabajosIa registro;
    private final TrabajoIaPublisher publicador;
    private final PuenteCalificacionIa puente;
    /** Para poder cerrar la lectura del currículum del perfil cuando el agente se agota. */
    private final com.renaser.ai.ai_engine.perfil.service.PuenteLecturaCvPerfil puenteDelPerfil;
    private final TopeMensualIa tope;
    private final OrganizacionRepository organizaciones;
    private final Map<String, AgenteSeleccion> agentes;
    /**
     * El informe, para saber si al terminar una etapa hay dudas que seguir antes del redactor
     * (V94). Llega perezoso: el informe pregunta a la cola cómo va cada calificación, y sin
     * {@code @Lazy} sería un ciclo que Spring no deja arrancar.
     */
    private final SeguimientoTrasCalificar seguimiento;
    private final boolean habilitada;
    private final int maxIntentos;
    private final Duration limiteColgado;

    public ColaCalificacionIaImpl(TrabajoIaRepository trabajos,
                                  RegistroTrabajosIa registro,
                                  TrabajoIaPublisher publicador,
                                  PuenteCalificacionIa puente,
                                  com.renaser.ai.ai_engine.perfil.service.PuenteLecturaCvPerfil puenteDelPerfil,
                                  TopeMensualIa tope,
                                  OrganizacionRepository organizaciones,
                                  List<AgenteSeleccion> agentes,
                                  @Lazy SeguimientoTrasCalificar seguimiento,
                                  @Value("${renaser.ai.calificacion.habilitada:true}") boolean habilitada,
                                  @Value("${renaser.ai.calificacion.max-intentos:3}") int maxIntentos,
                                  @Value("${renaser.ai.calificacion.minutos-colgado:15}") int minutosColgado) {
        this.trabajos = trabajos;
        this.registro = registro;
        this.publicador = publicador;
        this.puente = puente;
        this.puenteDelPerfil = puenteDelPerfil;
        this.tope = tope;
        this.organizaciones = organizaciones;
        this.agentes = agentes.stream()
                .collect(Collectors.toMap(AgenteSeleccion::codigo, Function.identity()));
        this.seguimiento = seguimiento;
        this.habilitada = habilitada;
        this.maxIntentos = maxIntentos;
        this.limiteColgado = Duration.ofMinutes(minutosColgado);
    }

    @Override
    public boolean encolarPerfilIntegral(Long postulacionId) {
        if (!habilitada) {
            log.warn("La calificación con IA está apagada por configuración: la postulación {} "
                    + "se queda en PERFIL_CALIFICANDO", postulacionId);
            return false;
        }
        return encolarElRetrato(postulacionId, FINA);
    }

    @Override
    public boolean encolarCribaCv(Long postulacionId) {
        // Arranca por el mismo sitio: la diferencia no la decide quien llama, la decide el
        // candidato. Si no hay evaluación entregada, el evaluador se salta solo.
        return encolarPerfilIntegral(postulacionId);
    }

    @Override
    public boolean reencolarEvaluador(Long postulacionId) {
        if (apagada(postulacionId)) {
            return false;
        }
        // La única diferencia con el camino normal: TERMINADO no exime. Un trabajo vivo sí
        // —crearle un gemelo sería pagar dos veces—, pero uno terminado se rehace, que es
        // exactamente lo que significa recalibrar. La barrera rehará el retrato al acabar.
        if (situacionDe(postulacionId, AgenteEvaluador.CODIGO_AGENTE, FINA, null)
                == Situacion.ESTA_VIVO) {
            return false;
        }
        return crearYAvisar(postulacionId, AgenteEvaluador.CODIGO_AGENTE, FINA, null);
    }

    @Override
    public boolean encolarCribaFina(Long postulacionId) {
        if (apagada(postulacionId)) {
            return false;
        }
        return encolarElRetrato(postulacionId, FINA);
    }

    @Override
    public boolean encolarPruebaPuesto(Long postulacionId) {
        if (apagada(postulacionId)) {
            return false;
        }
        return encolarSuelto(postulacionId, AgentePruebaPuesto.CODIGO_AGENTE);
    }

    @Override
    public boolean encolarCuestionarioTecnico(Long postulacionId) {
        if (apagada(postulacionId)) {
            return false;
        }
        return encolarSuelto(postulacionId, AgenteCuestionarioTecnico.CODIGO_AGENTE);
    }

    @Override
    public boolean encolarPreguntasSimulacion(Long postulacionId) {
        if (apagada(postulacionId)) {
            return false;
        }
        return encolarSuelto(postulacionId, AgenteSimulacion.CODIGO_AGENTE);
    }

    @Override
    public boolean encolarRedactor(Long organizacionId, Long vacanteId) {
        if (!habilitada) {
            log.warn("La calificación con IA está apagada por configuración: la generación "
                    + "del cuestionario de la vacante {} no se encola", vacanteId);
            return false;
        }
        Optional<TrabajoIa> creado;
        try {
            creado = registro.crearParaVacante(
                    organizacionId, AgenteRedactor.CODIGO_AGENTE, vacanteId, FINA);
        } catch (org.springframework.dao.DataIntegrityViolationException e) {
            // El doble clic de verdad: dos peticiones pasaron el chequeo a la vez y el
            // índice único frenó a esta. Para el panel es lo mismo que «ya hay uno vivo».
            log.info("Generación duplicada de la vacante {} frenada por el índice: ya hay "
                    + "un trabajo vivo", vacanteId);
            return false;
        }
        if (creado.isEmpty()) {
            return false;
        }
        frenarOPublicar(creado.get(), organizacionId);
        return true;
    }

    @Override
    public String comoVaElRedactor(Long vacanteId) {
        return trabajos.findFirstByReferenciaTablaAndReferenciaIdAndAgenteCodigoOrderByIdDesc(
                        "vacante", vacanteId, AgenteRedactor.CODIGO_AGENTE)
                .map(t -> switch (t.getEstado()) {
                    case "PENDIENTE", "EN_CURSO", "EN_ESPERA" -> "EN_CURSO";
                    case "FALLIDO" -> "FALLIDA";
                    default -> "LISTA";
                })
                .orElse("SIN_PEDIR");
    }

    // ==================== Las preguntas propias de la vacante (V66) ====================

    @Override
    public String porQueNoSePuedeUsarLaIa(Long organizacionId) {
        if (!habilitada) {
            return "La IA está apagada en este sistema: ahora no se puede usar.";
        }
        if (suspendida(organizacionId)) {
            return "La empresa está suspendida: la IA no se usa mientras tanto.";
        }
        if (tope.sinCupo(organizacionId)) {
            return "La IA no tiene saldo: la empresa llegó a su tope mensual de IA.";
        }
        return null;
    }

    @Override
    public boolean recalificar(Long postulacionId) {
        if (apagada(postulacionId)) {
            return false;
        }
        Long organizacionId = puente.organizacionDe(postulacionId);
        Optional<TrabajoIa> creado = registro.crearSiNoHayUnoVivo(organizacionId, postulacionId,
                AgenteEvaluador.CODIGO_AGENTE, RECALIFICA);
        if (creado.isEmpty()) {
            return false;
        }
        frenarOPublicar(creado.get(), organizacionId);
        return true;
    }

    @Override
    public Map<Long, Seguimiento> recalificacionDe(List<Long> postulacionIds) {
        if (postulacionIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, TrabajoIa> ultimaDeCada = new HashMap<>();
        for (TrabajoIa t : trabajos.findByPostulacionIdInOrderByIdAsc(postulacionIds)) {
            if (AgenteEvaluador.CODIGO_AGENTE.equals(t.getAgenteCodigo())
                    && RECALIFICA.equals(t.getModo())) {
                ultimaDeCada.put(t.getPostulacionId(), t);   // en orden: queda la última
            }
        }
        Map<Long, Seguimiento> salida = new HashMap<>();
        ultimaDeCada.forEach((id, t) -> salida.put(id, seguimientoDe(t)));
        return salida;
    }

    // ==================== La recalificación del CV (la-ia-sabe-que-dia-es-hoy) ====================

    @Override
    public boolean recalificarElCv(Long postulacionId, boolean tambienLaBusqueda) {
        if (apagada(postulacionId)) {
            return false;
        }
        // Uno vivo de la tanda del retrato —en cualquier carril— ya va a dejar sus notas, y dos a
        // la vez pagarían dos veces por la misma persona. Es lo que hace que confirmar dos veces
        // no encole dos veces: se usa el trabajo vivo de siempre.
        boolean hayUnoVivo = trabajos.findByPostulacionIdOrderByIdAsc(postulacionId).stream()
                .anyMatch(t -> DEL_RETRATO.contains(t.getAgenteCodigo()) && esVivo(t.getEstado()));
        if (hayUnoVivo) {
            return false;
        }
        Long organizacionId = puente.organizacionDe(postulacionId);
        boolean alguno = false;
        for (String agente : DEL_CV) {
            if (AgenteBusquedaCv.CODIGO_AGENTE.equals(agente) && !tambienLaBusqueda) {
                continue;
            }
            Optional<TrabajoIa> creado = registro.crearSiNoHayUnoVivo(organizacionId, postulacionId,
                    agente, RECALIFICA);
            if (creado.isPresent()) {
                frenarOPublicar(creado.get(), organizacionId);
                alguno = true;
            }
        }
        return alguno;
    }

    @Override
    public Map<Long, Seguimiento> recalificacionDelCvDe(List<Long> postulacionIds) {
        if (postulacionIds == null || postulacionIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, List<TrabajoIa>> porPostulacion = trabajos.findByPostulacionIdInOrderByIdAsc(postulacionIds)
                .stream()
                .filter(t -> RECALIFICA.equals(t.getModo())
                        && (DEL_CV.contains(t.getAgenteCodigo()) || ULTIMO.equals(t.getAgenteCodigo())))
                .collect(Collectors.groupingBy(TrabajoIa::getPostulacionId));
        Map<Long, Seguimiento> salida = new HashMap<>();
        porPostulacion.forEach((id, suyos) -> salida.put(id, comoVaLaRecalificacionDelCv(suyos)));
        return salida;
    }

    @Override
    public java.util.Set<Long> conLaFechaDeHoy(java.util.Collection<Long> ejecucionIaIds) {
        return registro.conLaFechaDeHoy(ejecucionIaIds);
    }

    /** Lo de una persona, con sus trabajos del carril en orden. */
    private Seguimiento comoVaLaRecalificacionDelCv(List<TrabajoIa> suyos) {
        Optional<TrabajoIa> vivo = suyos.stream().filter(t -> esVivo(t.getEstado())).findFirst();
        if (vivo.isPresent()) {
            // En espera por el tope también va a salir: para el comando está «en marcha».
            return new Seguimiento("EN_CURSO", "EN_ESPERA".equals(vivo.get().getEstado())
                    ? seguimientoDe(vivo.get()).motivo() : null);
        }
        TrabajoIa evidencia = ultimoDel(suyos, AgenteEvidenciaCv.CODIGO_AGENTE);
        TrabajoIa retrato = ultimoDel(suyos, ULTIMO);
        if (evidencia != null && "FALLIDO".equals(evidencia.getEstado())) {
            return new Seguimiento("DETENIDA", registro.motivoDelUltimoFallo(evidencia.getId())
                    .orElse("La nota del CV no salió después de varios intentos."));
        }
        // El retrato cuenta si es posterior a la última evidencia: el de una tanda anterior no.
        if (retrato != null && (evidencia == null || retrato.getId() > evidencia.getId())) {
            if ("TERMINADO".equals(retrato.getEstado())) {
                return new Seguimiento("TERMINADA", null);
            }
            if ("FALLIDO".equals(retrato.getEstado())) {
                return new Seguimiento("DETENIDA", registro.motivoDelUltimoFallo(retrato.getId())
                        .orElse("El retrato no salió después de varios intentos."));
            }
        }
        return new Seguimiento("DETENIDA", "El retrato no se rehízo: conserva su calificación anterior.");
    }

    private static TrabajoIa ultimoDel(List<TrabajoIa> suyos, String agente) {
        TrabajoIa ultimo = null;
        for (TrabajoIa t : suyos) {
            if (agente.equals(t.getAgenteCodigo())) {
                ultimo = t;   // en orden: queda el último
            }
        }
        return ultimo;
    }

    private static boolean esVivo(String estado) {
        return "PENDIENTE".equals(estado) || "EN_CURSO".equals(estado) || "EN_ESPERA".equals(estado);
    }

    // ==================== «Qué buscar en el CV» (V80) ====================

    @Override
    public boolean buscarDeNuevoEnElCv(Long postulacionId) {
        if (apagada(postulacionId)) {
            return false;
        }
        Long organizacionId = puente.organizacionDe(postulacionId);
        Optional<TrabajoIa> creado = registro.crearSiNingunoVivo(organizacionId, postulacionId,
                AgenteBusquedaCv.CODIGO_AGENTE, REBUSCA);
        if (creado.isEmpty()) {
            return false;
        }
        frenarOPublicar(creado.get(), organizacionId);
        return true;
    }

    @Override
    public Map<Long, String> comoVaLaBusqueda(List<Long> postulacionIds) {
        if (postulacionIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, TrabajoIa> ultimaDeCada = new HashMap<>();
        for (TrabajoIa t : trabajos.findByPostulacionIdInOrderByIdAsc(postulacionIds)) {
            if (AgenteBusquedaCv.CODIGO_AGENTE.equals(t.getAgenteCodigo())) {
                ultimaDeCada.put(t.getPostulacionId(), t);   // en orden: queda la última
            }
        }
        Map<Long, String> salida = new HashMap<>();
        ultimaDeCada.forEach((id, t) -> salida.put(id, switch (t.getEstado()) {
            case "PENDIENTE", "EN_CURSO" -> "BUSCANDO";
            case "EN_ESPERA" -> "EN_ESPERA";
            case "FALLIDO" -> "FALLIDA";
            default -> "TERMINADA";
        }));
        return salida;
    }

    @Override
    public boolean encolarRecomendador(Long organizacionId, Long vacanteId) {
        if (!habilitada) {
            log.warn("La IA está apagada por configuración: la recomendación de preguntas de "
                    + "la vacante {} no se encola", vacanteId);
            return false;
        }
        Optional<TrabajoIa> creado;
        try {
            creado = registro.crearParaVacante(
                    organizacionId, AgenteRecomendador.CODIGO_AGENTE, vacanteId, FINA);
        } catch (org.springframework.dao.DataIntegrityViolationException e) {
            log.info("Recomendación duplicada de la vacante {} frenada por el índice: ya hay "
                    + "una en curso", vacanteId);
            return false;
        }
        if (creado.isEmpty()) {
            return false;
        }
        frenarOPublicar(creado.get(), organizacionId);
        return true;
    }

    @Override
    public Seguimiento comoVaElRecomendador(Long vacanteId) {
        return trabajos.findFirstByReferenciaTablaAndReferenciaIdAndAgenteCodigoOrderByIdDesc(
                        "vacante", vacanteId, AgenteRecomendador.CODIGO_AGENTE)
                .map(this::seguimientoDe)
                .orElse(new Seguimiento("SIN_PEDIR", null));
    }

    // ==================== La prueba técnica escrita en el editor (V67) ====================

    /** La referencia del recomendador de la prueba: otra que la del Perfil Integral. */
    public static final String REFERENCIA_PRUEBA = "vacante_prueba";

    /** La fila de la que cuelga la escritura de un informe general (V101). */
    static final String REFERENCIA_INFORME_GENERAL = "informe_general";

    @Override
    public boolean recalificarPrueba(Long postulacionId) {
        if (apagada(postulacionId)) {
            return false;
        }
        Long organizacionId = puente.organizacionDe(postulacionId);
        Optional<TrabajoIa> creado = registro.crearSiNoHayUnoVivo(organizacionId, postulacionId,
                AgentePruebaPuesto.CODIGO_AGENTE, RECALIFICA);
        if (creado.isEmpty()) {
            return false;
        }
        frenarOPublicar(creado.get(), organizacionId);
        return true;
    }

    @Override
    public Map<Long, Seguimiento> recalificacionDePrueba(List<Long> postulacionIds) {
        return ultimoDe(postulacionIds, true);
    }

    @Override
    public Map<Long, Seguimiento> calificacionDePrueba(List<Long> postulacionIds) {
        return ultimoDe(postulacionIds, false);
    }

    /** El último trabajo del agente de la prueba de cada postulación (solo RECALIFICA o todos). */
    private Map<Long, Seguimiento> ultimoDe(List<Long> postulacionIds, boolean soloRecalificacion) {
        if (postulacionIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, TrabajoIa> ultimaDeCada = new HashMap<>();
        for (TrabajoIa t : trabajos.findByPostulacionIdInOrderByIdAsc(postulacionIds)) {
            if (AgentePruebaPuesto.CODIGO_AGENTE.equals(t.getAgenteCodigo())
                    && (!soloRecalificacion || RECALIFICA.equals(t.getModo()))) {
                ultimaDeCada.put(t.getPostulacionId(), t);   // en orden: queda la última
            }
        }
        Map<Long, Seguimiento> salida = new HashMap<>();
        ultimaDeCada.forEach((id, t) -> salida.put(id, seguimientoDe(t)));
        return salida;
    }

    @Override
    public boolean encolarRecomendadorDePrueba(Long organizacionId, Long vacanteId) {
        return encolarDeReferencia(organizacionId, AgenteRecomendador.CODIGO_AGENTE, REFERENCIA_PRUEBA,
                vacanteId, "la recomendación de la prueba de la vacante");
    }

    @Override
    public Seguimiento comoVaElRecomendadorDePrueba(Long vacanteId) {
        return comoVaElDeReferencia(AgenteRecomendador.CODIGO_AGENTE, REFERENCIA_PRUEBA, vacanteId);
    }

    @Override
    public boolean encolarInformeGeneral(Long organizacionId, Long informeGeneralId) {
        return encolarDeReferencia(organizacionId, AGENTE_INFORME_GENERAL, REFERENCIA_INFORME_GENERAL,
                informeGeneralId, "el informe general");
    }

    @Override
    public Seguimiento comoVaElInformeGeneral(Long informeGeneralId) {
        return comoVaElDeReferencia(AGENTE_INFORME_GENERAL, REFERENCIA_INFORME_GENERAL, informeGeneralId);
    }

    /** Un trabajo que cuelga de una fila que no es una postulación: uno vivo frena al siguiente. */
    private boolean encolarDeReferencia(Long organizacionId, String agente, String tabla, Long id, String que) {
        if (!habilitada) {
            log.warn("La IA está apagada por configuración: {} {} no se encola", que, id);
            return false;
        }
        Optional<TrabajoIa> creado;
        try {
            creado = registro.crearParaReferencia(organizacionId, agente, tabla, id, FINA);
        } catch (org.springframework.dao.DataIntegrityViolationException e) {
            log.info("Pedido duplicado de {} {} frenado por el índice", que, id);
            return false;
        }
        if (creado.isEmpty()) {
            return false;
        }
        frenarOPublicar(creado.get(), organizacionId);
        return true;
    }

    private Seguimiento comoVaElDeReferencia(String agente, String tabla, Long id) {
        return trabajos.findFirstByReferenciaTablaAndReferenciaIdAndAgenteCodigoOrderByIdDesc(tabla, id, agente)
                .map(this::seguimientoDe)
                .orElse(new Seguimiento("SIN_PEDIR", null));
    }

    /**
     * Un trabajo contado para el panel. EN_ESPERA es «detenida», no «en curso»: se retoma
     * sola cuando haya cupo, pero mientras tanto no avanza y hay que decir por qué.
     */
    private Seguimiento seguimientoDe(TrabajoIa t) {
        return switch (t.getEstado()) {
            case "PENDIENTE", "EN_CURSO" -> new Seguimiento("EN_CURSO", null);
            case "EN_ESPERA" -> new Seguimiento("DETENIDA", suspendida(t.getOrganizacionId())
                    ? "La empresa está suspendida: se retomará cuando la reactiven."
                    : "La IA no tiene saldo: la empresa llegó a su tope mensual de IA. Se "
                            + "retomará sola cuando haya cupo.");
            case "FALLIDO" -> new Seguimiento("DETENIDA", registro.motivoDelUltimoFallo(t.getId())
                    .orElse("La IA no pudo terminar después de varios intentos."));
            default -> new Seguimiento("TERMINADA", null);
        };
    }

    private boolean apagada(Long postulacionId) {
        if (!habilitada) {
            log.warn("La calificación con IA está apagada por configuración: la postulación {} "
                    + "no se encola", postulacionId);
            return true;
        }
        return false;
    }

    // ==================== El redactor del informe (V84) ====================

    /** La referencia de sus trabajos: «informe_cv», «informe_evaluacion», «informe_prueba». */
    public static final String REFERENCIA_INFORME = "informe_";

    /** La referencia de los trabajos del seguimiento: «seguimiento_evaluacion», «seguimiento_prueba». */
    public static final String REFERENCIA_SEGUIMIENTO = "seguimiento_";

    @Override
    public boolean encolarRedactorInforme(Long postulacionId, String etapa) {
        return encolarDeLaEtapa(postulacionId, AGENTE_REDACTOR_INFORME, REFERENCIA_INFORME, etapa);
    }

    @Override
    public boolean redactorDelInformeVivo(Long postulacionId, String etapa) {
        return vivoDeLaEtapa(postulacionId, AGENTE_REDACTOR_INFORME, REFERENCIA_INFORME, etapa);
    }

    @Override
    public boolean encolarSeguimientoPendientes(Long postulacionId, String etapa) {
        return encolarDeLaEtapa(postulacionId, AGENTE_SEGUIMIENTO_PENDIENTES, REFERENCIA_SEGUIMIENTO, etapa);
    }

    @Override
    public boolean seguimientoPendientesVivo(Long postulacionId, String etapa) {
        return vivoDeLaEtapa(postulacionId, AGENTE_SEGUIMIENTO_PENDIENTES, REFERENCIA_SEGUIMIENTO, etapa);
    }

    /** Un trabajo de una etapa del informe (el redactor o el seguimiento): uno vivo frena al siguiente. */
    private boolean encolarDeLaEtapa(Long postulacionId, String agente, String prefijo, String etapa) {
        if (apagada(postulacionId)) {
            return false;
        }
        Long organizacionId = puente.organizacionDe(postulacionId);
        Optional<TrabajoIa> creado = registro.crearDePostulacionConReferencia(organizacionId,
                postulacionId, agente, referenciaDe(prefijo, etapa), FINA);
        if (creado.isEmpty()) {
            return false;
        }
        frenarOPublicar(creado.get(), organizacionId);
        return true;
    }

    private boolean vivoDeLaEtapa(Long postulacionId, String agente, String prefijo, String etapa) {
        String referencia = referenciaDe(prefijo, etapa);
        return trabajos.findByPostulacionIdOrderByIdAsc(postulacionId).stream()
                .anyMatch(t -> agente.equals(t.getAgenteCodigo())
                        && referencia.equals(t.getReferenciaTabla())
                        && esVivo(t.getEstado()));
    }

    private static String referenciaDe(String prefijo, String etapa) {
        return prefijo + etapa.toLowerCase(java.util.Locale.ROOT);
    }

    /**
     * Cuando termina la calificación de una etapa, el redactor del informe escribe sus textos.
     *
     * <p>El retrato cierra el CV y la evaluación (si la hay); una recalificación de las preguntas
     * propias, la evaluación; una rebúsqueda de «Qué buscar en el CV», el CV; y la calificación
     * de la prueba (o del cuestionario técnico), la prueba. <b>Nunca rompe la cola</b>: si algo
     * falla aquí, el informe sigue con las explicaciones y el redactor correrá la primera vez
     * que alguien lo abra.
     *
     * <p><b>En la evaluación y en la prueba va antes el seguimiento de pendientes</b> (V94): si
     * hay dudas que seguir con datos nuevos, se pide él, y es él quien pide al redactor al
     * terminar. Así el redactor escribe una sola vez y ya con los estados. Sin dudas, el redactor
     * se pide como siempre.
     */
    private void redactarLosInformes(TrabajoIa acabado) {
        if (acabado.getPostulacionId() == null) {
            return;
        }
        if (AGENTE_SEGUIMIENTO_PENDIENTES.equals(acabado.getAgenteCodigo())) {
            trasElSeguimiento(acabado);
            return;
        }
        try {
            String modo = acabado.getModo();
            List<String> etapas = switch (acabado.getAgenteCodigo()) {
                case AgentePotencialRiesgo.CODIGO_AGENTE ->
                        puente.tieneEvaluacionEntregada(acabado.getPostulacionId())
                                ? List.of("CV", "EVALUACION") : List.of("CV");
                case AgenteEvaluador.CODIGO_AGENTE -> RECALIFICA.equals(modo) ? List.of("EVALUACION") : List.of();
                case AgenteBusquedaCv.CODIGO_AGENTE -> REBUSCA.equals(modo) ? List.of("CV") : List.of();
                case AgentePruebaPuesto.CODIGO_AGENTE, AgenteCuestionarioTecnico.CODIGO_AGENTE -> List.of("PRUEBA");
                default -> List.of();
            };
            for (String etapa : etapas) {
                if (!"CV".equals(etapa) && seguimientoPedido(acabado.getPostulacionId(), etapa)) {
                    continue;
                }
                encolarRedactorInforme(acabado.getPostulacionId(), etapa);
            }
        } catch (RuntimeException e) {
            log.warn("No se pudo pedir el redactor del informe tras el trabajo {}: {}",
                    acabado.getId(), mensaje(e));
        }
    }

    /**
     * Si el seguimiento de pendientes de esa etapa quedó pedido (él pedirá al redactor). Si algo
     * falla al preguntarlo, se sigue como siempre: el redactor se pide igual.
     */
    private boolean seguimientoPedido(Long postulacionId, String etapa) {
        try {
            return seguimiento.pedirElSeguimiento(postulacionId, etapa);
        } catch (RuntimeException e) {
            log.warn("No se pudo pedir el seguimiento de pendientes {} de la postulación {}: se pide el "
                    + "redactor directamente. Motivo: {}", etapa, postulacionId, mensaje(e));
            return false;
        }
    }

    /**
     * Terminó el seguimiento de pendientes, bien o agotando sus reintentos: el informe pide al
     * redactor con lo que haya y, si era el de la evaluación, sigue con la prueba ya calificada.
     */
    private void trasElSeguimiento(TrabajoIa acabado) {
        String referencia = acabado.getReferenciaTabla() == null ? "" : acabado.getReferenciaTabla();
        String etapa = (referencia.startsWith(REFERENCIA_SEGUIMIENTO)
                ? referencia.substring(REFERENCIA_SEGUIMIENTO.length()) : referencia).toUpperCase(java.util.Locale.ROOT);
        try {
            seguimiento.trasElSeguimiento(acabado.getPostulacionId(), etapa);
        } catch (RuntimeException e) {
            log.warn("Tras el seguimiento de pendientes {} no se pudo pedir el redactor del informe: se "
                    + "pedirá la próxima vez que alguien lo abra. Motivo: {}", acabado.getId(), mensaje(e));
        }
    }

    /** Los que van a la vez en esta pasada; en la recalificación del CV, los del CV. */
    private List<String> aLaVezDe(String modo) {
        if (RECALIFICA.equals(modo)) {
            return DEL_CV;
        }
        return RAPIDA.equals(modo) ? A_LA_VEZ_RAPIDA : A_LA_VEZ;
    }

    @Override
    public void ejecutar(Long trabajoIaId) {
        Optional<TrabajoIa> tomado = registro.tomar(trabajoIaId);
        if (tomado.isEmpty()) {
            return;
        }
        TrabajoIa trabajo = tomado.get();
        AgenteSeleccion agente = agentes.get(trabajo.getAgenteCodigo());
        if (agente == null) {
            registro.fallar(trabajoIaId, 0,
                    "No hay ningún agente que sepa atender " + trabajo.getAgenteCodigo());
            return;
        }

        try {
            agente.ejecutar(trabajo);
            registro.terminar(trabajoIaId);
            intentarElRetrato(trabajo);
            redactarLosInformes(trabajo);
        } catch (RuntimeException e) {
            // Nunca se guarda una nota inventada ni se mueve la postulación: solo se anota
            // el fallo y, si queda intento, se vuelve a poner en la cola.
            if (registro.fallar(trabajoIaId, maxIntentos, mensaje(e))) {
                publicador.publicar(trabajoIaId);
                return;
            }
            // Se agotaron los intentos y este paso ya no va a dar nada. Aquí está el arreglo
            // que más se nota: antes la fila se cortaba justo aquí y el candidato se quedaba
            // en PERFIL_CALIFICANDO para siempre —con su examen de cincuenta preguntas ya
            // calificado y sin nadie que armara el retrato— porque su currículum era un PDF
            // escaneado del que no sale texto. Pasa en cuatro de cada ciento dieciséis. El
            // retrato tiene que salir igual, con lo que sí se pudo leer.
            //
            // Y si lo que se agotó era la lectura de un currículum SUBIDO AL PERFIL, hay que
            // cerrarla: sin esto se quedaría diciendo «estamos leyendo tu currículum» para
            // siempre, y la pantalla sondea ese estado cada cinco segundos.
            if (AgenteDatosCv.DEL_PERFIL.equals(trabajo.getReferenciaTabla())) {
                puenteDelPerfil.marcarNoLegible(trabajo.getReferenciaId(), mensaje(e));
            }
            intentarElRetrato(trabajo);
            // Un seguimiento de pendientes que se agota no frena al redactor: se pide igual, y
            // el informe sale con «Por contrastar» (V94).
            if (AGENTE_SEGUIMIENTO_PENDIENTES.equals(trabajo.getAgenteCodigo())) {
                redactarLosInformes(trabajo);
            }
        }
    }

    @Override
    public Map<Long, Estado> estadoDe(List<Long> postulacionIds) {
        if (postulacionIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, List<TrabajoIa>> porPostulacion =
                trabajos.findByPostulacionIdInOrderByIdAsc(postulacionIds).stream()
                        .collect(Collectors.groupingBy(TrabajoIa::getPostulacionId));

        Map<Long, Estado> salida = new HashMap<>();
        for (Long id : postulacionIds) {
            List<TrabajoIa> suyos = porPostulacion.getOrDefault(id, List.of());
            // Quien no tiene trabajos entra igual, con SIN_EMPEZAR: el ranking no puede
            // dejar fuera a un candidato porque nadie haya pedido calificarlo todavía.
            salida.put(id, new Estado(comoVan(suyos), pasadaDe(suyos)));
        }
        return salida;
    }

    @Override
    public String comoVa(Long postulacionId) {
        return comoVan(trabajos.findByPostulacionIdOrderByIdAsc(postulacionId));
    }

    /** La cuenta, ya con los trabajos delante. La comparten el uno y la tanda entera. */
    @Override
    public String comoVaLaLectura(Long postulacionId) {
        // Solo el ULTIMO trabajo de lectura: quien fallo y luego salio bien al reintentar
        // arrastra su fila fallida para siempre, y mirar todas diria «no se pudo leer» de un
        // curriculum que si esta leido.
        Optional<TrabajoIa> ultimo = trabajos.findByPostulacionIdOrderByIdAsc(postulacionId)
                .stream()
                .filter(t -> AgenteDatosCv.CODIGO_AGENTE.equals(t.getAgenteCodigo()))
                .reduce((a, b) -> b);
        if (ultimo.isEmpty()) {
            return "SIN_EMPEZAR";
        }
        return switch (ultimo.get().getEstado()) {
            // EN_ESPERA (tope de IA) también es «en curso» para el dueño del perfil: su
            // lectura va a salir, solo que cuando su empresa recupere cupo.
            case "PENDIENTE", "EN_CURSO", "EN_ESPERA" -> "EN_CURSO";
            case "FALLIDO" -> "FALLIDA";
            default -> "TERMINADA";
        };
    }

    private String comoVan(List<TrabajoIa> todos) {
        // Solo los del retrato. Desde que existen los agentes de la prueba y de la
        // conversación final, una misma postulación puede tener trabajos de tres etapas
        // distintas, y esta pregunta es siempre la misma: cómo va SU retrato. Sin este
        // filtro, pedir las preguntas de la simulación dejaría el ranking entero diciendo
        // «en curso» por un trabajo que no tiene nada que ver con la nota que enseña.
        List<TrabajoIa> suyos = todos.stream()
                .filter(t -> DEL_RETRATO.contains(t.getAgenteCodigo()))
                // Una recalificación de la guía no es una pasada del retrato: su nota sigue
                // valiendo mientras tanto, y contarla aquí dejaría la tanda «en curso» sin fin.
                .filter(t -> !RECALIFICA.equals(t.getModo()))
                // Ni una rebúsqueda de «Qué buscar en el CV» (V80): su nota del CV sigue valiendo
                // con los criterios generales mientras tanto.
                .filter(t -> !REBUSCA.equals(t.getModo()))
                .toList();
        if (suyos.isEmpty()) {
            return "SIN_EMPEZAR";
        }
        // Un trabajo vivo manda sobre todo lo demás: mientras quede uno, la calificación no
        // ha terminado, aunque los anteriores hayan salido bien. EN_ESPERA cuenta como
        // vivo y se enseña como EN_CURSO: al candidato le es verdad —su calificación está
        // en camino—, y que su empresa agotó el tope del mes no es asunto que se le cuente
        // a él (pieza E).
        boolean vivo = suyos.stream()
                .anyMatch(t -> "PENDIENTE".equals(t.getEstado()) || "EN_CURSO".equals(t.getEstado())
                        || "EN_ESPERA".equals(t.getEstado()));
        if (vivo) {
            return "EN_CURSO";
        }

        // Solo cuenta la última pasada, y esto es lo importante de aquí. Un candidato puede
        // tener la rápida terminada y la fina fallida: mirarlas juntas encontraría el agente
        // que cierra la etapa TERMINADO en la rápida y diría «terminada», el contador de
        // fallidos marcaría cero, y unas notas provisionales se presentarían como
        // definitivas. Lo que vale es cómo fue el último intento; con qué pasada está
        // calificado ahora mismo lo dice pasadaDe, que es otra pregunta.
        String ultimoModo = suyos.get(suyos.size() - 1).getModo();
        List<TrabajoIa> tanda = suyos.stream()
                .filter(t -> Objects.equals(ultimoModo, t.getModo()))
                .toList();

        // Terminó cuando el que cierra la etapa terminó. No se cuentan los trabajos: una
        // criba de currículum tiene menos, porque el evaluador no tenía nada que puntuar, y
        // contar diría «en curso» para siempre. Desde que los tres primeros van a la vez hay
        // una razón más: uno de ellos puede haber fallado y el retrato haberse armado igual
        // con menos evidencia, y eso es una calificación terminada, no una fallida.
        //
        // Y esto se mira ANTES que los fallos, no después: quien falló y luego salió bien
        // al reintentar arrastra su fila fallida para siempre, y preguntar primero por el
        // fallo dejaría marcado como fallido a un candidato que sí tiene su retrato.
        if (tanda.stream().anyMatch(t -> ULTIMO.equals(t.getAgenteCodigo())
                && "TERMINADO".equals(t.getEstado()))) {
            return "TERMINADA";
        }
        if (tanda.stream().anyMatch(t -> "FALLIDO".equals(t.getEstado()))) {
            return "FALLIDA";
        }
        return "EN_CURSO";
    }

    @Override
    public String pasadaDe(Long postulacionId) {
        return pasadaDe(trabajos.findByPostulacionIdOrderByIdAsc(postulacionId));
    }

    private String pasadaDe(List<TrabajoIa> suyos) {
        List<TrabajoIa> hechos = suyos.stream()
                .filter(t -> ULTIMO.equals(t.getAgenteCodigo()) && "TERMINADO".equals(t.getEstado()))
                .toList();
        // La fina manda aunque la rápida sea posterior: es la que pisa las notas.
        if (hechos.stream().anyMatch(t -> FINA.equals(t.getModo()))) {
            return FINA;
        }
        return hechos.isEmpty() ? null : RAPIDA;
    }

    @Override
    public void reintentarAtascados() {
        if (!habilitada) {
            return;
        }
        Instant limite = Instant.now().minus(limiteColgado);

        // Pendientes que llevan demasiado ahí: el mensaje se perdió, o RabbitMQ estaba caído
        // cuando se publicó. Volver a publicarlos es barato y el trabajo es idempotente.
        for (TrabajoIa trabajo : trabajos.findByEstadoAndCreadoEnBefore("PENDIENTE", limite)) {
            log.warn("El trabajo {} lleva pendiente desde {}: se vuelve a encolar",
                    trabajo.getId(), trabajo.getCreadoEn());
            publicador.publicar(trabajo.getId());
        }

        // En curso colgados: alguien lo tomó y no volvió. Pasa si el proceso murió a mitad.
        for (TrabajoIa trabajo : trabajos.findByEstadoAndTomadoEnBefore("EN_CURSO", limite)) {
            log.warn("El trabajo {} lleva en curso desde {} sin terminar: se devuelve a la cola",
                    trabajo.getId(), trabajo.getTomadoEn());
            registro.devolverAPendiente(trabajo.getId());
            publicador.publicar(trabajo.getId());
        }

        despertarLosQueEsperan();
    }

    /**
     * Despierta los trabajos congelados cuyas organizaciones ya tienen cupo Y están
     * activas: el tope subió, empezó el mes (pieza E), o Renaser reactivó la empresa
     * (pieza F). «La cola arranca sola con lo que quedó esperando» — este barrido es ese
     * arranque, y corre con el mismo sondeo de los atascados.
     *
     * <p>Una organización suspendida NO despierta aunque le sobre cupo: suspendida es
     * congelada, y despertarle trabajos sería gastar en el modelo por una empresa a la
     * que Renaser le cerró la puerta. Sus EN_ESPERA no son zombis: el mismo barrido los
     * suelta en el primer ciclo tras la reactivación.
     *
     * <p>El cupo se pregunta UNA vez por organización, no por trabajo: la suma del mes es
     * la parte cara. Y al despertar se sueltan TODOS los de esa organización aunque el
     * primero vuelva a comerse el cupo: lo que quedó esperando ya se prometió, y el tope
     * frena lo nuevo, no lo prometido — la misma regla que el retrato.
     */
    private void despertarLosQueEsperan() {
        Map<Long, List<TrabajoIa>> esperando = trabajos.findByEstadoOrderByIdAsc("EN_ESPERA")
                .stream()
                .collect(Collectors.groupingBy(TrabajoIa::getOrganizacionId));
        esperando.forEach((organizacionId, suyos) -> {
            if (suspendida(organizacionId) || tope.sinCupo(organizacionId)) {
                return;
            }
            for (TrabajoIa trabajo : suyos) {
                if (registro.despertar(trabajo.getId())) {
                    publicador.publicar(trabajo.getId());
                }
            }
            log.info("La organización {} recuperó cupo de IA: {} trabajos despiertan",
                    organizacionId, suyos.size());
        });
    }

    /**
     * Pone en la cola la tanda del retrato: los que van a la vez, todos de golpe.
     *
     * <p><b>El que cierra no se encola aquí.</b> Lo dispara quien termine el último, mirando
     * la base. Encolarlo ahora lo armaría con la mitad de lo que va a haber.
     *
     * @return true si algo quedó encolado de verdad
     */
    private boolean encolarElRetrato(Long postulacionId, String modo) {
        boolean alguienVivo = false;
        boolean alguienIntentado = false;
        boolean alguienEncolado = false;

        for (String agente : aLaVezDe(modo)) {
            switch (situacionDe(postulacionId, agente, modo, null)) {
                case ESTA_VIVO -> alguienVivo = true;
                case HAY_QUE_ENCOLARLO -> {
                    alguienIntentado = true;
                    alguienEncolado |= AgenteBusquedaCv.CODIGO_AGENTE.equals(agente)
                            ? crearBusqueda(postulacionId, modo)
                            : crearYAvisar(postulacionId, agente, modo, null);
                }
                case NO_HACE_FALTA -> { }
            }
        }

        if (alguienVivo || alguienIntentado) {
            return alguienEncolado;
        }

        // Ninguno de los tres tiene nada que hacer y aun así alguien pidió calificar. O el
        // retrato falló, o se quedó sin hacer —una tanda de cuando esto era una fila y se
        // cortaba en el primer fallo—. La barrera lo resuelve mirando la base: si de verdad
        // falta, lo crea; y si no falta, preguntarlo no cuesta nada.
        return dispararElRetrato(postulacionId, modo, null);
    }

    /**
     * Los dos que no van con nadie: la prueba del puesto y las preguntas de la conversación.
     *
     * <p>Cada uno atiende una etapa posterior y se pide a mano. Se mira igual que los demás
     * para no pagarlos dos veces, pero detrás de ellos no va nadie.
     */
    @Override
    public boolean encolarDatosCv(Long postulacionId) {
        // El interruptor manda tambien aqui: apagada la calificacion, postular no encola
        // nada — ni en las pruebas ni cuando el proveedor este caido.
        if (!habilitada) {
            return false;
        }
        // El mismo camino de los sueltos: se mira antes de crear para no pagar dos veces,
        // y seSalta ya sabe que una postulacion con ficha leida no vuelve a leerse.
        return encolarSuelto(postulacionId, AgenteDatosCv.CODIGO_AGENTE);
    }

    /**
     * Leer el currículum que el candidato acaba de subir a SU PERFIL.
     *
     * <p>El mismo agente y la misma instrucción que {@link #encolarDatosCv}; lo que cambia
     * es que aquí no hay postulación, así que la organización viene dada —la de la
     * plataforma, que es de quien es el candidato— en vez de deducirse de una vacante.
     */
    @Override
    public boolean encolarDatosCvDelPerfil(Long organizacionId, Long lecturaId) {
        if (!habilitada) {
            log.warn("La calificación con IA está apagada por configuración: la lectura de "
                    + "perfil {} no se encola", lecturaId);
            return false;
        }
        Optional<TrabajoIa> creado;
        try {
            creado = registro.crearParaLecturaDePerfil(
                    organizacionId, AgenteDatosCv.CODIGO_AGENTE, lecturaId, FINA);
        } catch (org.springframework.dao.DataIntegrityViolationException e) {
            log.info("Lectura de perfil {} duplicada: ya hay un trabajo vivo", lecturaId);
            return false;
        }
        if (creado.isEmpty()) {
            return false;
        }
        frenarOPublicar(creado.get(), organizacionId);
        return true;
    }

    private boolean encolarSuelto(Long postulacionId, String agente) {
        if (situacionDe(postulacionId, agente, FINA, null) != Situacion.HAY_QUE_ENCOLARLO) {
            return false;
        }
        return crearYAvisar(postulacionId, agente, FINA, null);
    }

    /**
     * La barrera, vista desde fuera: si el que acaba de terminar era uno de los que van a la
     * vez, se pregunta si ya se puede armar el retrato.
     *
     * <p>Se llama tanto cuando el agente sale bien como cuando se agota en reintentos, y por
     * la misma razón: en los dos casos ese paso ya no va a dar nada más, y si era el último
     * que quedaba vivo, el retrato tiene que salir.
     *
     * <p><b>Preguntan los tres, no solo el que cree ser el último</b>, porque desde aquí no
     * hay forma de saber quién es el último: los tres corren a la vez y pueden estar en
     * instancias distintas. Quien contesta es la base, y contesta que sí una sola vez.
     */
    private void intentarElRetrato(TrabajoIa acabado) {
        // Una recalificación de las preguntas propias no arma retrato: el retrato ya existe, y
        // rehacerlo movería a la persona a «por confirmar». Sus notas se recalculan al guardarse
        // (el puente). Lo mismo una rebúsqueda de «Qué buscar en el CV».
        if (REBUSCA.equals(acabado.getModo())) {
            return;
        }
        if (RECALIFICA.equals(acabado.getModo())) {
            intentarElRetratoDelCv(acabado);
            return;
        }
        if (!aLaVezDe(acabado.getModo()).contains(acabado.getAgenteCodigo())) {
            // El que cierra la etapa y los dos sueltos no tienen a nadie detrás.
            return;
        }
        // ⚠️ La lectura del currículum SUBIDO AL PERFIL no tiene postulación: ni retrato que
        // armar ni hermanos con los que compararse. Sin esta guarda, el bloque de abajo
        // preguntaría por los trabajos de la postulación `null` y traería los de cualquier
        // otra lectura de perfil que anduviera por ahí.
        if (AgenteDatosCv.DEL_PERFIL.equals(acabado.getReferenciaTabla())) {
            return;
        }
        // La lectura de datos que dispara postular (el perfil del candidato) va SOLA: si al
        // terminar no hay ningún hermano de la tanda —ni vivo ni terminado—, nadie pidió
        // calificar todavía y armar el retrato aquí sería pagarlo antes de tiempo y sin
        // evaluación. Cuando una criba o una entrega encolen a los demás, la barrera de
        // siempre hará su trabajo.
        if (AgenteDatosCv.CODIGO_AGENTE.equals(acabado.getAgenteCodigo())) {
            boolean sinHermanos = trabajos
                    .findByPostulacionIdOrderByIdAsc(acabado.getPostulacionId()).stream()
                    .noneMatch(t -> !t.getId().equals(acabado.getId())
                            && aLaVezDe(acabado.getModo()).contains(t.getAgenteCodigo()));
            if (sinHermanos) {
                return;
            }
        }
        dispararElRetrato(acabado.getPostulacionId(), acabado.getModo(), acabado.getId());
    }

    /**
     * La barrera de la recalificación del CV (spec la-ia-sabe-que-dia-es-hoy): solo los agentes
     * del CV en el carril RECALIFICA la cruzan —el evaluador y la prueba de ese carril no arman
     * retrato—, y <b>solo si la nota del CV salió</b>. Si la evidencia se agotó, la persona
     * conserva su calificación anterior, retrato incluido. El retrato que sale, en el mismo
     * carril, se cierra sin mover a nadie de etapa (AgentePotencialRiesgo).
     */
    private void intentarElRetratoDelCv(TrabajoIa acabado) {
        if (!DEL_CV.contains(acabado.getAgenteCodigo()) || acabado.getPostulacionId() == null) {
            return;
        }
        boolean laNotaDelCvSalio = trabajos.findFirstByPostulacionIdAndAgenteCodigoAndModoOrderByIdDesc(
                        acabado.getPostulacionId(), AgenteEvidenciaCv.CODIGO_AGENTE, RECALIFICA)
                .map(t -> "TERMINADO".equals(t.getEstado()))
                .orElse(false);
        if (!laNotaDelCvSalio) {
            return;
        }
        dispararElRetrato(acabado.getPostulacionId(), RECALIFICA, acabado.getId());
    }

    private boolean dispararElRetrato(Long postulacionId, String modo, Long alimentadoPor) {
        Long organizacionId = puente.organizacionDe(postulacionId);
        Optional<TrabajoIa> creado = registro.crearElRetratoSiLosDemasAcabaron(
                organizacionId, postulacionId, aLaVezDe(modo), ULTIMO, modo, alimentadoPor);
        creado.ifPresent(trabajo -> publicador.publicar(trabajo.getId()));
        return creado.isPresent();
    }

    /**
     * Crea el trabajo y lo publica a la cola — o lo deja EN_ESPERA si la organización
     * agotó su tope mensual de IA (pieza E) o está suspendida (pieza F).
     *
     * <p>Este es el embudo de los trabajos NUEVOS, y por eso el tope se pregunta aquí y
     * no al ejecutar: lo ya publicado es una promesa y termina. El retrato que cierra una
     * tanda ({@code dispararElRetrato}) tampoco pasa por aquí a propósito: sus tres
     * insumos ya se pagaron, y dejarlos resumidos cuesta una llamada que no frena nada.
     *
     * <p>La suspensión congela con la misma mecánica que el tope, y por la misma razón
     * coherente: lo en vuelo (PENDIENTE/EN_CURSO ya publicado) termina, lo nuevo espera.
     * Un candidato que ya estaba dentro puede seguir entregando —su evaluación, su
     * prueba— y eso pide calificaciones nuevas; gastarlas en el modelo mientras Renaser
     * tiene la puerta cerrada sería pagar por una empresa congelada. Al reactivar, el
     * barrido las suelta solo.
     *
     * <p>El candidato no ve la espera: para {@code comoVan} un EN_ESPERA está EN_CURSO,
     * que es la verdad — se va a calificar, solo que cuando haya cupo o cambie el mes.
     */
    private boolean crearYAvisar(Long postulacionId, String agente, String modo,
                                 Long alimentadoPor) {
        Long organizacionId = puente.organizacionDe(postulacionId);
        Optional<TrabajoIa> creado = registro.crearSiHaceFalta(
                organizacionId, postulacionId, agente, modo, alimentadoPor);
        if (creado.isEmpty()) {
            return false;
        }
        frenarOPublicar(creado.get(), organizacionId);
        return true;
    }

    /**
     * La búsqueda de «Qué buscar en el CV» de la tanda (V80). No va por {@code crearSiHaceFalta}:
     * una terminada con unas líneas que ya cambiaron no exime, y una viva en otro modo (una
     * rebúsqueda) sí frena. Ver {@link RegistroTrabajosIa#crearSiNingunoVivo}.
     */
    private boolean crearBusqueda(Long postulacionId, String modo) {
        Long organizacionId = puente.organizacionDe(postulacionId);
        Optional<TrabajoIa> creado = registro.crearSiNingunoVivo(
                organizacionId, postulacionId, AgenteBusquedaCv.CODIGO_AGENTE, modo);
        if (creado.isEmpty()) {
            return false;
        }
        frenarOPublicar(creado.get(), organizacionId);
        return true;
    }

    /**
     * El destino de todo trabajo recién creado: EN_ESPERA si la organización está
     * suspendida o sin cupo, y a la cola si no. Lo comparten los trabajos por postulación
     * y los de vacante (el REDACTOR): el tope frena lo nuevo venga de donde venga.
     */
    private void frenarOPublicar(TrabajoIa trabajo, Long organizacionId) {
        // La suspensión se mira primero: es una lectura por clave primaria, y a una
        // organización congelada no se le paga ni la suma del consumo del mes.
        String freno = suspendida(organizacionId) ? "está suspendida"
                : tope.sinCupo(organizacionId) ? "agotó su tope mensual de IA" : null;
        if (freno != null && registro.dejarEnEspera(trabajo.getId())) {
            log.warn("La organización {} {}: el trabajo {} ({}) queda EN_ESPERA hasta que "
                            + "el barrido la encuentre con cupo y activa",
                    organizacionId, freno, trabajo.getId(), trabajo.getAgenteCodigo());
            return;
        }
        publicador.publicar(trabajo.getId());
        // El aviso del 80% se dispara donde el gasto crece: al encolar con cupo. Manda
        // una sola vez por mes y jamás rompe el encolado: corre en su propia transacción
        // (REQUIRES_NEW) y cualquier tropiezo suyo se anota y se traga — la postulación
        // que lo disparó no puede caerse por una campana.
        try {
            tope.avisarSiCruzaElUmbral(organizacionId);
        } catch (RuntimeException e) {
            log.error("El aviso del 80% del tope de IA de la organización {} falló y se ignora: "
                    + "el encolado del trabajo {} sigue en pie. Motivo: {}",
                    organizacionId, trabajo.getId(), mensaje(e));
        }
    }

    /**
     * Si la organización está suspendida (pieza F): congelada, también para la IA nueva.
     * Una organización que no existe no puede frenar nada — no debería pasar, y si pasa
     * el trabajo seguirá el camino normal y fallará donde se vea.
     */
    private boolean suspendida(Long organizacionId) {
        return organizaciones.findById(organizacionId)
                .map(organizacion -> !organizacion.isEsActiva())
                .orElse(false);
    }

    /**
     * En qué situación está un paso concreto de la tanda.
     *
     * <p><b>Se pregunta antes de crear nada</b>, y eso arregla el fallo más caro que tuvo
     * esto: un candidato ya cribado que después entregaba su evaluación se quedaba en
     * «calificando» para siempre. Ahora los pasos ya hechos se dan por hechos y el que falta
     * se encola solo, sin que ningún botón tenga que rescatarlo.
     *
     * <p>Un paso vivo tampoco se toca: hay uno en marcha y adelantarse pagaría dos veces por
     * el mismo candidato.
     */
    private Situacion situacionDe(Long postulacionId, String agente, String modo,
                                  Long alimentadoPor) {
        if (seSalta(postulacionId, agente)) {
            return Situacion.NO_HACE_FALTA;
        }
        if (AgenteBusquedaCv.CODIGO_AGENTE.equals(agente)) {
            // «Qué buscar en el CV» (V80): si no se salta es que falta la de las líneas vigentes;
            // solo la frena una viva, sea de la criba o una rebúsqueda.
            return trabajos.findFirstByPostulacionIdAndAgenteCodigoOrderByIdDesc(postulacionId, agente)
                    .map(TrabajoIa::getEstado)
                    .filter(e -> "PENDIENTE".equals(e) || "EN_CURSO".equals(e) || "EN_ESPERA".equals(e))
                    .map(e -> Situacion.ESTA_VIVO)
                    .orElse(Situacion.HAY_QUE_ENCOLARLO);
        }
        Optional<TrabajoIa> ultimo = trabajos
                .findFirstByPostulacionIdAndAgenteCodigoAndModoOrderByIdDesc(
                        postulacionId, agente, modo);
        if (ultimo.isEmpty()) {
            return Situacion.HAY_QUE_ENCOLARLO;
        }
        String estado = ultimo.get().getEstado();
        // EN_ESPERA está vivo: va a correr cuando su organización recupere cupo (pieza
        // E), y crearle un gemelo sería pagar dos veces al despertar.
        if ("PENDIENTE".equals(estado) || "EN_CURSO".equals(estado) || "EN_ESPERA".equals(estado)) {
            return Situacion.ESTA_VIVO;
        }
        if ("FALLIDO".equals(estado)) {
            return Situacion.HAY_QUE_ENCOLARLO;
        }
        // TERMINADO: solo se rehace si se hizo antes que aquello de lo que depende.
        return alimentadoPor != null && ultimo.get().getId() < alimentadoPor
                ? Situacion.HAY_QUE_ENCOLARLO
                : Situacion.NO_HACE_FALTA;
    }

    /**
     * Los dos pasos que a veces no tienen nada que hacer, y entonces no se pagan.
     *
     * <ul>
     *   <li><b>El evaluador</b> sin respuestas entregadas: en una criba de currículum nadie
     *       ha respondido, y llamarlo gastaría una petición al modelo para no puntuar nada.
     *       El Perfil de Talento se arma con lo que dejó el lector del currículum.
     *   <li><b>La ficha de datos</b> si ya está sacada. Son datos copiados del currículum, no
     *       notas: no cambian salvo que cambie el currículum, y quien lo reemplaza borra la
     *       ficha para que se vuelva a sacar. Así la ficha existe se llegue por donde se
     *       llegue, sin pagarla dos veces.
     * </ul>
     */
    private boolean seSalta(Long postulacionId, String agente) {
        if (AgenteEvaluador.CODIGO_AGENTE.equals(agente)
                && !puente.tieneEvaluacionEntregada(postulacionId)) {
            log.info("La postulación {} no tiene evaluación entregada: el evaluador se salta",
                    postulacionId);
            return true;
        }
        // «Qué buscar en el CV» (V80): sin líneas en la vacante, o ya buscada con las vigentes
        // —terminada o con el CV sin texto—, no se encola ni se gasta IA.
        if (AgenteBusquedaCv.CODIGO_AGENTE.equals(agente)) {
            return !puente.hayQueBuscarEnElCv(postulacionId);
        }
        return AgenteDatosCv.CODIGO_AGENTE.equals(agente) && puente.tieneFichaCv(postulacionId);
    }

    private String mensaje(Throwable e) {
        return e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
    }
}
