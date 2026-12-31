package com.renaser.ai.ai_engine.informe.service.general;

import static com.renaser.ai.ai_engine.informe.service.general.Frases.cerca;
import static com.renaser.ai.ai_engine.informe.service.general.Frases.donde;
import static com.renaser.ai.ai_engine.informe.service.general.Frases.empieza;
import static com.renaser.ai.ai_engine.informe.service.general.Frases.en;
import static com.renaser.ai.ai_engine.informe.service.general.Frases.esCifra;
import static com.renaser.ai.ai_engine.informe.service.general.Frases.hay;

import java.util.List;
import java.util.Set;

/**
 * Reconoce cuándo un texto dice, o pregunta, cuánto gana o quiere ganar la persona: eso no sale en el
 * informe general, ni en sus archivos, ni llega a la IA.
 *
 * <p>La pregunta puede hacerse de muchas maneras («¿Qué remuneración esperas?», «¿Cuánto te gustaría
 * ganar?»), así que no se buscan frases: se mira si alguien pide, espera o recibe dinero por trabajar. Y se
 * mira también la respuesta, por si la pregunta no lo dice («¿Cuál es tu expectativa?» — «4 500 al mes»).
 * El dinero del trabajo —ventas, presupuestos, costos, la planilla de otros— se queda.
 */
final class LoQuePideGanar {

    private static final List<String> PAGA = List.of("sueldo", "salari", "remuneraci", "remunerativ", "honorari",
            "haberes");
    /** También son dinero del negocio: solo cuentan si además alguien los pide o los espera. */
    private static final Set<String> TAMBIEN_ES_PAGA = Set.of("ingreso", "ingresos", "monto", "compensacion",
            "retribucion", "paga", "pago", "renta", "economica", "economico", "economicas");
    /** La paga de muchos es de la planilla: «cierre de sueldos», «bandas salariales». */
    private static final Set<String> DE_MUCHOS = Set.of("sueldos", "salarios", "salariales", "remuneraciones",
            "remunerativas");
    private static final List<String> LO_QUE_ESPERA = List.of("expectativ", "aspiracion");
    private static final List<String> PIDE = List.of("quier", "quisier", "querri", "gustari", "espera", "espero",
            "pide", "pido", "pedir", "pretend", "aspira", "aspiro", "desea", "deseo", "solicit", "acept", "busca",
            "busco", "consider", "conform", "necesit");
    private static final Set<String> PIDO = Set.of("quiero", "quisiera", "gustaria", "espero", "esperaria", "pido",
            "pediria", "pretendo", "aspiro", "deseo", "desearia", "solicito", "acepto", "aceptaria", "busco");
    private static final List<String> GANA = List.of("ganar", "ganas", "ganaba", "percib", "cobrar", "cobras",
            "cobraba");
    private static final Set<String> TAMBIEN_GANA = Set.of("gano", "gana", "cobro", "cobra");
    private static final List<String> NO_ES_DINERO = List.of("experienc", "client", "confian", "mercado", "tiempo",
            "conocim", "habilid", "segurid", "respet", "terreno", "concurs", "licitac", "eficien", "visibil",
            "particip", "espacio", "aprendi", "credib", "deuda", "factur", "cuenta", "cartera", "moros", "partido",
            "premio", "agilid", "destrez");
    private static final List<String> DEL_NEGOCIO = List.of("venta", "vende", "vendi", "vendo", "presupuest",
            "costo", "cuesta", "costaba", "gasto", "gasta", "invers", "inverti", "invierto", "factur", "cuota",
            "caja", "client", "compra", "precio", "ticket", "ahorr", "producto", "proveedor", "mercader",
            "inventari", "merma", "alquiler", "campana", "descuadr", "faltante", "deuda", "prestamo", "utilidad",
            "margen", "multa", "pasaje", "viatico");
    /** Un ejercicio de planilla: «al básico de S/ 1 200 le sumo la asignación familiar». */
    private static final List<String> DE_LA_PLANILLA = List.of("calcul", "descuent", "asignacion", "gratificac",
            "liquidac", "afp", "onp", "essalud", "renta", "tardanza");
    private static final Set<String> LO_MINIMO = Set.of("minimo", "minimos", "negociable", "conversable");
    private static final List<String> DE_OTROS = List.of("trabajador", "colaborador", "emplead", "personal",
            "operari", "cajer", "vendedor", "equipo", "practicante", "obrer", "mozo", "auxiliar");
    /** En lo que escribe la persona, un candidato es otro; en lo que se dice de ella, es ella. */
    private static final List<String> A_QUIEN_ELIGE = List.of("candidat", "postulante", "entrevistad");
    private static final Set<String> SUYO = Set.of("mi", "mis", "tu", "tus");
    private static final Set<String> SU = Set.of("su", "sus");
    private static final List<String> YA_O_DESPUES = List.of("actual", "esperad", "desead", "pretendid", "ideal",
            "anterior");
    private static final Set<String> PREGUNTAN = Set.of("que", "cual", "cuanto", "cuanta");
    private static final Set<String> MONEDAS = Set.of("soles", "dolares", "usd", "pen", "lucas", "mil");
    private static final List<String> CADA_CUANTO = List.of("mensual", "quincenal", "neto", "bruto", "liquido");
    private static final Set<String> AL = Set.of("al", "por", "x", "cada");
    private static final Set<String> PERIODOS = Set.of("mes", "hora", "quincena", "semana", "dia", "ano");
    private static final Set<String> PARA_TRABAJAR = Set.of("empezar", "comenzar", "iniciar", "puesto", "cargo",
            "trabajo", "posicion", "vivir", "mi");
    private static final List<String> LO_VALORA = List.of("menos", "pagan", "pagaban", "ofrec", "ofrez", "expectativ",
            "minimo", "valor", "bajo");
    /** La pregunta pide un número: el resultado de un cálculo no es lo que pide ganar. */
    private static final List<String> PIDE_UN_NUMERO = List.of("cuant", "total", "resultado", "monto", "importe",
            "suma", "diferencia", "porcentaje", "calcul");
    private static final int DESDE_CUANTO = 800;
    private static final int SOLO_LA_CIFRA = 8;
    private static final int RESPUESTA_CORTA = 15;

    /** Lo que se mira y de quién es: así «el candidato» es ella u otro. */
    private final List<List<String>> frases;
    private final boolean loEscribioElla;
    /** Si lo que hay alrededor, como la pregunta, trata del dinero del negocio. */
    private final boolean esDelNegocio;
    /** Si le preguntaron «cuántos» de algo: «1500 al mes» son avisos, no dinero. */
    private final boolean cuentaOtraCosa;
    private final boolean lePidenUnNumero;

    private LoQuePideGanar(String texto, String alrededor, boolean loEscribioElla) {
        this.frases = Frases.de(texto);
        this.loEscribioElla = loEscribioElla;
        this.esDelNegocio = frases.stream().anyMatch(LoQuePideGanar::delNegocio)
                || Frases.de(alrededor).stream().anyMatch(LoQuePideGanar::delNegocio);
        this.cuentaOtraCosa = Frases.de(alrededor).stream()
                .anyMatch(f -> hay(f, p -> "cuantos".equals(p) || "cuantas".equals(p)));
        this.lePidenUnNumero = Frases.de(alrededor).stream().anyMatch(f -> hay(f, p -> empieza(p, PIDE_UN_NUMERO)));
    }

    /** Si un texto que habla de la persona, o que se le pregunta, trata de lo que gana o quiere ganar. */
    static boolean loDice(String texto) {
        return new LoQuePideGanar(texto, null, false).loDice();
    }

    /** Si una respuesta suya lo dice, o si se lo preguntaron. */
    static boolean loDice(String pregunta, String respuesta) {
        return loDice(pregunta) || new LoQuePideGanar(respuesta, pregunta, true).loDice()
                || contestaCuanto(pregunta, respuesta);
    }

    private boolean loDice() {
        return frases.stream().anyMatch(this::loDice) || enDosFrases();
    }

    private boolean loDice(List<String> frase) {
        boolean pretension = hay(frase, p -> p.startsWith("pretension")) || esperaUnaPaga(frase);
        return pretension && !deOtro(frase) || hablaDeSuPaga(frase) || pideGanar(frase) || cuantoGana(frase)
                || recibeUnMonto(frase) || pideUnMonto(frase) || soloUnMonto(frase) || valoraSuTrabajo(frase)
                || esSuBasico(frase);
    }

    // ================================================================== lo que se mira en cada frase

    /** «Expectativa salarial», «aspiraciones económicas», «¿cuál es tu expectativa de ingresos?». */
    private static boolean esperaUnaPaga(List<String> frase) {
        int i = donde(frase, 0, frase.size(), p -> empieza(p, LO_QUE_ESPERA));
        return i >= 0 && (cerca(frase, i, 4, p -> empieza(p, PAGA) || TAMBIEN_ES_PAGA.contains(p)
                || empieza(p, GANA)) || montoDesde(frase, i) >= 0);
    }

    private boolean hablaDeSuPaga(List<String> frase) {
        for (int i = 0; i < frase.size(); i++) {
            String p = frase.get(i);
            boolean paga = empieza(p, PAGA);
            if (paga && suya(frase, i) || TAMBIEN_ES_PAGA.contains(p) && laEspera(frase, i)) {
                return true;
            }
            if (paga && !DE_MUCHOS.contains(p) && !deOtros(frase)
                    && (seLaPreguntan(frase, i) || cerca(frase, i, 5, x -> empieza(x, PIDE))
                    || empieza(en(frase, i + 1), YA_O_DESPUES) || "ultimo".equals(en(frase, i - 1))
                    || "ultima".equals(en(frase, i - 1)) || !esDelNegocio && !en(frase, i + 1).startsWith("minim")
                    && (montoDesde(frase, i) >= 0
                    || donde(frase, i + 1, i + 5, LoQuePideGanar::pareceUnaPaga) >= 0))) {
                return true;
            }
        }
        return false;
    }

    /** «Mi sueldo», «tu última remuneración»; «su sueldo» si no se habla del de un trabajador. */
    private boolean suya(List<String> frase, int i) {
        return donde(frase, i - 2, i, SUYO::contains) >= 0
                || donde(frase, i - 2, i, SU::contains) >= 0 && !deOtro(frase);
    }

    /** «¿Qué compensación esperas?», «mi ingreso ideal sería…»: la pide o la espera, y no es del negocio. */
    private boolean laEspera(List<String> frase, int i) {
        boolean suya = donde(frase, i - 2, i, SUYO::contains) >= 0 && (empieza(en(frase, i + 1), YA_O_DESPUES)
                || en(frase, i - 1).startsWith("ultim") || montoDesde(frase, i) >= 0);
        return !esDelNegocio && !deOtro(frase) && (suya || cerca(frase, i, 4, x -> empieza(x, PIDE)));
    }

    /** «¿Qué sueldo…?», «¿Cuál sería la remuneración…?». */
    private static boolean seLaPreguntan(List<String> frase, int i) {
        return donde(frase, i - 3, i, PREGUNTAN::contains) >= 0;
    }

    /** «Me gustaría ganar», «espero percibir», y no «quiero ganar experiencia». */
    private boolean pideGanar(List<String> frase) {
        for (int i = 0; i < frase.size(); i++) {
            if (empieza(frase.get(i), GANA) && donde(frase, i - 4, i, p -> empieza(p, PIDE)) >= 0
                    && !ganaOtraCosa(frase, i) && !deOtro(frase)) {
                return true;
            }
        }
        return false;
    }

    /** «¿Cuánto ganabas?», «¿Cuánto te pagaban?», «¿Cuánto es lo mínimo que aceptarías?». */
    private boolean cuantoGana(List<String> frase) {
        int i = donde(frase, 0, frase.size(), "cuanto"::equals);
        if (i < 0 || esDelNegocio || deOtro(frase)) {
            return false;
        }
        for (int k = i + 1; k < Math.min(frase.size(), i + 8); k++) {
            String p = frase.get(k);
            boolean gana = (empieza(p, GANA) || TAMBIEN_GANA.contains(p)) && !ganaOtraCosa(frase, k);
            boolean lePagan = p.startsWith("pag") && ("te".equals(en(frase, k - 1)) || p.endsWith("te"));
            boolean pide = empieza(p, List.of("pides", "pedirias", "pretend", "aspiras", "aceptarias", "aceptas",
                    "valora"));
            if (gana || lePagan || pide) {
                return true;
            }
        }
        return false;
    }

    /** «Gano S/ 3 000», «me pagaban 2 500 soles», «percibía S/ 1 800 al mes». */
    private boolean recibeUnMonto(List<String> frase) {
        if (esDelNegocio || deOtro(frase)) {
            return false;
        }
        for (int i = 0; i < frase.size(); i++) {
            String p = frase.get(i);
            boolean gana = empieza(p, GANA) || TAMBIEN_GANA.contains(p)
                    || p.startsWith("pag") && ("me".equals(en(frase, i - 1)) || "le".equals(en(frase, i - 1)))
                    || p.startsWith("recib") && hay(frase, x -> empieza(x, CADA_CUANTO));
            int monto = gana ? montoDesde(frase, i) : -1;
            if (monto >= 0 && monto - i <= 6) {
                return true;
            }
        }
        return false;
    }

    /** «Espero S/ 4 000», «aspiro a 4500»: pide un monto, y no es para gastarlo en algo. */
    private boolean pideUnMonto(List<String> frase) {
        if (esDelNegocio || deOtro(frase)) {
            return false;
        }
        for (int i = 0; i < frase.size(); i++) {
            int monto = empieza(frase.get(i), PIDE) ? montoDesde(frase, i) : -1;
            if (monto >= 0 && monto - i <= 8 && !paraGastar(frase, monto)
                    || PIDO.contains(frase.get(i)) && cifraSuelta(frase, i)) {
                return true;
            }
        }
        return false;
    }

    /** «Pediría S/ 2 000 para avisos» es un gasto; «S/ 2 000 para empezar», lo que pide ganar. */
    private static boolean paraGastar(List<String> frase, int monto) {
        int para = donde(frase, monto, frase.size(), "para"::equals);
        return para >= 0 && donde(frase, para + 1, para + 4, PARA_TRABAJAR::contains) < 0;
    }

    /** «Quiero 4500»: la cifra cierra la frase, así que no cuenta otra cosa («4500 visitas»). */
    private static boolean cifraSuelta(List<String> frase, int desde) {
        int i = donde(frase, desde + 1, desde + 5, LoQuePideGanar::pareceUnaPaga);
        String despues = en(frase, i + 1);
        return i >= 0 && (despues.isEmpty() || Set.of(Frases.COMA, "y", "o", "a", "como", "para").contains(despues))
                && !paraGastar(frase, i);
    }

    /** «S/ 4 500 al mes, más movilidad»: una respuesta corta que es solo el dinero de cada mes. */
    private boolean soloUnMonto(List<String> frase) {
        int largo = frases.stream().mapToInt(List::size).sum();
        if (!loEscribioElla || esDelNegocio || largo > RESPUESTA_CORTA || deOtro(frase)) {
            return false;
        }
        int monto = montoDesde(frase, 0);
        // «Entre 3 500 y 4 000 soles», sin más, a una pregunta que no pide ningún número.
        boolean nadaMas = largo <= SOLO_LA_CIFRA && !lePidenUnNumero && hay(frase, LoQuePideGanar::pareceUnaPaga);
        return monto >= 0 && (cadaCuanto(frase, monto) >= 0 || hay(frase, LO_MINIMO::contains) || nadaMas)
                && !(cuentaOtraCosa && esCifra(frase.get(monto)));
    }

    /** «Por menos de 4500 no me muevo», «hoy me pagan 2800»: habla de sí misma y de una cifra de sueldo. */
    private boolean valoraSuTrabajo(List<String> frase) {
        int i = donde(frase, 0, frase.size(), LoQuePideGanar::pareceUnaPaga);
        return loEscribioElla && i >= 0 && !esDelNegocio && !cuentaOtraCosa && !deOtro(frase)
                && !esUnAnio(frase.get(i)) && Set.of("", Frases.COMA, "y", "o", "a", "no", "pero").contains(en(frase, i + 1))
                && hay(frase, p -> "me".equals(p) || SUYO.contains(p)) && hay(frase, p -> empieza(p, LO_VALORA));
    }

    private static boolean esUnAnio(String cifra) {
        int n = Integer.parseInt(cifra);
        return n >= 1980 && n <= 2035;
    }

    /** «Un básico de S/ 2 500 más comisiones por ventas». */
    private boolean esSuBasico(List<String> frase) {
        int i = donde(frase, 0, frase.size(), "basico"::equals);
        return i >= 0 && !deOtro(frase) && !hay(frase, p -> empieza(p, DE_LA_PLANILLA))
                && montoDesde(frase.subList(i, Math.min(frase.size(), i + 6)), 0) >= 0;
    }

    /** «¿Sueldo? 4 000 soles.»: lo dice en una frase y el monto en otra. */
    private boolean enDosFrases() {
        return !esDelNegocio && frases.stream().noneMatch(this::deOtro)
                && frases.stream().anyMatch(f -> hay(f, p -> empieza(p, PAGA) && !DE_MUCHOS.contains(p)))
                && frases.stream().anyMatch(f -> montoDesde(f, 0) >= 0 || f.size() == 1 && pareceUnaPaga(f.getFirst()));
    }

    /** «¿Cuál es tu expectativa?» — «Unos 4500»: la pregunta no nombra el dinero, pero la respuesta sí. */
    private static boolean contestaCuanto(String pregunta, String respuesta) {
        boolean loQueEspera = Frases.de(pregunta).stream().anyMatch(f -> !delNegocio(f)
                && donde(f, 0, f.size(), p -> empieza(p, LO_QUE_ESPERA)) >= 0 && hay(f, SUYO::contains));
        return loQueEspera && Frases.de(respuesta).stream().anyMatch(f -> !delNegocio(f)
                && hay(f, LoQuePideGanar::pareceUnaPaga));
    }

    // ================================================================== piezas

    private static boolean delNegocio(List<String> frase) {
        return hay(frase, p -> (empieza(p, DEL_NEGOCIO) || empieza(p, DE_LA_PLANILLA)) && !p.startsWith("vendedor"));
    }

    private static boolean deOtros(List<String> frase) {
        return hay(frase, p -> empieza(p, DE_OTROS));
    }

    /** Si se habla de lo que gana otro, y no de lo suyo. */
    private boolean deOtro(List<String> frase) {
        boolean deOtro = deOtros(frase) || loEscribioElla && hay(frase, p -> empieza(p, A_QUIEN_ELIGE));
        return deOtro && !hay(frase, SUYO::contains) && !hay(frase, "te"::equals);
    }

    private static boolean ganaOtraCosa(List<String> frase, int i) {
        return donde(frase, i + 1, i + 5, p -> empieza(p, NO_ES_DINERO)) >= 0;
    }

    /** Una cifra del tamaño de un sueldo del mes. */
    private static boolean pareceUnaPaga(String pieza) {
        return esCifra(pieza) && pieza.length() <= 5 && Integer.parseInt(pieza) >= DESDE_CUANTO;
    }

    /** Dónde está el primer dinero desde ahí: «S/ 4 000», «4 000 soles», «4500 al mes». -1 si no hay. */
    private static int montoDesde(List<String> frase, int desde) {
        for (int i = desde; i < frase.size(); i++) {
            String p = frase.get(i);
            String despues = en(frase, i + 1);
            boolean moneda = (Frases.SOLES.equals(p) || "$".equals(p)) && esCifra(despues);
            boolean cifra = (esCifra(p) || "mil".equals(p)) && MONEDAS.contains(despues)
                    || pareceUnaPaga(p) && (empieza(despues, CADA_CUANTO)
                    || AL.contains(despues) && "mes".equals(en(frase, i + 2)));
            if (moneda || cifra) {
                return i;
            }
        }
        return -1;
    }

    private static int cadaCuanto(List<String> frase, int desde) {
        for (int i = desde; i < Math.min(frase.size(), desde + 6); i++) {
            if (empieza(frase.get(i), CADA_CUANTO)
                    || AL.contains(frase.get(i)) && PERIODOS.contains(en(frase, i + 1))) {
                return i;
            }
        }
        return -1;
    }
}
