package com.renaser.ai.ai_engine.informe.service.general;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Predicate;

/**
 * Un texto partido en frases y cada frase en piezas fáciles de mirar: palabras sin acentos y en
 * minúsculas, cifras sin separadores («4 175» y «4.175» son «4175»), las monedas («s/», «$»), las comas
 * y «Postulante B» como «@B». «1.º» y «1er» se leen «primero».
 *
 * <p>Las comprobaciones de los textos miran con esto quién hace qué, en vez de buscar frases exactas: una
 * lista de frases falla con la primera que se escriba de otra manera.
 */
final class Frases {

    static final String COMA = ",";
    static final String SOLES = "s/";
    private static final char PERSONA = '@';
    private static final List<String> ORDINALES = List.of("primero", "segundo", "tercero", "cuarto", "quinto");
    private static final List<String> DE_ORDINAL = List.of("º", "ª", "°", ".º", ".ª", ".°", "er", "ro", "ra", "do",
            "da", "to", "ta");
    private static final String CIERRAN = ".!?;¿…\n";
    private static final String PAUSAS = ",:()—–«»\"";

    private final String texto;
    private final List<List<String>> frases = new ArrayList<>();
    private List<String> actual = new ArrayList<>();
    private int i;

    private Frases(String texto) {
        this.texto = Normalizer.normalize(texto, Normalizer.Form.NFC);
    }

    /** Las frases de un texto, sin las vacías. Ninguna si es nulo. */
    static List<List<String>> de(String texto) {
        if (texto == null) {
            return List.of();
        }
        Frases f = new Frases(texto);
        f.leer();
        return f.frases;
    }

    private void leer() {
        while (i < texto.length()) {
            char c = texto.charAt(i);
            if (Character.isDigit(c)) {
                cifra();
            } else if (Character.isLetter(c)) {
                palabra();
            } else {
                signo(c);
                i++;
            }
        }
        cerrar();
    }

    private void cerrar() {
        if (!actual.isEmpty()) {
            frases.add(actual);
        }
        actual = new ArrayList<>();
    }

    private void signo(char c) {
        if (CIERRAN.indexOf(c) >= 0) {
            cerrar();
        } else if (c == '$' || c == '€') {
            actual.add("$");
        } else if (PAUSAS.indexOf(c) >= 0 && !actual.isEmpty()) {
            actual.add(COMA);
        }
    }

    private void cifra() {
        StringBuilder cifras = new StringBuilder();
        while (i < texto.length() && (Character.isDigit(texto.charAt(i)) || esSeparador(cifras.length()))) {
            if (Character.isDigit(texto.charAt(i))) {
                cifras.append(texto.charAt(i));
            }
            i++;
        }
        String ordinal = ordinal(cifras.toString());
        if (ordinal != null) {
            actual.add(ordinal);
        } else if (i < texto.length() && Character.toLowerCase(texto.charAt(i)) == 'k' && !letraEn(i + 1)) {
            // «4k»: cuatro mil.
            actual.add(cifras + "000");
            i++;
        } else {
            actual.add(cifras.toString());
        }
    }

    /** Un punto o una coma entre cifras, o el espacio de «30 000». */
    private boolean esSeparador(int van) {
        char c = texto.charAt(i);
        if (c == '.' || c == ',' || c == '\'') {
            return cifraEn(i + 1);
        }
        return (c == ' ' || c == '\u00A0' || c == '\u202F') && van <= 3
                && cifraEn(i + 1) && cifraEn(i + 2) && cifraEn(i + 3) && !cifraEn(i + 4);
    }

    /** «primero» para el «1» de «1.º», y deja atrás lo que iba pegado. Nulo si no es un ordinal. */
    private String ordinal(String cifras) {
        if (cifras.length() != 1 || cifras.charAt(0) < '1' || cifras.charAt(0) > '5') {
            return null;
        }
        for (String fin : DE_ORDINAL) {
            if (texto.startsWith(fin, i) && !letraEn(i + fin.length())) {
                i += fin.length();
                return ORDINALES.get(cifras.charAt(0) - '1');
            }
        }
        return null;
    }

    private void palabra() {
        int desde = i;
        while (letraEn(i)) {
            i++;
        }
        String cruda = texto.substring(desde, i);
        if ("S".equalsIgnoreCase(cruda) && i < texto.length() && texto.charAt(i) == '/') {
            i += i + 1 < texto.length() && texto.charAt(i + 1) == '.' ? 2 : 1;
            actual.add(SOLES);
            return;
        }
        if ("sí".equalsIgnoreCase(cruda)) {
            // «Postulante B sí va primero» afirma: sin el acento se leería como una condición.
            return;
        }
        String plana = SinNombres.plana(cruda);
        boolean nombraAAlguien = "postulante".equals(plana) && i + 1 < texto.length()
                && Character.isWhitespace(texto.charAt(i)) && Character.isUpperCase(texto.charAt(i + 1))
                && !letraEn(i + 2);
        if (nombraAAlguien) {
            actual.add(PERSONA + String.valueOf(texto.charAt(i + 1)));
            i += 2;
        } else {
            actual.add(plana);
        }
    }

    private boolean letraEn(int donde) {
        return donde < texto.length() && Character.isLetter(texto.charAt(donde));
    }

    private boolean cifraEn(int donde) {
        return donde < texto.length() && Character.isDigit(texto.charAt(donde));
    }

    // ================================================================== mirar una frase

    /** La pieza que va ahí, o vacía si la frase no llega. */
    static String en(List<String> frase, int donde) {
        return donde >= 0 && donde < frase.size() ? frase.get(donde) : "";
    }

    static boolean esPostulante(String pieza) {
        return !pieza.isEmpty() && pieza.charAt(0) == PERSONA;
    }

    static String letra(String postulante) {
        return postulante.substring(1);
    }

    static boolean esCifra(String pieza) {
        return !pieza.isEmpty() && Character.isDigit(pieza.charAt(0));
    }

    /** Si la palabra empieza como alguna: «contrat» vale para contratar, contratada y contratación. */
    static boolean empieza(String pieza, Collection<String> comienzos) {
        return comienzos.stream().anyMatch(pieza::startsWith);
    }

    /** Dónde está la primera pieza que cumple entre dos sitios, el último sin contar; -1 si ninguna. */
    static int donde(List<String> frase, int desde, int hasta, Predicate<String> cumple) {
        for (int k = Math.max(0, desde); k < Math.min(hasta, frase.size()); k++) {
            if (cumple.test(frase.get(k))) {
                return k;
            }
        }
        return -1;
    }

    static boolean hay(List<String> frase, Predicate<String> cumple) {
        return donde(frase, 0, frase.size(), cumple) >= 0;
    }

    /** Si hay una que cumple a esa distancia o menos, hacia delante o hacia atrás. */
    static boolean cerca(List<String> frase, int donde, int distancia, Predicate<String> cumple) {
        return donde(frase, donde - distancia, donde + distancia + 1, cumple) >= 0;
    }
}
