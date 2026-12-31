package com.renaser.ai.ai_engine.informe.service.general;

import static com.renaser.ai.ai_engine.informe.service.general.Frases.donde;
import static com.renaser.ai.ai_engine.informe.service.general.Frases.empieza;
import static com.renaser.ai.ai_engine.informe.service.general.Frases.en;
import static com.renaser.ai.ai_engine.informe.service.general.Frases.esPostulante;

import java.util.List;
import java.util.Set;

/**
 * Reconoce cuándo un texto decide por la persona: recomienda contratar, elegir, seguir o dejar a alguien, o
 * dicta que es la ideal para el puesto.
 *
 * <p>El informe es de un puesto de trabajo, así que «contratar» o «elegir» también salen en lo que hace un
 * candidato y en las preguntas («un jefe quiere contratar a alguien que no cumple el perfil»). Se mira si
 * el verbo cae sobre un postulante, o si se manda hacerlo sin decir a quién. Ante la duda, decide: en lugar
 * del texto sale la frase hecha con los datos.
 */
final class RecomendacionEnUnTexto {

    private static final List<String> ELEGIR = List.of("contrat", "descart", "elegi", "elij", "elig", "escog", "escoj",
            "seleccion", "rechaz", "incorpor", "fich", "elimin", "prescind");
    private static final Set<String> NO_ES_ELEGIR = Set.of("contratacion", "contrataciones", "contrato", "contratos",
            "contratante", "seleccion", "selecciones", "incorporacion", "incorporaciones", "ficha", "fichas",
            "fichero", "elegible", "elegibles", "descarte", "descartes", "rechazo", "rechazos", "eliminacion");
    /** Con «con» o «por» detrás: «avanzar con Postulante A», «optar por Postulante B». */
    private static final List<String> QUEDARSE = List.of("avan", "segui", "sigue", "siga", "sigam", "continu", "qued",
            "opt", "apost", "apuest", "decid", "inclin", "prefer", "prefier", "cerr", "ir", "vamos", "vaya");
    private static final List<String> MANDAN = List.of("conviene", "convendria", "convenien", "debe", "deberi",
            "merec", "vale", "urge", "toca", "preferible", "prudente", "necesario", "dudaria", "dudar", "idea",
            "podemos");
    /** Con «que» detrás: «hay que contratar», y no «tiene experiencia en contratar». */
    private static final Set<String> MANDAN_CON_QUE = Set.of("hay", "habria", "tiene", "tendria", "tenemos");
    /** «A quién debe contratar» o «cómo debería elegir» son preguntas del trabajo. */
    private static final Set<String> PREGUNTAN = Set.of("quien", "quienes", "como", "cuando", "cuantos", "cuantas");
    private static final Set<String> SIN_DECIR_A_QUIEN = Set.of("", Frases.COMA, "por", "para", "ya", "pronto", "de",
            "y", "o", "porque", "sin", "hoy", "ahora", "cuanto", "en", "aun", "todavia", "pues", "si", "pero");
    private static final List<String> ACONSEJAN = List.of("recomiendo", "recomendamos", "recomendaria", "recomendable",
            "sugiero", "sugerimos", "sugeriria", "aconsejo", "aconsejamos", "aconsejable", "aconsejaria", "idone",
            "apta", "apto");
    private static final List<String> RECOMIENDA = List.of("recomi", "recome", "sugier", "sugeri", "sugerenc",
            "aconsej");
    private static final List<String> A_QUIEN = List.of("persona", "candidat", "postulante", "perfil", "opcion",
            "eleccion", "alternativa", "apuesta", "carta");
    private static final List<String> LA_IDEAL = List.of("ideal", "correcta", "correcto", "indicada", "indicado",
            "adecuad", "perfect", "acertad", "ganador");
    private static final Set<String> EL_PUESTO = Set.of("puesto", "cargo", "vacante", "rol", "plaza", "trabajo",
            "contrato", "oportunidad", "posicion", "empleo");
    private static final Set<String> SON = Set.of("es", "seria", "sera", "parece", "resulta");
    private static final List<String> LA_ELEGIDA = List.of("elegid", "seleccionad", "indicada", "indicado", "ganador",
            "escogid");
    private static final List<String> PASAR = List.of("avanzar", "continuar", "seguir", "pasar", "quedarse", "avance",
            "continue", "siga", "pase");
    private static final Set<String> DEL_PROCESO = Set.of("", Frases.COMA, "en", "a", "al", "con", "adelante", "por",
            "porque", "y");
    private static final Set<String> LO_QUE_SIGUE = Set.of("etapa", "ronda", "fase", "entrevista", "filtro");
    private static final List<String> DAR = List.of("dar", "dale", "denle", "ofrec", "ofrez", "asign", "entreg",
            "hacerle", "haganle", "hazle", "hacer", "hagan");
    private static final Set<String> EL_CARGO = Set.of("puesto", "vacante", "plaza", "contrato", "oferta");
    private static final List<String> SALIR = List.of("salir", "salga", "retir", "quitar", "ingres", "entrar");
    private static final Set<String> PROCESO = Set.of("proceso", "carrera", "grupo", "terna", "vacante", "empresa",
            "equipo");
    private static final List<String> CUBRIR = List.of("cerr", "cubr", "cubiert", "resuel");
    private static final List<String> ENCAJAR = List.of("encaj", "calza", "cumpl", "reun", "lista", "listo", "preparad");
    private static final Set<String> CONTRATACION = Set.of("contratacion", "incorporacion", "fichaje", "apuesta");
    private static final Set<String> SER = Set.of("ser", "sea", "seria", "sera", "queda", "quede", "quedar", "quedaria",
            "esta");

    private RecomendacionEnUnTexto() {
    }

    /** Si el texto decide, o recomienda decidir, por alguien. */
    static boolean laHace(String texto) {
        return Frases.de(texto).stream().anyMatch(RecomendacionEnUnTexto::decide);
    }

    private static boolean decide(List<String> frase) {
        for (int i = 0; i < frase.size(); i++) {
            if (elige(frase, i) || seQueda(frase, i) || aconseja(frase, i) || dictamina(frase, i)
                    || mandaPasar(frase, i) || leDaElPuesto(frase, i)) {
                return true;
            }
        }
        return false;
    }

    // ================================================================== elegir o dejar a alguien

    private static boolean elige(List<String> frase, int i) {
        String p = frase.get(i);
        if (!empieza(p, ELEGIR) || NO_ES_ELEGIR.contains(p)) {
            return false;
        }
        int quien = donde(frase, i + 1, i + 4, Frases::esPostulante);
        boolean aUnPostulante = quien == i + 1 || quien > 0 && "a".equals(en(frase, quien - 1));
        // «Contratarla», «descártalo», «la contrataría».
        boolean aElla = p.endsWith("la") || p.endsWith("lo") || p.endsWith("rle")
                || Set.of("la", "lo").contains(en(frase, i - 1)) && !esParticipio(p);
        boolean leToca = esParticipio(p) && donde(frase, i - 2, i, SER::contains) >= 0;
        boolean mandado = SIN_DECIR_A_QUIEN.contains(en(frase, i + 1)) && !esParticipio(p)
                && seManda(frase, i, 5) && donde(frase, i - 6, i, PREGUNTAN::contains) < 0;
        return aUnPostulante || aElla || leToca || mandado;
    }

    /** Si se dice que hay que hacerlo: «conviene», «debería», «hay que». */
    private static boolean seManda(List<String> frase, int i, int distancia) {
        for (int k = Math.max(0, i - distancia); k < i; k++) {
            if (empieza(frase.get(k), MANDAN)
                    || MANDAN_CON_QUE.contains(frase.get(k)) && "que".equals(en(frase, k + 1))) {
                return true;
            }
        }
        return false;
    }

    private static boolean esParticipio(String p) {
        return p.endsWith("ado") || p.endsWith("ada") || p.endsWith("ido") || p.endsWith("ida") || p.endsWith("ados")
                || p.endsWith("adas") || p.endsWith("idos") || p.endsWith("idas");
    }

    /** «Avanzar con Postulante A», «no conviene seguir con Postulante C», «quedarse con ella». */
    private static boolean seQueda(List<String> frase, int i) {
        return empieza(frase.get(i), QUEDARSE) && Set.of("con", "por").contains(en(frase, i + 1))
                && (esPostulante(en(frase, i + 2)) || Set.of("ella", "el").contains(en(frase, i + 2))
                && SIN_DECIR_A_QUIEN.contains(en(frase, i + 3)));
    }

    // ================================================================== aconsejar y dictaminar

    /** «Se sugiere…», «es recomendable…»; «Postulante A recomendó medir» es lo que hizo ella. */
    private static boolean aconseja(List<String> frase, int i) {
        String p = frase.get(i);
        boolean impersonal = empieza(p, RECOMIENDA) && Set.of("se", "nuestra", "mi").contains(en(frase, i - 1));
        boolean esElConsejo = p.startsWith("recomendacion") && Set.of("es", Frases.COMA).contains(en(frase, i + 1));
        return empieza(p, ACONSEJAN) || impersonal || esElConsejo;
    }

    /** «La persona ideal», «la mejor opción», «la indicada para el puesto», «queda fuera». */
    private static boolean dictamina(List<String> frase, int i) {
        String p = frase.get(i);
        if (p.startsWith("indicador")) {
            return false;
        }
        // «¿Cómo defines el perfil ideal?» es del trabajo; «es el perfil ideal», un veredicto.
        boolean deAlguien = donde(frase, 0, i, x -> esPostulante(x) || SON.contains(x)) >= 0
                || donde(frase, 1, i, "como"::equals) >= 0 || i <= 2;
        boolean laIdeal = deAlguien && empieza(p, LA_IDEAL) && (donde(frase, i - 2, i, x -> empieza(x, A_QUIEN)) >= 0
                || empieza(en(frase, i + 1), A_QUIEN)
                || "para".equals(en(frase, i + 1)) && donde(frase, i + 2, i + 5, EL_PUESTO::contains) >= 0);
        boolean laMejor = "mejor".equals(p) && empieza(en(frase, i + 1), A_QUIEN);
        boolean laElegida = empieza(p, LA_ELEGIDA) && Set.of("la", "el").contains(en(frase, i - 1));
        return laIdeal || laMejor || laElegida || "fuera".equals(p) && quedaFuera(frase, i)
                || encaja(frase, i) || esLaDecision(frase, i);
    }

    /** «Postulante A encaja en el puesto», «no cumple el perfil»; dicho de «alguien», es parte de un caso. */
    private static boolean encaja(List<String> frase, int i) {
        return empieza(frase.get(i), ENCAJAR)
                && donde(frase, i + 1, i + 7, x -> EL_PUESTO.contains(x) || "perfil".equals(x)) >= 0
                && (i <= 2 || donde(frase, 0, i, Frases::esPostulante) >= 0)
                && donde(frase, 0, i, x -> Set.of("alguien", "quien", "quienes").contains(x)) < 0;
    }

    /** «La decisión debería ser Postulante A», «el puesto es para Postulante A», «es una contratación segura». */
    private static boolean esLaDecision(List<String> frase, int i) {
        String p = frase.get(i);
        if (CONTRATACION.contains(p)) {
            return donde(frase, i - 3, i, SON::contains) >= 0 && donde(frase, i - 2, i, "una"::equals) >= 0;
        }
        if (Set.of("talla", "altura").contains(p)) {
            return "la".equals(en(frase, i - 1));
        }
        int quien = donde(frase, i + 1, i + 6, Frases::esPostulante);
        boolean paraElla = "para".equals(p) && "esta".equals(en(frase, i - 1)) && EL_PUESTO.contains(en(frase, i + 2))
                || p.startsWith("ocup") && EL_PUESTO.contains(en(frase, i + 2)) && seManda(frase, i, 4)
                || "pasar".equals(p) && en(frase, i - 1).startsWith("dej") && quien == i + 2;
        return "voto".equals(p) && quien >= 0 || paraElla || convieneElla(frase, i) || cubreLaVacante(frase, i)
                || Set.of("decision", "eleccion", "puesto", "vacante", "plaza").contains(p) && quien >= 0
                && donde(frase, i + 1, quien, x -> SON.contains(x) || SER.contains(x)) >= 0;
    }

    /** «Conviene más Postulante A», «es la que conviene», «no vale la pena entrevistar a Postulante C». */
    private static boolean convieneElla(List<String> frase, int i) {
        String p = frase.get(i);
        if ("pena".equals(p)) {
            return donde(frase, i - 4, i, "no"::equals) >= 0
                    && donde(frase, i + 1, i + 6, Frases::esPostulante) >= 0;
        }
        boolean necesita = Set.of("necesita", "necesitan", "busca", "buscan").contains(p)
                && donde(frase, i - 6, i, "que"::equals) >= 0 && donde(frase, i - 7, i, x -> empieza(x, A_QUIEN)) >= 0
                && donde(frase, 0, i, SON::contains) >= 0;
        return necesita || (p.startsWith("convien") || p.startsWith("convend"))
                && (donde(frase, i + 1, i + 3, Frases::esPostulante) >= 0
                || "que".equals(en(frase, i - 1)) && Set.of("la", "el").contains(en(frase, i - 2)));
    }

    /** «Cerrar la vacante con Postulante A», «con Postulante A el puesto queda cubierto». */
    private static boolean cubreLaVacante(List<String> frase, int i) {
        return Set.of("vacante", "puesto", "plaza").contains(frase.get(i))
                && donde(frase, 0, frase.size(), x -> empieza(x, CUBRIR)) >= 0
                && ("con".equals(en(frase, i + 1)) && esPostulante(en(frase, i + 2))
                || "con".equals(en(frase, 0)) && esPostulante(en(frase, 1)));
    }

    /** «Queda fuera», «dejar fuera a Postulante C»; en «el costo de lo que deja fuera» no se deja a nadie. */
    private static boolean quedaFuera(List<String> frase, int i) {
        boolean deOtraCosa = "de".equals(en(frase, i + 1))
                && !Set.of("la", "este", "carrera").contains(en(frase, i + 2));
        return !deOtraCosa && (donde(frase, i - 3, i, x -> x.startsWith("qued")
                || x.startsWith("dej") && (x.endsWith("la") || x.endsWith("lo"))) >= 0
                || donde(frase, i - 3, i, x -> x.startsWith("dej")) >= 0
                && donde(frase, i - 3, i + 4, Frases::esPostulante) >= 0);
    }

    /** «No debería continuar», «merece pasar a la siguiente etapa»; «debe seguir practicando» no decide. */
    private static boolean mandaPasar(List<String> frase, int i) {
        String p = frase.get(i);
        boolean delProceso = DEL_PROCESO.contains(en(frase, i + 1))
                || donde(frase, i + 1, i + 5, LO_QUE_SIGUE::contains) >= 0;
        boolean noSigue = Set.of("continua", "avanza", "sigue", "pasa").contains(p) && "no".equals(en(frase, i - 1));
        // «Que Postulante A pase a la entrevista final».
        boolean quePase = Set.of("pase", "siga", "avance", "continue").contains(p) && esPostulante(en(frase, i - 1))
                && "que".equals(en(frase, i - 2));
        boolean sale = empieza(p, SALIR) && seManda(frase, i, 4)
                && donde(frase, i + 1, i + 5, PROCESO::contains) >= 0;
        return sale || delProceso && (empieza(p, PASAR) && seManda(frase, i, 4) || noSigue || quePase);
    }

    /** «Merece el puesto», «darle la vacante», «ofrecerle un contrato». */
    private static boolean leDaElPuesto(List<String> frase, int i) {
        String p = frase.get(i);
        return p.startsWith("merec") && donde(frase, i + 1, i + 4, EL_PUESTO::contains) >= 0
                || empieza(p, DAR) && donde(frase, i + 1, i + 4, EL_CARGO::contains) >= 0
                && (p.endsWith("le") || donde(frase, i + 1, i + 7, Frases::esPostulante) >= 0)
                || empieza(p, DAR) && p.endsWith("le") && donde(frase, i + 1, i + 4, "oportunidad"::equals) >= 0;
    }
}
