package com.renaser.ai.ai_engine.informe.service.general;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Quita de un texto los nombres de las personas que se comparan —y sus correos y celulares—, y deja una
 * marca en su lugar ({@link Marcas}) para volver a enseñarlo tal como se escribió.
 *
 * <p>Ni la base ni la IA saben de quién se habla. Un nombre se tapa vaya como vaya escrito: en
 * minúsculas, sin tildes, con dos letras («Li») o con sus palabras juntas («OConnor»). Se quita de más
 * antes que de menos: un apellido que también es una palabra («Mercado») se tapa aunque vaya en
 * minúscula, y solo se salva donde no puede ser una persona («los campos», «un mercado», «en julio»).
 */
public final class SinNombres {

    public static final String POSTULANTE = "Postulante ";
    static final String CORREO = "[correo]";
    static final String CELULAR = "[celular]";

    /** Lo que va entre dos partes de un nombre y no lo es: «Ana de la Cruz». */
    private static final Set<String> UNEN = Set.of("de", "la", "del", "los", "las", "y", "e", "san", "santa");
    /** Lo que sigue es un lugar o una empresa, no la persona: «San Miguel», «Santa Rosa». */
    private static final Set<String> DE_UN_LUGAR = Set.of("san", "santa", "santo");
    /**
     * Apellidos que en minúscula son una palabra sin la que no se escribe en español: «su equipo», «si puedo»,
     * «diez años». Solos se tapan donde se ve que son un nombre: con mayúscula en medio de la frase o tras
     * un «Sr.».
     */
    private static final Set<String> DE_LA_GRAMATICA = Set.of("al", "el", "lo", "un", "su", "tu", "mi", "ti", "si",
            "no", "ni", "me", "te", "se", "le", "yo", "ya", "en", "es", "ha", "he", "va", "ve", "da", "di", "ir",
            "os", "ser", "ver", "dar", "con", "sin", "por", "que", "mas", "son", "sus", "mis", "tus", "les", "nos",
            "una", "uno", "muy", "tan", "fue", "era", "han", "hay", "aun", "asi", "dos", "diez");
    private static final Set<String> TRATOS = Set.of("sr", "sra", "srta", "senor", "senora", "senorita", "don",
            "dona", "dr", "dra", "lic", "ing");
    /** Detrás de una de estas no va el nombre de alguien: «un mercado», «muy clara». */
    private static final Set<String> ANTE_UNA_PALABRA = Set.of("un", "una", "cada", "otro", "otra", "algun",
            "alguna", "ningun", "ninguna", "muy", "mas", "menos", "tan");
    /** Y detrás de estas va un plural: «los campos», «sus flores». */
    private static final Set<String> ANTE_UN_PLURAL = Set.of("los", "las", "unos", "unas", "estos", "estas", "esos",
            "esas", "aquellos", "aquellas", "mis", "tus", "sus", "nuestros", "nuestras", "otros", "otras", "varios",
            "varias", "algunos", "algunas", "muchos", "muchas", "pocos", "pocas", "dos", "tres");
    private static final Set<String> MESES = Set.of("enero", "febrero", "marzo", "abril", "mayo", "junio", "julio",
            "agosto", "septiembre", "setiembre", "octubre", "noviembre", "diciembre");
    private static final int MINIMO = 2;
    /** Con menos letras, un trozo del nombre sale por casualidad en cualquier dirección web o palabra. */
    private static final int MINIMO_DENTRO_DE_OTRA = 3;
    private static final int CIFRAS_DE_CELULAR = 9;
    private static final List<String> DE_PERU = List.of("", "51", "0051");
    private static final String SEPARAN_UN_CELULAR = " \t\u00A0\u202F-\u2010\u2011\u2013\u2014()";
    private static final int SEPARADORES_SEGUIDOS = 3;

    /**
     * Por lo que se puede leer en un texto, sin acentos y en minúsculas: de quiénes es y qué palabras de su
     * nombre son; más de una si van juntas («OConnor»).
     */
    private final Map<String, Map<String, List<Integer>>> deLosNombres = new HashMap<>();
    private final Map<String, List<Palabra>> nombres = new HashMap<>();

    /** @param nombres el nombre completo de cada letra */
    public SinNombres(Map<String, String> nombres) {
        nombres.forEach((letra, nombre) -> {
            List<Palabra> suyas = palabras(nombre);
            this.nombres.put(letra, suyas);
            List<String> claves = suyas.stream().map(p -> plana(p.texto())).toList();
            for (int i = 0; i < claves.size(); i++) {
                if (claves.get(i).length() >= MINIMO && !UNEN.contains(claves.get(i))) {
                    apuntar(claves, letra, List.of(i + 1));
                }
            }
            juntas(claves).forEach(cuales -> apuntar(claves, letra, cuales));
        });
    }

    private void apuntar(List<String> claves, String letra, List<Integer> cuales) {
        String clave = cuales.stream().map(n -> claves.get(n - 1)).collect(Collectors.joining());
        deLosNombres.computeIfAbsent(clave, k -> new HashMap<>()).putIfAbsent(letra, cuales);
    }

    /**
     * Las palabras del nombre que se pueden haber escrito como una: las seguidas («OConnor», «Delacruz») y
     * dos cualesquiera («juantorres»).
     */
    private static List<List<Integer>> juntas(List<String> claves) {
        List<List<Integer>> salida = new ArrayList<>();
        for (int i = 1; i <= claves.size(); i++) {
            for (int j = 1; j <= claves.size(); j++) {
                if (i != j) {
                    salida.add(List.of(i, j));
                }
                if (j > i + 1) {
                    salida.add(IntStream.rangeClosed(i, j).boxed().toList());
                }
            }
        }
        salida.removeIf(cuales -> !seReconocen(cuales.stream().map(n -> claves.get(n - 1)).toList()));
        return salida;
    }

    /** Si juntas dicen un nombre: «dela» o «lima», de alguien que se llama Li Ma, no lo dicen. */
    private static boolean seReconocen(List<String> juntas) {
        List<String> propias = juntas.stream().filter(c -> !UNEN.contains(c)).toList();
        return propias.stream().anyMatch(c -> c.length() >= MINIMO_DENTRO_DE_OTRA)
                && (propias.size() > 1 || juntas.size() > 2);
    }

    /**
     * El texto sin nombres, correos ni celulares, con sus marcas. Nulo si no había texto. Por aquí entra
     * todo lo que escribió una persona: queda {@link #compuesto}, y así lo leen igual todas las reglas.
     *
     * @param dueno la letra de quien es el texto: si dos comparten apellido, es de ella
     */
    public String quitar(String texto, String dueno) {
        if (texto == null) {
            return null;
        }
        // El signo con que se abre una marca, si lo escribió una persona, no abre ninguna.
        return Arrays.stream(compuesto(texto).split(Marcas.SIGNO, -1)).map(parte -> marcado(parte, dueno))
                .collect(Collectors.joining(Marcas.literal(Marcas.SIGNO)));
    }

    private String marcado(String texto, String dueno) {
        StringBuilder salida = new StringBuilder(texto.length());
        StringBuilder entre = new StringBuilder();
        for (String trozo : trozos(texto)) {
            String fijo = contacto(trozo);
            if (fijo == null) {
                entre.append(trozo);
            } else {
                salida.append(quitarNombres(sinCelulares(entre.toString()), dueno)).append(fijo);
                entre.setLength(0);
            }
        }
        return salida.append(quitarNombres(sinCelulares(entre.toString()), dueno)).toString();
    }

    /**
     * Lo que queda en lugar de un correo o un enlace, o nulo si no lo es. El enlace a un trabajo suyo se
     * vuelve a enseñar; el que dice quién es, no.
     */
    private String contacto(String trozo) {
        String sin = sinCorreoNiEnlace(trozo);
        if (sin.equals(trozo)) {
            return null;
        }
        String plano = plana(trozo);
        boolean diceQuienEs = !sin.startsWith(Marcas.ENLACE) || plano.contains("linkedin.") || plano.contains("wa.me/")
                || !sinCelulares(trozo).equals(trozo) || DireccionConContacto.lleva(trozo) || deLosNombres.keySet().stream()
                        .anyMatch(clave -> clave.length() >= MINIMO_DENTRO_DE_OTRA && plano.contains(clave));
        return diceQuienEs || !Marcas.cabe(trozo) ? sin : Marcas.enlace(trozo);
    }

    private String quitarNombres(String texto, String dueno) {
        List<Palabra> palabras = conApostrofo(texto, palabras(texto));
        StringBuilder salida = new StringBuilder(texto.length());
        int copiado = 0;
        int i = 0;
        while (i < palabras.size()) {
            boolean postulante = Marcas.esUnPostulante(texto, palabras, i);
            Tramo tramo = postulante ? null : tramoDesde(texto, palabras, i, dueno);
            if (!postulante && tramo == null) {
                i++;
                continue;
            }
            int hasta = postulante ? i + 1 : tramo.hasta();
            int fin = palabras.get(hasta).hasta();
            salida.append(texto, copiado, palabras.get(i).desde()).append(postulante
                    ? Marcas.literal(texto.substring(palabras.get(i).desde(), fin))
                    : Marcas.persona(tramo.letra(), tramo.esLaPersona(), contenido(texto, palabras, i, tramo)));
            copiado = fin;
            i = hasta + 1;
        }
        return salida.append(texto, copiado, texto.length()).toString();
    }

    /** Las palabras del texto, con «O'Connor» como una sola si así, junta, es de algún nombre. */
    private List<Palabra> conApostrofo(String texto, List<Palabra> sueltas) {
        List<Palabra> salida = new ArrayList<>();
        for (Palabra p : sueltas) {
            Palabra antes = salida.isEmpty() ? null : salida.getLast();
            boolean pegadas = antes != null && antes.hasta() + 1 == p.desde()
                    && Marcas.esApostrofo(texto.charAt(antes.hasta()));
            if (pegadas && deLosNombres.containsKey(plana(antes.texto() + p.texto()))) {
                salida.set(salida.size() - 1,
                        new Palabra(texto.substring(antes.desde(), p.hasta()), antes.desde(), p.hasta()));
            } else {
                salida.add(p);
            }
        }
        return salida;
    }

    /** Lo que se escribió, con el número de cada palabra del nombre en lugar de la palabra. */
    private String contenido(String texto, List<Palabra> palabras, int desde, Tramo tramo) {
        StringBuilder salida = new StringBuilder();
        int copiado = palabras.get(desde).desde();
        for (int k = desde; k <= tramo.hasta(); k++) {
            Palabra p = palabras.get(k);
            List<Integer> cuales = numeros(p).get(tramo.letra());
            if (cuales != null) {
                salida.append(texto, copiado, p.desde()).append(
                        conNumeros(p.texto(), cuales, nombres.get(tramo.letra())));
                copiado = p.hasta();
            }
        }
        return salida.toString();
    }

    /** Reparte lo escrito entre las palabras del nombre que lleva: «OConnor» es la segunda y la tercera. */
    private static String conNumeros(String escrita, List<Integer> cuales, List<Palabra> nombre) {
        StringBuilder salida = new StringBuilder();
        String suelta = Normalizer.normalize(escrita, Normalizer.Form.NFD);
        int desde = 0;
        for (int k = 0; k < cuales.size(); k++) {
            String suya = nombre.get(cuales.get(k) - 1).texto();
            boolean ultima = k + 1 == cuales.size();
            int faltan = plana(suya).length();
            int hasta = desde;
            // Sus letras y, con ellas, el acento o el apóstrofo que las sigue.
            while (hasta < suelta.length()
                    && (ultima || faltan > 0 || !Character.isLetter(suelta.charAt(hasta)))) {
                faltan -= Character.isLetter(suelta.charAt(hasta)) ? 1 : 0;
                hasta++;
            }
            salida.append(Marcas.palabra(cuales.get(k), suelta.substring(desde, hasta), suya));
            desde = hasta;
        }
        return salida.toString();
    }

    /** Un nombre dentro del texto: hasta qué palabra llega, de quién es y si se habla de esa persona. */
    private record Tramo(int hasta, String letra, boolean esLaPersona) {
    }

    /** El nombre que empieza en esa palabra y llega hasta la última suya que va seguida, o nulo. */
    private Tramo tramoDesde(String texto, List<Palabra> palabras, int desde, String dueno) {
        Set<String> comunes = letrasDe(texto, palabras, desde);
        if (comunes.isEmpty()) {
            return null;
        }
        int ultima = desde;
        int cuantas = 1;
        int k = desde + 1;
        while (k < palabras.size() && seguidas(texto, palabras.get(k - 1), palabras.get(k))) {
            Palabra p = palabras.get(k);
            Set<String> suyas = letrasDe(texto, palabras, k);
            suyas.retainAll(comunes);
            if (!suyas.isEmpty()) {
                comunes = suyas;
                ultima = k;
                cuantas++;
            } else if (!UNEN.contains(plana(p.texto()))
                    && (!esDeLaGramatica(p) || Collections.disjoint(numeros(p).keySet(), comunes))) {
                break;
            }
            k++;
        }
        if (cuantas == 1 && !esUnNombre(texto, palabras, desde)) {
            return null;
        }
        String letra = comunes.contains(dueno) ? dueno : comunes.stream().sorted().findFirst().orElseThrow();
        // Una sola palabra puede ser un distrito o una empresa: solo es la persona si el texto es suyo.
        boolean esLaPersona = cuantas > 1 || letra.equals(dueno) && enMayuscula(palabras.get(desde))
                && !esDeOtroNombre(texto, palabras, desde);
        return new Tramo(ultima, letra, esLaPersona);
    }

    /** Si una palabra igual a la de un nombre puede serlo cuando va sola. */
    private static boolean esUnNombre(String texto, List<Palabra> palabras, int i) {
        Palabra p = palabras.get(i);
        String clave = plana(p.texto());
        if (DE_LA_GRAMATICA.contains(clave)) {
            // Con mayúscula: en minúscula ya no llega aquí. Al empezar la frase no dice nada.
            return !abreFrase(texto, p.desde()) || i > 0 && TRATOS.contains(plana(palabras.get(i - 1).texto()));
        }
        if (enMayuscula(p)) {
            return true;
        }
        String antes = laDeAntes(texto, palabras, i);
        return !ANTE_UNA_PALABRA.contains(antes) && !(ANTE_UN_PLURAL.contains(antes) && clave.endsWith("s"));
    }

    /** La palabra que va justo delante, sin acentos y en minúsculas; vacía si no hay o hay un signo en medio. */
    private static String laDeAntes(String texto, List<Palabra> palabras, int i) {
        return i > 0 && seguidas(texto, palabras.get(i - 1), palabras.get(i))
                ? plana(palabras.get(i - 1).texto()) : "";
    }

    /** «En julio», «28 de julio», «julio 2024» o «julio de 2024»: es el mes, no Julio. */
    private static boolean esUnaFecha(String texto, List<Palabra> palabras, int i) {
        Palabra mes = palabras.get(i);
        if (enMayuscula(mes) || !MESES.contains(plana(mes.texto()))) {
            return false;
        }
        String delante = texto.substring(0, mes.desde()).strip();
        String detras = texto.substring(mes.hasta()).strip();
        if (delante.endsWith(" de")) {
            delante = delante.substring(0, delante.length() - 3).strip();
        }
        if (detras.startsWith("de ") || detras.startsWith("del ")) {
            detras = detras.substring(3).strip();
        }
        boolean trasUnDia = !delante.isEmpty() && Character.isDigit(delante.charAt(delante.length() - 1));
        boolean conAnio = !detras.isEmpty() && Character.isDigit(detras.charAt(0));
        return trasUnDia || conAnio || "en".equals(laDeAntes(texto, palabras, i));
    }

    /** «Su», «si» o «diez» en minúscula: es esa palabra, aunque alguien se apellide así. */
    private static boolean esDeLaGramatica(Palabra p) {
        return !enMayuscula(p) && DE_LA_GRAMATICA.contains(plana(p.texto()));
    }

    /** Si va pegada a otra palabra con mayúscula: «San Miguel», «Mercado Libre», «Plaza Torres». */
    private static boolean esDeOtroNombre(String texto, List<Palabra> palabras, int i) {
        Palabra antes = i > 0 && seguidas(texto, palabras.get(i - 1), palabras.get(i)) ? palabras.get(i - 1) : null;
        Palabra despues = i + 1 < palabras.size() && seguidas(texto, palabras.get(i), palabras.get(i + 1))
                ? palabras.get(i + 1) : null;
        return antes != null && (DE_UN_LUGAR.contains(plana(antes.texto()))
                || enMayuscula(antes) && !abreFrase(texto, antes.desde()))
                || despues != null && enMayuscula(despues);
    }

    private static boolean enMayuscula(Palabra p) {
        return Character.isUpperCase(p.texto().charAt(0));
    }

    /** Si lo que va ahí empieza una frase: su mayúscula no dice que sea un nombre. */
    static boolean abreFrase(String texto, int donde) {
        for (int i = donde - 1; i >= 0; i--) {
            char c = texto.charAt(i);
            if (!Character.isWhitespace(c)) {
                return ".:;!?¿¡«(\"".indexOf(c) >= 0;
            }
        }
        return true;
    }

    private Map<String, List<Integer>> numeros(Palabra p) {
        String clave = plana(p.texto()).chars().filter(c -> !Marcas.esApostrofo((char) c))
                .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append).toString();
        return deLosNombres.getOrDefault(clave, Map.of());
    }

    /** De quiénes puede ser esa palabra. */
    private Set<String> letrasDe(String texto, List<Palabra> palabras, int i) {
        Palabra p = palabras.get(i);
        return esDeLaGramatica(p) || esUnaFecha(texto, palabras, i) ? new HashSet<>()
                : new HashSet<>(numeros(p).keySet());
    }

    /** Si entre las dos palabras solo hay espacios o un guion. */
    static boolean seguidas(String texto, Palabra a, Palabra b) {
        for (int i = a.hasta(); i < b.desde(); i++) {
            char c = texto.charAt(i);
            if (!Character.isWhitespace(c) && c != '-' && c != '\u00A0') {
                return false;
            }
        }
        return true;
    }

    // ================================================================== correos, celulares y enlaces

    /** El texto sin correos, celulares ni direcciones web: por ahí también se sabe quién es. */
    static String sinContacto(String texto) {
        StringBuilder salida = new StringBuilder(texto.length());
        trozos(texto).forEach(t -> salida.append(sinCorreoNiEnlace(t)));
        return sinCelulares(salida.toString());
    }

    /**
     * El texto sin correos ni celulares; los enlaces se quedan, salvo el que los lleva codificados con «%».
     * Es lo que se escribe en un PDF. Nulo si no había texto.
     */
    static String sinCorreosNiCelulares(String texto) {
        if (texto == null) {
            return null;
        }
        String visible = trozos(compuesto(texto)).stream()
                .map(t -> t.indexOf('%') >= 0 && sinCorreoNiEnlace(t).startsWith(Marcas.ENLACE)
                        && DireccionConContacto.lleva(t) ? sinCorreoNiEnlace(t) : t)
                .collect(Collectors.joining());
        return sinCelulares(tapado(visible, correos(visible), CORREO));
    }

    /** Los correos de un texto y dónde está cada uno. */
    static List<Palabra> correos(String texto) {
        List<Palabra> salida = new ArrayList<>();
        int copiado = 0;
        for (int arroba = texto.indexOf('@'); arroba >= 0; arroba = texto.indexOf('@', arroba + 1)) {
            int desde = arroba;
            while (desde > copiado && esDeUnCorreo(texto.charAt(desde - 1))) {
                desde--;
            }
            int hasta = arroba + 1;
            while (hasta < texto.length() && esDeUnCorreo(texto.charAt(hasta))) {
                hasta++;
            }
            // El punto con que acaba la frase no es del correo.
            while (texto.charAt(hasta - 1) == '.') {
                hasta--;
            }
            if (desde < arroba && texto.substring(arroba, hasta).indexOf('.') > 1) {
                salida.add(new Palabra(texto.substring(desde, hasta), desde, hasta));
                copiado = hasta;
            }
        }
        return salida;
    }

    private static String tapado(String texto, List<Palabra> partes, String conQue) {
        StringBuilder salida = new StringBuilder(texto.length());
        int copiado = 0;
        for (Palabra parte : partes) {
            salida.append(texto, copiado, parte.desde()).append(conQue);
            copiado = parte.hasta();
        }
        return salida.append(texto, copiado, texto.length()).toString();
    }

    private static boolean esDeUnCorreo(char c) {
        return Character.isLetterOrDigit(c) || "._%+-".indexOf(c) >= 0;
    }

    /** Lo que va entre espacios y los espacios, cada uno en su trozo: juntos dan el mismo texto. */
    private static List<String> trozos(String texto) {
        List<String> salida = new ArrayList<>();
        int desde = 0;
        for (int i = 1; i <= texto.length(); i++) {
            if (i == texto.length()
                    || Character.isWhitespace(texto.charAt(i)) != Character.isWhitespace(texto.charAt(desde))) {
                salida.add(texto.substring(desde, i));
                desde = i;
            }
        }
        return salida;
    }

    private static String sinCorreoNiEnlace(String trozo) {
        String plano = trozo.toLowerCase(Locale.ROOT);
        int arroba = plano.indexOf('@');
        if (arroba > 0 && plano.indexOf('.', arroba) > arroba + 1) {
            return CORREO + alFinal(trozo);
        }
        if (plano.contains("http://") || plano.contains("https://") || plano.contains("www.")
                || plano.contains("linkedin.com") || plano.contains("wa.me/")) {
            return Marcas.ENLACE + alFinal(trozo);
        }
        return trozo;
    }

    /** El signo con que acababa la frase, que no era parte del correo ni del enlace. */
    static String alFinal(String trozo) {
        char c = trozo.charAt(trozo.length() - 1);
        return ".,;:)".indexOf(c) >= 0 ? String.valueOf(c) : "";
    }

    /** Un celular peruano, con o sin +51 y con las cifras juntas o separadas. */
    static String sinCelulares(String texto) {
        return tapado(texto, celulares(texto), CELULAR);
    }

    /** Los celulares de un texto y dónde está cada uno. */
    static List<Palabra> celulares(String texto) {
        List<Palabra> salida = new ArrayList<>();
        int i = 0;
        while (i < texto.length()) {
            int fin = finDelCelular(texto, i);
            if (fin > 0) {
                salida.add(new Palabra(texto.substring(i, fin), i, fin));
            }
            i = fin > 0 ? fin : i + 1;
        }
        return salida;
    }

    /** Dónde acaba el celular que empieza ahí, o -1 si no empieza ninguno. */
    private static int finDelCelular(String texto, int desde) {
        boolean seguido = desde > 0 && Character.isDigit(texto.charAt(desde - 1));
        // «(+51) 987 654 321»: el paréntesis se va con él solo si se cierra dentro.
        boolean parentesis = texto.charAt(desde) == '(';
        int primera = parentesis ? desde + 1 : desde;
        if (seguido || primera >= texto.length()) {
            return -1;
        }
        boolean mas = texto.charAt(primera) == '+';
        if (!mas && !Character.isDigit(texto.charAt(primera))) {
            return -1;
        }
        int fin = finDeSusCifras(texto, mas ? primera + 1 : primera);
        return fin > 0 && parentesis && texto.substring(desde, fin).indexOf(')') < 0 ? -1 : fin;
    }

    private static int finDeSusCifras(String texto, int desde) {
        StringBuilder cifras = new StringBuilder();
        int i = desde;
        while (i < texto.length() && cifras.length() < CIFRAS_DE_CELULAR + DE_PERU.getLast().length()) {
            if (!Character.isDigit(texto.charAt(i))) {
                i = trasElSeparador(texto, i);
                if (i < 0) {
                    return -1;
                }
            }
            cifras.append(texto.charAt(i));
            i++;
            if (esCelular(cifras.toString()) && !sigueLaCifra(texto, i)) {
                return i;
            }
        }
        return -1;
    }

    /** Dónde sigue el número tras unos espacios, un guion, un paréntesis o un punto; -1 si no sigue. */
    private static int trasElSeparador(String texto, int desde) {
        int i = desde;
        while (i < texto.length() && i - desde < SEPARADORES_SEGUIDOS
                && SEPARAN_UN_CELULAR.indexOf(texto.charAt(i)) >= 0) {
            i++;
        }
        if (i == desde && texto.charAt(i) == '.') {
            i++;
        }
        return i > desde && i < texto.length() && Character.isDigit(texto.charAt(i)) ? i : -1;
    }

    private static boolean esCelular(String cifras) {
        return DE_PERU.stream().anyMatch(pais -> cifras.length() == pais.length() + CIFRAS_DE_CELULAR
                && cifras.startsWith(pais + "9"));
    }

    /** Si ahí sigue la misma cifra: otro dígito, o los decimales de una nota. */
    private static boolean sigueLaCifra(String texto, int i) {
        if (i >= texto.length() || Character.isDigit(texto.charAt(i))) {
            return i < texto.length();
        }
        int hasta = i + 1;
        while (hasta < texto.length() && Character.isDigit(texto.charAt(hasta))) {
            hasta++;
        }
        int decimales = hasta - i - 1;
        return ".,".indexOf(texto.charAt(i)) >= 0 && decimales > 0 && decimales <= 2;
    }

    // ================================================================== los nombres cortos

    /**
     * Cómo se nombra a cada persona donde hay poco sitio: su primer nombre y, si dos del grupo se
     * llaman igual, tantas palabras más como haga falta. Si aun así coinciden, con su lugar.
     */
    public static List<String> cortos(List<String> nombres, List<Integer> lugares) {
        List<String> salida = new ArrayList<>();
        Map<String, Integer> veces = new LinkedHashMap<>();
        for (int i = 0; i < nombres.size(); i++) {
            String[] partes = nombres.get(i).strip().split("\\s++");
            int hasta = 1;
            while (hasta < partes.length && coincide(nombres, i, primeras(partes, hasta))) {
                hasta++;
            }
            String corto = primeras(partes, hasta);
            salida.add(corto);
            veces.merge(corto, 1, Integer::sum);
        }
        for (int i = 0; i < salida.size(); i++) {
            if (veces.get(salida.get(i)) > 1) {
                salida.set(i, salida.get(i) + " (" + lugares.get(i) + ".º)");
            }
        }
        return salida;
    }

    private static boolean coincide(List<String> nombres, int cual, String corto) {
        for (int j = 0; j < nombres.size(); j++) {
            String otro = nombres.get(j).strip();
            if (j != cual && (otro.equalsIgnoreCase(corto)
                    || otro.toLowerCase(Locale.ROOT).startsWith(corto.toLowerCase(Locale.ROOT) + " "))) {
                return true;
            }
        }
        return false;
    }

    private static String primeras(String[] partes, int hasta) {
        return String.join(" ", List.of(partes).subList(0, hasta));
    }

    // ================================================================== las palabras

    /** Una palabra del texto y dónde está. */
    record Palabra(String texto, int desde, int hasta) {
    }

    /** Las palabras de un texto. Una tilde escrita como signo aparte, detrás de su letra, no las corta. */
    static List<Palabra> palabras(String texto) {
        List<Palabra> salida = new ArrayList<>();
        int desde = -1;
        for (int i = 0; i <= texto.length(); i++) {
            boolean letra = i < texto.length() && (Character.isLetter(texto.charAt(i))
                    || desde >= 0 && Marcas.esAcento(texto.charAt(i)));
            if (letra && desde < 0) {
                desde = i;
            } else if (!letra && desde >= 0) {
                salida.add(new Palabra(texto.substring(desde, i), desde, i));
                desde = -1;
            }
        }
        return salida;
    }

    /**
     * El mismo texto con cada tilde en su letra: «ú» puede venir como dos signos, sobre todo si se copió de
     * un PDF. Se ve igual. Nulo si no había texto.
     */
    static String compuesto(String texto) {
        return texto == null ? null : Normalizer.normalize(texto, Normalizer.Form.NFC);
    }

    /** Sin acentos y en minúsculas. */
    static String plana(String texto) {
        String suelto = Normalizer.normalize(texto, Normalizer.Form.NFD);
        StringBuilder salida = new StringBuilder(suelto.length());
        for (int i = 0; i < suelto.length(); i++) {
            char c = suelto.charAt(i);
            if (!Marcas.esAcento(c)) {
                salida.append(c);
            }
        }
        return salida.toString().toLowerCase(Locale.ROOT);
    }
}
