package com.renaser.ai.ai_engine.informe.service.general;

import static com.renaser.ai.ai_engine.informe.service.FormatoDelInforme.hay;
import static com.renaser.ai.ai_engine.informe.service.FormatoDelInforme.limpio;
import static com.renaser.ai.ai_engine.informe.service.general.EtapasDelInformeGeneral.CV;
import static com.renaser.ai.ai_engine.informe.service.general.EtapasDelInformeGeneral.DECISION;
import static com.renaser.ai.ai_engine.informe.service.general.EtapasDelInformeGeneral.PERFIL;
import static com.renaser.ai.ai_engine.informe.service.general.EtapasDelInformeGeneral.PRUEBA;

import com.renaser.ai.ai_engine.informe.dto.DtosInforme.Bloque;
import com.renaser.ai.ai_engine.informe.dto.DtosInforme.Criterio;
import com.renaser.ai.ai_engine.informe.dto.DtosInforme.Experiencia;
import com.renaser.ai.ai_engine.informe.dto.DtosInforme.Informe;
import com.renaser.ai.ai_engine.informe.dto.DtosInforme.PreguntaAnexo;
import com.renaser.ai.ai_engine.informe.dto.DtosInforme.Punto;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Comparacion;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.CriterioComparado;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.EtapaComparada;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.ExperienciaComparada;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.NotaDeCriterio;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Persona;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.PreguntaComun;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.PuntoComparado;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.RespuestaComun;
import com.renaser.ai.ai_engine.informe.service.ArmadoDelInforme;
import com.renaser.ai.ai_engine.informe.service.EtapaDelInforme;
import com.renaser.ai.ai_engine.informe.service.LoComunDelInforme;
import com.renaser.ai.ai_engine.informe.service.LoComunDelInforme.Base;
import com.renaser.ai.ai_engine.informe.service.general.ElegidosDeLaVacante.Elegido;
import com.renaser.ai.ai_engine.informe.service.general.ElegidosDeLaVacante.Elegidos;
import com.renaser.ai.ai_engine.perfilintegral.entity.NotaCriterio;
import com.renaser.ai.ai_engine.perfilintegral.entity.NotaEtapa;
import com.renaser.ai.ai_engine.perfilintegral.repository.EvaluacionRepository;
import com.renaser.ai.ai_engine.perfilintegral.repository.NotaCriterioRepository;
import com.renaser.ai.ai_engine.perfilintegral.repository.NotaEtapaRepository;
import com.renaser.ai.ai_engine.perfilintegral.service.CalificacionPorCriterio;
import com.renaser.ai.ai_engine.pesos.entity.Etapa;
import com.renaser.ai.ai_engine.postulacion.entity.Postulacion;
import com.renaser.ai.ai_engine.postulacion.entity.TransicionEstado;
import com.renaser.ai.ai_engine.postulacion.repository.PostulacionRepository;
import com.renaser.ai.ai_engine.postulacion.repository.TransicionEstadoRepository;
import com.renaser.ai.ai_engine.prueba.repository.IntentoPruebaRepository;
import com.renaser.ai.ai_engine.vacante.entity.Vacante;
import com.renaser.ai.ai_engine.vacante.service.PesosDelRecorrido;
import com.renaser.ai.ai_engine.vacante.service.RecorridoDeLaVacante;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Arma la comparación de un grupo de postulantes con lo que ya está guardado, y sin nombres.
 *
 * <p>Las notas, los criterios y las respuestas salen de los informes por etapa ({@link
 * ArmadoDelInforme}), así que aquí y allí dicen lo mismo. La Simulación y la Validación, que no
 * tienen informe, se leen con {@link CalificacionPorCriterio}, que solo mira los criterios de su
 * etapa. <b>No calcula ni guarda ninguna nota, y no llama a la IA</b>: ni siquiera pide los textos
 * por etapa que falten.
 *
 * <p>No recibe a nadie conectado: quien lo llama ya comprobó el permiso y el alcance.
 */
@Component
@RequiredArgsConstructor
public class ArmadoDeLaComparacion {

    static final String SIN_DATO = "Sin dato";
    private static final int PREGUNTAS_MAXIMAS = 3;
    private static final int LOGROS_MAXIMOS = 6;
    private static final String ABIERTA = "Abierta";
    private static final String SEPARADOR = " · ";
    private static final String POR_REQUISITO = "Requisito objetivo no cumplido: ";

    private final ArmadoDelInforme informes;
    private final LoComunDelInforme comun;
    private final CalificacionPorCriterio porCriterio;
    private final NotaCriterioRepository notasCriterio;
    private final NotaEtapaRepository notasEtapa;
    private final PostulacionRepository postulaciones;
    private final TransicionEstadoRepository transiciones;
    private final IntentoPruebaRepository intentos;
    private final EvaluacionRepository evaluaciones;
    private final RecorridoDeLaVacante recorridos;

    /** Todo lo que se lee de una persona, una vez. */
    private record Leida(String letra, Elegido elegido, Postulacion postulacion, Base base,
                         Map<EtapaDelInforme, Informe> informes, Map<String, BigDecimal> notas) {

        Informe informe(EtapaDelInforme etapa) {
            return informes.get(etapa);
        }
    }

    /** Una pregunta que respondió alguien, antes de saber si la respondieron todos. */
    private record Candidata(String etapa, String criterio, String enunciado, int numero,
                             Map<String, RespuestaComun> respuestas) {
    }

    /** La comparación de esas personas, en su orden y sin sus nombres. */
    @Transactional(readOnly = true)
    public Comparacion armar(Vacante vacante, Elegidos elegidos) {
        SinNombres sinNombres = new SinNombres(elegidos.porLetra(e -> e.puesto().fila().candidato()));
        List<Leida> grupo = leer(elegidos);
        boolean soloCv = !vacante.isAplicaEvaluacion()
                && grupo.stream().allMatch(l -> l.postulacion().getEvaluacionId() == null);
        List<EtapaComparada> etapas = etapas(vacante.getId(), elegidos, grupo, soloCv);
        List<CriterioComparado> criterios = new ArrayList<>();
        etapas.forEach(e -> criterios.addAll(criteriosDe(e.codigo(), grupo, soloCv, sinNombres)));
        List<Persona> personas = grupo.stream()
                .map(l -> persona(l, elegidos, etapas, criterios, sinNombres)).toList();
        return new Comparacion(soloCv, elegidos.calificados(), etapas, personas, criterios,
                preguntas(grupo, soloCv, criterios, sinNombres));
    }

    // ================================================================== leer

    private List<Leida> leer(Elegidos elegidos) {
        List<Long> ids = elegidos.ids();
        Map<Long, Postulacion> porId = postulaciones.findAllById(ids).stream()
                .collect(Collectors.toMap(Postulacion::getId, Function.identity()));
        Map<Long, Map<String, BigDecimal>> notas = new HashMap<>();
        for (NotaEtapa n : notasEtapa.findByPostulacionIdIn(ids)) {
            if (n.getPuntaje() != null) {
                notas.computeIfAbsent(n.getPostulacionId(), id -> new HashMap<>())
                        .put(n.getEtapaCodigo(), n.getPuntaje());
            }
        }
        List<Leida> grupo = new ArrayList<>();
        elegidos.lista().forEach(e -> {
            Postulacion p = porId.get(e.id());
            Map<EtapaDelInforme, Informe> suyos = new HashMap<>();
            for (EtapaDelInforme etapa : EtapaDelInforme.values()) {
                // Sin pedir textos: abrir el informe general no gasta IA.
                informes.armar(p, etapa, false).ifPresent(a -> suyos.put(etapa, a.informe()));
            }
            grupo.add(new Leida(e.letra(), e, p, comun.leer(p), suyos, notas.getOrDefault(e.id(), Map.of())));
        });
        return grupo;
    }

    // ================================================================== las etapas

    /**
     * Las etapas que se comparan: el CV y las del recorrido de la vacante que llevan nota. Una que
     * no pesa sale solo si alguien del grupo tiene nota en ella.
     */
    private List<EtapaComparada> etapas(Long vacanteId, Elegidos elegidos, List<Leida> grupo, boolean soloCv) {
        Map<String, BigDecimal> pesos = PesosDelRecorrido.sobreCien(elegidos.pesos());
        Map<String, String> nombres = recorridos.catalogo().stream()
                .collect(Collectors.toMap(Etapa::getCodigo, Etapa::getNombre, (a, b) -> a));
        List<EtapaComparada> salida = new ArrayList<>();
        if (!soloCv) {
            salida.add(new EtapaComparada(CV, EtapasDelInformeGeneral.nombre(CV, false, null), null));
        }
        for (String codigo : recorridos.de(vacanteId)) {
            boolean alguien = grupo.stream().anyMatch(l -> l.notas().containsKey(codigo));
            if (!DECISION.equals(codigo) && (pesos.containsKey(codigo) || alguien)) {
                salida.add(new EtapaComparada(codigo,
                        EtapasDelInformeGeneral.nombre(codigo, soloCv, nombres.get(codigo)), pesos.get(codigo)));
            }
        }
        return salida;
    }

    /** La nota de una persona en una etapa, sobre 100, o nula. La del CV sale de su informe. */
    private static BigDecimal notaDe(Leida l, String etapa) {
        if (!CV.equals(etapa)) {
            return l.notas().get(etapa);
        }
        Informe cv = l.informe(EtapaDelInforme.CV);
        return cv == null || cv.nota() == null ? l.elegido().puesto().fila().notaCurriculum() : cv.nota().valor();
    }

    // ================================================================== los criterios

    /** Un criterio de una persona, con la versión de lo que rindió. */
    private record Suyo(String letra, String version, Criterio criterio) {
    }

    /**
     * Los criterios de una etapa, con las notas de cada persona. Solo van juntas las del mismo
     * criterio y la misma versión: el nombre de un criterio puede repetirse en dos versiones de una
     * prueba y medir otra cosa.
     */
    private List<CriterioComparado> criteriosDe(String etapa, List<Leida> grupo, boolean soloCv,
                                                SinNombres sinNombres) {
        Map<String, List<Suyo>> porClave = new LinkedHashMap<>();
        Set<String> versiones = new LinkedHashSet<>();
        for (Leida l : grupo) {
            String version = versionDe(etapa, l, soloCv);
            for (Criterio c : criteriosDe(etapa, l, soloCv)) {
                if (c.nota() != null && c.porcentaje() != null) {
                    versiones.add(version);
                    porClave.computeIfAbsent(version + "|" + SinNombres.plana(c.nombre().strip()),
                            k -> new ArrayList<>()).add(new Suyo(l.letra(), version, c));
                }
            }
        }
        List<String> lasVersiones = List.copyOf(versiones);
        Set<String> usadas = new LinkedHashSet<>();
        List<CriterioComparado> salida = new ArrayList<>();
        for (List<Suyo> suyos : porClave.values()) {
            int cual = lasVersiones.indexOf(suyos.getFirst().version()) + 1;
            Map<String, NotaDeCriterio> notas = new LinkedHashMap<>();
            for (Suyo s : suyos) {
                notas.putIfAbsent(s.letra(), nota(s, sinNombres));
            }
            String nombre = suyos.getFirst().criterio().nombre().strip();
            salida.add(new CriterioComparado(etapa,
                    claveUnica(usadas, slug(nombre) + (lasVersiones.size() > 1 ? "-v" + cual : "")), nombre,
                    lasVersiones.size() > 1 ? "Versión " + cual : null, diferencia(notas), notas));
        }
        salida.sort(Comparator.comparing(CriterioComparado::diferencia).reversed());
        return salida;
    }

    private static NotaDeCriterio nota(Suyo s, SinNombres sinNombres) {
        Criterio c = s.criterio();
        return new NotaDeCriterio(FrasesConDatos.conComa(c.notaTexto()),
                FrasesConDatos.conComa(c.maximoTexto()), c.porcentaje(), c.ajustada(),
                sePuedeGuardar(c.motivoAjuste(), s.letra(), sinNombres),
                sePuedeGuardar(c.explicacion(), s.letra(), sinNombres));
    }

    /**
     * Un texto sobre una persona como se guarda: sin nombres, y nulo si dice lo que gana o pide ganar. De
     * aquí salen la página, los archivos y lo que recibe la IA: lo que no pasa por aquí no llega a ninguno.
     */
    private static String sePuedeGuardar(String texto, String letra, SinNombres sinNombres) {
        return LoQuePideGanar.loDice(texto) ? null : sinNombres.quitar(limpio(texto), letra);
    }

    private static int diferencia(Map<String, NotaDeCriterio> notas) {
        if (notas.size() < 2) {
            return 0;
        }
        int mayor = notas.values().stream().mapToInt(NotaDeCriterio::porcentaje).max().orElse(0);
        int menor = notas.values().stream().mapToInt(NotaDeCriterio::porcentaje).min().orElse(0);
        return mayor - menor;
    }

    private List<Criterio> criteriosDe(String etapa, Leida l, boolean soloCv) {
        EtapaDelInforme conInforme = conInforme(etapa, soloCv);
        if (conInforme != null) {
            Informe informe = l.informe(conInforme);
            return informe == null || informe.evaluado() == null ? List.of() : informe.evaluado().criterios();
        }
        return NotasPorCriterio.de(l.postulacion().getId(), etapa, porCriterio, notasCriterio);
    }

    /** De qué informe por etapa salen los criterios y las respuestas, o nulo si esa etapa no tiene. */
    static EtapaDelInforme conInforme(String etapa, boolean soloCv) {
        return switch (etapa) {
            case CV -> EtapaDelInforme.CV;
            case PERFIL -> soloCv ? EtapaDelInforme.CV : EtapaDelInforme.EVALUACION;
            case PRUEBA -> EtapaDelInforme.PRUEBA;
            default -> null;
        };
    }

    /** Qué versión de la evaluación o de la prueba rindió. En las demás etapas hay una sola. */
    private String versionDe(String etapa, Leida l, boolean soloCv) {
        EtapaDelInforme conInforme = conInforme(etapa, soloCv);
        if (conInforme == EtapaDelInforme.EVALUACION) {
            return versionDeLaEvaluacion(l.postulacion().getEvaluacionId());
        }
        if (conInforme != EtapaDelInforme.PRUEBA) {
            return "";
        }
        return intentos.findByPostulacionId(l.postulacion().getId())
                .map(i -> i.getVersionBancoId() != null ? "banco " + i.getVersionBancoId()
                        : "plantilla " + i.getVersionPlantillaPruebaId())
                .orElseGet(() -> versionDeLaEvaluacion(l.postulacion().getEvaluacionTecnicaId()));
    }

    private String versionDeLaEvaluacion(Long evaluacionId) {
        return evaluacionId == null ? "" : evaluaciones.findById(evaluacionId)
                .map(e -> e.getVersionBancoNivelId() + "+" + e.getVersionBancoAlineacionId()).orElse("");
    }

    // ================================================================== las preguntas en común

    /**
     * Hasta tres preguntas que respondieron todos los que llegaron a esa etapa —dos como mínimo—, de
     * los criterios donde más se diferencian. Solo las que se contestan escribiendo, y ninguna en la que
     * alguien diga lo que pide ganar, se lo hayan preguntado o no.
     */
    private List<PreguntaComun> preguntas(List<Leida> grupo, boolean soloCv, List<CriterioComparado> criterios,
                                          SinNombres sinNombres) {
        List<Candidata> enComun = new ArrayList<>();
        for (String etapa : soloCv ? List.of(PRUEBA) : List.of(PRUEBA, PERFIL)) {
            EtapaDelInforme conInforme = Objects.requireNonNull(conInforme(etapa, soloCv));
            List<Leida> llegaron = grupo.stream().filter(l -> l.informe(conInforme) != null).toList();
            if (llegaron.size() < 2) {
                continue;
            }
            Map<String, Candidata> porEnunciado = new LinkedHashMap<>();
            for (Leida l : llegaron) {
                String version = versionDe(etapa, l, soloCv);
                for (PreguntaAnexo p : respondidas(l.informe(conInforme))) {
                    porEnunciado.computeIfAbsent(version + "|" + SinNombres.plana(p.enunciado().strip()),
                                    k -> new Candidata(etapa, criterioDe(p), sinNombres.quitar(p.enunciado().strip(), null),
                                            p.numero(), new LinkedHashMap<>()))
                            .respuestas().put(l.letra(), new RespuestaComun(
                                    sinNombres.quitar(p.respuesta().strip(), l.letra()),
                                    sePuedeGuardar(hay(p.loQueDemostro()) ? p.loQueDemostro()
                                            : p.explicacion(), l.letra(), sinNombres)));
                }
            }
            porEnunciado.values().stream()
                    .filter(c -> c.respuestas().size() == llegaron.size()).forEach(enComun::add);
        }
        enComun.sort(Comparator.comparing((Candidata c) -> diferenciaDe(c, criterios)).reversed()
                .thenComparing(Candidata::numero));
        List<PreguntaComun> salida = new ArrayList<>();
        for (Candidata c : enComun.subList(0, Math.min(PREGUNTAS_MAXIMAS, enComun.size()))) {
            salida.add(new PreguntaComun("pregunta." + (salida.size() + 1), c.etapa(), c.criterio(),
                    c.enunciado(), c.respuestas()));
        }
        return salida;
    }

    private static List<PreguntaAnexo> respondidas(Informe informe) {
        if (informe.anexo() == null) {
            return List.of();
        }
        return informe.anexo().preguntas().stream()
                .filter(p -> hay(p.enunciado()) && hay(p.respuesta())
                        && p.meta() != null && p.meta().startsWith(ABIERTA)
                        && !LoQuePideGanar.loDice(p.enunciado(), p.respuesta()))
                .toList();
    }

    /** «Abierta · Plan de reclutamiento» → «Plan de reclutamiento»; nulo si no dice de cuál es. */
    private static String criterioDe(PreguntaAnexo p) {
        int donde = p.meta().indexOf(SEPARADOR);
        return donde < 0 ? null : limpio(p.meta().substring(donde + SEPARADOR.length()));
    }

    private static int diferenciaDe(Candidata c, List<CriterioComparado> criterios) {
        return criterios.stream()
                .filter(x -> x.etapa().equals(c.etapa()) && x.nombre().equalsIgnoreCase(c.criterio()))
                .mapToInt(CriterioComparado::diferencia).max().orElse(0);
    }

    // ================================================================== la persona

    private Persona persona(Leida l, Elegidos elegidos, List<EtapaComparada> etapas,
                            List<CriterioComparado> criterios, SinNombres sinNombres) {
        Map<String, BigDecimal> notas = new LinkedHashMap<>();
        etapas.forEach(e -> {
            BigDecimal nota = notaDe(l, e.codigo());
            if (nota != null) {
                notas.put(e.codigo(), nota);
            }
        });
        List<String> cuentan = elegidos.pesos().isEmpty()
                ? etapas.stream().map(EtapaComparada::codigo).filter(c -> !CV.equals(c)).toList()
                : List.copyOf(elegidos.pesos().keySet());
        List<String> faltan = cuentan.stream().filter(c -> !l.notas().containsKey(c)).toList();
        Function<String, String> limpia = texto -> sePuedeGuardar(texto, l.letra(), sinNombres);

        List<PuntoComparado> fuertes = puntos(LoComunDelInforme.hallazgosDe(l.base(), "FORTALEZA"), null, limpia);
        List<PuntoComparado> demostrado = puntos(bloque(l, EtapaDelInforme.CV, "DEMUESTRA"), "Demostrado", limpia);
        List<PuntoComparado> fortalecer =
                puntos(LoComunDelInforme.hallazgosDe(l.base(), "RIESGO_DESARROLLABLE"), null, limpia);
        List<PuntoComparado> criticos =
                puntos(LoComunDelInforme.hallazgosDe(l.base(), "RIESGO_CRITICO"), null, limpia);
        List<PuntoComparado> losFuertes = fuertes.isEmpty()
                ? demostrado.subList(0, Math.min(PREGUNTAS_MAXIMAS, demostrado.size())) : fuertes;
        return new Persona(l.letra(), l.elegido().id(), l.elegido().lugar(), l.elegido().puesto().ponderada(),
                cuentan.size() - faltan.size(), cuentan.size(), faltan, notas,
                experiencia(l.informe(EtapaDelInforme.CV), limpia), losFuertes, fortalecer, criticos,
                porVerificar(l, limpia), requisitos(l, limpia),
                demostrado.subList(0, Math.min(LOGROS_MAXIMOS, demostrado.size())),
                masFuerte(l.letra(), losFuertes, criterios), masRiesgoso(criticos, fortalecer));
    }

    private static ExperienciaComparada experiencia(Informe cv, Function<String, String> limpia) {
        Experiencia e = cv == null ? null : cv.experiencia();
        if (e == null) {
            return new ExperienciaComparada(SIN_DATO, SIN_DATO, null, SIN_DATO);
        }
        return new ExperienciaComparada(oSinDato(e.total(), limpia), oSinDato(e.ultimoPuesto(), limpia),
                limpia.apply(e.ultimoDetalle()), oSinDato(e.formacion(), limpia));
    }

    private static String oSinDato(String texto, Function<String, String> limpia) {
        return !hay(texto) || SIN_DATO.equalsIgnoreCase(texto.strip()) ? SIN_DATO
                : Objects.requireNonNullElse(limpia.apply(texto), SIN_DATO);
    }

    /** Lo mejor que se sabe de alguien: su primera fortaleza o el criterio donde sacó más. */
    private static String masFuerte(String letra, List<PuntoComparado> fuertes, List<CriterioComparado> criterios) {
        if (!fuertes.isEmpty()) {
            return fuertes.getFirst().texto();
        }
        return criterios.stream().filter(c -> c.notas().containsKey(letra))
                .max(Comparator.comparing(c -> c.notas().get(letra).porcentaje()))
                .map(c -> "Su nota más alta está en «" + c.nombre() + "»").orElse(null);
    }

    private static String masRiesgoso(List<PuntoComparado> criticos, List<PuntoComparado> fortalecer) {
        return !criticos.isEmpty() ? criticos.getFirst().texto()
                : fortalecer.isEmpty() ? null : fortalecer.getFirst().texto();
    }

    /**
     * Lo que sigue abierto tras la última etapa que rindió. El informe de cada etapa ya arrastra lo
     * que dejaron las anteriores y quita lo que se aclaró; lo resuelto no se lista.
     */
    private static List<PuntoComparado> porVerificar(Leida l, Function<String, String> limpia) {
        List<Punto> puntos = new ArrayList<>(bloque(l, EtapaDelInforme.PRUEBA, "PENDIENTE"));
        if (l.informe(EtapaDelInforme.PRUEBA) == null) {
            puntos.addAll(bloque(l, EtapaDelInforme.EVALUACION, "PIDIO_EL_CV"));
            puntos.addAll(bloque(l, EtapaDelInforme.EVALUACION, "PENDIENTE"));
        }
        if (l.informe(EtapaDelInforme.PRUEBA) == null && l.informe(EtapaDelInforme.EVALUACION) == null) {
            puntos.addAll(bloque(l, EtapaDelInforme.CV, "PENDIENTE"));
        }
        List<PuntoComparado> salida = puntos(bloque(l, EtapaDelInforme.CV, "NO_CUADRA"), "No cuadra", limpia);
        puntos.stream()
                .filter(p -> !"Resuelto".equals(p.etiqueta()) && !LoQuePideGanar.loDice(p.texto())
                        && !LoQuePideGanar.loDice(p.detalle()))
                .map(p -> new PuntoComparado(limpia.apply(p.texto()), limpia.apply(p.detalle()), p.etiqueta()))
                .forEach(salida::add);
        return salida;
    }

    private static List<Punto> bloque(Leida l, EtapaDelInforme etapa, String codigo) {
        Informe informe = l.informe(etapa);
        return informe == null ? List.of() : informe.bloques().stream()
                .filter(b -> codigo.equals(b.codigo())).map(Bloque::puntos).findFirst().orElse(List.of());
    }

    /** El que trata de lo que pide ganar no sale; si solo lo dice su detalle, sale sin él. */
    private static List<PuntoComparado> puntos(List<Punto> puntos, String estado, Function<String, String> limpia) {
        List<PuntoComparado> salida = new ArrayList<>();
        for (Punto p : puntos) {
            if (hay(p.texto()) && !LoQuePideGanar.loDice(p.texto())) {
                salida.add(new PuntoComparado(limpia.apply(p.texto()), limpia.apply(p.detalle()), estado));
            }
        }
        return salida;
    }

    /**
     * Los requisitos indispensables que no marcó al postular. Quien no marca uno queda cerrado al
     * momento; si el equipo la reabrió, sigue en el proceso y quien decide tiene que saberlo.
     */
    private List<String> requisitos(Leida l, Function<String, String> limpia) {
        return transiciones.findByPostulacionIdOrderByOcurridaEnAsc(l.postulacion().getId()).stream()
                .map(TransicionEstado::getMotivo)
                .filter(m -> m != null && m.startsWith(POR_REQUISITO))
                .map(m -> limpia.apply(m.substring(POR_REQUISITO.length())))
                .filter(Objects::nonNull).distinct().toList();
    }

    // ================================================================== los identificadores

    /** «Plan de reclutamiento» → «plan-de-reclutamiento». */
    static String slug(String nombre) {
        StringBuilder salida = new StringBuilder();
        for (char c : SinNombres.plana(nombre).toCharArray()) {
            if (Character.isLetterOrDigit(c)) {
                salida.append(c);
            } else if (!salida.isEmpty() && salida.charAt(salida.length() - 1) != '-') {
                salida.append('-');
            }
        }
        while (!salida.isEmpty() && salida.charAt(salida.length() - 1) == '-') {
            salida.setLength(salida.length() - 1);
        }
        return salida.isEmpty() ? "criterio" : salida.toString();
    }

    private static String claveUnica(Set<String> usadas, String propuesta) {
        String clave = propuesta;
        int n = 2;
        while (!usadas.add(clave)) {
            clave = propuesta + "-" + n++;
        }
        return clave;
    }
}
