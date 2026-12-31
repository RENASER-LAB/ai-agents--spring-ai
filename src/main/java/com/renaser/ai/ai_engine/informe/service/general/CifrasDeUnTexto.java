package com.renaser.ai.ai_engine.informe.service.general;

import com.renaser.ai.ai_engine.informe.service.RedaccionDelInforme;
import com.renaser.ai.ai_engine.informe.service.general.SinNombres.Palabra;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Las cifras de un texto del informe general, vayan en números o en letras: «45», «cuarenta y cinco» y
 * «Cuarenta y Cinco» son la misma, y «45 mil» es 45000.
 *
 * <p>Se leen los números cardinales del español y los que cuentan en grupos («dos docenas», «medio
 * centenar», «millón y medio»), que son una gramática cerrada, y no una lista de frases. «Uno», «una» y
 * «un» solos no son una cifra —casi siempre son un artículo—, ni los ordinales («primero»), ni las partes
 * («la mitad», «el doble»), ni «por ciento», ni empezar «desde cero». «Cientos» o «miles», sin un número
 * delante, son una cantidad que también tiene que estar en los datos.
 */
final class CifrasDeUnTexto {

    private static final String Y = "y";
    private static final Set<String> UNOS = Set.of("un", "una", "otro", "otra");
    /** «Dos años y medio»: lo que se mide y puede llevar la mitad de otro. */
    private static final Set<String> SE_PARTEN = Set.of("ano", "anos", "mes", "meses", "semana", "semanas", "dia",
            "dias", "hora", "horas", "punto", "puntos", "vez", "veces");
    private static final String Y_MEDIO = "y medio";
    /** La misma mitad escrita en cifras: «2,5 años», «2 años y 6 meses» o «1 hora y 30 minutos». */
    private static final Pattern MEDIO_EN_CIFRAS = Pattern.compile(
            "\\d[.,]50?+\\s(?:ano|mes|semana|dia|hora|punto|vez|veces)|(?<!\\d)(?:6;?\\s++meses|30;?\\s++minutos)");
    private static final int DE_MIL = 1_000;
    private static final int DE_MILLON = 1_000_000;
    private static final int CIFRAS_JUNTAS = 9;

    private final String texto;
    private final List<Palabra> palabras;
    /** Por dónde va la lectura. */
    private int i;

    private CifrasDeUnTexto(String texto) {
        this.texto = texto;
        this.palabras = SinNombres.palabras(texto);
    }

    /** Las que trae un texto de la IA. */
    static Set<String> de(String texto) {
        CifrasDeUnTexto lectura = new CifrasDeUnTexto(texto);
        Set<String> salida = new HashSet<>();
        salida.addAll(RedaccionDelInforme.cifras(lectura.enNumeros(salida), false));
        return salida;
    }

    /** Las que se pueden decir con unos datos: también cada trozo de una cifra con separadores. */
    static Set<String> permitidas(String datos) {
        CifrasDeUnTexto lectura = new CifrasDeUnTexto(datos);
        Set<String> salida = new HashSet<>(RedaccionDelInforme.cifras(datos, true));
        String enNumeros = lectura.enNumeros(salida);
        salida.addAll(RedaccionDelInforme.cifras(enNumeros, true));
        if (MEDIO_EN_CIFRAS.matcher(SinNombres.plana(enNumeros)).find()) {
            salida.add(Y_MEDIO);
        }
        return salida;
    }

    /**
     * El texto con cada número en letras escrito en cifras; el resto, igual.
     *
     * @param sinNumero donde se apuntan las cantidades que no dicen cuánto: «miles»
     */
    private String enNumeros(Set<String> sinNumero) {
        StringBuilder salida = new StringBuilder(texto.length());
        int copiado = 0;
        while (i < palabras.size()) {
            int desde = i;
            int empieza = palabras.get(i).desde();
            long delante = esMultiplo(plana(i)) ? cifrasDelante(empieza) : 0;
            if (delante < 0) {
                // «2,5 millones»: se queda la cifra.
                i++;
                continue;
            }
            long numero = delante > 0 ? conLoDeDelante(delante) : numero();
            if (i == desde) {
                // No es un número en letras.
                apuntarSinNumero(sinNumero);
                i++;
            } else if (!esArticulo(desde, numero) && !esDesdeCero(desde, numero)) {
                int corta = delante > 0 ? antesDeLasCifras(empieza) : empieza;
                // Entre «;» para que no se junte con otra cifra que vaya al lado.
                salida.append(texto, copiado, corta).append(';').append(numero).append(';');
                copiado = palabras.get(i - 1).hasta();
            }
        }
        return salida.append(texto, copiado, texto.length()).toString();
    }

    /** «Miles», «docenas» o la mitad de «dos años y medio», si es la palabra que va ahí. */
    private void apuntarSinNumero(Set<String> sinNumero) {
        String cantidad = NumerosEnLetras.sinNumero(plana(i));
        if (cantidad != null) {
            sinNumero.add(cantidad);
        } else if (Y.equals(plana(i)) && seguida(i + 1) && NumerosEnLetras.esMedio(plana(i + 1))
                && (seguida(i) && (SE_PARTEN.contains(plana(i - 1)) || valor(i - 1) >= 0)
                || cifrasDelante(palabras.get(i).desde()) != 0)) {
            sinNumero.add(Y_MEDIO);
        }
    }

    // ================================================================== la gramática

    /**
     * El número que empieza ahí, también el que cuenta en grupos: «dos docenas», «un centenar», «medio
     * millar». Si no empieza ninguno, no avanza.
     */
    private long numero() {
        if (i + 1 < palabras.size() && NumerosEnLetras.esMedio(plana(i)) && seguida(i + 1) && grupo(i + 1) > 0) {
            i += 2;
            return grupo(i - 1) / 2;
        }
        int desde = i;
        long total = cardinal();
        // «Docenas de tiendas», sin decir cuántas, no es un número.
        boolean solo = i == desde;
        return hayGrupo(solo) ? enGrupos(solo ? 1 : total) : total;
    }

    /** Si ahí va «docena», «centenares»…, detrás del número que se acaba de leer o sola y en singular. */
    private boolean hayGrupo(boolean solo) {
        return i < palabras.size() && !NumerosEnLetras.esMillon(plana(i)) && grupo(i) > 0
                && (solo ? NumerosEnLetras.sinNumero(plana(i)) == null : seguida(i));
    }

    private long enGrupos(long cuantos) {
        long grupo = grupo(i);
        i++;
        return cuantos * grupo + yMedio(grupo);
    }

    /** Cuántos hay en cada uno: 12 en «docena», un millón en «millón». Cero si no es un grupo. */
    private long grupo(int cual) {
        String palabra = plana(cual);
        long segunComo = NumerosEnLetras.segunComo(palabra);
        if (segunComo > 0) {
            return cuentaAlgo(cual) ? segunComo : 0;
        }
        return NumerosEnLetras.esMillon(palabra) ? DE_MILLON : NumerosEnLetras.colectivo(palabra);
    }

    /** «Una cuarentena de clientes» son 40; «la cuarentena» o «una cuarentena de dos semanas», no. */
    private boolean cuentaAlgo(int cual) {
        return cual > 0 && seguida(cual) && UNOS.contains(plana(cual - 1))
                && seguida(cual + 1) && "de".equals(plana(cual + 1))
                && seguida(cual + 2) && valor(cual + 2) < 0 && plana(cual + 2).endsWith("s");
    }

    /** La mitad que suma «millón y medio» o «docena y media»; cero si no sigue. */
    private long yMedio(long grupo) {
        boolean sigue = seguida(i) && Y.equals(plana(i)) && seguida(i + 1) && NumerosEnLetras.esMedio(plana(i + 1))
                // «Un millón y media docena» son dos números.
                && !(seguida(i + 2) && grupo(i + 2) > 0);
        i += sigue ? 2 : 0;
        return sigue ? grupo / 2 : 0;
    }

    /** «dos millones trescientos mil cuarenta y cinco». */
    private long cardinal() {
        int desde = i;
        long menor = hastaMillon();
        boolean unMillon = i < palabras.size() && NumerosEnLetras.esMillon(plana(i))
                && (i == desde ? NumerosEnLetras.sinNumero(plana(i)) == null : seguida(i));
        if (!unMillon) {
            return menor;
        }
        long millones = i == desde ? 1 : menor;
        i++;
        return millones * DE_MILLON + trasElMillon();
    }

    private long trasElMillon() {
        long medio = yMedio(DE_MILLON);
        return medio > 0 ? medio : restoHastaMillon();
    }

    private long hastaMillon() {
        int desde = i;
        long menor = hastaMil();
        boolean mil = i < palabras.size() && NumerosEnLetras.MIL.equals(plana(i)) && (i == desde || seguida(i));
        if (!mil) {
            return menor;
        }
        long miles = i == desde ? 1 : menor;
        i++;
        return miles * DE_MIL + resto();
    }

    private long restoHastaMillon() {
        return seguida(i) ? hastaMillon() : 0;
    }

    private long resto() {
        return seguida(i) ? hastaMil() : 0;
    }

    /** De 0 a 999: la centena, la decena y la unidad, las que haya. */
    private long hastaMil() {
        int valor = i < palabras.size() ? valor(i) : -1;
        if (valor < 0) {
            return 0;
        }
        i++;
        long total = valor;
        if (valor >= 100 && seguida(i) && valor(i) > 0 && valor(i) < 100) {
            valor = valor(i);
            total += valor;
            i++;
        }
        boolean decena = valor >= 10 && valor < 100 && valor % 10 == 0;
        if (decena && seguida(i) && Y.equals(plana(i)) && seguida(i + 1) && valor(i + 1) > 0 && valor(i + 1) < 10) {
            total += valor(i + 1);
            i += 2;
        }
        return total;
    }

    /** Si esa palabra va detrás de la anterior con solo espacios en medio. */
    private boolean seguida(int cual) {
        return cual > 0 && cual < palabras.size()
                && SinNombres.seguidas(texto, palabras.get(cual - 1), palabras.get(cual));
    }

    private int valor(int cual) {
        boolean porCiento = cual > 0 && "ciento".equals(plana(cual)) && "por".equals(plana(cual - 1));
        return porCiento ? -1 : NumerosEnLetras.cardinal(plana(cual));
    }

    private String plana(int cual) {
        return SinNombres.plana(palabras.get(cual).texto());
    }

    /** «Un paso», «una» o «uno de ellos»: una sola palabra que vale 1. */
    private boolean esArticulo(int desde, long numero) {
        return numero == 1 && i == desde + 1;
    }

    /** «Armó el área desde cero» es una forma de hablar; «de cero a 40 ventas», no. */
    private boolean esDesdeCero(int desde, long numero) {
        if (numero != 0 || desde == 0) {
            return false;
        }
        String antes = plana(desde - 1);
        return ("de".equals(antes) || "desde".equals(antes)) && !(seguida(i) && "a".equals(plana(i)));
    }

    // ================================================================== «45 mil»

    private static boolean esMultiplo(String palabra) {
        return NumerosEnLetras.MIL.equals(palabra) || NumerosEnLetras.esMillon(palabra)
                || NumerosEnLetras.colectivo(palabra) > 0;
    }

    /** «45 mil», «3 mil millones», «45 mil doscientos» o «2 docenas», con el 45 ya leído. */
    private long conLoDeDelante(long delante) {
        long total = delante;
        boolean enMiles = NumerosEnLetras.MIL.equals(plana(i));
        if (enMiles) {
            i++;
            total = total * DE_MIL + resto();
        }
        if (i < palabras.size() && NumerosEnLetras.esMillon(plana(i)) && (!enMiles || seguida(i))) {
            i++;
            return total * DE_MILLON + trasElMillon();
        }
        // Sin «mil» ni «millones», lo que va tras la cifra es el grupo: «2 docenas».
        return !enMiles || hayGrupo(false) ? enGrupos(total) : total;
    }

    /** El número en cifras que va justo delante; 0 si no hay, y -1 si no es entero: «2,5 millones». */
    private long cifrasDelante(int donde) {
        int desde = antesDeLasCifras(donde);
        int hasta = donde;
        while (hasta > 0 && Character.isWhitespace(texto.charAt(hasta - 1))) {
            hasta--;
        }
        if (desde == hasta) {
            return 0;
        }
        boolean entero = hasta - desde <= CIFRAS_JUNTAS
                && (desde < 2 || ".,".indexOf(texto.charAt(desde - 1)) < 0
                        || !Character.isDigit(texto.charAt(desde - 2)));
        return entero ? Long.parseLong(texto.substring(desde, hasta)) : -1;
    }

    private int antesDeLasCifras(int donde) {
        int desde = donde;
        while (desde > 0 && Character.isWhitespace(texto.charAt(desde - 1))) {
            desde--;
        }
        while (desde > 0 && Character.isDigit(texto.charAt(desde - 1))) {
            desde--;
        }
        return desde;
    }
}
