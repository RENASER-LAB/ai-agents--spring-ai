package com.renaser.ai.ai_engine.informe.service.general;

import static com.renaser.ai.ai_engine.informe.service.general.Frases.cerca;
import static com.renaser.ai.ai_engine.informe.service.general.Frases.donde;
import static com.renaser.ai.ai_engine.informe.service.general.Frases.empieza;
import static com.renaser.ai.ai_engine.informe.service.general.Frases.en;
import static com.renaser.ai.ai_engine.informe.service.general.Frases.esPostulante;
import static com.renaser.ai.ai_engine.informe.service.general.Frases.hay;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Lee en un texto quién va delante de quién y lo compara con el orden del informe.
 *
 * <p>No busca frases hechas: en cada frase mira si algo coloca a una persona («primer lugar», «antes que»,
 * «supera a», «seguida de», «mejor nota final que», «detrás de»…), a quién coloca y frente a quién, y si va
 * negado. Decir en qué es mejor quien va detrás está permitido, y es lo que se le pide a la IA: «supera a
 * Postulante A en el CV» pasa y «supera a Postulante A en la nota final», no. Ante la duda, contradice: en
 * lugar del texto sale la frase hecha con los datos.
 */
final class OrdenQueDice {

    /**
     * Con qué se compara un texto.
     *
     * @param orden          las letras del informe, de la primera a la última
     * @param lugares        el lugar de cada una en la vacante, que puede no ser seguido
     * @param deQuien        de quién habla el texto si no la nombra, o nulo
     * @param frenteA        en un par, la otra persona; nulo si el texto no es de un par
     * @param loQueCambiaria si el texto dice qué cambiaría el orden: ahí sí se puede suponer otro
     */
    record Contexto(List<String> orden, List<Integer> lugares, String deQuien, String frenteA,
                    boolean loQueCambiaria) {
    }

    private static final int EL_ULTIMO = 0;
    private static final Map<String, Integer> ORDINALES = Map.ofEntries(Map.entry("primer", 1),
            Map.entry("primero", 1), Map.entry("primera", 1), Map.entry("segundo", 2), Map.entry("segunda", 2),
            Map.entry("tercer", 3), Map.entry("tercero", 3), Map.entry("tercera", 3), Map.entry("cuarto", 4),
            Map.entry("cuarta", 4), Map.entry("quinto", 5), Map.entry("quinta", 5), Map.entry("ultimo", EL_ULTIMO),
            Map.entry("ultima", EL_ULTIMO));
    private static final Set<String> NO_ES_EL_ORDEN = Set.of("su", "sus", "un", "una", "mi", "tu", "cada");
    private static final Set<String> SITIO = Set.of("lugar", "puesto", "posicion", "sitio", "opcion", "ubicacion");
    /** Colocan a alguien en un orden: «va primero», «queda detrás». */
    private static final Set<String> COLOCAN = Set.of("va", "van", "vaya", "ir", "iria", "ira", "esta", "este",
            "estar", "estaria", "queda", "quede", "quedar", "quedaria", "quedo", "quedara", "ocupa", "ocupar",
            "ocuparia", "ocupe", "merece", "mereceria", "pone", "poner", "pondria", "ponerla", "ponerlo", "coloca",
            "colocar", "colocarla", "colocarlo", "ubica", "ubicar", "es", "ser", "sea", "seria", "sera", "viene",
            "aparece", "figura", "sale", "salir", "saldria", "corresponde", "toca");
    /** Lo mismo, si detrás no va lo que se termina: «termina primera», y no «termina primero lo urgente». */
    private static final Set<String> TERMINAN = Set.of("termina", "termino", "acaba", "acabo", "llega", "llego");
    private static final Set<String> TRAS_UN_LUGAR = Set.of("", Frases.COMA, "de", "del", "en", "por", "porque",
            "entre", "gracias", "con", "pero", "y", "aunque", "ya", "pues", "seguido", "seguida", "que", "para",
            "sobre", "frente", "si", "sin", "ante", "cuando");
    private static final Set<String> LISTA = Set.of("grupo", "lista", "ranking", "orden", "comparacion", "tabla",
            "clasificacion", "informe");
    private static final Set<String> TODOS = Set.of("todos", "todas", "resto", "demas", "grupo", "cinco", "cuatro",
            "tres", "dos", "ambos", "ambas");
    private static final List<String> SUPERAN = List.of("supera", "supero", "aventaj", "adelanta", "adelanto",
            "vence", "vencio", "rebasa", "sobrepasa", "desplaza", "alcanza", "quita",
            "arrebata");
    private static final Set<String> GANAN = Set.of("gana", "gano", "ganar", "ganaria", "ganara");
    private static final List<String> PIERDEN = List.of("pierde", "perderia", "cede", "ceder");
    private static final Set<String> LO = Set.of("la", "lo", "le");
    private static final Set<String> TRAS_EL_LUGAR = Set.of("le", "es", "seria", "debe", "deberia", "ser",
            "corresponde", "corresponderia", "toca", "tocaria", "va", "ir", "para", "a", "de", "sea", "tiene",
            "tendria", "que", "lo", "ocupa", "merece");

    /** Lo que mide todo el recorrido: ahí solo va por delante quien va antes. */
    private static final Set<String> DE_TODO = Set.of("final", "finales", "total", "totales", "global", "globales",
            "ponderada", "ponderado", "general", "promedio", "conjunto", "acumulado", "acumulada", "ranking",
            "orden", "todo", "lista", "grupo", "comparacion", "informe");
    private static final Set<String> NOTAS = Set.of("nota", "puntaje", "calificacion", "puntuacion", "resultado",
            "puntos", "ponderada", "ponderado", "promedio", "desempeno", "rendimiento", "total", "suma");
    /** La nota con uno de estos es la de todo el recorrido. */
    private static final Set<String> FINAL = Set.of("final", "total", "global", "ponderada", "ponderado", "general",
            "acumulada", "acumulado", "ranking");
    /** Entre la nota y lo que se dice de ella: «su nota final es un poco mejor». */
    private static final Set<String> ENTRE_LA_NOTA = Set.of("es", "sea", "fue", "un", "poco", "algo", "mas", "la", "de",
            "tambien", "claramente", "ligeramente");
    private static final List<String> DE_UNA_PERSONA = List.of("complet", "fuert", "solid", "preparad", "capaz",
            "capacitad", "destacad", "competente", "calificad", "recomendable", "ubicad", "posicionad",
            "situad");
    private static final Set<String> MEJORES = Set.of("mejor", "mayor", "superior", "mas");
    private static final Set<String> PEORES = Set.of("peor", "menor", "inferior", "menos");
    /** «Rinde más que»: sin decir en qué, vale para todo. */
    private static final Set<String> RINDEN = Set.of("rinde", "rindio", "vale", "merece", "promete", "puntua");
    private static final List<String> A_QUIEN = List.of("candidat", "postulante", "perfil", "opcion", "persona",
            "eleccion");
    private static final Set<String> ES = Set.of("es", "seria", "sera", "sea", "resulta", "parece", "era", "ser",
            "esta", "queda", "sale");

    /** Hablan de quién va ganando. Si la frase no dice claramente que va detrás, no se guarda. */
    private static final Set<String> QUIEN_GANA = Set.of("delantera", "global", "globalmente", "balance", "ponderada",
            "ranking");
    private static final List<String> VAN_DETRAS = List.of("detras", "debajo", "abajo", "despues", "menor", "menos",
            "baj", "inferior", "no", "falta", "segund", "tercer", "cuart", "quint", "ultim", "cambiar", "cerca");
    private static final Set<String> SUPONEN = Set.of("podria", "iria", "pasaria", "quedaria", "estaria", "subiria",
            "superaria", "seria", "saldria", "ocuparia", "alcanzaria", "cambiaria", "adelantaria", "ganaria",
            "llegaria", "pondria", "sacaria", "encabezaria", "tendria", "puede", "podra");
    private static final Set<String> SI = Set.of("si", "con", "cuando");
    private static final List<String> MANDAN = List.of("debe", "deberi", "merec", "correspond", "conviene",
            "convendria", "toca", "justo", "hay");
    private static final Set<String> NIEGAN = Set.of("no", "nunca", "tampoco", "ni", "sin", "jamas");
    private static final Set<String> SEPARAN = Set.of(Frases.COMA, "y", "pero", "aunque", "porque", "que");
    private static final Set<String> COMPARAN_CON = Set.of("frente", "respecto", "diferencia", "comparacion",
            "antes", "delante", "encima", "detras", "debajo", "despues", "mejor", "mas", "menos", "mayor", "arriba",
            "abajo", "superior", "inferior", "lugar", "vez", "seguido", "seguida", "menor", "peor", "ventaja", "zaga");
    private static final Set<String> CORTAN = Set.of(Frases.COMA, "y", "pero", "aunque", "porque");
    private static final int NADIE = -1;

    private final Contexto c;
    private List<String> frase;
    /** De quién se habla si la frase no la nombra: de quien abre la anterior, o de quien es el texto. */
    private String deQuien;
    /** Con quién se la comparaba en la frase anterior, o nulo. */
    private String conQuien;

    private OrdenQueDice(Contexto c) {
        this.c = c;
        this.deQuien = c.deQuien();
        this.conQuien = c.frenteA();
    }

    /** Si el texto coloca a alguien donde no va. */
    static boolean contradice(String texto, Contexto c) {
        if (texto.indexOf('>') >= 0 || texto.indexOf('<') >= 0) {
            return true;
        }
        OrdenQueDice o = new OrdenQueDice(c);
        for (List<String> f : Frases.de(texto)) {
            o.frase = f;
            if (o.contradice()) {
                return true;
            }
            o.recuerda();
        }
        return false;
    }

    /** Quiénes abren esta frase, por si la que sigue no las nombra: «D ya rindió y E no. Por eso va antes». */
    private void recuerda() {
        List<String> nombradas = frase.stream().filter(Frases::esPostulante).map(Frases::letra).distinct().toList();
        if (!nombradas.isEmpty()) {
            deQuien = nombradas.getFirst();
            conQuien = nombradas.size() > 1 ? nombradas.get(1) : c.frenteA();
        }
    }

    private boolean contradice() {
        if (cambiaElOrden() || losListaAlReves() || diceQueGana()) {
            return true;
        }
        for (int i = 0; i < frase.size(); i++) {
            if (contradiceUnLugar(i) || contradiceAlComparar(i) || contradiceConLaNota(i)) {
                return true;
            }
        }
        return false;
    }

    /**
     * «El puntaje global favorece a Postulante B»: la que se nombra antes va detrás y se habla del
     * resultado de todo, sin decir que va detrás. Con una cifra no hace falta: se comprueba con los datos.
     */
    private boolean diceQueGana() {
        int primera = donde(frase, 0, frase.size(), Frases::esPostulante);
        int cual = lugarDe(letra(primera));
        return cual > 0 && hay(frase, QUIEN_GANA::contains) && !hay(frase, Frases::esCifra)
                && !hay(frase, p -> empieza(p, VAN_DETRAS)) && !hay(frase, SI::contains)
                && estaMalQueVayaAntes(letra(primera), laOtra(letra(primera), frase.size()), primera);
    }

    // ================================================================== «primer lugar», «va segunda»

    private boolean contradiceUnLugar(int i) {
        if (esLaCabeza(i)) {
            return estaMal(sujeto(i, i), 1, i);
        }
        Integer lugar = ORDINALES.get(frase.get(i));
        if (lugar == null || !hablaDelOrden(i)) {
            return false;
        }
        int hasta = SITIO.contains(en(frase, i + 1)) ? i + 1 : i;
        return estaMal(sujeto(i, hasta), lugar, i);
    }

    /** «Encabeza la lista», «a la cabeza», «la número uno», «lidera el grupo», y no «lidera equipos». */
    private boolean esLaCabeza(int i) {
        String p = frase.get(i);
        if (p.startsWith("encabez") || p.startsWith("lidera") || p.startsWith("abr")) {
            return donde(frase, i + 1, i + 4, LISTA::contains) >= 0 || i + 1 == frase.size();
        }
        if (GANAN.contains(p)) {
            return donde(frase, i + 1, i + 3, LISTA::contains) >= 0;
        }
        return "cabeza".equals(p) && ("en".equals(en(frase, i - 1)) || "a".equals(en(frase, i - 2)))
                || "numero".equals(p) && Set.of("uno", "1").contains(en(frase, i + 1))
                || "puntero".equals(p) || "puntera".equals(p);
    }

    /** Si ese «primero» coloca a alguien. En «qué tienda cubrir primero» o «su primer puesto», no. */
    private boolean hablaDelOrden(int i) {
        String antes = en(frase, i - 1);
        String despues = en(frase, i + 1);
        if (NO_ES_EL_ORDEN.contains(antes)) {
            return false;
        }
        if (SITIO.contains(despues)) {
            // «El último puesto que tuvo» es un trabajo.
            return !frase.get(i).startsWith("ultim") || !"puesto".equals(despues);
        }
        if (frase.get(i).endsWith("r")) {
            // «Primer mes», «tercer turno».
            return false;
        }
        boolean colocado = COLOCAN.contains(antes) && !Set.of("a", "al").contains(despues)
                || donde(frase, i - 3, i, p -> COLOCAN.contains(p) || TERMINAN.contains(p)) >= 0
                && TRAS_UN_LUGAR.contains(despues);
        boolean junto = esPostulante(despues)
                || (Set.of(Frases.COMA, "a").contains(despues) || COLOCAN.contains(despues))
                && esPostulante(en(frase, i + 2))
                || (esPostulante(antes) || Frases.COMA.equals(antes) && esPostulante(en(frase, i - 2)))
                && TRAS_UN_LUGAR.contains(despues);
        return colocado || junto;
    }

    private boolean estaMal(String quien, int lugar, int i) {
        int cual = lugarDe(quien);
        if (cual < 0 || seSupone(i)) {
            return false;
        }
        boolean acierta = lugar == EL_ULTIMO ? cual + 1 == c.orden().size()
                : lugar == cual + 1 || lugar == c.lugares().get(cual);
        return acierta == negado(i);
    }

    // ================================================================== «antes que», «supera a»

    private boolean contradiceAlComparar(int i) {
        return switch (frase.get(i)) {
            case "antes" -> antes(i);
            case "delante", "adelante", "encima", "arriba" -> porDelante(i, true);
            case "detras", "debajo", "abajo", "zaga" -> porDelante(i, false);
            case "despues", "luego", "tras" -> despues(i);
            case "seguido", "seguida" -> compara(i, siguiente(i, 3), true);
            case "sigue", "seguiria" -> LO.contains(en(frase, i - 1)) ? compara(i, siguiente(i, 2), true)
                    : "a".equals(en(frase, i + 1)) && compara(i, siguiente(i, 3), false);
            case "lugar", "vez" -> "de".equals(en(frase, i + 1)) && compara(i, siguiente(i, 3), true);
            case "atras" -> donde(frase, i - 3, i, p -> p.startsWith("dej")) >= 0 && !enUnaParte(i)
                    && compara(i, siguiente(i, 4), true);
            case "ventaja" -> tieneVentaja(i);
            case "puntos" -> leSacaPuntos(i);
            default -> supera(i);
        };
    }

    /** «Tiene ventaja sobre Postulante A», «le lleva ventaja», «la ventaja es de Postulante B». */
    private boolean tieneVentaja(int i) {
        if (enUnaParte(i)) {
            return false;
        }
        int otro = siguiente(i, 4);
        boolean sobreElla = otro >= 0 && Set.of("sobre", "a", "ante", "con").contains(en(frase, otro - 1));
        boolean esDeElla = ES.contains(en(frase, i + 1));
        boolean leLleva = donde(frase, i - 3, i, LO::contains) >= 0;
        return sobreElla ? compara(i, otro, true) : (esDeElla || leLleva) && compara(i, NADIE, true);
    }

    /** «Le saca 3 puntos a Postulante A». */
    private boolean leSacaPuntos(int i) {
        int otro = siguiente(i, 3);
        return otro >= 0 && Set.of("a", "sobre").contains(en(frase, otro - 1)) && !enUnaParte(i)
                && donde(frase, i - 4, i, p -> empieza(p, List.of("saca", "saco", "lleva", "llevo"))) >= 0
                && compara(i, otro, true);
    }

    private boolean antes(int i) {
        String despues = en(frase, i + 1);
        int otro = siguiente(i, 3);
        if (otro >= 0 && Set.of("que", "de").contains(despues)) {
            return compara(i, otro, true);
        }
        // «Va antes de la fecha límite» no es el orden; «va antes por su prueba», sí.
        return !Set.of("de", "del", "al").contains(despues) && donde(frase, i - 3, i, COLOCAN::contains) >= 0
                && compara(i, NADIE, true);
    }

    private boolean porDelante(int i, boolean delante) {
        boolean de = Set.of("de", "del").contains(en(frase, i + 1));
        int otro = de ? siguiente(i, 3) : NADIE;
        if (otro >= 0) {
            // «Está por encima de Postulante A en el CV» dice en qué es mejor.
            boolean enAlgo = Set.of("encima", "arriba", "debajo", "abajo").contains(frase.get(i)) && enUnaParte(i);
            return !enAlgo && compara(i, otro, delante);
        }
        if (de) {
            return donde(frase, i + 2, i + 5, TODOS::contains) >= 0
                    && estaMal(sujeto(i, i), delante ? 1 : EL_ULTIMO, i);
        }
        return donde(frase, i - 5, i, COLOCAN::contains) >= 0 && compara(i, NADIE, delante);
    }

    /** «Va después de Postulante A», «primero Postulante B y después Postulante A». */
    private boolean despues(int i) {
        String despues = en(frase, i + 1);
        boolean seguido = esPostulante(despues) || COLOCAN.contains(despues) && esPostulante(en(frase, i + 2));
        boolean coloca = donde(frase, i - 3, i, COLOCAN::contains) >= 0;
        if ("tras".equals(frase.get(i)) || "de".equals(despues)) {
            int otro = siguiente(i, 2);
            return coloca && otro >= 0 && compara(i, otro, false);
        }
        if (seguido) {
            int antes = donde(frase, 0, i, Frases::esPostulante);
            int otro = siguiente(i, 3);
            return antes >= 0 && estaMalQueVayaAntes(letra(ultimaAntesDe(i)), letra(otro), i);
        }
        return "despues".equals(frase.get(i)) && coloca && compara(i, NADIE, false);
    }

    private boolean supera(int i) {
        String p = frase.get(i);
        if (p.startsWith("superad")) {
            return "por".equals(en(frase, i + 1)) && !enUnaParte(i) && compara(i, siguiente(i, 3), false);
        }
        boolean gana = empieza(p, SUPERAN) || GANAN.contains(p);
        if (!gana && !empieza(p, PIERDEN) || enUnaParte(i)) {
            return false;
        }
        int otro = donde(frase, i + 1, i + 6, Frases::esPostulante);
        boolean aElla = otro >= 0 && Set.of("a", "ante", "contra", "con").contains(en(frase, otro - 1));
        if (aElla) {
            return compara(i, otro, gana);
        }
        // «A Postulante B lo supera Postulante A», «Postulante B la supera».
        return LO.contains(en(frase, i - 1)) && compara(i, NADIE, gana);
    }

    // ================================================================== «mejor nota final que»

    /**
     * «Tiene mejor nota final», «es mejor que», «es la más completa», y al revés, «saca menos puntos que»:
     * vale para todo, no para una parte.
     */
    private boolean contradiceConLaNota(int i) {
        String p = frase.get(i);
        if (!MEJORES.contains(p) && !PEORES.contains(p)) {
            return false;
        }
        boolean delante = MEJORES.contains(p) != en(frase, i + 1).startsWith("baj");
        int nota = laNota(i);
        boolean deTodo = nota >= 0 && (frase.get(nota).startsWith("ponderad")
                || donde(frase, nota + 1, nota + 3, FINAL::contains) >= 0 || hay(frase, "total"::equals));
        if (!deTodo && (enUnaParte(i) || nota < 0 && !esSuperior(i))) {
            return false;
        }
        int otro = donde(frase, i + 1, i + 9, Frases::esPostulante);
        boolean contraElla = otro >= 0 && donde(frase, i + 1, otro, Set.of("que", "a", "al")::contains) >= 0;
        if (contraElla || nota < 0 && ("superior".equals(p) || RINDEN.contains(en(frase, i - 1)))) {
            return compara(i, contraElla ? otro : NADIE, delante);
        }
        boolean laMas = donde(frase, i - 5, i, x -> "la".equals(x) || "el".equals(x)) >= 0;
        return laMas && delante && estaMal(sujeto(i, i), 1, i);
    }

    /** Dónde está la nota de la que se dice que es mejor: «mejor nota», «su ponderada es más alta». */
    private int laNota(int i) {
        if (NOTAS.contains(en(frase, i + 1))) {
            return i + 1;
        }
        int k = i - 1;
        while (k >= 0 && !NOTAS.contains(frase.get(k)) && (ENTRE_LA_NOTA.contains(frase.get(k))
                || DE_TODO.contains(frase.get(k)) || esPostulante(frase.get(k)))) {
            k--;
        }
        return k >= 0 && NOTAS.contains(frase.get(k)) ? k : NADIE;
    }

    /** «Es mejor que», «es la mejor.», «es la más completa»; en «es mejor analista» se dice en qué. */
    private boolean esSuperior(int i) {
        String despues = en(frase, i + 1);
        boolean sinDecirEnQue = TRAS_UN_LUGAR.contains(despues) || "a".equals(despues);
        if (sinDecirEnQue && RINDEN.contains(en(frase, i - 1))) {
            return true;
        }
        boolean deElla = empieza(despues, DE_UNA_PERSONA) || ORDINALES.containsKey(despues)
                || !Set.of("mas", "menos").contains(frase.get(i))
                && (sinDecirEnQue || empieza(despues, A_QUIEN));
        int es = donde(frase, i - 3, i, ES::contains);
        // «La mejor posicionada es Postulante B».
        boolean esElla = donde(frase, i + 1, i + 5, x -> ES.contains(x)) >= 0
                && esPostulante(en(frase, donde(frase, i + 1, i + 5, ES::contains) + 1));
        return deElla && (es >= 0 && !esDeUnaCosa(es) || esElla);
    }

    /** «El CV de Postulante B es mejor», «su plan es mejor»: lo mejor es el plan, no la persona. */
    private boolean esDeUnaCosa(int es) {
        int k = es - 1;
        if (esPostulante(en(frase, k)) && "de".equals(en(frase, k - 1))) {
            return !empieza(en(frase, k - 2), A_QUIEN);
        }
        return donde(frase, es - 3, es, x -> "su".equals(x) || "sus".equals(x)) >= 0;
    }

    /**
     * Si la frase compara solo una parte: «en el CV», «en costos», «la nota de la prueba», «la nota
     * técnica». En «la nota final», «en todo» o «en el ranking» compara el recorrido entero.
     */
    private boolean enUnaParte(int i) {
        for (int k = 0; k < frase.size(); k++) {
            String p = frase.get(k);
            boolean parte = "en".equals(p) || Set.of("de", "del").contains(p)
                    && NOTAS.contains(en(frase, k - 1)) && !esPostulante(en(frase, k + 1));
            if (parte && esDeLaMisma(i, k)
                    && donde(frase, k + 1, k + 4, x -> DE_TODO.contains(x) || TODOS.contains(x)) < 0
                    && !SITIO.contains(en(frase, k + 2)) && !ORDINALES.containsKey(en(frase, k + 1))) {
                return true;
            }
        }
        int nota = donde(frase, i - 3, i + 4, NOTAS::contains);
        String cual = en(frase, nota + 1);
        return nota >= 0 && (cual.endsWith("ica") || cual.endsWith("ico"));
    }

    /** «En costos, Postulante B supera…» sí; «Postulante B la supera, y destaca en costos», no. */
    private boolean esDeLaMisma(int i, int k) {
        return k > i ? donde(frase, i, k, CORTAN::contains) < 0
                : donde(frase, k, i, x -> CORTAN.contains(x) && !Frases.COMA.equals(x)) < 0;
    }

    // ================================================================== el orden entero

    /** «Habría que invertir el orden», «debería ser al revés». */
    private boolean cambiaElOrden() {
        boolean alReves = donde(frase, 0, frase.size(), "reves"::equals) >= 0;
        boolean invierte = hay(frase, "orden"::equals) && hay(frase, p -> empieza(p, List.of("invert", "inviert",
                "intercambi", "corregi", "equivocad", "incorrect")));
        boolean manda = hay(frase, p -> empieza(p, MANDAN)) || hay(frase, "habria"::equals);
        return (alReves || invierte) && (manda || !c.loQueCambiaria());
    }

    /** «El orden es Postulante B, Postulante A»: las que se enumeran tras «orden» van en el suyo. */
    private boolean losListaAlReves() {
        int orden = donde(frase, 0, frase.size(), "orden"::equals);
        int antes = NADIE;
        for (int i = orden + 1; orden >= 0 && i < frase.size(); i++) {
            int cual = esPostulante(frase.get(i)) ? c.orden().indexOf(letra(i)) : NADIE;
            if (cual >= 0 && antes >= 0 && cual < antes && enumera(i)) {
                return true;
            }
            antes = cual >= 0 ? cual : antes;
        }
        return false;
    }

    private boolean enumera(int i) {
        return Set.of(Frases.COMA, "y", "luego", "despues", "e").contains(en(frase, i - 1));
    }

    // ================================================================== quién va delante de quién

    /** @param otro dónde se nombra a la otra persona, o {@link #NADIE} si no se la nombra */
    private boolean compara(int i, int otro, boolean delante) {
        String quien = sujeto(i, Math.max(i, otro));
        String otra = otro >= 0 ? letra(otro) : laOtra(quien, i);
        if (quien == null || quien.equals(otra)) {
            return false;
        }
        if (otra == null) {
            return delante && estaMal(quien, 1, i);
        }
        return delante ? estaMalQueVayaAntes(quien, otra, i) : estaMalQueVayaAntes(otra, quien, i);
    }

    private boolean estaMalQueVayaAntes(String una, String otra, int i) {
        int primera = lugarDe(una);
        int segunda = lugarDe(otra);
        return primera >= 0 && segunda >= 0 && primera != segunda && !seSupone(i)
                && primera < segunda == negado(i);
    }

    /** Frente a quién va si la frase no lo dice: la otra que nombra o, si no, la otra del par. */
    private String laOtra(String quien, int i) {
        for (int k = i - 1; k >= 0; k--) {
            if (esPostulante(frase.get(k)) && !letra(k).equals(quien)) {
                return letra(k);
            }
        }
        if (quien != null && conQuien != null && !quien.equals(conQuien)) {
            return conQuien;
        }
        return c.deQuien() != null && !c.deQuien().equals(quien) ? c.deQuien() : null;
    }

    /**
     * A quién coloca lo que va de {@code desde} a {@code hasta}: la que va pegada («primero va Postulante
     * B»), la que lo hace («Postulante B, con su plan, va primero») o, si la frase no la nombra, de quien se
     * venía hablando.
     */
    private String sujeto(int desde, int hasta) {
        if (esPostulante(en(frase, desde - 1)) && !comparaCon(desde - 1)) {
            return letra(desde - 1);
        }
        int pegada = pegadaDetras(hasta);
        if (pegada >= 0) {
            return letra(pegada);
        }
        int suelta = NADIE;
        int conPreposicion = NADIE;
        for (int k = desde - 1; k >= 0; k--) {
            if (!esPostulante(frase.get(k)) || comparaCon(k) || "no".equals(en(frase, k - 1))) {
                continue;
            }
            boolean dentroDeOtra = Set.of("a", "de", "para", "con", "por").contains(en(frase, k - 1));
            suelta = suelta < 0 && !dentroDeOtra ? k : suelta;
            conPreposicion = conPreposicion < 0 && dentroDeOtra ? k : conPreposicion;
        }
        if (suelta >= 0) {
            return letra(suelta);
        }
        int detras = donde(frase, hasta + 1, frase.size(), Frases::esPostulante);
        if (detras >= 0 && !comparaCon(detras)) {
            return letra(detras);
        }
        return conPreposicion >= 0 ? letra(conPreposicion) : deQuien;
    }

    /** «… va Postulante B», «… es para Postulante B», «… le corresponde a Postulante B». */
    private int pegadaDetras(int hasta) {
        for (int k = hasta + 1; k < Math.min(frase.size(), hasta + 7); k++) {
            if (esPostulante(frase.get(k))) {
                return k;
            }
            if (!TRAS_EL_LUGAR.contains(frase.get(k)) && !COLOCAN.contains(frase.get(k))) {
                return NADIE;
            }
        }
        return NADIE;
    }

    /** Si a esa se la nombra solo para comparar: «frente a Postulante B», «antes que Postulante A». */
    private boolean comparaCon(int k) {
        String antes = en(frase, k - 1);
        return Set.of("sobre", "ante", "contra").contains(antes)
                || Set.of("a", "de", "que", "la", "con").contains(antes)
                && donde(frase, k - 4, k - 1, COMPARAN_CON::contains) >= 0
                && donde(frase, k - 3, k, p -> esPostulante(p) || Frases.COMA.equals(p)) < 0;
    }

    private int lugarDe(String letra) {
        return letra == null ? NADIE : c.orden().indexOf(letra);
    }

    private int ultimaAntesDe(int i) {
        int ultima = NADIE;
        for (int k = 0; k < i; k++) {
            ultima = esPostulante(frase.get(k)) ? k : ultima;
        }
        return ultima;
    }

    private int siguiente(int i, int distancia) {
        return donde(frase, i + 1, i + distancia + 1, Frases::esPostulante);
    }

    private String letra(int donde) {
        return donde < 0 ? null : Frases.letra(frase.get(donde));
    }

    // ================================================================== supuestos y negaciones

    /** «Pasaría a ir primero si aclara…»: supone otro orden, no lo afirma. «Debería ir primero», sí. */
    private boolean seSupone(int i) {
        boolean manda = donde(frase, i - 6, i + 7, p -> empieza(p, MANDAN)) >= 0
                || donde(frase, i - 6, i, p -> "tendria".equals(p) || "tiene".equals(p)) >= 0
                && donde(frase, i - 5, i, "que"::equals) >= 0
                // «Pondría primero a Postulante B» es quien escribe; «eso la pondría primera», lo que pasaría.
                || "pondria".equals(frase.getFirst()) || "pondria".equals(en(frase, 1)) && "yo".equals(frase.getFirst());
        return !manda && cerca(frase, i, 6, SUPONEN::contains) && (c.loQueCambiaria() || hay(frase, SI::contains))
                || !manda && c.loQueCambiaria() && hay(frase, "si"::equals);
    }

    private boolean negado(int i) {
        for (int k = i - 1; k >= Math.max(0, i - 6); k--) {
            if (NIEGAN.contains(frase.get(k))) {
                return !"solo".equals(en(frase, k + 1));
            }
            if (SEPARAN.contains(frase.get(k)) || esPostulante(frase.get(k))) {
                return false;
            }
        }
        return false;
    }
}
