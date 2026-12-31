package com.renaser.ai.ai_engine.informe.service.general;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Lee de quién habla un texto de la IA.
 *
 * <p>Las personas se nombran «Postulante A». La IA a veces acorta («B respondió en general», como el
 * propio ejemplo de su instrucción): {@link #conPostulante} lo vuelve a escribir entero, para que
 * todas las menciones se lean igual y el nombre se pueda poner al enseñarlo.
 */
final class MencionesEnUnTexto {

    private static final String POSTULANTE = "postulante";
    /** «plan B», «licencia A»: la letra no es una persona. */
    private static final Set<String> CLASIFICAN = Set.of("plan", "licencia", "brevete", "clase", "categoria",
            "tipo", "serie", "opcion", "vitamina", "nivel", "seccion", "grupo", "punto", "inciso", "anexo",
            "turno", "zona", "bloque", "modelo", "version", "personaje");
    /** Tras «A …» al empezar una frase: es la preposición («A diferencia de», «A Postulante B le falta»). */
    private static final Set<String> TRAS_LA_PREPOSICION = Set.of(POSTULANTE, "diferencia", "pesar", "favor",
            "igual", "partir", "traves", "cada", "la", "las", "los", "un", "una", "su", "sus", "ambos", "ambas",
            "quien", "quienes", "todos", "todas", "nivel", "veces", "menos", "mas", "corto", "largo", "mediano",
            "este", "esta", "ese", "esa", "estos", "estas", "nadie", "alguien", "juicio", "simple", "primera",
            "cargo", "tiempo", "lo", "el", "que");

    private MencionesEnUnTexto() {
    }

    /**
     * Las letras de los postulantes que nombra un texto, aunque no estén en el informe. En «cada
     * postulante a la vacante» no hay ninguna.
     */
    static Set<String> nombradas(String texto) {
        List<SinNombres.Palabra> palabras = SinNombres.palabras(texto);
        Set<String> salida = new LinkedHashSet<>();
        for (int i = 0; i < palabras.size(); i++) {
            if (Marcas.esUnPostulante(texto, palabras, i)) {
                salida.add(palabras.get(i + 1).texto());
            }
        }
        return salida;
    }

    /** El texto con «Postulante B» donde decía solo «B», si B es del informe. */
    static String conPostulante(String texto, List<String> letras) {
        List<SinNombres.Palabra> palabras = SinNombres.palabras(texto);
        StringBuilder salida = new StringBuilder(texto.length());
        int copiado = 0;
        for (int i = 0; i < palabras.size(); i++) {
            SinNombres.Palabra p = palabras.get(i);
            if (letras.contains(p.texto()) && esUnaPersona(texto, palabras, i)) {
                salida.append(texto, copiado, p.desde()).append(SinNombres.POSTULANTE).append(p.texto());
                copiado = p.hasta();
            }
        }
        return salida.append(texto, copiado, texto.length()).toString();
    }

    private static boolean esUnaPersona(String texto, List<SinNombres.Palabra> palabras, int i) {
        SinNombres.Palabra p = palabras.get(i);
        if (p.desde() > 0 && Character.isDigit(texto.charAt(p.desde() - 1))
                || p.hasta() < texto.length() && "0123456789+/&".indexOf(texto.charAt(p.hasta())) >= 0) {
            return false;
        }
        String antes = i == 0 ? "" : SinNombres.plana(palabras.get(i - 1).texto());
        if (POSTULANTE.equals(antes) || "postulantes".equals(antes) || CLASIFICAN.contains(antes)) {
            return false;
        }
        // «A» y «E» también son palabras: al empezar una frase solo cuentan si detrás no va lo suyo.
        boolean tambienEsPalabra = "A".equals(p.texto()) || "E".equals(p.texto());
        if (!tambienEsPalabra || !SinNombres.abreFrase(texto, p.desde())) {
            return true;
        }
        String despues = i + 1 < palabras.size() ? SinNombres.plana(palabras.get(i + 1).texto()) : "";
        return !TRAS_LA_PREPOSICION.contains(despues) && !("E".equals(p.texto()) && despues.startsWith("i"));
    }
}
