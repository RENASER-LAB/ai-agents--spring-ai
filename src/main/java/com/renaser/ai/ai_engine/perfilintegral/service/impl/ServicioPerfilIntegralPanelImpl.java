package com.renaser.ai.ai_engine.perfilintegral.service.impl;

import com.renaser.ai.ai_engine.ai.exception.ResourceNotFoundException;
import com.renaser.ai.ai_engine.ai.service.ColaCalificacionIa;
import com.renaser.ai.ai_engine.archivo.entity.Archivo;
import com.renaser.ai.ai_engine.archivo.repository.ArchivoRepository;
import com.renaser.ai.ai_engine.archivo.service.AlmacenArchivos;
import com.renaser.ai.ai_engine.auditoria.service.ServicioAuditoria;
import com.renaser.ai.ai_engine.perfil.entity.PerfilCandidato;
import com.renaser.ai.ai_engine.perfil.entity.Ubigeo;
import com.renaser.ai.ai_engine.perfil.repository.PerfilCandidatoRepository;
import com.renaser.ai.ai_engine.perfil.repository.UbigeoRepository;
import com.renaser.ai.ai_engine.perfilintegral.dto.DtosPerfilIntegral.AlertaResponse;
import com.renaser.ai.ai_engine.pesos.entity.Etapa;
import com.renaser.ai.ai_engine.pesos.entity.PesoEtapa;
import com.renaser.ai.ai_engine.perfilintegral.dto.DtosPerfilIntegral.CalificacionEncoladaResponse;
import com.renaser.ai.ai_engine.perfilintegral.dto.DtosPerfilIntegral.CriterioDeLaRubrica;
import com.renaser.ai.ai_engine.perfilintegral.dto.DtosPerfilIntegral.FilaRanking;
import com.renaser.ai.ai_engine.perfilintegral.dto.DtosPerfilIntegral.HallazgoResponse;
import com.renaser.ai.ai_engine.perfilintegral.dto.DtosPerfilIntegral.DatosCandidato;
import com.renaser.ai.ai_engine.perfilintegral.dto.DtosPerfilIntegral.DetalleDeLaPrueba;
import com.renaser.ai.ai_engine.perfilintegral.dto.DtosPerfilIntegral.NotaCriterioResponse;
import com.renaser.ai.ai_engine.perfilintegral.dto.DtosPerfilIntegral.PasadaEncolada;
import com.renaser.ai.ai_engine.perfilintegral.dto.DtosPerfilIntegral.PerfilIntegralResponse;
import com.renaser.ai.ai_engine.perfilintegral.dto.DtosPerfilIntegral.Ponderado;
import com.renaser.ai.ai_engine.perfilintegral.dto.DtosPerfilIntegral.RankingVacante;
import com.renaser.ai.ai_engine.perfilintegral.entity.Alerta;
import com.renaser.ai.ai_engine.perfilintegral.entity.Criterio;
import com.renaser.ai.ai_engine.perfilintegral.entity.HallazgoPerfil;
import com.renaser.ai.ai_engine.perfilintegral.entity.NotaCriterio;
import com.renaser.ai.ai_engine.perfilintegral.entity.NotaEtapa;
import com.renaser.ai.ai_engine.perfilintegral.entity.PerfilTalento;
import com.renaser.ai.ai_engine.perfilintegral.entity.PesoCriterio;
import com.renaser.ai.ai_engine.perfilintegral.repository.AlertaRepository;
import com.renaser.ai.ai_engine.perfilintegral.repository.CriterioRepository;
import com.renaser.ai.ai_engine.perfilintegral.repository.HallazgoPerfilRepository;
import com.renaser.ai.ai_engine.perfilintegral.repository.NotaCriterioRepository;
import com.renaser.ai.ai_engine.perfilintegral.repository.NotaEtapaRepository;
import com.renaser.ai.ai_engine.perfilintegral.repository.PerfilTalentoRepository;
import com.renaser.ai.ai_engine.perfilintegral.repository.PesoCriterioRepository;
import com.renaser.ai.ai_engine.perfilintegral.service.LoBuscadoEnElCv;
import com.renaser.ai.ai_engine.perfilintegral.service.NotaDelCurriculum;
import com.renaser.ai.ai_engine.perfilintegral.service.ServicioPerfilIntegralPanel;
import com.renaser.ai.ai_engine.perfilintegral.dto.DtosPerfilIntegral.BusquedaEnElCv;
import com.renaser.ai.ai_engine.perfilintegral.dto.DtosPerfilIntegral.LineaBuscadaEnElCv;
import com.renaser.ai.ai_engine.postulacion.entity.Cv;
import com.renaser.ai.ai_engine.postulacion.entity.DatoCv;
import com.renaser.ai.ai_engine.postulacion.entity.EstadoPostulacion;
import com.renaser.ai.ai_engine.postulacion.entity.Postulacion;
import com.renaser.ai.ai_engine.postulacion.repository.CvRepository;
import com.renaser.ai.ai_engine.postulacion.repository.DatoCvRepository;
import com.renaser.ai.ai_engine.postulacion.repository.EstadoPostulacionRepository;
import com.renaser.ai.ai_engine.postulacion.repository.PostulacionRepository;
import com.renaser.ai.ai_engine.postulacion.service.MaquinaEstados;
import com.renaser.ai.ai_engine.postulacion.service.impl.AnonimizadorCv;
import com.renaser.ai.ai_engine.perfilintegral.service.CalificacionPorPuntos;
import com.renaser.ai.ai_engine.seguridad.dto.ContextoUsuario;
import com.renaser.ai.ai_engine.seguridad.service.Permisos;
import com.renaser.ai.ai_engine.usuario.entity.Persona;
import com.renaser.ai.ai_engine.usuario.entity.Usuario;
import com.renaser.ai.ai_engine.usuario.repository.PersonaRepository;
import com.renaser.ai.ai_engine.usuario.repository.UsuarioRepository;
import com.renaser.ai.ai_engine.vacante.entity.Puesto;
import com.renaser.ai.ai_engine.vacante.entity.Vacante;
import com.renaser.ai.ai_engine.vacante.service.Remuneracion;
import com.renaser.ai.ai_engine.vacante.repository.PuestoRepository;
import com.renaser.ai.ai_engine.vacante.repository.VacanteRepository;
import com.renaser.ai.ai_engine.vacante.service.AlcanceSobreLaVacante;
import com.renaser.ai.ai_engine.vacante.service.VacanteArchivada;

import lombok.RequiredArgsConstructor;
import com.renaser.ai.ai_engine.prueba.entity.IntentoPrueba;
import com.renaser.ai.ai_engine.prueba.service.EstadoPruebaDelPuesto;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import static com.renaser.ai.ai_engine.vacante.service.impl.ServicioVacantesPanelImpl.CUESTIONARIO_TECNICO;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * El Perfil Integral para el panel: mirarlo y volver a pedirlo.
 *
 * <p>La etapa se cierra sola cuando el tercer agente termina, así que este servicio no
 * mueve a nadie de estado: solo lee lo que la IA dejó escrito y, si hace falta, vuelve a
 * poner el trabajo en la cola.
 */
@Service
@RequiredArgsConstructor
@lombok.extern.slf4j.Slf4j
public class ServicioPerfilIntegralPanelImpl implements ServicioPerfilIntegralPanel {

    private static final String ETAPA = "PERFIL_INTEGRAL";

    /**
     * La etapa cuyos criterios NO son los ocho globales.
     *
     * <p>Los del currículum valen para cualquier vacante; los de la prueba del puesto son de
     * la plantilla con la que se midió a ese candidato, así que dos vacantes traen columnas
     * distintas. Ver {@code rubricasDeLaPrueba}.
     */
    private static final String ETAPA_TECNICA = "PRUEBA_PUESTO";

    /**
     * Con qué pasada está calificado alguien de verdad.
     *
     * <p>Se escribe aquí y no se importa de la cola: la frontera con el motor de agentes
     * solo deja cruzar las clases acordadas, y el valor es parte del contrato de
     * {@code ColaCalificacionIa.pasadaDe}. La otra pasada que existió —la barata, retirada
     * en la V53— sigue apareciendo en trabajos viejos de la base, y por eso hay que
     * distinguirla en vez de dar por buena cualquier nota.
     */
    private static final String PASADA_DEFINITIVA = "FINA";

    private final PostulacionRepository postulaciones;
    private final VacanteRepository vacantes;
    private final AlcanceSobreLaVacante alcanceVacante;
    private final PerfilTalentoRepository perfiles;
    private final HallazgoPerfilRepository hallazgos;
    private final NotaCriterioRepository notasCriterio;
    private final NotaEtapaRepository notasEtapa;
    private final AlertaRepository alertas;
    private final CriterioRepository criterios;
    private final CvRepository cvs;
    private final DatoCvRepository datosCv;
    private final PesoCriterioRepository pesosCriterio;
    private final EstadoPostulacionRepository estados;
    private final UsuarioRepository usuarios;
    private final PersonaRepository personas;
    private final PuestoRepository puestos;
    private final ArchivoRepository archivos;
    private final AlmacenArchivos almacen;
    private final ServicioAuditoria auditoria;
    private final ColaCalificacionIa cola;
    private final MaquinaEstados maquina;
    private final com.renaser.ai.ai_engine.perfilintegral.repository.EvaluacionRepository evaluaciones;
    private final com.renaser.ai.ai_engine.pesos.repository.EtapaRepository etapasCatalogo;
    private final UbigeoRepository ubigeos;
    private final PerfilCandidatoRepository perfilesCandidato;
    private final com.renaser.ai.ai_engine.prueba.repository.IntentoPruebaRepository intentos;
    private final com.renaser.ai.ai_engine.pesos.repository.PesoEtapaRepository pesosEtapa;
    // Solo para pintar la columna «Reseñas» (V63). No entra en ninguna nota ni en el orden.
    private final com.renaser.ai.ai_engine.resena.service.LectorDeResenas resenas;
    // Las columnas por id (V67): los criterios de la prueba escrita en el editor y los de las
    // preguntas propias del Perfil Integral. Nulos en las pruebas unitarias que no los usan:
    // entonces esas columnas no salen, y lo demás del ranking sigue igual.
    private final com.renaser.ai.ai_engine.prueba.service.CalificacionDeLaPruebaPropia calculoPropio;
    private final com.renaser.ai.ai_engine.perfilintegral.service.CalificacionPorPuntos porPuntos;
    private final com.renaser.ai.ai_engine.perfilintegral.repository.VersionBancoRepository versionesBanco;
    // «Qué buscar en el CV» (V80): los puntos, el orden y el bloque de la ficha, y lo buscado
    // dentro de la nota del CV. Nulo en las pruebas unitarias que no lo montan: entonces la tanda
    // sale sin nada de eso y la nota del CV es la de los criterios, como antes.
    private final com.renaser.ai.ai_engine.perfilintegral.service.LoBuscadoEnElCv loBuscado;
    // El recorrido de la vacante (V95): qué etapas pesan en ella y en qué orden van.
    private final com.renaser.ai.ai_engine.vacante.service.RecorridoDeLaVacante recorridos;

    // El orden de la tanda. Manda el grupo, no la nota: quien llega a la nota arrastrando un
    // riesgo crítico no va por delante de quien llega sin ninguno, y ordenar por número
    // escondería justo eso. Lo que no tiene grupo va al final, no arriba.
    private static final List<String> ORDEN_GRUPO =
            List.of("ALTA", "POTENCIAL_CON_RIESGO", "NO_PRIORIZADO", "INCOMPATIBLE");

    @Override
    public PerfilIntegralResponse ver(ContextoUsuario quien, Long postulacionId) {
        Postulacion postulacion = laVisible(quien, postulacionId, "ver_perfil_integral");
        PerfilTalento perfil = perfiles.findByPostulacionId(postulacionId).orElse(null);

        // Los ocho criterios del currículum mandan el orden y el máximo de cada uno. Se
        // parte de ellos y no de las notas: así un criterio sin calificar se ve como un
        // hueco, en vez de desaparecer de la lista como si no existiera.
        Map<Long, NotaCriterio> notaPorCriterio = notasCriterio.findByPostulacionId(postulacionId)
                .stream()
                .collect(Collectors.toMap(NotaCriterio::getCriterioId, Function.identity(),
                        (a, b) -> a));
        Map<Long, BigDecimal> pesos = pesosDe(postulacion);
        List<NotaCriterioResponse> notas = criterios
                .findByEtapaCodigoAndVersionPlantillaPruebaIdIsNullOrderByOrden(ETAPA).stream()
                .map(c -> pintarNota(c, notaPorCriterio.get(c.getId()), pesos.get(c.getId())))
                .toList();

        List<HallazgoResponse> lista = perfil == null ? List.of()
                : hallazgos.findByPerfilTalentoId(perfil.getId()).stream()
                        // Un hallazgo con la marca del anonimizador habla de un dato que la IA
                        // no vio: no se enseña (spec la-ia-sabe-que-dia-es-hoy).
                        .filter(h -> !AnonimizadorCv.traeLaMarca(h.getDescripcion())
                                && !AnonimizadorCv.traeLaMarca(h.getEvidencia())
                                && !AnonimizadorCv.traeLaMarca(h.getSugerencia()))
                        .map(h -> new HallazgoResponse(h.getTipo(), h.getDescripcion(),
                                h.getEvidencia(), h.isEsCanalizable(), h.getSugerencia()))
                        .toList();

        List<AlertaResponse> avisos = alertas.findByPostulacionId(postulacionId).stream()
                .map(a -> new AlertaResponse(a.getTipo(), a.getDescripcion(), a.getCreadoEn()))
                .toList();

        BigDecimal notaDeEtapa = notasEtapa.findByPostulacionIdAndEtapaCodigo(postulacionId, ETAPA)
                .map(NotaEtapa::getPuntaje).orElse(null);

        return new PerfilIntegralResponse(
                postulacionId,
                estadoDeLaCalificacion(postulacion, perfil),
                // El resumen con la marca del anonimizador tampoco se enseña tal cual, como en el
                // informe de la evaluación.
                perfil == null || AnonimizadorCv.traeLaMarca(perfil.getResumen()) ? null : perfil.getResumen(),
                perfil == null ? null : perfil.getAdecuacion(),
                perfil == null ? null : perfil.getPotencial(),
                perfil == null ? null : perfil.getAltoRendimiento(),
                perfil == null ? null : perfil.getConfianzaEvidencia(),
                notaDeEtapa,
                perfil == null ? null : perfil.getActualizadoEn(),
                lista, notas, avisos);
    }

    @Override
    @Transactional
    public CalificacionEncoladaResponse recalificar(ContextoUsuario quien, Long postulacionId) {
        Postulacion postulacion = laQueSePuedeTocar(quien, postulacionId, "ajustar_nota");

        // Sin evaluación entregada no hay respuestas que calificar ni nota de lo cerrado
        // sobre la que apoyarse: encolar aquí solo produciría un trabajo condenado a fallar.
        if (postulacion.getEvaluacionId() == null) {
            throw new IllegalStateException(
                    "Esta postulación todavía no tiene evaluación: no hay nada que calificar");
        }

        // Primero lo que falte (huecos, fallos); si no falta nada, se rehace el evaluador
        // igualmente: quien pide RE-calificar quiere notas nuevas, no que le digan que las
        // viejas ya existen. Es la palanca de la calibración: cambia una señal, se pide
        // esto, y las mismas respuestas se puntúan con la señal nueva.
        boolean encolado = cola.encolarPerfilIntegral(postulacionId)
                || cola.reencolarEvaluador(postulacionId);
        if (!encolado) {
            return new CalificacionEncoladaResponse("SIN_CAMBIOS",
                    "Hay un trabajo de calificación en marcha ahora mismo: cuando termine, "
                            + "vuelve a pedirla si hace falta.");
        }
        return new CalificacionEncoladaResponse("ENCOLADA",
                "La calificación quedó en cola. Tarda decenas de segundos: "
                        + "consulta el perfil para ver cuándo termina.");
    }

    @Override
    @Transactional
    public CalificacionEncoladaResponse cribarCv(ContextoUsuario quien, Long postulacionId) {
        Postulacion postulacion = laQueSePuedeTocar(quien, postulacionId, "ajustar_nota");

        // Lo único indispensable. Sin archivo el agente se plantaría al pedir el texto, y
        // más vale decirlo aquí que gastar tres reintentos para llegar a la misma frase.
        cvs.findByPostulacionId(postulacionId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Currículum", "postulación", postulacionId));

        // Una postulación cerrada no se vuelve a calificar. Da igual que tenga currículum:
        // el candidato se retiró, no continuó o ya está contratado, y calificarlo lo
        // devolvería a «por confirmar» —a la bandeja de alguien— además de pagar el modelo.
        if (cerrados().contains(postulacion.getEstadoCodigo())) {
            throw new IllegalStateException(
                    "Esta postulación ya está cerrada («" + postulacion.getEstadoCodigo()
                            + "»): no se vuelve a calificar");
        }

        // La misma regla que la tanda (08/12/2026): con preguntas propias o el banco
        // CAZATALENTOS sin entregar, cribar le sacaría de su turno y le armaría una nota sin
        // sus respuestas. 409 con el motivo, como los demás rechazos de este botón. El banco
        // sin método sigue cribando el currículum a solas.
        String sinEntregar = respondiendoSuEvaluacion(List.of(postulacion)).get(postulacionId);
        if (sinEntregar != null) {
            throw new IllegalStateException(VENCIDA.equals(sinEntregar)
                    ? "Su evaluación venció sin entregarse: no se le califica sin sus respuestas"
                    : "Está respondiendo su evaluación: se calificará al entregarla");
        }

        if (!cola.encolarCribaCv(postulacionId)) {
            return new CalificacionEncoladaResponse("SIN_CAMBIOS",
                    "No había nada que cribar: o el currículum ya está leído, o hay un "
                            + "trabajo en marcha ahora mismo.");
        }
        // Como en la tanda, a quien ya salió del Perfil Integral no se le arrastra hacia
        // atrás: el botón es una decisión de alguien y se califica, pero sigue donde está (el
        // retrato tampoco lo mueve: ver PuenteCalificacionIaImpl.cerrarPerfilIntegral).
        if (maquina.sigueEnLaEtapa(postulacion, "PERFIL_INTEGRAL")) {
            moverACalificando(postulacion);
        }
        auditoria.registrar(quien.organizacionId(), quien, "cribar_cv",
                "postulacion", postulacionId, null, Map.of(), null);
        return new CalificacionEncoladaResponse("ENCOLADA",
                "La criba del currículum quedó en cola. Tarda decenas de segundos: "
                        + "consulta el ranking de la vacante para ver cuándo termina.");
    }

    @Override
    @Transactional
    public PasadaEncolada calificarTanda(ContextoUsuario quien, Long vacanteId) {
        Vacante vacante = vacanteVisible(quien, vacanteId, "ajustar_nota");
        /*
         * ⚠️ Una archivada no encola trabajo, aunque ese trabajo acabara sin mover a nadie.
         *
         * Aquí no hay a quién calificar —archivar exige que no quede nadie en carrera— así que
         * la pasada saldría vacía y el daño sería cero. Lo que no sería cero es la fila de
         * auditoría: quedaría una acción escrita sobre una vacante que la pantalla declara de
         * solo lectura, y la trazabilidad de una archivada es justo lo que archivar promete
         * conservar intacta. Se rechaza como las demás mutaciones.
         */
        VacanteArchivada.exigirQueNoLoEste(vacante);
        Set<String> cerrados = cerrados();
        List<Postulacion> suyas = postulaciones.findByVacanteIdOrderByCreadoEnDesc(vacanteId);
        List<Long> ids = suyas.stream().map(Postulacion::getId).toList();

        // Con qué pasada está cada uno y quién tiene currículum, para la tanda entera y no
        // dentro del bucle. Es la misma tanda que pinta el ranking —crece con los candidatos
        // que se apunten— y preguntarlo por fila costaba dos consultas por persona antes
        // siquiera de decidir si se le encola.
        Map<Long, ColaCalificacionIa.Estado> enCola = cola.estadoDe(ids);
        Map<Long, Cv> cvPorPostulacion = porPostulacion(cvs.findByPostulacionIdIn(ids),
                Cv::getPostulacionId);
        Map<Long, String> sinEntregar = respondiendoSuEvaluacion(suyas);

        int encolados = 0;
        int respondiendo = 0;
        int vencidas = 0;
        for (Postulacion p : suyas) {
            // Una tanda no es «todo el mundo que tenga currículum». Quien se retiró, quien
            // no continuó y quien ya está contratado siguen en la vacante, y barrerla sin
            // mirar el estado los devolvía a «por confirmar» pagando el modelo por el camino.
            if (cerrados.contains(p.getEstadoCodigo())) {
                continue;
            }
            /*
             * ⚠️ **A quien ya salió del Perfil Integral se le califica, pero NO se le mueve.**
             *
             * `moverACalificando` empuja a «calificando» a cualquiera que no esté ya ahí o
             * en «por confirmar» — y eso incluye a quien está rindiendo la prueba con el
             * reloj corriendo. Antes no se notaba porque este bucle se saltaba a todo el que
             * tuviera cualquier nota; ahora alcanza a quien tiene una nota vieja de la
             * pasada barata o a quien falló, y esa gente puede haber avanzado ya. Arrastrarla
             * hacia atrás le quita al candidato un turno que ya le habían dado.
             *
             * Se sale del todo y no solo se omite el movimiento: recalificar el Perfil
             * Integral de quien ya está en otra etapa es rehacer una nota que la vacante ya
             * dio por buena. Para eso está el botón de su ficha, que es una decisión de
             * alguien, con nombre y apellido.
             */
            if (!maquina.sigueEnLaEtapa(p, "PERFIL_INTEGRAL")) {
                continue;
            }
            // Quien ya tiene la nota definitiva no se vuelve a calificar: repetirlo cuesta lo
            // mismo y no cambia nada. Quien solo tiene la de la pasada barata que se retiró en
            // la V53 SÍ entra: aquella era provisional y aquí cuenta como no tener nota.
            ColaCalificacionIa.Estado estado = enCola.get(p.getId());
            String pasada = estado == null ? null : estado.pasada();
            if (PASADA_DEFINITIVA.equals(pasada) || !cvPorPostulacion.containsKey(p.getId())) {
                continue;
            }
            /*
             * ⚠️ **Quien está respondiendo un banco que se califica por preguntas no entra en la
             * tanda** (08/12/2026). Con preguntas propias (PUNTOS) o con el banco CAZATALENTOS
             * (CRITERIOS) y la evaluación sin entregar, la tanda le sacaba de su turno —de
             * PERFIL_TURNO_CANDIDATO a «calificando» y, al acabar el retrato, a «por confirmar»
             * con su correo— y le armaba una nota sin sus respuestas: así salieron las 24 notas
             * de las vacantes 22, 23 y 26 (ver la V99). Se queda en su turno, sin nota y sin
             * aviso; se le califica entero cuando entregue.
             *
             * El banco sin método no entra en esta regla: ahí la criba del currículum a solas
             * de quien aún no respondió es una función querida (FlujoCalificacionIaIT), y su
             * nota no suma ceros por lo no respondido.
             */
            String estadoEvaluacion = sinEntregar.get(p.getId());
            if (estadoEvaluacion != null) {
                if (VENCIDA.equals(estadoEvaluacion)) {
                    vencidas++;
                } else {
                    respondiendo++;
                }
                continue;
            }
            // Se cuenta lo que de verdad quedó en la cola, no lo que se intentó. Antes se
            // sumaba siempre, así que un segundo clic respondía «43 en cola» sin haber
            // encolado a nadie, y eso mismo quedaba escrito en la auditoría.
            if (!cola.encolarCribaFina(p.getId())) {
                continue;
            }
            moverACalificando(p);
            encolados++;
        }
        auditoria.registrar(quien.organizacionId(), quien, "calificar_tanda",
                "vacante", vacanteId, null, Map.of("candidatos", String.valueOf(encolados)), null);
        return new PasadaEncolada("ENCOLADA", encolados,
                mensajeDeLaTanda(vacante.getTitulo(), encolados, respondiendo, vencidas));
    }

    /**
     * Lo que se contesta a «Calificar la tanda». Sin encolados y con gente sin entregar no se
     * dice «no había nadie sin calificar»: sí la hay, solo que todavía no se la puede calificar.
     */
    static String mensajeDeLaTanda(String vacante, int encolados, int respondiendo, int vencidas) {
        StringBuilder m = new StringBuilder();
        if (encolados > 0) {
            m.append(encolados).append(encolados == 1 ? " currículum en cola." : " currículums en cola.")
                    .append(" Tarda alrededor de un minuto y ")
                    .append("medio por cada diez: vuelve a mirar el ranking en un rato.");
        } else if (respondiendo + vencidas == 0) {
            m.append("No había nadie sin calificar en «").append(vacante).append("».");
        } else {
            m.append("No se encoló a nadie en «").append(vacante).append("».");
        }
        if (respondiendo > 0) {
            m.append(' ').append(respondiendo).append(respondiendo == 1
                    ? " persona sigue respondiendo su evaluación: se calificará al entregarla."
                    : " personas siguen respondiendo su evaluación: se calificarán al entregarla.");
        }
        if (vencidas > 0) {
            m.append(' ').append(vencidas).append(vencidas == 1
                    ? " persona tiene la evaluación vencida sin entregar: no se le califica sin sus respuestas."
                    : " personas tienen la evaluación vencida sin entregar: no se les califica sin sus respuestas.");
        }
        return m.toString();
    }

    private static final String VENCIDA = "VENCIDA";

    /** Los métodos de banco que se califican por preguntas: sin respuestas no hay nota. */
    private static final Set<String> SE_CALIFICAN_POR_PREGUNTAS = Set.of("PUNTOS", "CRITERIOS");

    /**
     * Las postulaciones con una evaluación de preguntas propias o del banco CAZATALENTOS
     * todavía sin entregar, con el estado de esa evaluación (PENDIENTE, EN_CURSO o VENCIDA).
     * En bloque: dos consultas para toda la tanda. Sin evaluación o con el banco sin método,
     * no salen.
     */
    private Map<Long, String> respondiendoSuEvaluacion(List<Postulacion> suyas) {
        Map<Long, Long> postulacionDeEvaluacion = suyas.stream()
                .filter(p -> p.getEvaluacionId() != null)
                .collect(Collectors.toMap(Postulacion::getEvaluacionId, Postulacion::getId, (a, b) -> a));
        if (postulacionDeEvaluacion.isEmpty()) {
            return Map.of();
        }
        Map<Long, Long> versionDeLaSinEntregar = new java.util.HashMap<>();
        Map<Long, String> estadoDeLaEvaluacion = new java.util.HashMap<>();
        evaluaciones.findAllById(postulacionDeEvaluacion.keySet()).forEach(e -> {
            if (e.getVersionBancoNivelId() != null && !"TERMINADA".equals(e.getEstado())) {
                versionDeLaSinEntregar.put(e.getId(), e.getVersionBancoNivelId());
                estadoDeLaEvaluacion.put(e.getId(), e.getEstado());
            }
        });
        if (versionDeLaSinEntregar.isEmpty()) {
            return Map.of();
        }
        Set<Long> porPreguntas = new java.util.HashSet<>();
        versionesBanco.findAllById(new java.util.HashSet<>(versionDeLaSinEntregar.values()))
                .forEach(v -> {
                    // Sin método es nulo, y Set.of no admite contains(null).
                    if (v.getMetodoCalificacion() != null
                            && SE_CALIFICAN_POR_PREGUNTAS.contains(v.getMetodoCalificacion())) {
                        porPreguntas.add(v.getId());
                    }
                });
        Map<Long, String> salida = new java.util.HashMap<>();
        versionDeLaSinEntregar.forEach((evaluacionId, version) -> {
            if (porPreguntas.contains(version)) {
                salida.put(postulacionDeEvaluacion.get(evaluacionId),
                        estadoDeLaEvaluacion.get(evaluacionId));
            }
        });
        return salida;
    }

    @Override
    @Transactional
    public CalificacionEncoladaResponse volverABuscarEnElCv(ContextoUsuario quien, Long postulacionId) {
        Postulacion postulacion = laQueSePuedeTocar(quien, postulacionId, "ajustar_nota");
        Vacante vacante = vacantes.findByIdAndOrganizacionId(postulacion.getVacanteId(),
                        quien.organizacionId())
                .orElseThrow(() -> new ResourceNotFoundException("Postulación", "id", postulacionId));
        // Con la vacante cerrada o archivada lo ya buscado se sigue viendo, pero no se vuelve a
        // buscar: la tanda quedó como estaba al cerrarse.
        VacanteArchivada.exigirQueNoLoEste(vacante);
        if ("CERRADA".equals(vacante.getEstado())) {
            throw new IllegalStateException(
                    "La vacante está cerrada: ya no se vuelve a buscar en los CV");
        }
        if (loBuscado == null || loBuscado.vigentes(vacante.getId()).isEmpty()) {
            throw new IllegalStateException(
                    "Esta vacante no tiene nada en «Qué buscar en el CV»: no hay qué buscar");
        }
        if (!cola.buscarDeNuevoEnElCv(postulacionId)) {
            return new CalificacionEncoladaResponse("SIN_CAMBIOS",
                    "Ya se está buscando en su CV: cuando termine, se verá en la ficha.");
        }
        auditoria.registrar(quien.organizacionId(), quien, "volver_a_buscar_en_el_cv",
                "postulacion", postulacionId, null, Map.of(), null);
        return new CalificacionEncoladaResponse("ENCOLADA",
                "La búsqueda quedó en cola. Tarda unos segundos: vuelve a mirar la ficha en un rato.");
    }

    /**
     * Deja el estado diciendo la verdad mientras la IA trabaja.
     *
     * <p>Si se quedara en PERFIL_TURNO_CANDIDATO, la bandeja seguiría pidiéndole algo al
     * candidato que ya nadie espera.
     */
    private void moverACalificando(Postulacion p) {
        if (!"PERFIL_CALIFICANDO".equals(p.getEstadoCodigo())
                && !"PERFIL_POR_CONFIRMAR".equals(p.getEstadoCodigo())) {
            maquina.transicionar(p, "PERFIL_CALIFICANDO", null, null, true, false, null);
        }
    }

    /** El estado en el que le toca al candidato responder su evaluación. */
    private static final String LE_TOCA = "PERFIL_TURNO_CANDIDATO";

    /** Lo que se contesta al pedir reabrir con la vacante ya cerrada (V78). */
    static final String VACANTE_CERRADA_NO_SE_REABRE =
            "La vacante está cerrada: su evaluación ya no se puede reabrir";

    @Override
    @Transactional
    public com.renaser.ai.ai_engine.perfilintegral.dto.DtosPerfilIntegral.EvaluacionReabierta
            reabrirEvaluacion(ContextoUsuario quien, Long postulacionId, String motivo) {

        if (motivo == null || motivo.isBlank()) {
            throw new IllegalArgumentException("Reabrir una evaluación exige un motivo escrito");
        }

        Postulacion postulacion = postulaciones.findByIdAndOrganizacionId(
                        postulacionId, quien.organizacionId())
                .orElseThrow(() -> new ResourceNotFoundException("Postulación", "id", postulacionId));
        // Antes que «ya terminó»: una eliminada no existe, y eso es un 404 (V60).
        alcanceVacante.exigirQueSuVacanteSigaExistiendo(postulacion);

        if (maquina.yaTermino(postulacion)) {
            throw new IllegalStateException("Esta postulación ya terminó: no se le reabre nada");
        }
        if (postulacion.getEvaluacionId() == null) {
            throw new IllegalStateException("Esta postulación no tiene evaluación que reabrir");
        }
        // La vacante, bloqueada y antes que la evaluación (V78): la evaluación dura hasta que
        // la vacante se cierre, así que con la vacante cerrada no hay hasta cuándo reabrirla. El
        // cierre la bloquea también: si llega a la vez, uno espera al otro, y si reabrir va
        // primero, el cierre encuentra la evaluación abierta y la vence como a las demás.
        boolean cerrada = vacantes.bloquear(postulacion.getVacanteId(), postulacion.getOrganizacionId())
                .map(v -> "CERRADA".equals(v.getEstado()))
                .orElse(false);
        if (cerrada) {
            throw new IllegalStateException(VACANTE_CERRADA_NO_SE_REABRE);
        }

        var evaluacion = evaluaciones.findById(postulacion.getEvaluacionId())
                .orElseThrow(() -> new IllegalStateException(
                        "La postulación apunta a una evaluación que no existe"));

        // Una entregada no se reabre. Su nota ya pudo usarse para decidir, y volver a abrirla
        // dejaría esa decisión apoyada en algo que después cambió.
        if ("TERMINADA".equals(evaluacion.getEstado())) {
            throw new IllegalStateException(
                    "Esa evaluación ya fue entregada: reabrirla invalidaría su nota");
        }

        String venceAntes = String.valueOf(evaluacion.getVenceEn());

        // Si ya la había empezado se respeta: vuelve a EN_CURSO y conserva lo respondido. Sin
        // fecha, como nace: dura hasta que la vacante se cierre (V78).
        evaluacion.setEstado(evaluacion.getIniciadaEn() == null ? "PENDIENTE" : "EN_CURSO");
        evaluacion.setVenceEn(null);
        evaluaciones.save(evaluacion);

        if (!LE_TOCA.equals(postulacion.getEstadoCodigo())) {
            maquina.transicionar(postulacion, LE_TOCA, quien, motivo, false, false, null);
        }

        auditoria.registrar(postulacion.getOrganizacionId(), quien,
                "reabrir_evaluacion", "postulacion", postulacion.getId(),
                java.util.Map.of("venceEn", venceAntes),
                java.util.Map.of("venceEn", "hasta que la vacante se cierre"),
                motivo);

        return new com.renaser.ai.ai_engine.perfilintegral.dto.DtosPerfilIntegral.EvaluacionReabierta(
                postulacion.getId(), postulacion.getEstadoCodigo(), null);
    }


    @Override
    @Transactional(readOnly = true)
    public RankingVacante ranking(ContextoUsuario quien, Long vacanteId) {
        // La criba fina y todo lo anterior a las etapas dependen de esta firma:
        // siempre es la nota de la preselección.
        return ranking(quien, vacanteId, ETAPA);
    }

    @Override
    @Transactional(readOnly = true)
    public RankingVacante ranking(ContextoUsuario quien, Long vacanteId, String etapaCodigo) {
        // Un llamador interno que pase nulo quiere el ranking de siempre, no un 500.
        String etapa = etapaCodigo == null ? ETAPA : etapaCodigo;
        // Primero quien mira, despues que mira: el alcance se comprueba antes de
        // contestar nada, aunque sea un catalogo que ese permiso ya deja ver.
        Vacante vacante = vacanteVisible(quien, vacanteId, "ver_embudo");
        // La preseleccion no se valida: es la etapa de siempre y validarla seria
        // una consulta extra en cada apertura del ranking.
        if (!ETAPA.equals(etapa) && !etapasCatalogo.existsById(etapa)) {
            throw new IllegalArgumentException(
                    "No existe la etapa «" + etapa + "». Las que puntúan: "
                            + etapasCatalogo.findAllByOrderByOrdenAsc().stream()
                                    .map(Etapa::getCodigo)
                                    .collect(Collectors.joining(", ")));
        }
        Puesto puesto = puestos.findById(vacante.getPuestoId()).orElse(null);

        // Los pesos son los de la versión de la vacante, no los de la última publicada: una
        // nota de hace tres meses tiene que seguir explicándose con los pesos de entonces.
        Map<Long, BigDecimal> pesos = puesto == null ? Map.of()
                : pesosCriterio.findByVersionPesosIdAndNivelPuestoCodigo(
                                vacante.getVersionPesosId(), puesto.getNivelPuestoCodigo()).stream()
                        .collect(Collectors.toMap(PesoCriterio::getCriterioId,
                                PesoCriterio::getPeso, (a, b) -> a));

        List<Criterio> delCurriculum =
                criterios.findByEtapaCodigoAndVersionPlantillaPruebaIdIsNullOrderByOrden(ETAPA);
        Set<Long> idsDelCurriculum =
                delCurriculum.stream().map(Criterio::getId).collect(Collectors.toSet());
        Map<String, String> nombreEstado = estados.findAllByOrderByOrden().stream()
                .collect(Collectors.toMap(EstadoPostulacion::getCodigo,
                        EstadoPostulacion::getNombre, (a, b) -> a));

        List<Postulacion> suyas = postulaciones.findByVacanteIdOrderByCreadoEnDesc(vacanteId);
        List<Long> ids = suyas.stream().map(Postulacion::getId).toList();

        // ============================================================================
        // Todo lo de la tanda, en bloque.
        //
        // Antes esto pedía once cosas por candidato dentro del bucle. Con cien postulantes
        // eran más de mil consultas para pintar una pantalla, y justamente esta pantalla
        // existe para mirar la tanda entera de una vez. Ahora son once consultas en total,
        // no once por fila: cada una trae lo de todos y el bucle solo busca en memoria.
        // ============================================================================
        Map<Long, DatoCv> fichas = porPostulacion(datosCv.findByPostulacionIdIn(ids),
                DatoCv::getPostulacionId);
        Map<Long, ColaCalificacionIa.Estado> estados = cola.estadoDe(ids);
        Map<Long, PerfilTalento> perfilPorPostulacion =
                porPostulacion(perfiles.findByPostulacionIdIn(ids), PerfilTalento::getPostulacionId);
        Map<Long, List<HallazgoPerfil>> hallazgosPorPerfil = hallazgos
                .findByPerfilTalentoIdIn(perfilPorPostulacion.values().stream()
                        .map(PerfilTalento::getId).toList()).stream()
                .collect(Collectors.groupingBy(HallazgoPerfil::getPerfilTalentoId));
        /*
          Las columnas de la pestaña «Prueba del puesto» son las de SU rúbrica, no los ocho
          del currículum. Hasta aquí las cinco pestañas enseñaban las mismas ocho columnas,
          que en la técnica eran ocho criterios del CV con pinta de ser de la prueba.

          Dos consultas para la tanda entera —los intentos, y las rúbricas de las versiones
          que aparezcan—, nunca una por fila: es la misma regla que sigue todo lo de arriba.
          Fuera de esa etapa el mapa se queda vacío y no se consulta nada.
        */
        boolean laTecnica = ETAPA_TECNICA.equals(etapa);
        /*
          Los intentos de la tanda se piden UNA vez y sostienen dos cosas: con qué rúbrica se
          midió a cada quien —que es para lo que existían— y en qué punto está su prueba, que
          es lo que la columna Nota necesita para no decir lo mismo en tres casos distintos.

          Antes esta consulta vivía dentro de `rubricasDeLaPrueba`. Sale de ahí para no
          repetirla: dos usos, una sola ida a la base.
        */
        Map<Long, IntentoPrueba> intentoPorPostulacion =
                laTecnica ? intentosDeLaTanda(vacante, ids) : Map.of();
        Map<Long, List<Criterio>> rubricaPorPostulacion =
                laTecnica ? rubricasDeLaPrueba(intentoPorPostulacion) : Map.of();
        /*
          La prueba escrita en el editor (V67): sus columnas son sus criterios, por id, y la
          cuenta de toda la tanda va en bloque.

          Quien la dejó vencer sin completar SÍ sale en esta pestaña desde la V89, sin nota y
          con «No la completó»: el panel la enseña solo en «Toda la tanda». Ya no hay lista
          aparte. Lo que le faltó se cuenta aquí, en bloque, para el texto de la celda.
        */
        Instant ahora = Instant.now();
        Map<Long, String> queLeFalto = laTecnica ? queLeFaltoALaTanda(intentoPorPostulacion) : Map.of();
        Map<Long, com.renaser.ai.ai_engine.prueba.service.CalificacionDeLaPruebaPropia.Resultado>
                pruebaDelEditor = laTecnica ? pruebasDelEditor(intentoPorPostulacion) : Map.of();
        // Las preguntas propias del Perfil Integral (V66), una columna por criterio del banco.
        Map<Long, CalificacionPorPuntos.Resultado> bancoPorPostulacion =
                ETAPA.equals(etapa) && vacante.tienePreguntasPropias() ? bancoDeLaTanda(suyas) : Map.of();
        // «Recalificando con la guía nueva»: la de la prueba en su pestaña, la de las
        // preguntas propias en la del Perfil Integral.
        Map<Long, ColaCalificacionIa.Seguimiento> recalificacion = laTecnica
                ? cola.recalificacionDePrueba(ids)
                : !bancoPorPostulacion.isEmpty() ? cola.recalificacionDe(ids) : Map.of();

        Map<Long, List<NotaCriterio>> notasPorPostulacion = notasCriterio.findByPostulacionIdIn(ids)
                .stream().collect(Collectors.groupingBy(NotaCriterio::getPostulacionId));
        Map<Long, NotaEtapa> etapaPorPostulacion = porPostulacion(
                notasEtapa.findByPostulacionIdInAndEtapaCodigo(ids, etapa),
                NotaEtapa::getPostulacionId);
        /*
          Las dos notas que entran en el ponderado, y los pesos con que se mezclan.

          ⚠️ **Solo en la pestaña de la prueba**, que es la única donde la cifra se pinta.
          Fuera de ahí no se consulta nada: eran tres consultas por petición para un dato que
          nadie iba a leer.

          La de la prueba ya está arriba —es la etapa que se está mirando—, así que se pide
          UNA: la del perfil. Para la tanda entera, nunca una por fila; misma regla que todo
          lo de este bloque.

          Los pesos salen de la versión de LA VACANTE y no de la última publicada, por la
          misma razón que los de criterio de más arriba: escribir 40 y 30 en el código daría
          el número equivocado en las vacantes que siguen en la v3, con 57.14/42.86.
        */
        Map<Long, NotaEtapa> perfilPorPostulacionParaPonderar = !laTecnica ? Map.of()
                : porPostulacion(notasEtapa.findByPostulacionIdInAndEtapaCodigo(ids, ETAPA),
                        NotaEtapa::getPostulacionId);
        Map<Long, NotaEtapa> pruebaPorPostulacion = laTecnica ? etapaPorPostulacion : Map.of();
        Map<String, BigDecimal> pesoDeLaEtapa = !laTecnica ? Map.of() : pesosEtapa
                .findByVersionPesosId(vacante.getVersionPesosId()).stream()
                .collect(Collectors.toMap(PesoEtapa::getEtapaCodigo, PesoEtapa::getPeso, (a, b) -> a));

        Map<Long, Long> alertasPorPostulacion = alertas.findByPostulacionIdIn(ids).stream()
                .collect(Collectors.groupingBy(Alerta::getPostulacionId, Collectors.counting()));
        Map<Long, Cv> cvPorPostulacion = porPostulacion(cvs.findByPostulacionIdIn(ids),
                Cv::getPostulacionId);

        Map<Long, Usuario> usuariosPorId = porId(
                usuarios.findAllById(suyas.stream().map(Postulacion::getUsuarioId).toList()),
                Usuario::getId);
        Map<Long, Persona> personasPorId = porId(
                personas.findAllById(usuariosPorId.values().stream()
                        .map(Usuario::getPersonaId).filter(Objects::nonNull).toList()),
                Persona::getId);
        Map<Long, Archivo> archivosPorId = porId(
                archivos.findAllById(cvPorPostulacion.values().stream()
                        .map(Cv::getArchivoOriginalId).filter(Objects::nonNull).toList()),
                Archivo::getId);

        // La ciudad, en el mismo bloque y por la misma razón que todo lo de arriba: son
        // dos consultas para la tanda entera —las provincias de todos, y los departamentos
        // de esas provincias— en vez de dos por fila.
        Map<String, String> ciudades = ciudadesDe(personasPorId.values());

        /*
         * La pretensión pide DOS llaves, y las dos por el mismo motivo: que el dato no llegue
         * a existir en la memoria de esta petición.
         *
         * La primera es el permiso, de siempre: solo Dirección la ve, para que el sueldo no
         * pese al calificar (V36).
         *
         * ⚠️ **La segunda es que ESTA vacante publique lo que paga**, y cierra un hueco que
         * era anterior a la V55 y que la V55 ensanchó.
         *
         * El trato dice que quien no enseña su sueldo no le exige al candidato el suyo — pero
         * el ranking seguía leyendo la banda del perfil, que es de la plataforma y no de
         * ninguna empresa. Así, una vacante con el sueldo oculto veía lo que esa persona
         * había escrito en su perfil; y desde la V55, lo que el perfil guarda puede ser
         * exactamente la cifra que declaró a OTRA empresa, la que sí enseñó lo suyo. Cobrar
         * por un lado lo que no se paga por el otro es el desequilibrio entero, dando un
         * rodeo.
         *
         * Con esta línea la reciprocidad deja de ser una regla del formulario de postular y
         * pasa a ser una regla del sistema: si no enseñas lo que pagas, no ves lo que piden.
         * Y hace verdad el aviso que el panel ya pinta en esas vacantes —«a nadie se le pidió
         * la suya»—, que hasta ahora convivía con una columna que sí traía cifras.
         */
        boolean laVacanteEnsenaSuSueldo = Remuneracion.laEnsena(vacante);
        boolean puedeVerPretension = quien.tiene("ver_pretension") && laVacanteEnsenaSuSueldo;
        Map<Long, PerfilCandidato> perfilPorPersona = puedeVerPretension
                ? perfilesCandidato.findByPersonaIdIn(personasPorId.keySet().stream().toList())
                        .stream().collect(Collectors.toMap(PerfilCandidato::getPersonaId,
                                Function.identity(), (a, b) -> a))
                : Map.of();

        /*
         * Las reseñas de empresas (V63), en bloque y en la misma petición que todo lo demás:
         * el promedio de toda la tanda en una consulta, nunca una por fila.
         *
         * ⚠️ Solo se consultan con `ver_resenas_candidato` Y alcance sobre ESTA vacante: sin
         * permiso, el dato no llega a existir en esta respuesta. Y solo se pintan: el orden
         * de abajo, las notas, el Excel y el pase automático no las leen.
         */
        /*
         * «Qué buscar en el CV» (V80), también en bloque: las líneas vigentes, lo guardado de la
         * tanda y en qué punto va el trabajo de cada uno. Sin líneas no se consulta nada más y
         * ninguna fila trae nada nuevo. La frase, la nota y la pregunta solo viajan con el permiso
         * de abrir la ficha, que es donde se leen.
         */
        List<LoBuscadoEnElCv.LineaVigente> lineasVigentes =
                loBuscado == null ? List.of() : loBuscado.vigentes(vacanteId);
        BigDecimal pesoBusqueda = lineasVigentes.isEmpty() ? null
                : loBuscado.pesoDe(vacante.getVersionPesosId());
        Map<Long, LoBuscadoEnElCv.DeUnaPersona> buscadoPorPostulacion = lineasVigentes.isEmpty()
                ? Map.of() : loBuscado.deLaTanda(lineasVigentes, ids);
        Map<Long, String> comoVaLaBusqueda = lineasVigentes.isEmpty()
                ? Map.of() : cola.comoVaLaBusqueda(ids);
        boolean conDetalleDeLaBusqueda = quien.tiene("abrir_ficha_candidato");

        boolean puedeVerResenas = puedeVerResenasDe(quien, vacante);
        Map<Long, com.renaser.ai.ai_engine.resena.dto.DtosResena.PromedioResenas> resenasPorPersona =
                puedeVerResenas ? resenas.promediosDe(personasPorId.keySet()) : Map.of();

        List<FilaRanking> filas = new ArrayList<>();
        int calificados = 0, enCurso = 0, fallidos = 0, conFina = 0;

        for (Postulacion p : suyas) {
            ColaCalificacionIa.Estado estado = estados.get(p.getId());
            String comoVa = estado == null ? "SIN_EMPEZAR" : estado.comoVa();
            if ("TERMINADA".equals(comoVa)) calificados++;
            else if ("EN_CURSO".equals(comoVa)) enCurso++;
            else if ("FALLIDA".equals(comoVa)) fallidos++;

            String pasada = estado == null ? null : estado.pasada();
            if ("FINA".equals(pasada)) conFina++;

            PerfilTalento perfil = perfilPorPostulacion.get(p.getId());
            List<HallazgoPerfil> suyos = perfil == null ? List.of()
                    : hallazgosPorPerfil.getOrDefault(perfil.getId(), List.of());

            Map<Long, NotaCriterio> notaPorCriterio = notasPorPostulacion
                    .getOrDefault(p.getId(), List.of()).stream()
                    .collect(Collectors.toMap(NotaCriterio::getCriterioId, Function.identity(),
                            (a, b) -> a));
            /*
              En la prueba del puesto reparte los cien puntos la propia rúbrica —`puntos` de
              cada criterio—, no `peso_criterio`, que solo tiene filas para los ocho globales
              del CV y aquí devolvería nulo en todas. Es además el mismo número que ya usa la
              ficha para decir «lo que más pesa»: si divergieran, la tabla y el párrafo de
              debajo se contradirían en la misma pantalla.
            */
            /*
              ⚠️ **En la etapa técnica las columnas NUNCA son las del currículum**, ni
              siquiera cuando esta fila no tiene rúbrica que enseñar. Quien aún no ha
              rendido —o rinde el cuestionario técnico, que no tiene rúbrica— sale sin
              criterios, y eso es un hueco honesto: caer a los ocho del CV pintaría ocho
              columnas del currículum bajo una cabecera que dice «prueba».
            */
            List<Criterio> suRubrica = laTecnica
                    ? rubricaPorPostulacion.getOrDefault(p.getId(), List.of())
                    : delCurriculum;
            /*
              El peso: en la prueba lo reparte la propia rúbrica —los `puntos` de cada
              criterio, que suman 100—, y en el currículum `peso_criterio`, que solo tiene
              filas para los ocho globales y aquí devolvería nulo en todas. Los `puntos` son
              además el mismo número con el que la ficha dice «lo que más pesa»: si
              divergieran, la tabla y el párrafo de debajo se contradirían en la misma
              pantalla.
            */
            List<NotaCriterioResponse> notas = new ArrayList<>(suRubrica.stream()
                    .map(c -> pintarNota(c, notaPorCriterio.get(c.getId()),
                            laTecnica ? c.getPuntos() : pesos.get(c.getId())))
                    .toList());
            var delEditor = pruebaDelEditor.get(p.getId());
            if (delEditor != null) {
                notas.addAll(notasDelEditor(delEditor, intentoPorPostulacion.get(p.getId())));
            }
            CalificacionPorPuntos.Resultado delBanco = bancoPorPostulacion.get(p.getId());
            if (delBanco != null) {
                notas.addAll(notasDelBanco(delBanco));
            }
            ColaCalificacionIa.Seguimiento suRecalificacion = recalificacion.get(p.getId());
            boolean recalificando = suRecalificacion != null && "EN_CURSO".equals(suRecalificacion.estado());

            Usuario usuario = usuariosPorId.get(p.getUsuarioId());
            Persona persona = usuario == null ? null : personasPorId.get(usuario.getPersonaId());
            String ciudadCodigo = persona == null ? null : persona.getCiudadUbigeo();
            PerfilCandidato suPerfil = persona == null ? null
                    : perfilPorPersona.get(persona.getId());

            // La nota del CV: los criterios generales y, con la búsqueda terminada, lo buscado con
            // el peso de la versión. La misma cuenta que el Perfil Integral (NotaDelCurriculum).
            BigDecimal criteriosGenerales = NotaDelCurriculum.deLosCriterios(
                    notaPorCriterio.values(), pesos, idsDelCurriculum);
            LoBuscadoEnElCv.DeUnaPersona suBusqueda = buscadoPorPostulacion.get(p.getId());
            BigDecimal loBuscadoDeLaFila = LoBuscadoEnElCv.notaDeLoBuscado(lineasVigentes, suBusqueda);
            BigDecimal notaDelCurriculum = NotaDelCurriculum.combinar(
                    criteriosGenerales, loBuscadoDeLaFila, pesoBusqueda);

            filas.add(new FilaRanking(
                    0,
                    p.getId(),
                    p.getUuid().toString(),
                    nombreDe(persona),
                    usuario == null ? null : usuario.getCorreo(),
                    p.getEstadoCodigo(),
                    nombreEstado.getOrDefault(p.getEstadoCodigo(), p.getEstadoCodigo()),
                    comoVa,
                    pasada,
                    nombreDelArchivo(cvPorPostulacion.get(p.getId()), archivosPorId),
                    idDelArchivo(cvPorPostulacion.get(p.getId()), archivosPorId),
                    pintarDatos(fichas.get(p.getId())),
                    p.getGrupoPrioridad(),
                    etapa(etapaPorPostulacion.get(p.getId())),
                    notaDelCurriculum,
                    perfil == null ? null : perfil.getAdecuacion(),
                    perfil == null ? null : perfil.getPotencial(),
                    perfil == null ? null : perfil.getAltoRendimiento(),
                    perfil == null ? null : perfil.getConfianzaEvidencia(),
                    perfil == null ? null : perfil.getResumen(),
                    (int) suyos.stream().filter(h -> "RIESGO_CRITICO".equals(h.getTipo())).count(),
                    (int) suyos.stream().filter(h -> "FORTALEZA".equals(h.getTipo())).count(),
                    alertasPorPostulacion.getOrDefault(p.getId(), 0L).intValue(),
                    perfil == null ? null : perfil.getActualizadoEn(),
                    notas,
                    // El null se pregunta aquí y no dentro del mapa: un Map.of() vacío
                    // —el de la tanda en la que nadie declaró ciudad— revienta al
                    // buscarle una clave nula, y sin ciudad es el estado normal de quien
                    // creó su cuenta antes de que se pidiera.
                    ciudadCodigo == null ? null : ciudades.get(ciudadCodigo),
                    ciudadCodigo,
                    suPerfil == null ? null : suPerfil.getPretensionMin(),
                    suPerfil == null ? null : suPerfil.getPretensionMax(),
                    suPerfil == null ? null : suPerfil.getPretensionMoneda(),
                    // La declarada al postular aquí. Bajo el MISMO permiso que la del perfil:
                    // es el mismo dato sensible, y dejarla pasar sin permiso porque viaja en
                    // otra columna abriría por la puerta de atrás lo que la V36 cerró.
                    puedeVerPretension ? p.getPretensionMonto() : null,
                    puedeVerPretension ? p.getPretensionMoneda() : null,
                    ponderadoDeLoRendido(perfilPorPostulacionParaPonderar.get(p.getId()),
                            pruebaPorPostulacion.get(p.getId()), notaDelCurriculum,
                            pesoDeLaEtapa),
                    // Solo en la pestaña de la prueba: en las demás la columna Nota no habla
                    // de ella, y traerlo obligaría a una consulta que nadie leería.
                    laTecnica ? estadoDeLaPrueba(p.getId(),
                            etapa(pruebaPorPostulacion.get(p.getId())),
                            intentoPorPostulacion.get(p.getId()), ahora) : null,
                    // Cuándo se postuló, para el filtro de fecha del panel. Nulo en registros
                    // antiguos: el panel los deja fuera de ese filtro y lo avisa.
                    p.getCreadoEn(),
                    // El nulo se pregunta aquí y no dentro del mapa: Map.of() revienta al
                    // buscarle una clave nula, y una fila sin persona es posible.
                    persona == null ? null : resenasPorPersona.get(persona.getId()),
                    recalificando,
                    lineasVigentes.isEmpty() ? null
                            : busquedaDeLaFila(lineasVigentes, suBusqueda,
                                    comoVaLaBusqueda.get(p.getId()), loBuscadoDeLaFila,
                                    criteriosGenerales, conDetalleDeLaBusqueda),
                    laTecnica ? detalleDeLaPrueba(intentoPorPostulacion.get(p.getId()), queLeFalto)
                            : null));
        }

        filas.sort(Comparator
                .comparingInt((FilaRanking f) -> posicionDe(f.grupoPrioridad()))
                .thenComparing(FilaRanking::notaEtapa,
                        Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(FilaRanking::candidato,
                        Comparator.nullsLast(Comparator.naturalOrder())));

        // El número de la fila se pone al final, cuando ya están ordenadas: es la posición
        // en la tanda y no un dato del candidato.
        //
        // Copiar campo a campo es lo que exige un record para cambiar uno solo, y es
        // frágil: dos campos seguidos del mismo tipo intercambiados compilan sin una
        // queja. Por eso ciudad y ciudadCodigo —los dos String y vecinos— van comprobados
        // en su propia prueba, sobre una fila YA numerada.
        List<FilaRanking> numeradas = new ArrayList<>(filas.size());
        for (int i = 0; i < filas.size(); i++) {
            FilaRanking f = filas.get(i);
            numeradas.add(new FilaRanking(i + 1, f.postulacionId(), f.uuid(), f.candidato(),
                    f.correo(), f.estado(), f.estadoNombre(), f.estadoCalificacion(),
                    f.pasada(), f.archivoNombre(), f.archivoId(), f.datos(),
                    f.grupoPrioridad(), f.notaEtapa(), f.notaCurriculum(), f.adecuacion(),
                    f.potencial(), f.altoRendimiento(), f.confianzaEvidencia(), f.resumen(),
                    f.riesgosCriticos(), f.fortalezas(), f.alertas(), f.actualizadoEn(),
                    f.notasCriterio(),
                    f.ciudad(), f.ciudadCodigo(),
                    f.pretensionMin(), f.pretensionMax(), f.pretensionMoneda(),
                    f.pretensionDeclarada(), f.pretensionDeclaradaMoneda(),
                    f.ponderado(), f.estadoPrueba(), f.postuladoEn(), f.resenas(),
                    f.recalificando(), f.busqueda(), f.detallePrueba()));
        }

        return new RankingVacante(vacanteId, vacante.getTitulo(),
                puesto == null ? null : puesto.getNombre(),
                puesto == null ? null : puesto.getNivelPuestoCodigo(),
                numeradas.size(), conFina, calificados, enCurso, fallidos,
                // ⚠️ Viaja el PERMISO, no la conjunción de arriba: el panel tiene que poder
                // decir cuál de los dos motivos deja la columna vacía, y con un solo booleano
                // para los dos casos diría «tu rol no puede verla» a quien sí puede.
                quien.tiene("ver_pretension"), quien.tiene("mover_postulacion"),
                laVacanteEnsenaSuSueldo,
                puedeVerResenas,
                numeradas,
                lineasVigentes.stream().map(LoBuscadoEnElCv.LineaVigente::texto).toList(),
                pesoBusqueda,
                quien.tiene("ajustar_nota"));
    }

    /**
     * «Qué buscar en el CV» de una fila (V80). Lo guardado con las líneas vigentes manda: terminada
     * o CV sin texto. Si no hay nada guardado, lo dice la cola: buscando, fallida, o pendiente —
     * que es también la espera por el tope de IA, y quien todavía no tiene el CV calificado—.
     */
    static BusquedaEnElCv busquedaDeLaFila(List<LoBuscadoEnElCv.LineaVigente> vigentes,
                                           LoBuscadoEnElCv.DeUnaPersona guardada,
                                           String segunLaCola, BigDecimal notaLoBuscado,
                                           BigDecimal criteriosGenerales, boolean conDetalle) {
        String estado;
        if (guardada != null) {
            estado = guardada.estado();
        } else if ("BUSCANDO".equals(segunLaCola) || "FALLIDA".equals(segunLaCola)) {
            estado = segunLaCola;
        } else {
            estado = "PENDIENTE";
        }
        boolean terminada = guardada != null && guardada.terminada();
        List<LineaBuscadaEnElCv> lineas = new ArrayList<>();
        int tiene = 0;
        int menciona = 0;
        for (LoBuscadoEnElCv.LineaVigente linea : vigentes) {
            LoBuscadoEnElCv.Encontrado encontrado = terminada ? guardada.porLinea().get(linea.id()) : null;
            String suEstado = !terminada ? null
                    : encontrado == null ? "NO_APARECE" : encontrado.estado();
            if ("TIENE".equals(suEstado)) {
                tiene++;
            } else if ("MENCIONA".equals(suEstado)) {
                menciona++;
            }
            boolean conTexto = conDetalle && encontrado != null;
            lineas.add(new LineaBuscadaEnElCv(linea.orden(), linea.texto(), suEstado,
                    conTexto ? encontrado.frase() : null,
                    conTexto ? encontrado.nota() : null,
                    conTexto ? encontrado.pregunta() : null));
        }
        return new BusquedaEnElCv(estado, tiene, menciona, vigentes.size(), notaLoBuscado,
                criteriosGenerales, lineas);
    }

    // ============ «No la completó» (V89) ============

    /**
     * Lo que le faltó a cada quien que no completó la prueba del editor, por postulación: «le
     * faltaron 4 preguntas y «Tablero.xlsx»». En bloque para la tanda entera, nunca una cuenta
     * por fila. Si no se puede calcular, el ranking sale igual y la celda no dice qué faltó.
     */
    private Map<Long, String> queLeFaltoALaTanda(Map<Long, IntentoPrueba> intentoPorPostulacion) {
        if (calculoPropio == null) {
            return Map.of();
        }
        List<IntentoPrueba> sinCompletar = intentoPorPostulacion.values().stream()
                .filter(i -> i.esDelEditor() && i.isNoCompletada())
                .toList();
        if (sinCompletar.isEmpty()) {
            return Map.of();
        }
        try {
            var faltas = calculoPropio.loQueFaltaTanda(sinCompletar);
            Map<Long, String> salida = new java.util.HashMap<>();
            sinCompletar.forEach(i -> {
                var falta = faltas.get(i.getId());
                if (falta != null && !falta.nada()) {
                    salida.put(i.getPostulacionId(), falta.dicho());
                }
            });
            return salida;
        } catch (RuntimeException e) {
            log.warn("No se pudo contar lo que les faltó a quienes no completaron la prueba: "
                    + "el ranking sale sin ese detalle", e);
            return Map.of();
        }
    }

    /** Las fechas de su prueba y lo que le faltó, para la celda de la Nota; nulo sin intento. */
    private static DetalleDeLaPrueba detalleDeLaPrueba(IntentoPrueba intento, Map<Long, String> queLeFalto) {
        if (intento == null) {
            return null;
        }
        return new DetalleDeLaPrueba(intento.getIniciadoEn(), intento.getEntregadoEn(),
                intento.getVenceEn(), queLeFalto.get(intento.getPostulacionId()));
    }

    // ============ Las columnas por id (V67) ============

    /** La prueba del editor de cada postulación que la tiene (menos quien no la completó). */
    private Map<Long, com.renaser.ai.ai_engine.prueba.service.CalificacionDeLaPruebaPropia.Resultado>
            pruebasDelEditor(Map<Long, IntentoPrueba> intentoPorPostulacion) {
        if (calculoPropio == null) {
            return Map.of();
        }
        List<IntentoPrueba> delEditor = intentoPorPostulacion.values().stream()
                .filter(i -> i.esDelEditor() && !i.isNoCompletada())
                .toList();
        if (delEditor.isEmpty()) {
            return Map.of();
        }
        var porIntento = calculoPropio.calcularTanda(delEditor);
        Map<Long, com.renaser.ai.ai_engine.prueba.service.CalificacionDeLaPruebaPropia.Resultado> salida =
                new java.util.HashMap<>();
        delEditor.forEach(i -> {
            var r = porIntento.get(i.getId());
            if (r != null) {
                salida.put(i.getPostulacionId(), r);
            }
        });
        return salida;
    }

    /**
     * Una columna por criterio de la prueba del editor, identificada por su id. «24/30» con
     * nota; «pendiente» si falta la parte calificada que pone la IA; en blanco si es de una
     * persona y no la puso; y sin estado mientras no se haya entregado.
     */
    private static List<NotaCriterioResponse> notasDelEditor(
            com.renaser.ai.ai_engine.prueba.service.CalificacionDeLaPruebaPropia.Resultado r,
            IntentoPrueba intento) {
        boolean entregada = intento != null && intento.getEntregadoEn() != null;
        return r.criterios().stream().map(c -> {
            var nota = c.nota();
            String estado = !entregada ? null
                    : !c.pendiente() ? "CALIFICADO"
                    : c.esDePersona() ? "EN_BLANCO" : "PENDIENTE";
            return new NotaCriterioResponse(c.criterio().getNombre(), null,
                    entregada ? c.notaDelCriterio() : null,
                    BigDecimal.valueOf(c.maximo()), BigDecimal.valueOf(c.maximo()),
                    nota == null ? null : nota.getExplicacion(),
                    nota == null ? null : nota.getOrigen(),
                    nota == null ? null : nota.getConfianza(),
                    nota == null ? null : nota.getMotivoAjuste(),
                    "prueba:" + c.criterio().getId(), estado);
        }).toList();
    }

    /**
     * Las evaluaciones de las preguntas propias de la tanda, calculadas en bloque: unas seis
     * consultas para toda la tanda, nunca cinco por persona. Solo las entregadas.
     */
    private Map<Long, CalificacionPorPuntos.Resultado> bancoDeLaTanda(List<Postulacion> suyas) {
        if (porPuntos == null || evaluaciones == null) {
            return Map.of();
        }
        Map<Long, Long> postulacionDeEvaluacion = suyas.stream()
                .filter(p -> p.getEvaluacionId() != null)
                .collect(Collectors.toMap(Postulacion::getEvaluacionId, Postulacion::getId, (a, b) -> a));
        if (postulacionDeEvaluacion.isEmpty()) {
            return Map.of();
        }
        Map<Long, Long> versionPorEvaluacion = new java.util.HashMap<>();
        evaluaciones.findAllById(postulacionDeEvaluacion.keySet()).forEach(e -> {
            if (e.getVersionBancoNivelId() != null && "TERMINADA".equals(e.getEstado())) {
                versionPorEvaluacion.put(e.getId(), e.getVersionBancoNivelId());
            }
        });
        Map<Long, CalificacionPorPuntos.Resultado> salida = new java.util.HashMap<>();
        porPuntos.calcularTanda(versionPorEvaluacion)
                .forEach((evaluacionId, r) -> salida.put(postulacionDeEvaluacion.get(evaluacionId), r));
        return salida;
    }

    /** Una columna por criterio del banco de la vacante, por su id; «pendiente» si falta una abierta. */
    private static List<NotaCriterioResponse> notasDelBanco(CalificacionPorPuntos.Resultado r) {
        return r.criterios().stream().map(c -> new NotaCriterioResponse(c.criterio().getNombre(),
                null, c.nota(), BigDecimal.valueOf(c.maximo()), BigDecimal.valueOf(c.maximo()),
                null, "PUNTOS", null, null, "banco:" + c.criterio().getId(),
                c.pendiente() ? "PENDIENTE" : "CALIFICADO")).toList();
    }

    /**
     * Si quien mira puede leer las reseñas de esta tanda: el permiso y su alcance sobre ESTA
     * vacante. Quién alcanza qué lo decide el guardián de siempre.
     */
    private boolean puedeVerResenasDe(ContextoUsuario quien, Vacante vacante) {
        String permiso = com.renaser.ai.ai_engine.resena.service.ReglasDeLaResena.VER;
        return quien.tiene(permiso) && alcanceVacante.alcanzaALaVacante(quien,
                com.renaser.ai.ai_engine.seguridad.dto.FiltroAlcance.desde(
                        quien.alcance(permiso), quien.usuarioId()),
                vacante);
    }

    /**
     * La rúbrica de la prueba que la vacante tiene puesta hoy.
     *
     * <p>⚠️ <b>En transacción PROPIA ({@code REQUIRES_NEW}), y es lo que permite que quien la
     * pide sobreviva a un fallo.</b> El Excel de la prueba la pide dentro de su propia
     * transacción de lectura y, si esto falla, sigue sin columnas de criterio. Pero en una
     * transacción compartida no hay «seguir»: la excepción marca la transacción entera para
     * deshacer al cruzar este método, el Excel ya no puede confirmarla y la descarga acaba
     * en un 500 por un detalle que no la necesitaba. Con la suya, lo que falla se deshace
     * aquí solo. El precio es una conexión más durante una consulta corta, y solo en esa
     * descarga: el ranking del panel no pasa por aquí.
     *
     * <p>El guardián es el mismo que el del ranking ({@code ver_embudo}, con su alcance), y
     * no escribe nada.
     */
    @Override
    @Transactional(readOnly = true,
            propagation = org.springframework.transaction.annotation.Propagation.REQUIRES_NEW)
    public List<CriterioDeLaRubrica> rubricaVigente(ContextoUsuario quien, Long vacanteId) {
        Vacante vacante = vacanteVisible(quien, vacanteId, "ver_embudo");
        // La prueba escrita en el editor (V67): sus criterios, por id, de la versión publicada.
        if (com.renaser.ai.ai_engine.vacante.service.impl.ServicioVacantesPanelImpl.PRUEBA_PROPIA
                .equals(vacante.getInstrumentoEtapaTecnica())) {
            if (calculoPropio == null) {
                return List.of();
            }
            var publicada = versionesBanco.pruebaPropiaDe(vacante.getId(), "PUBLICADA").orElse(null);
            if (publicada == null) {
                return List.of();
            }
            return calculoPropio.estructura(publicada.getId()).criterios().stream()
                    .map(c -> new CriterioDeLaRubrica(c.criterio().getNombre(), null,
                            BigDecimal.valueOf(c.maximo()), "prueba:" + c.criterio().getId()))
                    .toList();
        }
        Long vigente = vacante.getVersionPlantillaPruebaId();
        // El cuestionario técnico no reparte puntos entre criterios, así que no tiene rúbrica
        // que enseñar aunque la vacante conserve una versión puesta de antes (V43).
        if (vigente == null || CUESTIONARIO_TECNICO.equals(vacante.getInstrumentoEtapaTecnica())) {
            return List.of();
        }
        return criterios.findByVersionPlantillaPruebaIdOrderByOrden(vigente).stream()
                .map(c -> new CriterioDeLaRubrica(c.getNombre(), c.getCodigo(), c.getPuntos()))
                .toList();
    }

    /**
     * Cómo se llamaba el archivo que subió.
     *
     * <p>No se sirve el currículum desde aquí: el nombre basta para encontrarlo donde
     * viva —la carpeta compartida del equipo—, y así el archivo no tiene que salir por un
     * segundo sitio con su propio control de acceso.
     */
    private String nombreDelArchivo(Long postulacionId) {
        return cvs.findByPostulacionId(postulacionId)
                .map(Cv::getArchivoOriginalId)
                .flatMap(archivos::findById)
                .map(Archivo::getNombreOriginal)
                .orElse(null);
    }

    /** Lo mismo, pero con lo de la tanda ya traído: aquí dentro no se toca la base. */
    private String nombreDelArchivo(Cv cv, Map<Long, Archivo> archivosPorId) {
        if (cv == null || cv.getArchivoOriginalId() == null) return null;
        Archivo archivo = archivosPorId.get(cv.getArchivoOriginalId());
        return archivo == null ? null : archivo.getNombreOriginal();
    }

    /**
     * El id de ese mismo archivo, con la misma comprobación y de la misma tanda.
     *
     * <p>⚠️ Se pregunta por el archivo en el mapa aunque el id ya esté en el {@code cv}: si
     * la fila del archivo no vino en la tanda —porque se borró, o porque es de otra
     * organización— devolver el id igualmente prometería un enlace que luego no se puede
     * firmar. Nulo aquí y nulo en el nombre fallan juntos, que es lo honesto.
     */
    private Long idDelArchivo(Cv cv, Map<Long, Archivo> archivosPorId) {
        if (cv == null || cv.getArchivoOriginalId() == null) return null;
        Archivo archivo = archivosPorId.get(cv.getArchivoOriginalId());
        return archivo == null ? null : archivo.getId();
    }

    private BigDecimal etapa(NotaEtapa nota) {
        return nota == null ? null : nota.getPuntaje();
    }

    /** Indexa por la postulación a la que pertenece cada fila. */
    private <T> Map<Long, T> porPostulacion(List<T> filas, Function<T, Long> deQuien) {
        return filas.stream().collect(Collectors.toMap(deQuien, Function.identity(), (a, b) -> a));
    }

    /** Indexa por el id propio de la fila. */
    private <T> Map<Long, T> porId(Iterable<T> filas, Function<T, Long> id) {
        Map<Long, T> salida = new java.util.HashMap<>();
        filas.forEach(f -> salida.putIfAbsent(id.apply(f), f));
        return salida;
    }

    /** La ficha del candidato, o nada si el agente que la saca todavía no ha corrido. */
    private DatosCandidato pintarDatos(DatoCv d) {
        return d == null ? null : new DatosCandidato(d.getNombre(), d.getEmail(), d.getTelefono(),
                d.getPerfilResumen(), d.getHabilidades(), d.getExperienciaMesesTotal(),
                d.getUltimoPuesto(), d.getUltimaEmpresa(), d.getEducacionMaxima());
    }

    /**
     * La nota del currículum sobre 100: cada criterio por su peso del nivel.
     *
     * <p>Se divide entre los pesos de los criterios que <b>sí</b> tienen nota. Si la IA no
     * pudo puntuar uno, lo justo es repartir su peso entre los demás, no restarlo: un hueco
     * no es un cero.
     */
    /**
     * Lo que el candidato lleva rendido, sobre 100.
     *
     * <p>El embudo pesa cuatro etapas y a estas alturas solo han ocurrido dos. Sumar sus dos
     * notas y dividir entre 100 —como hace el cálculo de la decisión, que es correcto
     * <b>ahí</b> porque cuenta con las cuatro— daría 70 puntos disfrazados de 100 y un
     * candidato excelente parecería mediocre. Así que se divide entre la suma de ESOS dos
     * pesos. Es el mismo patrón de la nota del CV ({@link NotaDelCurriculum}): denominador variable, nunca 100
     * fijo, y los pesos leídos de la versión de la vacante — en las que siguen en la v3 el
     * reparto es 57.14/42.86 y un 70 escrito a mano daría el número equivocado.
     *
     * <p>La cifra se queda vacía si falta cualquiera de las dos notas. Reescalar sobre una
     * sola etapa daría un número con la misma pinta que el de quien sí rindió las dos, y la
     * tabla existe para compararlos entre sí.
     *
     * <p>No se guarda en ninguna parte y no toca la nota global de la decisión: es una vista
     * de lo que ya está calculado, no una nota nueva (RF-139).
     *
     * <p>Solo se calcula en la pestaña de la prueba del puesto, que es donde se pinta y la
     * única hoja de Excel que lo lleva. En las otras cuatro viene vacío y no se consulta.
     */
    private Ponderado ponderadoDeLoRendido(NotaEtapa delPerfil, NotaEtapa deLaPrueba,
                                           BigDecimal notaCv,
                                           Map<String, BigDecimal> pesoDeLaEtapa) {
        BigDecimal notaPerfil = delPerfil == null ? null : delPerfil.getPuntaje();
        BigDecimal notaPrueba = deLaPrueba == null ? null : deLaPrueba.getPuntaje();
        BigDecimal pesoPerfil = pesoDeLaEtapa.get(ETAPA);
        BigDecimal pesoPrueba = pesoDeLaEtapa.get(ETAPA_TECNICA);

        BigDecimal sobre100 = null;
        /*
          ⚠️ **Los DOS pesos tienen que ser mayores que cero, no solo su suma.** Una versión
          con la prueba a 0 —70/0/15/15 suma 100 y se publicaría sin problema— dejaría la
          cuenta en la nota del perfil tal cual, que es exactamente lo que esta cifra promete
          no ser. Y una versión sin alguna de las dos etapas tampoco es imposible: las hubo
          antes de que la prueba existiera.

          ⚠️ Los pesos se BUSCAN por su código, no se suman todos: `findByVersionPesosId` trae
          las cuatro etapas y sumarlas daría 100, con lo que esto devolvería la nota global de
          dos cuartas partes —la misma trampa del «675 sobre 100» de la nota por criterio—.
        */
        boolean pesanLasDos = pesoPerfil != null && pesoPrueba != null
                && pesoPerfil.compareTo(BigDecimal.ZERO) > 0
                && pesoPrueba.compareTo(BigDecimal.ZERO) > 0;
        if (notaPerfil != null && notaPrueba != null && pesanLasDos) {
            sobre100 = notaPerfil.multiply(pesoPerfil)
                    .add(notaPrueba.multiply(pesoPrueba))
                    .divide(pesoPerfil.add(pesoPrueba), 2, RoundingMode.HALF_UP);
        }
        return new Ponderado(sobre100, notaCv, notaPerfil, notaPrueba);
    }

    /**
     * Dónde va un grupo en el orden. Sin calificar todavía va al final, no arriba.
     *
     * <p>La lista es inmutable y {@code indexOf(null)} en una de esas revienta, así que el
     * nulo se atiende antes: es el caso normal mientras la IA no ha leído a nadie.
     */
    private int posicionDe(String grupo) {
        int donde = grupo == null ? -1 : ORDEN_GRUPO.indexOf(grupo);
        return donde < 0 ? ORDEN_GRUPO.size() : donde;
    }

    private String nombreDe(Persona persona) {
        if (persona == null || persona.getAnonimizadoEn() != null) return "(anonimizado)";
        return ((persona.getNombre() == null ? "" : persona.getNombre()) + " "
                + (persona.getApellidos() == null ? "" : persona.getApellidos())).trim();
    }

    /**
     * La vacante, si quien pregunta puede verla <b>con el permiso que está usando</b>.
     *
     * <p>El permiso llega por parámetro y no está escrito aquí dentro a propósito. Antes
     * siempre se miraba el alcance de {@code ver_embudo}, aunque el endpoint exigiera otro:
     * un rol al que se le diera {@code ajustar_nota} limitado a sus vacantes, pero
     * {@code ver_embudo} sin límite, podía lanzar una criba sobre una convocatoria ajena. Hoy
     * ningún rol sembrado tiene esa forma, pero los roles se configuran desde el panel y esto
     * dejaría de ser cierto sin que nadie tocara una línea de código.
     */
    @Override
    @Transactional(readOnly = true)
    public Map<Long, BigDecimal> ponderadosDeLoRendido(ContextoUsuario quien, Long vacanteId) {
        Vacante vacante = vacanteVisible(quien, vacanteId, "ver_embudo");
        List<Long> ids = postulaciones.findByVacanteIdOrderByCreadoEnDesc(vacanteId).stream()
                .map(Postulacion::getId).toList();
        if (ids.isEmpty() || vacante.getVersionPesosId() == null) {
            return Map.of();
        }
        // Los pesos de la versión de LA VACANTE, como en el ranking: no los de la última publicada.
        Map<String, BigDecimal> pesoDeLaEtapa = pesosEtapa.findByVersionPesosId(vacante.getVersionPesosId())
                .stream()
                .collect(Collectors.toMap(PesoEtapa::getEtapaCodigo, PesoEtapa::getPeso, (a, b) -> a));
        Map<Long, NotaEtapa> delPerfil = porPostulacion(
                notasEtapa.findByPostulacionIdInAndEtapaCodigo(ids, ETAPA), NotaEtapa::getPostulacionId);
        Map<Long, NotaEtapa> deLaPrueba = porPostulacion(
                notasEtapa.findByPostulacionIdInAndEtapaCodigo(ids, ETAPA_TECNICA), NotaEtapa::getPostulacionId);
        Map<Long, BigDecimal> salida = new java.util.HashMap<>();
        for (Long id : ids) {
            BigDecimal sobre100 = ponderadoDeLoRendido(delPerfil.get(id), deLaPrueba.get(id), null,
                    pesoDeLaEtapa).sobre100();
            if (sobre100 != null) {
                salida.put(id, sobre100);
            }
        }
        return salida;
    }

    @Override
    public Map<String, BigDecimal> pesosDeLasEtapas(ContextoUsuario quien, Long vacanteId) {
        Vacante vacante = vacanteVisible(quien, vacanteId, "ver_embudo");
        if (vacante.getVersionPesosId() == null) {
            return Map.of();
        }
        Map<String, BigDecimal> deLaVersion = pesosEtapa.findByVersionPesosId(vacante.getVersionPesosId())
                .stream()
                .filter(p -> p.getPeso() != null && p.getPeso().signum() > 0)
                .collect(Collectors.toMap(PesoEtapa::getEtapaCodigo, PesoEtapa::getPeso, (a, b) -> a));
        Map<String, BigDecimal> enOrden = new java.util.LinkedHashMap<>();
        for (String etapa : recorridos.de(vacanteId)) {
            if (deLaVersion.containsKey(etapa)) {
                enOrden.put(etapa, deLaVersion.get(etapa));
            }
        }
        return enOrden;
    }

    private Vacante vacanteVisible(ContextoUsuario quien, Long vacanteId, String permiso) {
        // El findById + filter por organización de antes era findByIdAndOrganizacionId escrito
        // a mano: el guardián usa la consulta derivada, que dice lo mismo en una sola pasada.
        Vacante vacante = alcanceVacante.laVacanteVisible(quien, vacanteId, permiso);
        return vacante;
    }

    @Override
    @Transactional
    public void reemplazarCv(ContextoUsuario quien, Long postulacionId, MultipartFile archivo) {
        laQueSePuedeTocar(quien, postulacionId, "ajustar_nota");
        Cv curriculum = cvs.findByPostulacionId(postulacionId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Currículum", "postulación", postulacionId));

        Archivo guardado = almacen.guardar(quien.organizacionId(), archivo);
        curriculum.setArchivoOriginalId(guardado.getId());
        // El texto viejo es de otro archivo: si se dejara, la IA calificaría el currículum
        // anterior creyendo que lee el nuevo. Se borra y se vuelve a extraer al calificar.
        curriculum.setTextoExtraido(null);
        curriculum.setTextoAnonimizado(null);
        curriculum.setAnonimizadoEn(null);
        cvs.save(curriculum);

        // La ficha de datos —teléfono, último puesto, años de experiencia— salió del
        // currículum anterior. Se borra para que la próxima calificación la vuelva a sacar:
        // la cola se salta ese paso cuando la ficha ya existe, así que dejarla puesta
        // enseñaría los datos del archivo viejo debajo del nuevo.
        datosCv.findByPostulacionId(postulacionId).ifPresent(datosCv::delete);

        auditoria.registrar(quien.organizacionId(), quien, "reemplazar_cv",
                "cv", curriculum.getId(), null,
                Map.of("archivoOriginalId", String.valueOf(guardado.getId())), null);
    }

    // ============ Apoyo ============

    /**
     * Los estados de los que ya no se sale: contratado, no continúa y cerrada.
     *
     * <p>No están escritos a mano: se leen de la tabla, que es quien manda. Si Renaser añade
     * un estado final desde una migración, esto lo respeta sin que nadie lo recuerde.
     */
    private Set<String> cerrados() {
        return estados.findAllByOrderByOrden().stream()
                .filter(EstadoPostulacion::isEsFinal)
                .map(EstadoPostulacion::getCodigo)
                .collect(Collectors.toSet());
    }

    /**
     * Los intentos de la tanda, de una sola consulta y sin poder tumbar el ranking.
     *
     * <p>Quien no ha llegado a la etapa técnica simplemente no sale en el mapa: <b>no es un
     * error</b>, es lo normal en una tanda a medio recorrer.
     *
     * <p><b>El cuestionario técnico ni se pregunta.</b> Esas vacantes no usan la prueba del
     * puesto —se califican pregunta a pregunta, sobre {@code Evaluacion} y no sobre
     * {@code intento_prueba}—, así que la consulta no traería nada y la etapa se lee como lo
     * que es: sin prueba del puesto que mirar.
     *
     * <p><b>Si la consulta falla, la tanda sigue.</b> Sin intentos el ranking pierde las
     * columnas de la rúbrica y el estado de cada prueba se queda en el valor neutro, pero las
     * filas, el orden y el conteo son los mismos: una avería del detalle no puede dejar al
     * equipo sin la pantalla con la que decide. Queda escrito en el registro para poder
     * mirarlo después.
     */
    private Map<Long, IntentoPrueba> intentosDeLaTanda(Vacante vacante, List<Long> ids) {
        if (ids.isEmpty() || CUESTIONARIO_TECNICO.equals(vacante.getInstrumentoEtapaTecnica())) {
            return Map.of();
        }
        try {
            return porPostulacion(intentos.findByPostulacionIdIn(ids),
                    IntentoPrueba::getPostulacionId);
        } catch (RuntimeException e) {
            log.warn("No se pudieron leer los intentos de la prueba de la vacante {} "
                    + "({} postulaciones): el ranking sale sin el detalle de la prueba",
                    vacante.getId(), ids.size(), e);
            return Map.of();
        }
    }

    /**
     * En qué punto está la prueba de esa fila, sin que una fila rara tumbe la tanda.
     *
     * <p>La regla vive en {@link EstadoPruebaDelPuesto}: aquí solo se la protege. Un dato raro
     * de un candidato no puede dejar sin ranking a los otros setenta y nueve, así que esa fila
     * se conserva con el valor neutro y el caso queda escrito para poder mirarlo.
     */
    private EstadoPruebaDelPuesto estadoDeLaPrueba(Long postulacionId, BigDecimal notaDeLaPrueba,
                                                   IntentoPrueba intento, Instant ahora) {
        try {
            return EstadoPruebaDelPuesto.de(notaDeLaPrueba, intento, ahora);
        } catch (RuntimeException e) {
            log.warn("No se pudo determinar el estado de la prueba de la postulación {}: "
                    + "la fila sale con el estado neutro", postulacionId, e);
            return EstadoPruebaDelPuesto.NO_APLICA;
        }
    }

    /**
     * Con qué rúbrica se midió a cada candidato de esta tanda.
     *
     * <p>Los criterios de la prueba del puesto <b>son de su plantilla</b>, no globales: dos
     * vacantes traen columnas distintas, y por eso la cabecera de la tabla se arma de lo que
     * llegue en las filas y nunca de una lista escrita a mano.
     *
     * <p>Los intentos llegan ya traídos ({@link #intentosDeLaTanda}) y aquí solo se consultan
     * las rúbricas de las versiones que aparezcan: una consulta para la tanda entera, nunca
     * una por fila. Es la misma regla por la que existe {@code ciudadesDe}: el bucle del
     * ranking no toca la base.
     *
     * <p>Tres caminos devuelven el mapa vacío, y ninguno es un error:
     * <ul>
     *   <li><b>El cuestionario técnico</b> no tiene rúbrica: se califica pregunta a pregunta
     *       contando criterios, no repartiendo cien puntos entre unos apartados. Lo mismo que
     *       ya hace {@code ServicioCalificacionPruebaImpl.laRubricaDe}. Llega aquí como un
     *       mapa de intentos vacío.</li>
     *   <li><b>Nadie ha abierto todavía su prueba</b>, que es lo normal en una tanda que
     *       sigue en perfil integral.</li>
     *   <li><b>Una versión sin criterios</b>, que es una plantilla a medio escribir.</li>
     * </ul>
     *
     * <p>Y quien no salga en el mapa se queda sin columnas, no con las del currículum.
     */
    private Map<Long, List<Criterio>> rubricasDeLaPrueba(
            Map<Long, IntentoPrueba> intentoPorPostulacion) {
        Map<Long, Long> versionPorPostulacion = intentoPorPostulacion.values().stream()
                .filter(i -> i.getVersionPlantillaPruebaId() != null)
                .collect(Collectors.toMap(IntentoPrueba::getPostulacionId,
                        IntentoPrueba::getVersionPlantillaPruebaId, (a, b) -> a));
        if (versionPorPostulacion.isEmpty()) return Map.of();

        // Agrupadas por versión, con el orden en que se escribió la rúbrica: es el orden en
        // que la persona que calificó las vio, y el que tienen que llevar las columnas.
        Map<Long, List<Criterio>> porVersion = criterios
                .findByVersionPlantillaPruebaIdInOrderByOrden(
                        Set.copyOf(versionPorPostulacion.values()))
                .stream()
                .collect(Collectors.groupingBy(Criterio::getVersionPlantillaPruebaId));

        Map<Long, List<Criterio>> porPostulacion = new java.util.HashMap<>();
        versionPorPostulacion.forEach((postulacionId, version) -> {
            List<Criterio> rubrica = porVersion.get(version);
            if (rubrica != null && !rubrica.isEmpty()) porPostulacion.put(postulacionId, rubrica);
        });
        return porPostulacion;
    }

    /**
     * Un criterio con su nota, listo para la tabla.
     *
     * <p>⚠️ <b>El peso llega resuelto y no se saca de un mapa aquí</b>: en el currículum sale
     * de {@code peso_criterio} —la versión de pesos de la vacante y el nivel de su puesto— y
     * en la prueba del puesto de los {@code puntos} de la propia rúbrica. Son dos orígenes
     * distintos para el mismo hueco, y el que decide es quien llama.
     */
    private NotaCriterioResponse pintarNota(Criterio criterio, NotaCriterio nota,
                                           BigDecimal peso) {
        return new NotaCriterioResponse(
                criterio.getNombre(),
                // El nombre corto, para rotular una columna donde el largo no cabe.
                criterio.getCodigo(),
                nota == null ? null : nota.getPuntaje(),
                criterio.getPuntos(),
                peso,
                // La justificación con la marca del anonimizador no se enseña tal cual: habla
                // de un dato que la IA no vio. La nota sigue saliendo.
                nota == null || AnonimizadorCv.traeLaMarca(nota.getExplicacion()) ? null
                        : nota.getExplicacion(),
                nota == null ? null : nota.getOrigen(),
                // Va tal cual: 0 a 100, la misma escala del puntaje. Ver el comentario de
                // NotaCriterioResponse.
                nota == null ? null : nota.getConfianza(),
                nota == null ? null : nota.getMotivoAjuste());
    }

    /**
     * Cómo se llama la ciudad de cada una de esas personas: {@code «Arequipa — Camaná»}.
     *
     * <p>Devuelve el mapa código → nombre pintado, no fila a fila, porque el bucle del
     * ranking no puede tocar la base: son dos consultas para la tanda entera —las
     * provincias que aparecen, y los departamentos de esas provincias— por muchos
     * candidatos que haya.
     *
     * <p>El departamento va delante porque hay provincias homónimas —Lima y Lima, San
     * Martín y San Martín— y una columna que solo dijera «Lima» no distinguiría la capital
     * de la provincia de Cañete. {@code EXT} sale solo: «Fuera del Perú» no cuelga de
     * ningún departamento y añadirle un guion sería inventarse uno.
     */
    private Map<String, String> ciudadesDe(java.util.Collection<Persona> quienes) {
        List<String> codigos = quienes.stream()
                .map(Persona::getCiudadUbigeo)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (codigos.isEmpty()) return Map.of();

        List<Ubigeo> provincias = ubigeos.findAllById(codigos);
        Map<String, String> departamentos = ubigeos.findAllById(provincias.stream()
                        .map(Ubigeo::getPadre).filter(Objects::nonNull).distinct().toList())
                .stream()
                .collect(Collectors.toMap(Ubigeo::getCodigo, Ubigeo::getNombre, (a, b) -> a));

        Map<String, String> pintadas = new java.util.HashMap<>();
        for (Ubigeo u : provincias) {
            String departamento = u.getPadre() == null ? null : departamentos.get(u.getPadre());
            pintadas.put(u.getCodigo(),
                    departamento == null ? u.getNombre() : departamento + " — " + u.getNombre());
        }
        return pintadas;
    }

    /**
     * Cuanto pesa cada criterio para esta postulacion.
     *
     * <p>Los pesos son los de la version de la vacante y del nivel de su puesto, no los de
     * la ultima version publicada: una nota de hace seis meses tiene que seguir
     * explicandose con los pesos con que se calculo.
     */
    private Map<Long, BigDecimal> pesosDe(Postulacion postulacion) {
        return vacantes.findById(postulacion.getVacanteId())
                .flatMap(v -> puestos.findById(v.getPuestoId())
                        .map(pu -> pesosCriterio.findByVersionPesosIdAndNivelPuestoCodigo(
                                v.getVersionPesosId(), pu.getNivelPuestoCodigo())))
                .map(lista -> lista.stream().collect(Collectors.toMap(
                        PesoCriterio::getCriterioId, PesoCriterio::getPeso, (a, b) -> a)))
                .orElseGet(Map::of);
    }

    /**
     * En qué punto está la calificación, dicho para que una pantalla sepa qué pintar.
     *
     * <p><b>La señal son los trabajos de la cola, no el estado de la postulación.</b> Ese
     * estado solo pasa a {@code PERFIL_CALIFICANDO} cuando el candidato entrega su
     * evaluación, así que una calificación pedida desde el panel corre sin tocarlo: mirar la
     * postulación decía «no hay nada» con los tres agentes trabajando, y quien preguntaba
     * dejaba de esperar antes de tiempo.
     *
     * <p>Un trabajo vivo manda sobre el retrato ya guardado: si se volvió a calificar, el
     * perfil que hay es el viejo y darlo por bueno sería mentir.
     */
    private String estadoDeLaCalificacion(Postulacion postulacion, PerfilTalento perfil) {
        if (postulacion.getEvaluacionId() == null) {
            return "SIN_EVALUACION";
        }
        String segunLaCola = cola.comoVa(postulacion.getId());
        if ("EN_CURSO".equals(segunLaCola) || "FALLIDA".equals(segunLaCola)) {
            return segunLaCola;
        }
        // La cola dice que acabó: solo es TERMINADA si además dejó el retrato escrito.
        if ("TERMINADA".equals(segunLaCola)) {
            return perfil == null ? "FALLIDA" : "TERMINADA";
        }
        return perfil != null ? "TERMINADA" : "PENDIENTE";
    }

    /** La postulación, comprobando organización y alcance del permiso. */
    private Postulacion laVisible(ContextoUsuario quien, Long postulacionId, String permiso) {
        return alcanceVacante.laPostulacionVisible(quien, postulacionId, permiso);
    }

    /**
     * La postulación sobre la que se va a <b>escribir</b>: visible y de una vacante que sigue
     * existiendo. Una eliminada contesta 404 (V60); ver
     * {@link AlcanceSobreLaVacante#exigirQueSuVacanteSigaExistiendo}. Las lecturas siguen por
     * {@code laVisible}.
     */
    private Postulacion laQueSePuedeTocar(ContextoUsuario quien, Long postulacionId,
                                          String permiso) {
        Postulacion postulacion = laVisible(quien, postulacionId, permiso);
        alcanceVacante.exigirQueSuVacanteSigaExistiendo(postulacion);
        return postulacion;
    }
}
