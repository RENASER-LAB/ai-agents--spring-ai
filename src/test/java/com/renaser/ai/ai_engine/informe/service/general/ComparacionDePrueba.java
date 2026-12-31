package com.renaser.ai.ai_engine.informe.service.general;

import com.renaser.ai.ai_engine.informe.dto.DtosInforme.Enlace;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.CandidatoVista;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Comparacion;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.CriterioComparado;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Duelo;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.EtapaComparada;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.ExperienciaComparada;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.InformeGeneral;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.NotaDeCriterio;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Persona;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Pregunta;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.PreguntaComun;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Prioridad;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.PuntoComparado;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.RespuestaComun;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Textos;
import com.renaser.ai.ai_engine.informe.service.InformesDePrueba;
import com.renaser.ai.ai_engine.informe.service.PdfDelInforme;
import com.renaser.ai.ai_engine.informe.service.general.CapitulosDelInformeGeneral.Capitulo;
import com.renaser.ai.ai_engine.informe.service.general.CapitulosDelInformeGeneral.Detalle;
import com.renaser.ai.ai_engine.informe.service.general.RespuestaDeLaIa.DueloIa;
import com.renaser.ai.ai_engine.informe.service.general.RespuestaDeLaIa.PostulanteIa;
import com.renaser.ai.ai_engine.informe.service.general.RespuestaDeLaIa.PreguntaIa;
import com.renaser.ai.ai_engine.informe.service.general.RespuestaDeLaIa.PrioridadIa;
import com.renaser.ai.ai_engine.informe.service.general.RespuestaDeLaIa.TextoIa;
import com.renaser.ai.ai_engine.informe.service.general.VistaDelInformeGeneral.Alguien;
import com.renaser.ai.ai_engine.informe.service.general.VistaDelInformeGeneral.DeLaVacante;
import com.renaser.ai.ai_engine.informe.service.general.VistaDelInformeGeneral.Situacion;
import com.renaser.ai.ai_engine.perfilintegral.dto.DtosCalificacionIa.DatosDeLaVacante;
import com.renaser.ai.ai_engine.postulacion.service.impl.AnonimizadorCv;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Una vacante inventada con sus cinco primeros, para las pruebas del informe general: cuatro etapas
 * —a la quinta persona le faltan la prueba y la Simulación—, un riesgo crítico, un requisito que no se
 * cumple, una nota ajustada y una respuesta en común que falta.
 */
public final class ComparacionDePrueba {

    static final String CV = EtapasDelInformeGeneral.CV;
    static final String PERFIL = EtapasDelInformeGeneral.PERFIL;
    static final String PRUEBA = EtapasDelInformeGeneral.PRUEBA;
    static final String SIMULACION = EtapasDelInformeGeneral.SIMULACION;
    static final List<String> NOMBRES = List.of("Ana Torres Quispe", "Luis Paredes Soto", "Elena Rivas Campos",
            "Marco Díaz León", "Rosa Medina Paz");
    static final String PRETENSION = "S/ 4 321";
    static final Instant GENERADO = Instant.parse("2026-12-30T19:32:00Z");

    private ComparacionDePrueba() {
    }

    // ================================================================== la comparación

    public static Comparacion cinco() {
        List<EtapaComparada> etapas = List.of(new EtapaComparada(CV, "CV", null),
                new EtapaComparada(PERFIL, "Perfil Integral", BigDecimal.valueOf(40)),
                new EtapaComparada(PRUEBA, "Prueba del puesto", BigDecimal.valueOf(40)),
                new EtapaComparada(SIMULACION, "Simulación", BigDecimal.valueOf(20)));
        List<Persona> personas = List.of(
                persona("A", 11L, 1, "86.1", 82, 84, 91, 80),
                persona("B", 12L, 2, "84.0", 88, 86, 85, 78),
                persona("C", 13L, 3, "76.4", 74, 72, 80, 78),
                persona("D", 14L, 4, "70.2", 65, 70, 71, 69),
                persona("E", 15L, 5, "68.0", 66, 68, null, null));
        List<CriterioComparado> criterios = List.of(
                criterio(SIMULACION, "manejo-del-cliente", "Manejo del cliente", 100, 80, 78, 78, 69, null),
                criterio(PRUEBA, "plan-de-reclutamiento", "Plan de reclutamiento", 25, 23, 19, 20, 14, null),
                criterio(PRUEBA, "costo-por-contratacion", "Costo por contratación", 25, 22, 24, 18, 20, null),
                criterio(PERFIL, "orientacion-a-resultados", "Orientación a resultados", 100, 84, 90, 70, 66, 71),
                criterio(CV, "resultados-demostrables", "Resultados demostrables", 100, 82, 88, 74, 65, 66));
        return new Comparacion(false, 8, etapas, personas, criterios, List.of(preguntaComun()));
    }

    static Persona persona(String letra, Long id, int lugar, String ponderada, Integer cv, Integer perfil,
                           Integer prueba, Integer simulacion) {
        Map<String, BigDecimal> notas = new LinkedHashMap<>();
        List<String> faltan = new ArrayList<>();
        nota(notas, faltan, CV, cv);
        nota(notas, faltan, PERFIL, perfil);
        nota(notas, faltan, PRUEBA, prueba);
        nota(notas, faltan, SIMULACION, simulacion);
        boolean primera = "A".equals(letra);
        return new Persona(letra, id, lugar, new BigDecimal(ponderada), 4 - faltan.size(), 4, faltan, notas,
                new ExperienciaComparada("4 años y 2 meses", "Analista de Selección",
                        "Grupo Andino, 2 años", "Psicología, Universidad de Lima"),
                List.of(new PuntoComparado("Redujo el tiempo de contratación de 30 a 18 días", null, "Demostrado"),
                        new PuntoComparado("Ordena un proceso de principio a fin", null, null)),
                List.of(new PuntoComparado("Le falta profundidad en indicadores", "Que practique con un tablero.",
                        null)),
                primera ? List.of() : "B".equals(letra)
                        ? List.of(new PuntoComparado("Su respuesta sobre la planilla no coincide con su CV",
                                "¿Quién cerraba la planilla?", null)) : List.of(),
                List.of(new PuntoComparado("«Manejo de planillas y nómina»",
                        "¿Cuántos colaboradores tenía la última planilla que cerraste?", "Sigue pendiente")),
                "D".equals(letra) ? List.of("Disponibilidad para viajar") : List.of(),
                List.of(new PuntoComparado("«Bajé la rotación de 12 a 7 por ciento»", null, "Demostrado")),
                "Arma un plan de reclutamiento completo",
                "B".equals(letra) ? "Su respuesta sobre la planilla no coincide con su CV"
                        : "Le falta profundidad en indicadores");
    }

    private static void nota(Map<String, BigDecimal> notas, List<String> faltan, String etapa, Integer nota) {
        if (nota == null) {
            faltan.add(etapa);
        } else {
            notas.put(etapa, BigDecimal.valueOf(nota));
        }
    }

    static CriterioComparado criterio(String etapa, String clave, String nombre, int sobre, Integer... notas) {
        Map<String, NotaDeCriterio> porLetra = new LinkedHashMap<>();
        int mayor = 0;
        int menor = 100;
        for (int i = 0; i < notas.length; i++) {
            if (notas[i] == null) {
                continue;
            }
            int porcentaje = Math.round(notas[i] * 100f / sobre);
            mayor = Math.max(mayor, porcentaje);
            menor = Math.min(menor, porcentaje);
            // La primera nota de la prueba la ajustó alguien del equipo.
            boolean ajustada = i == 0 && "plan-de-reclutamiento".equals(clave);
            porLetra.put(letra(i), new NotaDeCriterio(String.valueOf(notas[i]), sobre == 100 ? null : "/ " + sobre,
                    porcentaje, ajustada, ajustada ? "Explicó mejor el plan en la llamada" : null,
                    "Propone los pasos en orden y da un ejemplo con cifras de su trabajo."));
        }
        return new CriterioComparado(etapa, clave, nombre, null, mayor - menor, porLetra);
    }

    static String letra(int i) {
        return String.valueOf((char) ('A' + i));
    }

    private static PreguntaComun preguntaComun() {
        Map<String, RespuestaComun> respuestas = new LinkedHashMap<>();
        for (int i = 0; i < 4; i++) {
            respuestas.put(letra(i), new RespuestaComun("Primero reviso el perfil con el área y luego publico el "
                    + "aviso. Respuesta número " + (i + 1) + ".", i == 3 ? null
                    : "Ordena los pasos y piensa en el tiempo de cobertura."));
        }
        return new PreguntaComun("pregunta.1", PRUEBA, "Plan de reclutamiento",
                "Tienes que cubrir 12 vacantes en 30 días. ¿Cómo lo harías?", respuestas);
    }

    /** Dos personas de una vacante que solo mira el CV: una etapa, sin respuestas en común. */
    static Comparacion dosSoloCv() {
        Comparacion c = cinco();
        List<Persona> dos = c.personas().subList(0, 2).stream().map(p -> new Persona(p.letra(), p.postulacionId(),
                p.lugar(), p.ponderada(), 1, 1, List.of(), Map.of(PERFIL, p.notas().get(PERFIL)), p.experiencia(),
                p.fuertes(), p.fortalecer(), p.criticos(), p.porVerificar(), p.requisitos(), p.logros(),
                p.masFuerte(), p.masRiesgoso())).toList();
        return new Comparacion(true, 2, List.of(new EtapaComparada(PERFIL, "CV", BigDecimal.valueOf(100))), dos,
                List.of(criterio(PERFIL, "resultados-demostrables", "Resultados demostrables", 100, 82, 88)),
                List.of());
    }

    static final List<String> NOMBRES_LARGOS = List.of("María del Carmen Fernández-Maldonado Villavicencio",
            "María del Carmen Fernández-Maldonado Bustamante", "José Alessandro Huamanchumo Santisteban",
            "Christopher Maximiliano Casahuamán Yupanqui", "Wenceslao Bartolomé Etchegaray de la Quintana");
    static final String VACANTE_LARGA = "Coordinadora de Reclutamiento, Selección y Desarrollo de Personas para "
            + "las Tiendas del Norte, Centro y Sur del País con Disponibilidad para Viajar cada Semana";
    /** Lo último de cada texto largo: si está en el archivo, no se cortó. */
    static final String FIN = "hastaelfinal";

    /** Lo mismo con todo muy largo: la explicación, la respuesta y cada texto escrito. */
    static Comparacion conTextosMuyLargos() {
        Comparacion c = cinco();
        List<Persona> personas = c.personas().stream().map(p -> new Persona(p.letra(), p.postulacionId(), p.lugar(),
                p.ponderada(), p.hechas(), p.total(), p.faltan(), p.notas(), p.experiencia(),
                List.of(punto("fuerte", p), punto("otro fuerte", p)), List.of(punto("fortalecer", p)),
                List.of(punto("critico", p)), List.of(punto("verificar", p), punto("otra duda", p)),
                List.of(largo("requisito", p.letra(), 12)), p.logros(), largo("masfuerte", p.letra(), 25),
                largo("masriesgoso", p.letra(), 25))).toList();
        List<CriterioComparado> criterios = c.criterios().stream().map(x -> {
            Map<String, NotaDeCriterio> notas = new LinkedHashMap<>();
            x.notas().forEach((letra, n) -> notas.put(letra, new NotaDeCriterio(n.nota(), n.sobre(), n.porcentaje(),
                    true, largo("motivo" + x.clave(), letra, 20), largo("porque" + x.clave(), letra, 120))));
            return new CriterioComparado(x.etapa(), x.clave(), x.nombre(), x.version(), x.diferencia(), notas);
        }).toList();
        Map<String, RespuestaComun> respuestas = new LinkedHashMap<>();
        c.preguntas().getFirst().respuestas().keySet().forEach(letra -> respuestas.put(letra,
                new RespuestaComun(largo("respuesta", letra, 900), largo("demostro", letra, 60))));
        return new Comparacion(false, 8, c.etapas(), personas, criterios, List.of(new PreguntaComun("pregunta.1",
                PRUEBA, "Plan de reclutamiento", largo("enunciado", "", 60), respuestas)));
    }

    private static PuntoComparado punto(String que, Persona p) {
        String limpio = que.replace(" ", "");
        return new PuntoComparado(largo(limpio, p.letra(), 40), largo("detalle" + limpio, p.letra(), 30), null);
    }

    /** Un texto con ese número de palabras que acaba en una marca que se puede buscar. */
    static String largo(String que, String letra, int palabras) {
        String[] unas = {"coordina", "equipos", "de", "reclutamiento", "con", "responsabilidad", "y", "plazos"};
        StringBuilder s = new StringBuilder("Empieza");
        for (int i = 0; i < palabras; i++) {
            s.append(' ').append(unas[i % unas.length]);
        }
        return s.append(' ').append(marca(que, letra)).append('.').toString();
    }

    static String marca(String que, String letra) {
        return que.replace("-", "") + letra.toLowerCase(java.util.Locale.ROOT) + FIN;
    }

    // ================================================================== lo que responde la IA

    /** Los datos de esa comparación como los recibe la IA. */
    static DatosParaLaIa insumo(Comparacion c) {
        return new DatosParaLaIa(c, puesto(), new AnonimizadorCv());
    }

    /** El puesto, con un aviso que trae el correo y el celular de quien contrata. */
    public static DatosDeLaVacante puesto() {
        return new DatosDeLaVacante("Analista de Recursos Humanos",
                "Buscamos a alguien que ordene la selección. Escribe a rrhh@ejemplo.test o al 987 654 321.",
                "Contratar mejor", "Publicar avisos y entrevistar", "Dos años de experiencia", null, null, null, null,
                null, null);
    }

    /** Un veredicto de la segunda revisión que dice lo mismo en las tres preguntas. */
    public static Map<String, Object> veredicto(String id, Object dice) {
        return Map.of("id", id, "contradiceElOrden", dice, "recomiendaODescarta", dice, "datoPersonal", dice);
    }

    /** La segunda revisión de alguien que aprueba todo lo que le mandan. */
    public static RevisionDeLaIa apruebaTodo(Object insumo) {
        return new RevisionDeLaIa(((BorradorDelInforme.Insumo) insumo).textos().stream()
                .map(t -> (Object) veredicto(t.id(), "no")).toList());
    }

    /** Una respuesta en la que todo pasa la comprobación. */
    public static RespuestaDeLaIa respuestaBuena() {
        Map<String, PostulanteIa> postulantes = new LinkedHashMap<>();
        List<DueloIa> duelos = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            String letra = letra(i);
            postulantes.put(letra, new PostulanteIa(
                    new TextoIa("Arma un plan completo y con fechas.", List.of(letra + ".perfil.orientacion-a-resultados")),
                    List.of(new PreguntaIa("¿Quién cerraba la planilla?", "Si el cierre fue suyo",
                            "Un caso propio, con su resultado", List.of(letra + ".duda.1")))));
            if (i > 0) {
                duelos.add(new DueloIa(letra(i - 1), letra, "Postulante " + letra(i - 1) + " ordena mejor los pasos.",
                        "Postulante " + letra + " explica mejor sus resultados.",
                        "Que Postulante " + letra + " aclare lo de la planilla.",
                        List.of(letra(i - 1) + ".orden", letra + ".orden")));
            }
        }
        return new RespuestaDeLaIa(new TextoIa("Postulante A arma el plan más completo del grupo. "
                + "Saca 23 de 25 en el plan de reclutamiento, y Postulante B saca 19.",
                List.of("A.prueba.plan-de-reclutamiento", "B.prueba.plan-de-reclutamiento")), postulantes, duelos,
                List.of(new PrioridadIa("que cubra vacantes rápido", "A", "Su plan cubre 12 vacantes en 30 días.",
                                List.of("A.pregunta.1")),
                        new PrioridadIa("cuidar el presupuesto", "B", "Saca 24 de 25 en el costo.",
                                List.of("B.prueba.costo-por-contratacion"))),
                List.of(new PreguntaIa("Cuéntame de un proceso que se te cayó.", "Cómo reacciona", "Un caso propio", null),
                        new PreguntaIa("¿Qué mides cada semana?", "Si mide", "Un indicador con su meta", null)));
    }

    // ================================================================== los textos

    /** Al máximo de lo que se acepta de la IA. */
    static Textos textosMuyLargos(Comparacion c) {
        Map<String, String> lineas = new LinkedHashMap<>();
        Map<String, List<Pregunta>> porPersona = new LinkedHashMap<>();
        List<Duelo> duelos = new ArrayList<>();
        for (int i = 0; i < c.personas().size(); i++) {
            String letra = c.personas().get(i).letra();
            lineas.put(letra, hasta(RevisionDeTextos.LINEA, "linea", letra));
            porPersona.put(letra, List.of(preguntaLarga("una" + letra), preguntaLarga("dos" + letra),
                    preguntaLarga("tres" + letra)));
            if (i > 0) {
                duelos.add(new Duelo(c.personas().get(i - 1).letra(), letra,
                        hasta(RevisionDeTextos.DEL_PAR, "vaantes", letra),
                        hasta(RevisionDeTextos.DEL_PAR, "mejordelotro", letra),
                        hasta(RevisionDeTextos.DEL_PAR, "cambiaria", letra)));
            }
        }
        List<Prioridad> prioridades = List.of("A", "B", "C", "D").stream().map(letra -> new Prioridad(
                hasta(RevisionDeTextos.NECESITAS, "necesitas", letra), letra,
                hasta(RevisionDeTextos.MOTIVO, "motivo", letra))).toList();
        return new Textos(hasta(RevisionDeTextos.PORQUE_PRIMERO, "primero", ""), lineas, duelos, prioridades,
                List.of(preguntaLarga("todosuno"), preguntaLarga("todosdos")), porPersona, 0);
    }

    private static Pregunta preguntaLarga(String cual) {
        return new Pregunta(hasta(RevisionDeTextos.DE_LA_PREGUNTA, "pregunta" + cual, ""),
                hasta(RevisionDeTextos.DE_LA_PREGUNTA, "aclara" + cual, ""),
                hasta(RevisionDeTextos.DE_LA_PREGUNTA, "buena" + cual, ""));
    }

    /** Un texto de casi ese número de letras. */
    static String hasta(int letras, String que, String letra) {
        int palabras = 0;
        while (largo(que, letra, palabras + 1).length() <= letras) {
            palabras++;
        }
        return largo(que, letra, palabras);
    }

    /** Sin prioridades ni líneas: lo que queda cuando la IA no dio nada que sirva en esos bloques. */
    static Textos sinPrioridades(Comparacion c) {
        Textos t = textos(c);
        return new Textos(t.porQueVaPrimero(), Map.of(), t.duelos(), List.of(), t.paraTodos(), t.porPersona(), 3);
    }

    public static Textos textos(Comparacion c) {
        Map<String, String> lineas = new LinkedHashMap<>();
        Map<String, List<Pregunta>> porPersona = new LinkedHashMap<>();
        List<Duelo> duelos = new ArrayList<>();
        for (int i = 0; i < c.personas().size(); i++) {
            Persona p = c.personas().get(i);
            lineas.put(p.letra(), "Arma planes completos y con fechas; queda por comprobar la planilla.");
            porPersona.put(p.letra(), "A".equals(p.letra()) ? List.of() : List.of(
                    pregunta("¿Quién cerraba la planilla en tu último trabajo?"),
                    pregunta("¿Cómo mediste la rotación?")));
            if (i > 0) {
                Persona antes = c.personas().get(i - 1);
                duelos.add(new Duelo(antes.letra(), p.letra(),
                        "Postulante " + antes.letra() + " llega a un plan que se puede aplicar mañana.",
                        "Postulante " + p.letra() + " calcula mejor los costos.",
                        "Que Postulante " + p.letra() + " demuestre que cerró la planilla."));
            }
        }
        return new Textos("Postulante A tiene la prueba más completa del grupo. Su plan de reclutamiento trae pasos, "
                + "fechas y responsables. Postulante B la supera en el CV.", lineas, duelos,
                List.of(new Prioridad("que cubra vacantes rápido", "A", "Su plan cubre 12 vacantes en 30 días."),
                        new Prioridad("cuidar el presupuesto", "B", "Es quien mejor calcula el costo.")),
                List.of(pregunta("Cuéntame de un proceso que se te cayó."), pregunta("¿Qué mides cada semana?")),
                porPersona, 0);
    }

    static Pregunta pregunta(String texto) {
        return new Pregunta(texto, "Si el resultado fue suyo o del equipo.", "Un caso propio, con cifras.");
    }

    // ================================================================== lo que se enseña

    public static InformeGeneral informe(Comparacion c, Textos textos, List<String> cambios) {
        return informe(c, textos, cambios, NOMBRES, "Analista de Recursos Humanos");
    }

    static InformeGeneral informe(Comparacion c, Textos textos, List<String> cambios, List<String> nombres,
                                  String vacante) {
        Map<Long, Alguien> gente = new LinkedHashMap<>();
        List<CandidatoVista> candidatos = new ArrayList<>();
        for (int i = 0; i < c.personas().size(); i++) {
            Persona p = c.personas().get(i);
            gente.put(p.postulacionId(), new Alguien(nombres.get(i), PRETENSION, true));
            candidatos.add(new CandidatoVista(p.postulacionId(), nombres.get(i), p.lugar(), "80,0", null));
        }
        List<Long> ids = c.personas().stream().map(Persona::postulacionId).toList();
        return VistaDelInformeGeneral.de(new DeLaVacante(5L, vacante, "Renaser Consulting", true, ids, ids, true,
                        gente, candidatos),
                new Situacion(VistaDelInformeGeneral.GENERADO, null, GENERADO, "Lucía Ramos", cambios), c, textos);
    }

    /** El capítulo de cada persona, con los informes de verdad de sus etapas. */
    static List<Capitulo> capitulos(InformeGeneral informe) {
        PdfDelInforme pdf = new PdfDelInforme();
        List<Capitulo> salida = new ArrayList<>();
        for (int i = 0; i < informe.personas().size(); i++) {
            List<Detalle> detalles = new ArrayList<>();
            for (int e = 0; e < informe.etapas().size(); e++) {
                if (informe.personas().get(i).notas().get(e) == null) {
                    continue;
                }
                String etapa = informe.etapas().get(e).codigo();
                detalles.add(new Detalle(etapa, switch (etapa) {
                    case CV -> pdf.generar(InformesDePrueba.cv(3));
                    case PERFIL -> pdf.generar(InformesDePrueba.evaluacion());
                    case PRUEBA -> pdf.generar(InformesDePrueba.prueba(List.of()));
                    default -> null;
                }));
            }
            salida.add(new Capitulo(informe.personas().get(i), List.of(
                    new Enlace("Currículum", "https://ejemplo.test/cv/" + i, "CV"),
                    new Enlace("LinkedIn", "https://ejemplo.test/in/" + i, "LINKEDIN")), detalles));
        }
        return salida;
    }
}
