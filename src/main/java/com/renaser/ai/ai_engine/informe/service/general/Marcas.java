package com.renaser.ai.ai_engine.informe.service.general;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Lo que queda en un texto guardado en el lugar de un nombre, y cómo se vuelve a leer.
 *
 * <p>«San Miguel», en la respuesta de Juan Miguel, no es él: es un distrito. Pero el texto se guarda y
 * viaja sin su nombre. Por eso no se cambia por «Postulante A»: queda una marca que dice qué palabra
 * de su nombre iba ahí y cómo estaba escrita. Con ella:
 * <ul>
 *   <li>{@link #poner} devuelve <b>exactamente</b> lo que se escribió, con la persona de hoy delante;
 *   <li>{@link #paraLaIa} da «Postulante A» si se habla de ella y «[nombre]» si solo es una palabra que
 *       coincide.
 * </ul>
 * La marca no lleva el nombre: solo el número de la palabra. Así, un «Postulante B» suelto en lo guardado
 * lo escribió siempre el sistema; si lo escribió una persona, va en una marca y sale igual.
 *
 * <p>Formas: {@code ⟦A:…⟧} es la persona A; {@code ⟦A~…⟧}, una palabra igual a su nombre; dentro,
 * {@code #2} es la segunda palabra de su nombre, con la forma en que se escribió si es otra
 * ({@code #2MMM}, y {@code #2M'Mmm} si lleva un apóstrofo). {@code ⟦=…⟧} es un texto literal y {@code ⟦@…⟧}
 * un enlace.
 */
final class Marcas {

    static final String ENLACE = "[enlace]";
    private static final String UN_NOMBRE = "[nombre]";
    /** Lo que lee la IA si alguien escribió «Postulante B» en su respuesta: no es quien va en B. */
    private static final String PERSONAJE = "personaje ";

    private static final char ABRE = '⟦';
    private static final char CIERRA = '⟧';
    /** El signo con que se abren, para quitarlo de lo que escribe una persona. */
    static final String SIGNO = String.valueOf(ABRE);
    private static final char LITERAL = '=';
    private static final char DEL_ENLACE = '@';
    private static final char ES_LA_PERSONA = ':';
    private static final char COINCIDE = '~';
    private static final char PALABRA = '#';
    private static final char MAYUSCULA = 'M';
    private static final char MINUSCULA = 'm';
    /** Los signos con que se escribe el apóstrofo de «O'Connor». */
    private static final String APOSTROFOS = "'’‘´`";

    /** Lo que se pega delante de «Postulante A» y sobra al poner el nombre. */
    private static final Map<String, String> ARTICULOS = Map.of("el", "", "la", "", "al", "a ", "del", "de ");

    private Marcas() {
    }

    // ================================================================== escribirlas

    /** @param esLaPersona falso si la palabra coincide con su nombre pero puede ser otra cosa */
    static String persona(String letra, boolean esLaPersona, String contenido) {
        return ABRE + letra + (esLaPersona ? ES_LA_PERSONA : COINCIDE) + contenido + CIERRA;
    }

    /** Un texto que se enseña tal cual, aunque parezca algo del sistema. */
    static String literal(String texto) {
        return ABRE + String.valueOf(LITERAL) + texto + CIERRA;
    }

    static String enlace(String trozo) {
        return ABRE + String.valueOf(DEL_ENLACE) + trozo + CIERRA;
    }

    /** Si un texto puede ir dentro de una marca: no lleva el signo con que se cierran. */
    static boolean cabe(String texto) {
        return texto.indexOf(CIERRA) < 0;
    }

    /**
     * Si un texto de la IA cita algo que ella no vio: un nombre, un enlace o un dato tapados, o el
     * «Postulante B» que escribió un candidato y que no es quien va en B.
     */
    static boolean citaLoTapado(String texto) {
        int i = texto.toLowerCase(Locale.ROOT).indexOf(PERSONAJE);
        boolean unPersonaje = i >= 0 && i + PERSONAJE.length() < texto.length()
                && Character.isUpperCase(texto.charAt(i + PERSONAJE.length()));
        return unPersonaje || texto.indexOf('[') >= 0 || texto.indexOf(ABRE) >= 0;
    }

    /** La palabra número {@code cual} del nombre, y su forma si no se escribió como está en él. */
    static String palabra(int cual, String escrita, String enElNombre) {
        String una = Normalizer.normalize(escrita, Normalizer.Form.NFC);
        if (una.equals(Normalizer.normalize(enElNombre, Normalizer.Form.NFC))) {
            return PALABRA + String.valueOf(cual);
        }
        StringBuilder forma = new StringBuilder().append(PALABRA).append(cual);
        String suelta = Normalizer.normalize(escrita, Normalizer.Form.NFD);
        for (int i = 0; i < suelta.length(); i++) {
            char c = suelta.charAt(i);
            if (esAcento(c) || esApostrofo(c)) {
                forma.append(c);
            } else {
                forma.append(Character.isUpperCase(c) ? MAYUSCULA : MINUSCULA);
            }
        }
        return forma.toString();
    }

    /** Una tilde o una virgulilla escrita como signo aparte, detrás de su letra. */
    static boolean esAcento(char c) {
        return Character.getType(c) == Character.NON_SPACING_MARK;
    }

    static boolean esApostrofo(char c) {
        return APOSTROFOS.indexOf(c) >= 0;
    }

    // ================================================================== leerlas

    /** Un trozo de un texto guardado: el tipo de marca, de quién es y lo que lleva dentro. */
    private record Trozo(char tipo, String letra, String contenido, int hasta) {
    }

    /** La marca que empieza ahí, o nula si no es una. */
    private static Trozo marca(String texto, int desde) {
        int cierra = texto.indexOf(CIERRA, desde);
        if (cierra < desde + 2) {
            return null;
        }
        char tipo = texto.charAt(desde + 1);
        if (tipo == LITERAL || tipo == DEL_ENLACE) {
            return new Trozo(tipo, null, texto.substring(desde + 2, cierra), cierra + 1);
        }
        char clase = texto.charAt(desde + 2);
        return clase == ES_LA_PERSONA || clase == COINCIDE
                ? new Trozo(clase, String.valueOf(tipo), texto.substring(desde + 3, cierra), cierra + 1) : null;
    }

    /** Qué se escribe por cada marca y qué se hace con lo que va entre ellas. */
    private interface Lectura {

        String trozo(Trozo t);

        String suelto(String texto);
    }

    private static String leer(String texto, Lectura lectura) {
        StringBuilder salida = new StringBuilder(texto.length());
        int copiado = 0;
        int i = texto.indexOf(ABRE);
        while (i >= 0) {
            Trozo t = marca(texto, i);
            if (t != null) {
                salida.append(lectura.suelto(texto.substring(copiado, i))).append(lectura.trozo(t));
                copiado = t.hasta();
            }
            i = texto.indexOf(ABRE, t == null ? i + 1 : copiado);
        }
        return salida.append(lectura.suelto(texto.substring(copiado))).toString();
    }

    /**
     * El texto como lo recibe la IA: sin nombres ni enlaces, y sin que lo que escribió un candidato se
     * confunda con otra persona del informe. Nulo si no había texto.
     */
    static String paraLaIa(String texto) {
        return texto == null ? null : leer(texto, new Lectura() {
            @Override
            public String trozo(Trozo t) {
                return switch (t.tipo()) {
                    case ES_LA_PERSONA -> SinNombres.POSTULANTE + t.letra();
                    case COINCIDE -> UN_NOMBRE;
                    case DEL_ENLACE -> ENLACE + SinNombres.alFinal(t.contenido());
                    default -> SIGNO.equals(t.contenido()) ? "["
                            : PERSONAJE + t.contenido().charAt(t.contenido().length() - 1);
                };
            }

            @Override
            public String suelto(String entre) {
                return entre;
            }
        });
    }

    /**
     * El texto como se enseña: cada marca con lo que se escribió, y «Postulante A» con el nombre corto. Si
     * delante iba un artículo («el Postulante A», «del Postulante A»), se va con él. Nulo si no había texto.
     *
     * @param cortos  el nombre corto de cada letra
     * @param nombres el nombre completo de cada letra
     */
    static String poner(String texto, Map<String, String> cortos, Map<String, String> nombres) {
        return texto == null ? null : leer(texto, new Lectura() {
            @Override
            public String trozo(Trozo t) {
                return t.letra() == null ? t.contenido()
                        : escrito(t.contenido(), nombres.get(t.letra()), cortos.get(t.letra()));
            }

            @Override
            public String suelto(String entre) {
                return conCortos(entre, cortos);
            }
        });
    }

    /** Lo que se escribió, a partir del nombre. Si hoy su nombre tiene menos palabras, el corto. */
    private static String escrito(String contenido, String nombre, String corto) {
        if (nombre == null) {
            return UN_NOMBRE;
        }
        List<SinNombres.Palabra> suyas = SinNombres.palabras(nombre);
        StringBuilder salida = new StringBuilder();
        int i = 0;
        while (i < contenido.length()) {
            if (contenido.charAt(i) != PALABRA) {
                salida.append(contenido.charAt(i++));
                continue;
            }
            int fin = i + 1;
            int cual = 0;
            while (fin < contenido.length() && Character.isDigit(contenido.charAt(fin))) {
                cual = cual * 10 + Character.digit(contenido.charAt(fin++), 10);
            }
            int forma = fin;
            while (fin < contenido.length() && esDeLaForma(contenido.charAt(fin))) {
                fin++;
            }
            if (cual < 1 || cual > suyas.size()) {
                return corto;
            }
            salida.append(conForma(contenido.substring(forma, fin), suyas.get(cual - 1).texto()));
            i = fin;
        }
        return salida.toString();
    }

    private static boolean esDeLaForma(char c) {
        return c == MAYUSCULA || c == MINUSCULA || esAcento(c) || esApostrofo(c);
    }

    private static String conForma(String escrita, String enElNombre) {
        // El apóstrofo del final va detrás de la palabra: «O'» en «O'Connor».
        int hasta = escrita.length();
        while (hasta > 0 && esApostrofo(escrita.charAt(hasta - 1))) {
            hasta--;
        }
        String forma = escrita.substring(0, hasta);
        String detras = escrita.substring(hasta);
        String suelta = Normalizer.normalize(enElNombre, Normalizer.Form.NFD);
        String letras = suelta.chars().filter(c -> !esAcento((char) c))
                .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append).toString();
        if (forma.chars().filter(c -> c == MAYUSCULA || c == MINUSCULA).count() != letras.length()) {
            // Sin forma es que se escribió igual; y si su nombre ya no es el mismo, vale el de hoy.
            return enElNombre + detras;
        }
        StringBuilder salida = new StringBuilder();
        int cual = 0;
        for (char c : forma.toCharArray()) {
            if (esAcento(c) || esApostrofo(c)) {
                salida.append(c);
            } else {
                char letra = letras.charAt(cual++);
                salida.append(c == MAYUSCULA ? Character.toUpperCase(letra) : Character.toLowerCase(letra));
            }
        }
        return Normalizer.normalize(salida, Normalizer.Form.NFC) + detras;
    }

    // ================================================================== los nombres cortos

    private static String conCortos(String texto, Map<String, String> cortos) {
        List<SinNombres.Palabra> palabras = SinNombres.palabras(texto);
        StringBuilder salida = new StringBuilder(texto.length());
        int copiado = 0;
        for (int i = 0; i + 1 < palabras.size(); i++) {
            SinNombres.Palabra letra = palabras.get(i + 1);
            String corto = cortos.get(letra.texto());
            if (corto == null || !esUnPostulante(texto, palabras, i)) {
                continue;
            }
            int desde = palabras.get(i).desde();
            String delante = "";
            if (i > 0 && palabras.get(i - 1).desde() >= copiado
                    && SinNombres.seguidas(texto, palabras.get(i - 1), palabras.get(i))) {
                String articulo = palabras.get(i - 1).texto();
                String queda = ARTICULOS.get(articulo.toLowerCase(Locale.ROOT));
                if (queda != null) {
                    desde = palabras.get(i - 1).desde();
                    delante = !queda.isEmpty() && Character.isUpperCase(articulo.charAt(0))
                            ? Character.toUpperCase(queda.charAt(0)) + queda.substring(1) : queda;
                }
            }
            salida.append(texto, copiado, desde).append(delante).append(corto);
            copiado = letra.hasta();
        }
        return salida.append(texto, copiado, texto.length()).toString();
    }

    /** Si ahí dice «Postulante B»: la palabra y, detrás, una letra suelta en mayúscula. */
    static boolean esUnPostulante(String texto, List<SinNombres.Palabra> palabras, int i) {
        if (i + 1 >= palabras.size() || !"postulante".equals(SinNombres.plana(palabras.get(i).texto()))) {
            return false;
        }
        String letra = palabras.get(i + 1).texto();
        return letra.length() == 1 && Character.isUpperCase(letra.charAt(0))
                && SinNombres.seguidas(texto, palabras.get(i), palabras.get(i + 1));
    }
}
