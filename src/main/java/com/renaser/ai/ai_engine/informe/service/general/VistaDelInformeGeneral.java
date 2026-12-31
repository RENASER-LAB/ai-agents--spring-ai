package com.renaser.ai.ai_engine.informe.service.general;

import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.CandidatoVista;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Comparacion;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.CriterioComparado;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.CriterioVista;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Duelo;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.DueloVista;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.EtapaComparada;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.EtapaVista;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.InformeGeneral;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.NotaDeCriterio;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Persona;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.PersonaVista;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Pregunta;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.PreguntaComun;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.PreguntaVista;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Prioridad;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.PrioridadVista;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.PuntoComparado;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.RespuestaComun;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Textos;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.TextosVista;
import com.renaser.ai.ai_engine.informe.service.FormatoDelInforme;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Pone los nombres en una comparación guardada o recién armada y la deja lista para enseñar. La
 * página y el PDF leen lo mismo, así que dicen lo mismo.
 */
public final class VistaDelInformeGeneral {

    public static final String SIN_GENERAR = "SIN_GENERAR";
    public static final String ESCRIBIENDO = "ESCRIBIENDO";
    public static final String GENERADO = "GENERADO";
    public static final String ERROR = "ERROR";

    private VistaDelInformeGeneral() {
    }

    /**
     * Lo de hoy de una persona, que no se guarda.
     *
     * @param pretension nula si quien mira no puede verla
     */
    public record Alguien(String nombre, String pretension, boolean sigue) {

        public Alguien {
            nombre = SinNombres.compuesto(nombre);
        }
    }

    /** En qué va el informe: sin generar, escribiendo, generado (y con qué cambios) o con un error. */
    public record Situacion(String estado, String motivo, Instant generadoEn, String generadoPor,
                            List<String> cambios) {

        public static Situacion de(String estado, String motivo) {
            return new Situacion(estado, motivo, null, null, List.of());
        }
    }

    /**
     * Lo de la vacante de hoy.
     *
     * @param gente      por postulación: todos los de la vacante
     * @param candidatos los calificados, para cambiar a alguien
     */
    public record DeLaVacante(Long vacanteId, String vacante, String empresa, boolean vePretension,
                              List<Long> primeros, List<Long> paraGenerar, boolean sonLosPrimeros,
                              Map<Long, Alguien> gente, List<CandidatoVista> candidatos) {
    }

    public static InformeGeneral de(DeLaVacante v, Situacion situacion, Comparacion c, Textos textos) {
        Map<String, String> cortos = cortos(c, v.gente());
        Map<String, String> nombres = c.personas().stream()
                .collect(Collectors.toMap(Persona::letra, p -> v.gente().get(p.postulacionId()).nombre()));
        Function<String, String> con = texto -> Marcas.poner(texto, cortos, nombres);
        return new InformeGeneral(v.vacanteId(), v.vacante(), v.empresa(), situacion.estado(),
                situacion.motivo(), situacion.generadoEn(), situacion.generadoPor(), situacion.cambios(),
                v.sonLosPrimeros(), v.primeros(), v.paraGenerar(), c.calificados(), v.vePretension(),
                c.soloCv(), con.apply(FrasesConDatos.titular(c)),
                FrasesConDatos.avisos(c).stream().map(con).toList(),
                c.etapas().stream().map(e -> etapa(e, c)).toList(), personas(c, v, cortos, con),
                c.criterios().stream().map(x -> criterio(x, c, con)).toList(),
                c.preguntas().stream().map(p -> pregunta(p, c, con)).toList(),
                textos == null ? null : textos(textos, c, cortos, con), v.candidatos());
    }

    /** El nombre corto de cada letra. */
    static Map<String, String> cortos(Comparacion c, Map<Long, Alguien> gente) {
        List<String> cortos = SinNombres.cortos(
                c.personas().stream().map(p -> gente.get(p.postulacionId()).nombre()).toList(),
                c.personas().stream().map(Persona::lugar).toList());
        Map<String, String> salida = new LinkedHashMap<>();
        for (int i = 0; i < cortos.size(); i++) {
            salida.put(c.personas().get(i).letra(), cortos.get(i));
        }
        return salida;
    }

    /** Cómo se nombra a una postulación al decir qué cambió: con su nombre corto si está en el informe. */
    public static Function<Long, String> nombreDe(Comparacion c, Map<Long, Alguien> gente) {
        Map<String, String> cortos = cortos(c, gente);
        Map<Long, String> porId = c.personas().stream()
                .collect(Collectors.toMap(Persona::postulacionId, p -> cortos.get(p.letra())));
        return id -> porId.containsKey(id) ? porId.get(id) : gente.get(id).nombre();
    }

    // ================================================================== las etapas

    private static EtapaVista etapa(EtapaComparada e, Comparacion c) {
        return new EtapaVista(e.codigo(), e.nombre(),
                EtapasDelInformeGeneral.corto(e.codigo(), c.soloCv(), e.nombre()), peso(e, c), e.peso() != null);
    }

    private static String peso(EtapaComparada e, Comparacion c) {
        if (c.etapas().size() == 1) {
            return "es la única etapa";
        }
        if (e.peso() != null) {
            return "pesa " + FormatoDelInforme.notaRedonda(e.peso()) + " %";
        }
        if (EtapasDelInformeGeneral.CV.equals(e.codigo())) {
            return "ya cuenta en Perfil Integral";
        }
        // Sin pesos en la vacante no hay ponderada, y entonces no se dice de ninguna.
        return c.etapas().stream().anyMatch(x -> x.peso() != null) ? "no cuenta en la ponderada" : null;
    }

    // ================================================================== las personas

    private static List<PersonaVista> personas(Comparacion c, DeLaVacante v, Map<String, String> cortos,
                                               Function<String, String> con) {
        List<PersonaVista> salida = new ArrayList<>();
        for (int i = 0; i < c.personas().size(); i++) {
            Persona p = c.personas().get(i);
            Persona antes = i == 0 ? null : c.personas().get(i - 1);
            Alguien hoy = v.gente().get(p.postulacionId());
            boolean completa = p.faltan().isEmpty();
            salida.add(new PersonaVista(p.postulacionId(), hoy.nombre(), cortos.get(p.letra()), p.lugar(),
                    p.ponderada() == null ? null : FrasesConDatos.unDecimal(p.ponderada()), p.ponderada(),
                    completa ? null : p.hechas() + " de " + p.total() + " etapas", completa,
                    antes == null ? null : con.apply(FrasesConDatos.frente(antes, p, c)),
                    antes != null && FrasesConDatos.ventaja(antes, p, c).parejos(),
                    c.etapas().stream().map(e -> entera(p.notas().get(e.codigo()))).collect(Collectors.toList()),
                    con.apply(p.experiencia().total()), con.apply(p.experiencia().ultimoPuesto()),
                    con.apply(p.experiencia().ultimoDetalle()), con.apply(p.experiencia().formacion()),
                    con.apply(p.masFuerte()), con.apply(p.masRiesgoso()), puntos(p.fuertes(), con),
                    puntos(p.fortalecer(), con), puntos(p.criticos(), con), puntos(p.porVerificar(), con),
                    p.requisitos().stream().map(con).toList(), hoy.pretension(), hoy.sigue()));
        }
        return salida;
    }

    private static Integer entera(BigDecimal nota) {
        return nota == null ? null : nota.setScale(0, RoundingMode.HALF_UP).intValue();
    }

    private static List<PuntoComparado> puntos(List<PuntoComparado> puntos, Function<String, String> con) {
        return puntos.stream()
                .map(p -> new PuntoComparado(con.apply(p.texto()), con.apply(p.detalle()), p.estado())).toList();
    }

    // ================================================================== criterios y respuestas

    private static CriterioVista criterio(CriterioComparado x, Comparacion c, Function<String, String> con) {
        return new CriterioVista(x.etapa(), x.etapa() + "." + x.clave(), x.nombre(), x.version(), x.diferencia(),
                porPersona(c, letra -> {
                    NotaDeCriterio n = x.notas().get(letra);
                    return n == null ? null : new NotaDeCriterio(n.nota(), n.sobre(), n.porcentaje(), n.ajustada(),
                            con.apply(n.motivoAjuste()), con.apply(n.porque()));
                }), c.personas().stream().map(p -> sinNota(x, p)).collect(Collectors.toList()));
    }

    /** Por qué una persona no tiene nota en un criterio, o nulo si la tiene. */
    private static String sinNota(CriterioComparado x, Persona p) {
        if (x.notas().containsKey(p.letra())) {
            return null;
        }
        if (!p.notas().containsKey(x.etapa())) {
            return "Aún sin nota";
        }
        return x.version() == null ? "Sin dato" : "Otra versión";
    }

    private static PreguntaVista pregunta(PreguntaComun p, Comparacion c, Function<String, String> con) {
        return new PreguntaVista(p.clave(),
                EtapasDelInformeGeneral.PRUEBA.equals(p.etapa()) ? "la prueba" : "la evaluación", p.criterio(),
                con.apply(p.enunciado()), porPersona(c, letra -> {
                    RespuestaComun r = p.respuestas().get(letra);
                    return r == null ? null : new RespuestaComun(con.apply(r.respuesta()), con.apply(r.demostro()));
                }));
    }

    /** Uno por persona, en su orden. Con nulos: por eso no es {@code toList()} del flujo. */
    private static <T> List<T> porPersona(Comparacion c, Function<String, T> dato) {
        return c.personas().stream().map(p -> dato.apply(p.letra())).collect(Collectors.toList());
    }

    // ================================================================== los textos

    private static TextosVista textos(Textos t, Comparacion c, Map<String, String> cortos,
                                      Function<String, String> con) {
        Map<String, Persona> porLetra = c.personas().stream()
                .collect(Collectors.toMap(Persona::letra, Function.identity()));
        return new TextosVista(con.apply(t.porQueVaPrimero()),
                porPersona(c, letra -> con.apply(t.lineas().get(letra))),
                t.duelos().stream().map(d -> duelo(d, porLetra, c, cortos, con)).toList(),
                t.prioridades().stream().map(p -> prioridad(p, porLetra, cortos, con)).toList(),
                preguntas(t.paraTodos(), con),
                porPersona(c, letra -> preguntas(t.porPersona().getOrDefault(letra, List.of()), con)));
    }

    private static DueloVista duelo(Duelo d, Map<String, Persona> porLetra, Comparacion c,
                                    Map<String, String> cortos, Function<String, String> con) {
        Persona a = porLetra.get(d.va());
        Persona b = porLetra.get(d.sigue());
        return new DueloVista(a.postulacionId(), b.postulacionId(), cortos.get(d.va()), cortos.get(d.sigue()),
                con.apply(FrasesConDatos.ventaja(a, b, c).texto()), con.apply(d.porque()),
                con.apply(d.mejorDelOtro()), con.apply(d.cambiaria()));
    }

    private static PrioridadVista prioridad(Prioridad p, Map<String, Persona> porLetra, Map<String, String> cortos,
                                            Function<String, String> con) {
        Persona quien = porLetra.get(p.quien());
        return new PrioridadVista(con.apply(p.necesitas()), quien.postulacionId(), cortos.get(p.quien()),
                quien.lugar(), con.apply(p.motivo()));
    }

    private static List<Pregunta> preguntas(List<Pregunta> preguntas, Function<String, String> con) {
        return preguntas.stream()
                .map(p -> new Pregunta(con.apply(p.pregunta()), con.apply(p.aclara()), con.apply(p.buenaRespuesta())))
                .toList();
    }
}
