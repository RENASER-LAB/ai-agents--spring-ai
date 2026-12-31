package com.renaser.ai.ai_engine.informe.service.general;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Las palabras con que se dice un número en español y cuánto vale cada una, sin acentos y en minúsculas.
 * Cómo se juntan («cuarenta y cinco», «dos docenas») lo sabe {@link CifrasDeUnTexto}.
 *
 * <p>Los compuestos se arman aquí y no se copian: «cuarentaicinco» y «treintidós» salen de la decena y la
 * unidad. No están los que no dicen una cantidad exacta: «la mitad», «el doble» o «un par».
 */
final class NumerosEnLetras {

    static final String MIL = "mil";
    private static final Set<String> MILLON = Set.of("millon", "millones");
    private static final Set<String> MEDIO = Set.of("medio", "media");
    /** También son otra cosa —un encierro, el pago de cada quince días—: solo cuentan en «una cuarentena de clientes». */
    private static final Map<String, Long> SEGUN_COMO = Map.of("quincena", 15L, "cuarentena", 40L);

    private static final Map<String, Integer> CARDINALES = cardinales();
    private static final Map<String, Long> COLECTIVOS = colectivos();
    /** Las cantidades que no dicen cuánto, con la palabra por la que se comparan. */
    private static final Map<String, String> SIN_NUMERO = sinNumero();

    private NumerosEnLetras() {
    }

    /** De 0 a 999 en una palabra: «doscientas», «treintaicinco». -1 si no lo es. */
    static int cardinal(String palabra) {
        return CARDINALES.getOrDefault(palabra, -1);
    }

    /** Cuántos son: «docena» y «docenas», 12; «década», 10. Cero si no lo dice. */
    static long colectivo(String palabra) {
        return COLECTIVOS.getOrDefault(palabra, 0L);
    }

    /** Lo mismo, de las que además son otra cosa: 40 para «cuarentena». */
    static long segunComo(String palabra) {
        return SEGUN_COMO.getOrDefault(palabra, 0L);
    }

    /** «Miles», «docenas»: la palabra con que se compara si no lleva un número delante, o nulo. */
    static String sinNumero(String palabra) {
        return SIN_NUMERO.get(palabra);
    }

    static boolean esMillon(String palabra) {
        return MILLON.contains(palabra);
    }

    static boolean esMedio(String palabra) {
        return MEDIO.contains(palabra);
    }

    private static Map<String, Integer> cardinales() {
        Map<String, Integer> salida = new HashMap<>();
        List<String> hastaQuince = List.of("cero", "uno", "dos", "tres", "cuatro", "cinco", "seis", "siete", "ocho",
                "nueve", "diez", "once", "doce", "trece", "catorce", "quince");
        hastaQuince.forEach(p -> salida.put(p, hastaQuince.indexOf(p)));
        Map<String, Integer> unidades = new HashMap<>(Map.of("un", 1, "una", 1));
        hastaQuince.subList(1, 10).forEach(p -> unidades.put(p, hastaQuince.indexOf(p)));
        salida.putAll(unidades);
        hastaQuince.subList(6, 10).forEach(p -> salida.put("dieci" + p, 10 + hastaQuince.indexOf(p)));

        List<String> decenas = List.of("veinte", "treinta", "cuarenta", "cincuenta", "sesenta", "setenta", "ochenta",
                "noventa");
        decenas.forEach(decena -> {
            int vale = 20 + 10 * decenas.indexOf(decena);
            salida.put(decena, vale);
            // «Veintidós», «treintidós», «treintaidós» y, mal escrito, «treintaydós».
            unidades.forEach((unidad, suma) -> List.of(raiz(decena) + "i", decena + "i", decena + "y")
                    .forEach(junta -> salida.put(junta + unidad, vale + suma)));
        });

        salida.putAll(Map.of("cien", 100, "ciento", 100));
        List<String> centenas = List.of("doscient", "trescient", "cuatrocient", "quinient", "seiscient",
                "setecient", "ochocient", "novecient");
        centenas.forEach(p -> {
            salida.put(p + "os", 200 + 100 * centenas.indexOf(p));
            salida.put(p + "as", 200 + 100 * centenas.indexOf(p));
        });
        return Map.copyOf(salida);
    }

    /** En singular y en plural. */
    private static Map<String, Long> colectivos() {
        Map<String, Long> salida = new HashMap<>();
        singulares().forEach((uno, vale) -> {
            salida.put(uno, vale);
            salida.put(plural(uno), vale);
        });
        return Map.copyOf(salida);
    }

    private static Map<String, Long> singulares() {
        Map<String, Long> salida = new HashMap<>(Map.of("decena", 10L, "docena", 12L, "veintena", 20L,
                "treintena", 30L, "cincuentena", 50L, "sesentena", 60L, "setentena", 70L, "ochentena", 80L,
                "noventena", 90L));
        salida.putAll(Map.of("centena", 100L, "centenar", 100L, "millar", 1_000L, "millardo", 1_000_000_000L,
                "billon", 1_000_000_000_000L, "trillon", 1_000_000_000_000_000_000L));
        // Los periodos que dicen cuántos años son: «una década de experiencia».
        salida.putAll(Map.of("bienio", 2L, "trienio", 3L, "lustro", 5L, "quinquenio", 5L, "decada", 10L,
                "decenio", 10L));
        return salida;
    }

    private static Map<String, String> sinNumero() {
        Map<String, String> salida = new HashMap<>();
        singulares().keySet().forEach(uno -> salida.put(plural(uno), plural(uno)));
        // «Centenares de clientes» y «cientos de clientes» dicen lo mismo.
        List.of("cientos", "centenas", "centenares").forEach(p -> salida.put(p, "cientos"));
        List.of("miles", "millares").forEach(p -> salida.put(p, "miles"));
        salida.put("millones", "millones");
        // «Veintitantos», «treintaitantas».
        CARDINALES.forEach((decena, vale) -> {
            if (vale >= 20 && vale < 100 && vale % 10 == 0) {
                List.of(raiz(decena) + "i", decena + "i", decena + "y").forEach(junta -> List.of("tantos", "tantas")
                        .forEach(fin -> salida.put(junta + fin, vale + " y tantos")));
            }
        });
        return Map.copyOf(salida);
    }

    /** «Treinta» → «treint». */
    private static String raiz(String decena) {
        return decena.substring(0, decena.length() - 1);
    }

    private static String plural(String palabra) {
        return palabra + ("aeio".indexOf(palabra.charAt(palabra.length() - 1)) >= 0 ? "s" : "es");
    }
}
