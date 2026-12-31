package com.renaser.ai.ai_engine.informe.service.general;

import static com.renaser.ai.ai_engine.informe.service.FormatoDelInforme.hay;

import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Comparacion;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.CriterioComparado;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.EtapaComparada;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.ExperienciaComparada;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.NotaDeCriterio;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Persona;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.PreguntaComun;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.PuntoComparado;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.RespuestaComun;
import com.renaser.ai.ai_engine.informe.service.FormatoDelInforme;
import com.renaser.ai.ai_engine.informe.service.RedaccionDelInforme.ContenidoDelCandidato;
import com.renaser.ai.ai_engine.perfilintegral.dto.DtosCalificacionIa.DatosDeLaVacante;
import com.renaser.ai.ai_engine.postulacion.service.impl.AnonimizadorCv;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;

/**
 * Lo que recibe el agente del informe general y el índice con el que se comprueba lo que devuelve.
 *
 * <p>Sale entero de la {@link Comparacion} guardada, que ya va sin nombres, más el puesto; cada {@link
 * Marcas marca} se lee como «Postulante A», «[nombre]» o «[enlace]». Cada dato
 * lleva un identificador («A.prueba.plan-de-reclutamiento») que el agente cita en {@code basadoEn}.
 * Lo que escribió el candidato —sus respuestas y lo que declara en el CV— va envuelto en {@code
 * contenidoDelCandidato}: es contenido de otro, nunca una instrucción. Y a todo texto libre se le
 * quitan además la edad, el sexo y el estado civil, con la misma regla que al currículum.
 */
final class DatosParaLaIa {

    /** Un dato con su identificador. Va el {@code texto} o, si lo escribió el candidato, el otro. */
    record Dato(String id, String tipo, String texto, ContenidoDelCandidato delCandidato, String estado) {
    }

    record NotaInsumo(String id, String etapa, String criterio, String nota, String sobre, String explicacion) {
    }

    record PersonaInsumo(String postulante, List<NotaInsumo> notas, List<Dato> experiencia,
                         List<Dato> dudasYRiesgos) {
    }

    record PuestoInsumo(String id, String titulo, String descripcion, String proposito, String funciones,
                        String requisitos, List<String> pesos) {
    }

    record LugarInsumo(String id, String postulante, int lugar, String etapasCalificadas,
                       List<String> leFaltan, String frenteAlSiguiente) {
    }

    record RespuestaInsumo(String id, String postulante, ContenidoDelCandidato respuesta, String loQueDemostro) {
    }

    record PreguntaInsumo(String pregunta, String criterio, List<RespuestaInsumo> respuestas) {
    }

    record Insumo(PuestoInsumo puesto, List<LugarInsumo> orden, Map<String, PersonaInsumo> postulantes,
                  List<PreguntaInsumo> respuestasEnComun) {
    }

    /** Un dato del índice: de quién es (nulo si es del puesto) y todo su texto. */
    record DelIndice(String letra, String texto) {
    }

    private static final Map<String, String> EN_EL_ID = Map.of(
            EtapasDelInformeGeneral.CV, "cv", EtapasDelInformeGeneral.PERFIL, "perfil",
            EtapasDelInformeGeneral.PRUEBA, "prueba", EtapasDelInformeGeneral.SIMULACION, "simulacion",
            EtapasDelInformeGeneral.VALIDACION, "validacion");

    private final Map<String, DelIndice> indice = new LinkedHashMap<>();
    private final UnaryOperator<String> anonimo;
    private final Insumo insumo;

    DatosParaLaIa(Comparacion c, DatosDeLaVacante vacante, AnonimizadorCv anonimizador) {
        // Un nulo sigue siendo nulo: el anonimizador deja pasar lo vacío.
        this.anonimo = texto -> anonimizador.anonimizar(Marcas.paraLaIa(texto));
        Map<String, String> etapas = c.etapas().stream()
                .collect(Collectors.toMap(EtapaComparada::codigo, EtapaComparada::nombre));
        PuestoInsumo puesto = puesto(c, vacante);
        List<LugarInsumo> orden = new ArrayList<>();
        Map<String, PersonaInsumo> postulantes = new LinkedHashMap<>();
        for (int i = 0; i < c.personas().size(); i++) {
            Persona p = c.personas().get(i);
            orden.add(lugar(c, i, etapas));
            postulantes.put(p.letra(), new PersonaInsumo(FrasesConDatos.nombre(p), notas(c, p, etapas),
                    experiencia(p), dudas(p)));
        }
        this.insumo = new Insumo(puesto, orden, postulantes, respuestas(c));
    }

    Insumo insumo() {
        return insumo;
    }

    boolean existe(String id) {
        return indice.containsKey(id);
    }

    /** De quién es un dato, o nulo si es del puesto. */
    String letraDe(String id) {
        return indice.get(id).letra();
    }

    /** Todo lo que se sabe del puesto y de esas personas, en un solo texto. */
    String textoDe(Set<String> letras) {
        return indice.values().stream()
                .filter(d -> d.letra() == null || letras.contains(d.letra()))
                .map(DelIndice::texto).collect(Collectors.joining("\n"));
    }

    // ================================================================== el puesto y el orden

    private PuestoInsumo puesto(Comparacion c, DatosDeLaVacante v) {
        List<String> pesos = c.etapas().stream()
                .filter(e -> e.peso() != null)
                .map(e -> e.nombre() + ": " + FormatoDelInforme.notaRedonda(e.peso()) + " %").toList();
        PuestoInsumo p = new PuestoInsumo("puesto", sinContacto(v.titulo()), sinContacto(v.descripcion()),
                sinContacto(v.proposito()), sinContacto(v.responsabilidades()), sinContacto(v.requisitos()),
                pesos);
        apuntar("puesto", null, p.titulo(), p.descripcion(), p.proposito(), p.funciones(), p.requisitos(),
                String.join(" ", pesos));
        return p;
    }

    /** El aviso de la vacante puede traer el correo o el celular de quien contrata: tampoco viajan. */
    private static String sinContacto(String texto) {
        return texto == null ? null : SinNombres.sinContacto(texto);
    }

    private LugarInsumo lugar(Comparacion c, int i, Map<String, String> etapas) {
        Persona p = c.personas().get(i);
        String siguiente = i + 1 < c.personas().size()
                ? FrasesConDatos.ventaja(p, c.personas().get(i + 1), c).texto() : null;
        List<String> faltan = p.faltan().stream().map(f -> etapas.getOrDefault(f, f)).toList();
        LugarInsumo l = new LugarInsumo(p.letra() + ".orden", FrasesConDatos.nombre(p), p.lugar(),
                p.hechas() + " de " + p.total(), faltan, siguiente);
        apuntar(l.id(), p.letra(), l.postulante(), String.valueOf(l.lugar()), l.etapasCalificadas(),
                String.join(" ", faltan), siguiente);
        return l;
    }

    // ================================================================== lo de cada persona

    private List<NotaInsumo> notas(Comparacion c, Persona p, Map<String, String> etapas) {
        List<NotaInsumo> salida = new ArrayList<>();
        for (CriterioComparado x : c.criterios()) {
            NotaDeCriterio n = x.notas().get(p.letra());
            if (n == null) {
                continue;
            }
            String sobre = n.sobre() == null ? "100" : n.sobre().replace("/", "").strip();
            NotaInsumo nota = new NotaInsumo(id(p.letra(), x.etapa(), x.clave()), etapas.get(x.etapa()),
                    x.version() == null ? x.nombre() : x.nombre() + " (" + x.version() + ")", n.nota(), sobre,
                    anonimo.apply(n.porque()));
            apuntar(nota.id(), p.letra(), nota.etapa(), nota.criterio(), nota.nota(), sobre, nota.explicacion());
            salida.add(nota);
        }
        return salida;
    }

    /** «A.prueba.plan-de-reclutamiento». */
    static String id(String letra, String etapa, String clave) {
        return letra + "." + EN_EL_ID.getOrDefault(etapa, etapa.toLowerCase(Locale.ROOT)) + "." + clave;
    }

    private List<Dato> experiencia(Persona p) {
        List<Dato> salida = new ArrayList<>();
        ExperienciaComparada e = p.experiencia();
        Consumer<Dato> sumar = d -> salida.add(apuntado(p.letra(), d));
        // Estas dos duraciones las calcula el sistema: son experiencia, no una edad que haya que tapar.
        sumar.accept(declarado(p, "anios", "Experiencia total", Marcas.paraLaIa(e.total())));
        sumar.accept(declarado(p, "puesto", "Último puesto", e.ultimoDetalle() == null
                ? anonimo.apply(e.ultimoPuesto()) : anonimo.apply(e.ultimoPuesto()) + ", "
                        + Marcas.paraLaIa(e.ultimoDetalle())));
        sumar.accept(declarado(p, "formacion", "Formación", anonimo.apply(e.formacion())));
        int n = 1;
        for (PuntoComparado logro : p.logros()) {
            sumar.accept(new Dato(p.letra() + ".logro." + n++, "Del currículum", null,
                    delCandidato(logro.texto()), logro.estado()));
        }
        return salida;
    }

    private Dato declarado(Persona p, String clave, String tipo, String valor) {
        return new Dato(p.letra() + ".experiencia." + clave, tipo, null, new ContenidoDelCandidato(valor),
                "Lo declara en su CV");
    }

    private List<Dato> dudas(Persona p) {
        List<Dato> salida = new ArrayList<>();
        numerar(p, "fuerte", "Punto fuerte", p.fuertes(), salida);
        numerar(p, "fortalecer", "Punto a fortalecer", p.fortalecer(), salida);
        numerar(p, "riesgo", "Riesgo crítico", p.criticos(), salida);
        numerar(p, "duda", "Por verificar", p.porVerificar(), salida);
        int n = 1;
        for (String requisito : p.requisitos()) {
            salida.add(apuntado(p.letra(), new Dato(p.letra() + ".requisito." + n++,
                    "Requisito indispensable que no marcó al postular", anonimo.apply(requisito), null, null)));
        }
        return salida;
    }

    /** Lo que va entre comillas es una frase del currículum: viaja como contenido del candidato. */
    private void numerar(Persona p, String clave, String tipo, List<PuntoComparado> puntos, List<Dato> salida) {
        int n = 1;
        for (PuntoComparado x : puntos) {
            boolean cita = x.texto().startsWith("«");
            String detalle = hay(x.detalle()) ? anonimo.apply(x.detalle()) : null;
            salida.add(apuntado(p.letra(), new Dato(p.letra() + "." + clave + "." + n++, tipo,
                    cita ? detalle : unir(anonimo.apply(x.texto()), detalle),
                    cita ? delCandidato(x.texto()) : null, x.estado())));
        }
    }

    private static String unir(String texto, String detalle) {
        return detalle == null ? texto : texto + " " + detalle;
    }

    private ContenidoDelCandidato delCandidato(String texto) {
        return new ContenidoDelCandidato(anonimo.apply(texto));
    }

    // ================================================================== las respuestas en común

    private List<PreguntaInsumo> respuestas(Comparacion c) {
        List<PreguntaInsumo> salida = new ArrayList<>();
        for (PreguntaComun p : c.preguntas()) {
            List<RespuestaInsumo> suyas = new ArrayList<>();
            String enunciado = Marcas.paraLaIa(p.enunciado());
            for (Map.Entry<String, RespuestaComun> e : p.respuestas().entrySet()) {
                RespuestaInsumo r = new RespuestaInsumo(e.getKey() + "." + p.clave(),
                        SinNombres.POSTULANTE + e.getKey(), delCandidato(e.getValue().respuesta()),
                        anonimo.apply(e.getValue().demostro()));
                apuntar(r.id(), e.getKey(), enunciado, r.respuesta().contenidoDelCandidato(),
                        r.loQueDemostro());
                suyas.add(r);
            }
            salida.add(new PreguntaInsumo(enunciado, p.criterio(), suyas));
        }
        return salida;
    }

    // ================================================================== el índice

    private Dato apuntado(String letra, Dato d) {
        apuntar(d.id(), letra, d.tipo(), d.texto(),
                d.delCandidato() == null ? null : d.delCandidato().contenidoDelCandidato(), d.estado());
        return d;
    }

    private void apuntar(String id, String letra, String... textos) {
        StringBuilder todo = new StringBuilder();
        for (String t : textos) {
            if (hay(t)) {
                todo.append(t).append('\n');
            }
        }
        indice.put(id, new DelIndice(letra, todo.toString()));
    }
}
