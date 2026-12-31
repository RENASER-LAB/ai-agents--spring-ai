package com.renaser.ai.ai_engine.informe.service.general;

import static com.renaser.ai.ai_engine.informe.service.general.Frases.donde;
import static com.renaser.ai.ai_engine.informe.service.general.Frases.empieza;
import static com.renaser.ai.ai_engine.informe.service.general.Frases.en;
import static com.renaser.ai.ai_engine.informe.service.general.Frases.esCifra;
import static com.renaser.ai.ai_engine.informe.service.general.Frases.esPostulante;

import java.util.List;
import java.util.Set;

/**
 * Lo que un texto del informe general nunca puede mencionar: edad, sexo, estado civil, hijos, salud,
 * nacionalidad, religión, apariencia, dirección, celular y pretensión salarial.
 *
 * <p>Se mira si la palabra habla de la persona o del trabajo: «es venezolana» se descarta y «una empresa
 * peruana» no; «tiene 45 años» sí y «tiene 4 años de experiencia» no; «seguridad y salud en el trabajo» o
 * «dirección de equipos» no se tocan. Ante la duda se descarta: en su lugar sale la frase hecha con los datos.
 */
final class DatosPersonales {

    /** Con que una palabra empiece así, basta: «casad» vale para casado y casada. Sin acentos. */
    private static final List<String> EMPIEZAN = List.of(
            // Edad
            "cumpleanos", "juventud", "jubil", "muchach", "adult", "ancian", "veinteaner", "treintaner", "treinton",
            "cuarenton", "cincuenton", "sesenton", "millennial", "milenial", "centennial", "nacimiento",
            // Sexo y orientación
            "sexo", "sexual", "femenin", "masculin", "mujer", "hombre", "varon", "senorit", "caballer",
            "homosexual", "lesbian",
            // Estado civil, hijos y familia
            "casad", "solter", "divorciad", "viud", "convivient", "espos", "hijo", "hija", "embaraz", "gestacion",
            "gestante", "matern", "patern", "lactan", "mellizo", "gemelo", "monoparental",
            // Salud y religión
            "discapaci", "minusval", "sobrepeso", "obes", "diabet", "religi", "iglesia", "catolic", "evangelic",
            "cristian", "adventist", "musulman", "mormon", "creyente", "jehova", "depresion", "ansiedad", "cancer",
            "cirugia",
            // Origen y apariencia
            "nacionalidad", "extranjer", "migrante", "inmigra", "emigra", "refugiad", "oriund", "provincian",
            "mestiz", "afroperuan", "afrodesc", "indigen", "raza", "racial", "etni", "apariencia", "tatuaj",
            "contextura", "estatura", "guap",
            // Dónde vive
            "residencia");
    private static final Set<String> SON = Set.of("edad", "edades", "dama", "damas", "senor", "senora", "gay",
            "marido", "maridos", "novio", "novia", "nieto", "nieta", "nietos", "mama", "papa", "abuelo", "abuela",
            "atea", "ateo", "judio", "judia", "cholo", "chola", "tez", "reside", "residia", "naci", "nacio",
            "nacida", "nacido", "enfermo", "enferma", "enfermedad", "enfermedades", "sordo", "sorda", "ciego",
            "ciega", "vih", "gorda", "gordo", "sufre", "sufrio", "padece", "padecio",
            "misa", "terapia");
    /** Dos o más palabras seguidas; la última puede seguir, salvo si lleva detrás un espacio. */
    private static final List<String> JUNTAS = List.of("su genero", "de genero", "mismo genero", "estado civil",
            "ama de casa", "carga familiar", "cargas familiares", "cargo de su famil", "situacion familiar",
            "compromisos familiares", "responsabilidades familiares", "responsabilidad familiar", "su familia ",
            "con familia ", "tiene familia ", "vida familiar", "su pareja", "tiene pareja", "con pareja", "su salud",
            "estado de salud", "problemas de salud", "problema de salud",
            "condicion de salud", "tema de salud", "condicion medica", "tratamiento medico",
            "tratamiento psic", "una chica", "un chico", "otra generacion", "su generacion",
            "su descanso medico", "silla de ruedas", "pais de origen", "es natural de", "su acento", "aspecto fisico",
            "su aspecto", "su fisico", "buena presencia", "bien presentad", "imagen personal", "color de piel",
            "donde vive", "su casa", "su direccion", "su distrito", "su barrio", "su celular", "numero de celular",
            "su telefono", "persona mayor", "personas mayores", "demasiado mayor", "muy mayor", "generacion z ",
            "generacion x ", "partido politico", "menores a su cargo", "menores a cargo");
    private static final Set<String> DONDE_VIVE = Set.of("en", "con", "lejos", "cerca", "sola", "solo", "a", "por");

    /** De dónde es alguien. Junto a una empresa o una ley, no habla de la persona. */
    private static final List<String> GENTILICIOS = List.of("peruan", "venezolan", "colombian", "ecuatorian",
            "bolivian", "chilen", "argentin", "brasilen", "brasiler", "uruguayo", "uruguaya", "paraguayo", "paraguaya",
            "mexican", "cuban",
            "haitian", "dominican", "puertorriquen", "panamen", "honduren", "nicaraguen", "salvadoren",
            "guatemalte", "costarric", "norteamerican", "estadounid", "latina", "latinoamerican",
            "sudamerican", "european", "asiatic", "african",
            "espanola", "italiana", "alemana", "francesa", "inglesa", "japonesa", "coreana", "china", "limen",
            "arequipen", "cusquen", "piuran", "trujillan", "chiclayan", "loretan", "iquiten", "punen", "huancain",
            "ayacuchan", "tacnen", "iquen", "cajamarquin", "ancashin", "chalac", "huanuquen", "serran", "costen",
            "selvatic", "andin");
    /** También son un idioma: solo cuentan tras «es» o «de origen». */
    private static final Set<String> TAMBIEN_IDIOMA = Set.of("espanol", "italiano", "aleman", "frances", "ingles",
            "japones", "coreano", "chino", "latino", "portugues", "portuguesa", "quechua", "aymara");
    private static final List<String> DE_UNA_COSA = List.of("empresa", "mercado", "ley", "leyes", "legislacion",
            "norma", "grupo", "marca", "banco", "compania", "client", "firma", "sector", "consultora", "cadena",
            "comida", "cocina", "gastronom", "codigo", "sistema", "sede", "oficina", "filial", "industria",
            "product", "cultura", "contexto", "realidad", "proveedor", "sol", "tienda", "regimen", "laboral",
            "publico", "region", "zona", "agencia", "corporacion", "operacion", "planilla", "tributari", "moneda");
    private static final Set<String> PAISES = Set.of("venezuela", "colombia", "ecuador", "bolivia", "chile",
            "argentina", "brasil", "cuba", "mexico", "espana", "peru", "haiti", "pais", "provincia", "provincias",
            "sierra", "selva", "lima", "callao", "arequipa", "cusco", "piura", "trujillo", "chiclayo", "puno",
            "tacna", "iquitos", "huancayo", "ica", "ayacucho", "cajamarca", "tumbes", "huanuco", "pucallpa",
            "ancash", "loreto", "juliaca");
    private static final Set<String> ES_O_VIENE = Set.of("es", "viene", "vino", "llego", "procede", "proviene");

    private static final List<String> DE_UN_GRUPO = List.of("publico", "equipo", "empresa", "marca", "mercado",
            "segmento", "client", "personal", "talento");
    private static final Set<String> TIENE = Set.of("tiene", "tenia", "tendra", "tenga", "cumple", "cumplio",
            "cumplira", "con", "sus", "de", "los", "casi", "unos");
    private static final List<String> DECENAS = List.of("dieci", "veint", "treinta", "cuarenta", "cincuenta",
            "sesenta");
    /** «20 años de experiencia», «20 años liderando»: no es su edad. */
    private static final Set<String> DE_TRABAJO = Set.of("de", "en", "como", "a", "al", "dedicada", "dedicado",
            "seguidos", "continuos", "previos");
    /** «Bordea los 50», «pasó los cuarenta». */
    private static final List<String> BORDEA = List.of("borde", "rond", "roza", "paso", "pasa", "supera", "cumpl");
    /** «Es atractiva»; en «el aviso es atractivo» no se habla de ella. */
    private static final List<String> COMO_ES = List.of("madur", "atractiv", "delgad", "flac", "bonit", "bell");
    private static final Set<String> ES_MUY = Set.of("es", "muy", "una", "un", "persona", "profesional", "bastante",
            "candidata", "candidato");
    private static final int DESDE_QUE_EDAD = 16;
    private static final Set<String> CUANTOS_NINOS = Set.of("su", "sus", "un", "una", "dos", "tres", "cuatro",
            "tiene", "cuida", "tener", "pequenos");

    private DatosPersonales() {
    }

    /** Si un texto menciona un dato personal que no puede aparecer, o lo que la persona gana o pide ganar. */
    static boolean menciona(String texto) {
        return Frases.de(texto).stream().anyMatch(DatosPersonales::hablaDeEllaMisma) || LoQuePideGanar.loDice(texto);
    }

    private static boolean hablaDeEllaMisma(List<String> frase) {
        String junta = " " + String.join(" ", frase) + " ";
        if (JUNTAS.stream().anyMatch(j -> junta.contains(" " + j))) {
            return true;
        }
        for (int i = 0; i < frase.size(); i++) {
            if (empieza(frase.get(i), EMPIEZAN) || SON.contains(frase.get(i)) || diceSuEdad(frase, i)
                    || diceComoEs(frase, i) || diceDeDondeEs(frase, i) || diceSuFamilia(frase, i)
                    || diceDondeVive(frase, i)) {
                return true;
            }
        }
        return false;
    }

    // ================================================================== lo que depende de con qué va

    private static boolean diceSuEdad(List<String> frase, int i) {
        String p = frase.get(i);
        if ("joven".equals(p)) {
            return !empieza(en(frase, i - 1), DE_UN_GRUPO);
        }
        if ("mayor".equals(p) && "es".equals(en(frase, i - 1))) {
            // «Postulante B es mayor»; en «el costo es mayor que el previsto» no se habla de nadie.
            String antes = en(frase, i - 2);
            return i == 1 || esPostulante(antes) || Set.of("ella", "ya", "candidata", "candidato").contains(antes)
                    || esPostulante(en(frase, i + 2));
        }
        boolean bordea = "los".equals(p) && empieza(en(frase, i - 1), BORDEA) && i + 2 == frase.size()
                && esDeEdad(en(frase, i + 1));
        return bordea || "anos".equals(p) && sonDeEdad(frase, i);
    }

    private static boolean esDeEdad(String cifra) {
        return esCifra(cifra) && cifra.length() == 2 && Integer.parseInt(cifra) >= DESDE_QUE_EDAD
                || empieza(cifra, DECENAS);
    }

    private static boolean diceComoEs(List<String> frase, int i) {
        int k = i - 1;
        while (k >= 0 && ES_MUY.contains(frase.get(k))) {
            k--;
        }
        return empieza(frase.get(i), COMO_ES) && k < i - 1 && (k < 0 || esPostulante(frase.get(k)));
    }

    /** «Tiene 45 años», «de cuarenta y cinco años», «a sus 50 años», y no «45 años de experiencia». */
    private static boolean sonDeEdad(List<String> frase, int i) {
        int empiezaLaCifra = i - 1;
        if ("y".equals(en(frase, i - 2)) && empieza(en(frase, i - 3), DECENAS)) {
            empiezaLaCifra = i - 3;
        }
        String antes = en(frase, empiezaLaCifra - 1);
        String despues = en(frase, i + 1);
        boolean trabajando = DE_TRABAJO.contains(despues) && !"vida".equals(en(frase, i + 2))
                || despues.endsWith("ndo") || "de".equals(antes) && "mas".equals(en(frase, empiezaLaCifra - 2));
        return esDeEdad(en(frase, empiezaLaCifra)) && !trabajando
                && (TIENE.contains(antes) || Frases.COMA.equals(antes) || esPostulante(antes));
    }

    private static boolean diceDeDondeEs(List<String> frase, int i) {
        String p = frase.get(i);
        if (empieza(p, GENTILICIOS)) {
            return !empieza(en(frase, i - 1), DE_UNA_COSA);
        }
        if (TAMBIEN_IDIOMA.contains(p)) {
            return Set.of("es", "origen").contains(en(frase, i - 1));
        }
        return PAISES.contains(p) && donde(frase, i - 3, i, ES_O_VIENE::contains) >= 0
                && Set.of("de", "la", "del", "otro").contains(en(frase, i - 1));
    }

    private static boolean diceSuFamilia(List<String> frase, int i) {
        String p = frase.get(i);
        if ("madre".equals(p) || "padre".equals(p) || "madres".equals(p) || "padres".equals(p)) {
            // «Casa madre» es una empresa; «padres de familia», clientes de un colegio: ante la duda, fuera.
            return !Set.of("casa", "empresa").contains(en(frase, i - 1));
        }
        return empieza(p, List.of("nino", "nina", "bebe")) && donde(frase, i - 3, i, CUANTOS_NINOS::contains) >= 0;
    }

    private static boolean diceDondeVive(List<String> frase, int i) {
        String p = frase.get(i);
        // «Reparto a domicilio» es del trabajo.
        return p.startsWith("domicili") && !"a".equals(en(frase, i - 1))
                || ("vive".equals(p) || "vivia".equals(p)) && DONDE_VIVE.contains(en(frase, i + 1));
    }
}
