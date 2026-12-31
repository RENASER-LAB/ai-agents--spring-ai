package com.renaser.ai.ai_engine.informe.service.general;

import static com.renaser.ai.ai_engine.informe.service.FormatoDelInforme.hay;

import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Comparacion;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Duelo;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Persona;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Pregunta;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Prioridad;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Textos;
import com.renaser.ai.ai_engine.informe.service.RedaccionDelInforme;
import com.renaser.ai.ai_engine.informe.service.general.BorradorDelInforme.PorRevisar;
import com.renaser.ai.ai_engine.informe.service.general.OrdenQueDice.Contexto;
import com.renaser.ai.ai_engine.informe.service.general.RespuestaDeLaIa.DueloIa;
import com.renaser.ai.ai_engine.informe.service.general.RespuestaDeLaIa.PostulanteIa;
import com.renaser.ai.ai_engine.informe.service.general.RespuestaDeLaIa.PreguntaIa;
import com.renaser.ai.ai_engine.informe.service.general.RespuestaDeLaIa.PrioridadIa;
import com.renaser.ai.ai_engine.informe.service.general.RespuestaDeLaIa.TextoIa;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Comprueba cada texto del agente del informe general antes de guardarlo. Primero lo comprueba el
 * código: un texto se descarta, y en su lugar va la frase hecha con los datos ({@link FrasesConDatos}),
 * cuando:
 * <ul>
 *   <li>no señala en qué datos se basa, o señala uno que no existe o que es de otra persona;
 *   <li>trae una cifra que no está en los datos de las personas de las que habla, en números o en letras;
 *   <li>nombra a un postulante que no está en el informe, o un nombre propio que no está en los datos;
 *   <li>contradice el orden ({@link OrdenQueDice}), o decide por la persona ({@link RecomendacionEnUnTexto});
 *   <li>menciona un dato personal;
 *   <li>sale vacío, cortado o demasiado largo.
 * </ul>
 * Si no hay frase posible, el bloque no sale.
 *
 * <p>Las reglas del código no leen lo que solo se da a entender. Por eso los que quedan los revisa
 * después la IA ({@link BorradorDelInforme}), y se guarda <b>solo</b> lo que ella aprueba. El recorrido es
 * el mismo las dos veces: la primera junta lo que hay que revisar; la segunda, con lo aprobado, arma los
 * textos que se guardan.
 */
final class RevisionDeTextos {

    static final int LINEA = 120;
    static final int PORQUE_PRIMERO = 700;
    static final int DEL_PAR = 400;
    static final int NECESITAS = 90;
    static final int MOTIVO = 300;
    static final int DE_LA_PREGUNTA = 300;
    private static final int FRASES_MINIMAS = 2;
    private static final int FRASES_MAXIMAS = 4;
    private static final int PRIORIDADES_MAXIMAS = 4;
    private static final int PRIORIDADES_MINIMAS = 2;
    private static final int PREGUNTAS_POR_PERSONA = 3;
    private static final String SI_NECESITAS = "si necesitas ";
    private static final String DE_PRIORIDAD = "prioridad.";
    /** Una frase completa no acaba en una de estas: se cortó. */
    private static final Set<String> NO_CIERRAN = Set.of("y", "e", "o", "u", "de", "del", "con", "que", "para",
            "por", "en", "la", "el", "los", "las", "un", "una", "su", "sus", "a", "al", "pero", "porque", "como",
            "sin", "sobre", "entre");

    private final Comparacion comparacion;
    private final DatosParaLaIa datos;
    private final List<String> letras;
    private final List<Integer> lugares;
    private final String todosLosDatos;
    /** Los que aprobó la segunda revisión, o nulo mientras no se ha hecho. */
    private final Set<String> aprobados;
    /** Los que pasan en este recorrido, por su lugar en el informe. */
    private final Map<String, PorRevisar> pasan = new LinkedHashMap<>();
    private int descartados;

    private RevisionDeTextos(Comparacion comparacion, DatosParaLaIa datos, Set<String> aprobados) {
        this.comparacion = comparacion;
        this.datos = datos;
        this.aprobados = aprobados;
        this.letras = comparacion.personas().stream().map(Persona::letra).toList();
        this.lugares = comparacion.personas().stream().map(Persona::lugar).toList();
        // «Postulante» es la palabra con la que se nombra a todos: no es un nombre inventado.
        this.todosLosDatos = SinNombres.compuesto("postulante\n" + datos.textoDe(Set.copyOf(letras)))
                .toLowerCase(Locale.ROOT);
    }

    /**
     * Lo que queda por revisar después de la comprobación del código, o vacío si de la respuesta no se
     * pudo usar ni un texto: eso no es un informe escrito, es un fallo.
     */
    static Optional<BorradorDelInforme> comprobar(Comparacion comparacion, DatosParaLaIa datos,
                                                  RespuestaDeLaIa respuesta) {
        if (respuesta == null) {
            return Optional.empty();
        }
        RevisionDeTextos revision = new RevisionDeTextos(comparacion, datos, null);
        revision.revisar(respuesta);
        return revision.pasan.isEmpty() ? Optional.empty() : Optional.of(new BorradorDelInforme(comparacion,
                datos, respuesta, List.copyOf(revision.pasan.values())));
    }

    /** Los textos que se guardan con lo que aprobó la segunda revisión, o vacío si no aprobó ninguno. */
    static Optional<Textos> conLosAprobados(Comparacion comparacion, DatosParaLaIa datos,
                                            RespuestaDeLaIa respuesta, Set<String> aprobados) {
        RevisionDeTextos revision = new RevisionDeTextos(comparacion, datos, aprobados);
        Textos textos = revision.revisar(respuesta);
        return revision.pasan.isEmpty() ? Optional.empty() : Optional.of(textos);
    }

    private Textos revisar(RespuestaDeLaIa r) {
        Map<String, PostulanteIa> suyos = porLetra(r.postulantes());
        Map<String, String> lineas = new LinkedHashMap<>();
        Map<String, List<Pregunta>> porPersona = new LinkedHashMap<>();
        String primero = porQueVaPrimero(r.porQueVaPrimero());
        for (Persona p : comparacion.personas()) {
            PostulanteIa suyo = suyos.get(p.letra());
            String linea = linea(p, suyo == null ? null : suyo.linea());
            if (linea != null) {
                lineas.put(p.letra(), linea);
            }
            porPersona.put(p.letra(), preguntas(p, suyo == null ? null : suyo.preguntas()));
        }
        List<Duelo> duelos = duelos(sinNulos(r.frenteAlSiguiente()));
        List<Prioridad> prioridades = prioridades(sinNulos(r.prioridades()));
        List<Pregunta> paraTodos = paraTodos(sinNulos(r.preguntasParaTodos()));
        return new Textos(primero, lineas, duelos, prioridades, paraTodos, porPersona, descartados);
    }

    // ================================================================== cada bloque

    private String porQueVaPrimero(TextoIa t) {
        String deLaIa = t == null ? null : texto(t.texto());
        boolean vale = deLaIa != null
                && seBasa(t.basadoEn(), Set.of(letras.getFirst()), Set.copyOf(letras))
                && frases(deLaIa) >= FRASES_MINIMAS && frases(deLaIa) <= FRASES_MAXIMAS
                && sirve(deLaIa, PORQUE_PRIMERO, Set.copyOf(letras), sobre(letras.getFirst()));
        return pasa(vale, "primero", "Por qué va primero " + postulante(letras.getFirst()), deLaIa)
                ? FrasesConDatos.conPunto(deLaIa) : FrasesConDatos.porQueVaPrimero(comparacion);
    }

    private String linea(Persona p, TextoIa t) {
        String deLaIa = t == null ? null : texto(t.texto());
        // Se lee con el nombre corto donde ahora dice «Postulante A»: esa palabra no cuenta.
        boolean vale = deLaIa != null
                && deLaIa.replace(SinNombres.POSTULANTE, "").length() <= LINEA
                && sirveCon(deLaIa, Integer.MAX_VALUE, t.basadoEn(), Set.of(p.letra()), sobre(p.letra()));
        return pasa(vale, p.letra() + ".linea", "Lo que distingue a " + postulante(p.letra())
                + " y su principal duda", deLaIa) ? FrasesConDatos.conPunto(deLaIa) : FrasesConDatos.linea(p);
    }

    /** Un par seguido del informe: el que no viene, o viene al revés, sale con los datos. */
    private List<Duelo> duelos(List<DueloIa> propuestos) {
        List<Duelo> salida = new ArrayList<>();
        int usados = 0;
        for (int i = 1; i < letras.size(); i++) {
            Persona a = comparacion.personas().get(i - 1);
            Persona b = comparacion.personas().get(i);
            Duelo conDatos = FrasesConDatos.duelo(a, b, comparacion);
            DueloIa suyo = propuestos.stream()
                    .filter(d -> a.letra().equals(letra(d.va())) && b.letra().equals(letra(d.sigue())))
                    .findFirst().orElse(null);
            if (suyo == null) {
                salida.add(conDatos);
                continue;
            }
            usados++;
            Set<String> par = Set.of(a.letra(), b.letra());
            boolean seBasa = seBasa(suyo.basadoEn(), par, Set.copyOf(letras));
            String va = postulante(a.letra());
            String sigue = postulante(b.letra());
            String id = a.letra() + "-" + b.letra();
            salida.add(new Duelo(a.letra(), b.letra(),
                    delPar(suyo.porque(), seBasa, entre(a, b, false), conDatos.porque(),
                            id + ".porque", "Por qué " + va + " va antes que " + sigue),
                    delPar(suyo.mejorDelOtro(), seBasa, entre(b, a, false), conDatos.mejorDelOtro(),
                            id + ".mejorDelOtro", "En qué es mejor " + sigue + " que " + va),
                    delPar(suyo.cambiaria(), seBasa, entre(b, a, true), conDatos.cambiaria(),
                            id + ".cambiaria", "Qué podría hacer que " + sigue + " pasara a " + va)));
        }
        // Los pares que no existen en este orden: el 2.º delante del 1.º, uno que no es seguido…
        descartados += propuestos.size() - usados;
        return salida;
    }

    private String delPar(String propuesto, boolean seBasa, Contexto orden, String conDatos, String id,
                          String sobre) {
        String deLaIa = texto(propuesto);
        boolean vale = seBasa && deLaIa != null
                && sirve(deLaIa, DEL_PAR, Set.of(orden.deQuien(), orden.frenteA()), orden);
        return pasa(vale, id, sobre, deLaIa) ? FrasesConDatos.conPunto(deLaIa) : conDatos;
    }

    private List<Prioridad> prioridades(List<PrioridadIa> propuestas) {
        List<Prioridad> salida = new ArrayList<>();
        Set<String> vistas = new HashSet<>();
        for (int i = 0; i < propuestas.size(); i++) {
            PrioridadIa p = propuestas.get(i);
            String quien = letra(p.quien());
            String necesitas = necesitas(p.necesitas());
            String motivo = texto(p.motivo());
            boolean vale = necesitas != null && motivo != null && letras.contains(quien)
                    && salida.size() < PRIORIDADES_MAXIMAS
                    && sirve(necesitas, NECESITAS, Set.of(quien), sobre(null))
                    && sirveCon(motivo, MOTIVO, p.basadoEn(), Set.of(quien), sobre(quien))
                    && vistas.add(SinNombres.plana(necesitas));
            if (pasa(vale, DE_PRIORIDAD + (i + 1), "Quién destaca si la empresa necesita algo concreto",
                    "Si necesitas " + necesitas + ": " + postulante(quien) + ". " + motivo)) {
                salida.add(new Prioridad(necesitas, quien, FrasesConDatos.conPunto(motivo)));
            }
        }
        if (salida.size() < PRIORIDADES_MINIMAS) {
            // Con una sola no hay entre qué elegir: el bloque no sale.
            descartados += salida.size();
            pasan.keySet().removeIf(id -> id.startsWith(DE_PRIORIDAD));
            return List.of();
        }
        return salida;
    }

    /** Lo que sigue a «Si necesitas …»: en minúscula, sin repetirlo y sin punto. */
    private String necesitas(String propuesto) {
        String t = texto(propuesto);
        if (t == null) {
            return null;
        }
        if (t.toLowerCase(Locale.ROOT).startsWith(SI_NECESITAS)) {
            t = t.substring(SI_NECESITAS.length()).strip();
        }
        while (t.endsWith(".")) {
            t = t.substring(0, t.length() - 1).strip();
        }
        if (t.isEmpty()) {
            return null;
        }
        boolean sigla = t.length() > 1 && Character.isUpperCase(t.charAt(1));
        return sigla ? t : Character.toLowerCase(t.charAt(0)) + t.substring(1);
    }

    private List<Pregunta> paraTodos(List<PreguntaIa> propuestas) {
        List<Pregunta> salida = new ArrayList<>();
        for (int i = 0; i < propuestas.size(); i++) {
            Pregunta q = pregunta(propuestas.get(i));
            boolean vale = q != null && salida.size() < FrasesConDatos.DOS_PREGUNTAS
                    && preguntaSirve(q, Set.copyOf(letras));
            if (pasa(vale, "todos.pregunta." + (i + 1), "Pregunta de entrevista para todo el grupo", entera(q))) {
                salida.add(q);
            }
        }
        for (Pregunta q : FrasesConDatos.paraTodos(comparacion)) {
            if (salida.size() < FrasesConDatos.DOS_PREGUNTAS) {
                salida.add(q);
            }
        }
        return salida;
    }

    private List<Pregunta> preguntas(Persona p, List<PreguntaIa> propuestas) {
        List<Pregunta> salida = new ArrayList<>();
        List<PreguntaIa> suyas = sinNulos(propuestas);
        for (int i = 0; i < suyas.size(); i++) {
            Pregunta q = pregunta(suyas.get(i));
            Set<String> deQuien = q == null ? Set.of() : conLosNombrados(Set.of(p.letra()), entera(q));
            boolean vale = q != null && salida.size() < PREGUNTAS_POR_PERSONA
                    && seBasa(suyas.get(i).basadoEn(), Set.of(p.letra()), deQuien) && preguntaSirve(q, deQuien);
            if (pasa(vale, p.letra() + ".pregunta." + (i + 1),
                    "Pregunta de entrevista para " + postulante(p.letra()), entera(q))) {
                salida.add(q);
            }
        }
        return salida.isEmpty() ? FrasesConDatos.porPersona(p, PREGUNTAS_POR_PERSONA) : salida;
    }

    private Pregunta pregunta(PreguntaIa p) {
        String pregunta = texto(p.pregunta());
        String aclara = texto(p.aclara());
        String buena = texto(p.buenaRespuesta());
        return pregunta == null || aclara == null || buena == null ? null
                : new Pregunta(FrasesConDatos.conPunto(pregunta), FrasesConDatos.conPunto(aclara),
                        FrasesConDatos.conPunto(buena));
    }

    /** La pregunta con lo que aclara y lo que se espera: así la lee quien revisa, y así se revisa junta. */
    private static String entera(Pregunta q) {
        return q == null ? null : q.pregunta() + " Qué aclara: " + q.aclara() + " Una buena respuesta: "
                + q.buenaRespuesta();
    }

    private boolean preguntaSirve(Pregunta q, Set<String> deQuien) {
        return Stream.of(q.pregunta(), q.aclara(), q.buenaRespuesta())
                .allMatch(t -> sirve(t, DE_LA_PREGUNTA, deQuien, sobre(null)));
    }

    // ================================================================== la comprobación

    /** El orden con el que se comprueba un texto sobre una persona, o sobre ninguna en concreto. */
    private Contexto sobre(String letra) {
        return new Contexto(letras, lugares, letra, null, false);
    }

    /** El de un texto de dos seguidas: habla de {@code quien} si no la nombra. */
    private Contexto entre(Persona quien, Persona otra, boolean loQueCambiaria) {
        return new Contexto(letras, lugares, quien.letra(), otra.letra(), loQueCambiaria);
    }

    private boolean sirveCon(String texto, int maximo, List<String> basadoEn, Set<String> duenos, Contexto orden) {
        Set<String> deQuien = conLosNombrados(duenos, texto);
        return seBasa(basadoEn, duenos, deQuien) && sirve(texto, maximo, deQuien, orden);
    }

    /**
     * Si los datos en que dice basarse existen, son de las personas de las que habla y al menos uno es
     * de quien toca.
     */
    private boolean seBasa(List<String> basadoEn, Set<String> duenos, Set<String> deQuien) {
        List<String> ids = sinNulos(basadoEn).stream().map(String::strip).toList();
        if (ids.isEmpty() || !ids.stream().allMatch(datos::existe)) {
            return false;
        }
        boolean suyos = ids.stream().map(datos::letraDe).allMatch(l -> l == null || deQuien.contains(l));
        return suyos && ids.stream().map(datos::letraDe).anyMatch(l -> l != null && duenos.contains(l));
    }

    private Set<String> conLosNombrados(Set<String> duenos, String texto) {
        Set<String> salida = new HashSet<>(duenos);
        MencionesEnUnTexto.nombradas(texto).stream().filter(letras::contains).forEach(salida::add);
        return salida;
    }

    /** Todo lo demás: lo que se puede comprobar mirando solo el texto y los datos. */
    private boolean sirve(String texto, int maximo, Set<String> deQuien, Contexto orden) {
        return texto.length() <= maximo && !estaCortado(texto)
                && letras.containsAll(MencionesEnUnTexto.nombradas(texto))
                && !DatosPersonales.menciona(texto) && !Marcas.citaLoTapado(texto)
                && !RecomendacionEnUnTexto.laHace(texto) && !OrdenQueDice.contradice(texto, orden)
                && CifrasDeUnTexto.permitidas(datos.textoDe(conLosNombrados(deQuien, texto)))
                        .containsAll(CifrasDeUnTexto.de(texto))
                && !RedaccionDelInforme.traeUnNombreInventado(texto, todosLosDatos);
    }

    /** Si acaba a medias: con «…», una coma, una palabra que pide otra detrás o algo sin cerrar. */
    static boolean estaCortado(String texto) {
        if (texto.contains("…") || texto.contains("...")
                || cuantas(texto, '(') != cuantas(texto, ')') || cuantas(texto, '«') != cuantas(texto, '»')) {
            return true;
        }
        char ultimo = texto.charAt(texto.length() - 1);
        if (",;:-(¿¡«".indexOf(ultimo) >= 0) {
            return true;
        }
        if (!Character.isLetter(ultimo)) {
            return false;
        }
        String ultima = SinNombres.plana(SinNombres.palabras(texto).getLast().texto());
        // «Postulante A» acaba en letra suelta y está completo.
        return NO_CIERRAN.contains(ultima) && Character.isLowerCase(ultimo);
    }

    private static long cuantas(String texto, char signo) {
        return texto.chars().filter(c -> c == signo).count();
    }

    /** Cuántas frases trae: las que cierran con punto, interrogación o exclamación. */
    static int frases(String texto) {
        int cuantas = 0;
        for (int i = 0; i < texto.length(); i++) {
            boolean cierra = ".?!".indexOf(texto.charAt(i)) >= 0;
            boolean acaba = i + 1 == texto.length() || Character.isWhitespace(texto.charAt(i + 1));
            cuantas += cierra && acaba ? 1 : 0;
        }
        char ultimo = texto.charAt(texto.length() - 1);
        return ".?!".indexOf(ultimo) >= 0 ? cuantas : cuantas + 1;
    }

    // ================================================================== piezas

    /** El texto en una línea, cada tilde en su letra y «Postulante B» entero, o nulo si venía vacío. */
    private String texto(String propuesto) {
        if (!hay(propuesto)) {
            return null;
        }
        return MencionesEnUnTexto.conPostulante(
                String.join(" ", SinNombres.compuesto(propuesto).strip().split("\\s++")), letras);
    }

    /** «A», «a» o «Postulante A» → «A». */
    private static String letra(String valor) {
        String limpio = valor == null ? "" : valor.strip().toUpperCase(Locale.ROOT);
        String prefijo = SinNombres.POSTULANTE.toUpperCase(Locale.ROOT);
        return limpio.startsWith(prefijo) ? limpio.substring(prefijo.length()).strip() : limpio;
    }

    private static Map<String, PostulanteIa> porLetra(Map<String, PostulanteIa> suyos) {
        Map<String, PostulanteIa> salida = new LinkedHashMap<>();
        if (suyos != null) {
            suyos.forEach((clave, valor) -> salida.putIfAbsent(letra(clave), valor));
        }
        return salida;
    }

    private static <T> List<T> sinNulos(List<T> lista) {
        return lista == null ? List.of() : lista.stream().filter(java.util.Objects::nonNull).toList();
    }

    private static String postulante(String letra) {
        return SinNombres.POSTULANTE + letra;
    }

    /**
     * Si ese texto sale en el informe: tiene que valer para el código y, si la segunda revisión ya está
     * hecha, ser uno de los que aprobó. Uno que no se le mandó no está aprobado.
     *
     * @param id dónde va: el mismo en los dos recorridos
     */
    private boolean pasa(boolean vale, String id, String sobre, String texto) {
        if (!vale || aprobados != null && !aprobados.contains(id)) {
            descartados++;
            return false;
        }
        pasan.put(id, new PorRevisar(id, sobre, FrasesConDatos.conPunto(texto)));
        return true;
    }
}
