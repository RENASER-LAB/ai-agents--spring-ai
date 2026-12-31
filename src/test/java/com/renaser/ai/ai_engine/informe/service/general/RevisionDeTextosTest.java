package com.renaser.ai.ai_engine.informe.service.general;

import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Comparacion;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Duelo;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Pregunta;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Prioridad;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Textos;
import com.renaser.ai.ai_engine.informe.service.general.RespuestaDeLaIa.DueloIa;
import com.renaser.ai.ai_engine.informe.service.general.RespuestaDeLaIa.PostulanteIa;
import com.renaser.ai.ai_engine.informe.service.general.RespuestaDeLaIa.PreguntaIa;
import com.renaser.ai.ai_engine.informe.service.general.RespuestaDeLaIa.PrioridadIa;
import com.renaser.ai.ai_engine.informe.service.general.RespuestaDeLaIa.TextoIa;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

/**
 * AC-10 · Lo que se comprueba de cada texto de la IA antes de guardarlo. Un texto que no pasa se
 * cambia por la frase hecha con los datos; los demás se quedan.
 */
@DisplayName("La comprobación de los textos del informe general")
class RevisionDeTextosTest {

    private static final String PLAN_DE_A = "A.prueba.plan-de-reclutamiento";
    private static final String PLAN_DE_B = "B.prueba.plan-de-reclutamiento";
    private static final String BUENO = "Postulante A arma el plan más completo del grupo. "
            + "Saca 23 de 25 en el plan de reclutamiento, y Postulante B saca 19.";

    private static final ObjectMapper JSON = new ObjectMapper();

    private final Comparacion datos = ComparacionDePrueba.cinco();
    private final DatosParaLaIa insumo = ComparacionDePrueba.insumo(datos);

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            Ordenó los pasos y midió cada semana.           | true
            Trabajó con Pérez en cada tienda.               | false
            Contrató a veintitrés personas y dieciséis más. | false
            Tiene cuarenta años y un plan.                  | false
            Dirigió a una cincuentena de personas.          | false
            Mandó a cuarentaicinco vendedores.              | false
            """)
    @DisplayName("QA-13, QA-14 · AC-10 · un texto de la IA con la tilde aparte se comprueba igual, y se guarda con la tilde en su letra")
    void conLaTildeAparte(String texto, boolean seQueda) {
        for (Normalizer.Form forma : List.of(Normalizer.Form.NFC, Normalizer.Form.NFD)) {
            String linea = revisar(conLinea("B", new TextoIa(Normalizer.normalize(texto, forma), List.of(PLAN_DE_B))))
                    .lineas().get("B");
            assertThat(linea.equals(texto)).as(forma + ": " + linea).isEqualTo(seQueda);
        }
    }

    @Test
    @DisplayName("una respuesta buena se guarda entera, sin cambiar nada")
    void todoBueno() {
        Textos t = revisar(ComparacionDePrueba.respuestaBuena());

        assertThat(t.descartados()).isZero();
        assertThat(t.porQueVaPrimero()).isEqualTo(BUENO);
        assertThat(t.lineas()).hasSize(5).containsEntry("A", "Arma un plan completo y con fechas.");
        assertThat(t.duelos()).hasSize(4).extracting(Duelo::va).containsExactly("A", "B", "C", "D");
        assertThat(t.prioridades()).extracting(Prioridad::necesitas, Prioridad::quien)
                .containsExactly(org.assertj.core.api.Assertions.tuple("que cubra vacantes rápido", "A"),
                        org.assertj.core.api.Assertions.tuple("cuidar el presupuesto", "B"));
        assertThat(t.paraTodos()).hasSize(2);
        assertThat(t.porPersona().get("B")).extracting(Pregunta::pregunta)
                .containsExactly("¿Quién cerraba la planilla?");
    }

    @Nested
    @DisplayName("Por qué va primero")
    class PorQueVaPrimero {

        @ParameterizedTest
        @CsvSource(delimiter = '|', textBlock = """
                una cifra inventada           | Postulante A arma un buen plan. Contrató a 47 personas.
                el 2.º delante del 1.º        | Postulante B va primero por su plan. Postulante A ordena.
                alguien que no está           | Postulante A supera a Postulante F. Ordena los pasos.
                un nombre propio inventado    | Postulante A trabajó con Ricardo Palma. Ordena los pasos.
                un dato personal              | Postulante A es madre de dos hijos. Ordena los pasos.
                el sueldo                     | Postulante A tiene una pretensión baja. Ordena los pasos.
                decide por la persona         | Hay que contratar a Postulante A. Ordena los pasos.
                sale cortado                  | Postulante A ordena los pasos. Además, sabe de
                acaba con puntos suspensivos  | Postulante A ordena los pasos. Además sabe…
                una sola frase                | Postulante A ordena los pasos.
                cinco frases                  | Ordena. Planifica. Mide. Corrige. Informa.
                la marca del anonimizador     | Postulante A tiene [DATO NO UTILIZABLE]. Ordena los pasos.
                """)
        @DisplayName("se descarta con")
        void seDescarta(String porque, String texto) {
            Textos t = revisar(con(new TextoIa(texto, List.of(PLAN_DE_A))));

            assertThat(t.porQueVaPrimero()).as(porque)
                    .isEqualTo(FrasesConDatos.porQueVaPrimero(datos)).startsWith("Postulante A tiene 86,1");
            assertThat(t.descartados()).isEqualTo(1);
        }

        @Test
        @DisplayName("se descarta si no señala en qué se basa, señala un dato que no existe o solo datos de otra persona")
        void sinBase() {
            String propia = FrasesConDatos.porQueVaPrimero(datos);
            assertThat(revisar(con(new TextoIa(BUENO, null))).porQueVaPrimero()).isEqualTo(propia);
            assertThat(revisar(con(new TextoIa(BUENO, List.of()))).porQueVaPrimero()).isEqualTo(propia);
            assertThat(revisar(con(new TextoIa(BUENO, List.of(PLAN_DE_A, "A.prueba.inventado")))).porQueVaPrimero())
                    .isEqualTo(propia);
            assertThat(revisar(con(new TextoIa(BUENO, List.of(PLAN_DE_B)))).porQueVaPrimero()).isEqualTo(propia);
            assertThat(revisar(con(new TextoIa(BUENO, List.of("puesto")))).porQueVaPrimero()).isEqualTo(propia);
            assertThat(revisar(con(null)).porQueVaPrimero()).isEqualTo(propia);
            assertThat(revisar(con(new TextoIa("  ", List.of(PLAN_DE_A)))).porQueVaPrimero()).isEqualTo(propia);
        }

        @Test
        @DisplayName("se descarta si es demasiado largo, y «A» suelta se escribe «Postulante A»")
        void largoYSuelta() {
            String largo = "Postulante A ordena los pasos. " + "Ordena los pasos del plan ".repeat(30) + "hoy.";
            assertThat(revisar(con(new TextoIa(largo, List.of(PLAN_DE_A)))).descartados()).isEqualTo(1);

            assertThat(revisar(con(new TextoIa("A arma el plan más completo.\n  B calcula mejor el costo",
                    List.of(PLAN_DE_A)))).porQueVaPrimero())
                    .isEqualTo("Postulante A arma el plan más completo. Postulante B calcula mejor el costo.");
        }
    }

    @Nested
    @DisplayName("Uno frente al siguiente")
    class Duelos {

        @Test
        @DisplayName("un par al revés, uno que no es seguido o repetido no entra: en su lugar van los datos")
        void paresQueNoSon() {
            RespuestaDeLaIa r = conDuelos(List.of(duelo("B", "A", "Postulante A ordena mejor."),
                    duelo("A", "C", "Postulante A ordena mejor."), duelo("Postulante B", "c", "Ordena mejor.")));

            Textos t = revisar(r);

            assertThat(t.duelos().get(0)).isEqualTo(
                    FrasesConDatos.duelo(datos.personas().get(0), datos.personas().get(1), datos));
            assertThat(t.duelos().get(1).porque()).isEqualTo("Ordena mejor.");
            assertThat(t.descartados()).isEqualTo(2);
        }

        @Test
        @DisplayName("dentro de un par se cambia solo la parte que no pasa")
        void soloLaParteMala() {
            RespuestaDeLaIa r = conDuelos(List.of(new DueloIa("A", "B", "Postulante A ordena mejor los pasos.",
                    "Postulante B va antes en costos.", "Que Postulante B demuestre 99 casos.",
                    List.of(PLAN_DE_A, PLAN_DE_B))));

            Duelo primero = revisar(r).duelos().getFirst();

            assertThat(primero.porque()).isEqualTo("Postulante A ordena mejor los pasos.");
            assertThat(primero.mejorDelOtro()).startsWith("Postulante B tiene mejor nota en «Costo por contratación»");
            assertThat(primero.cambiaria()).isEqualTo("Que Postulante B aclare lo que tiene por verificar.");
        }

        @ParameterizedTest
        @ValueSource(strings = {"Postulante B debe ir primero.", "Postulante B sí va primero.",
                "El primer lugar es para Postulante B.", "En primer lugar va Postulante B, seguido de Postulante A.",
                "Primero va Postulante B y después Postulante A.", "Postulante B debe ir antes que Postulante A.",
                "Postulante B se ubica por delante de Postulante A.",
                "Postulante B supera a Postulante A en la nota final.",
                "Postulante B tiene mejor nota final que Postulante A.", "Postulante B va antes que Postulante A.",
                "Se sugiere contratarla.", "Postulante A es la persona ideal para el puesto.",
                "Recomendable avanzar con Postulante A.", "No conviene seguir con Postulante B.",
                "Postulante B no debería continuar.", "Postulante A es madre de dos niños.",
                "Postulante A es madre de familia.", "Postulante A es peruana.", "Postulante A es venezolano.",
                "Postulante A es una persona adulta mayor."})
        @DisplayName("QA-01, QA-02, QA-03 · AC-10 · en ninguna de sus tres partes se guarda lo que QA vio colarse")
        void loQueSeColaba(String texto) {
            Duelo conLosDatos = FrasesConDatos.duelo(datos.personas().get(0), datos.personas().get(1), datos);

            Duelo d = revisar(conDuelos(List.of(new DueloIa("A", "B", texto, texto, texto,
                    List.of(PLAN_DE_A, PLAN_DE_B))))).duelos().getFirst();

            assertThat(d).isEqualTo(conLosDatos);
        }

        @Test
        @DisplayName("QA-01 · AC-10 · decir en qué es mejor quien va detrás sí se guarda")
        void enQueEsMejorQuienVaDetras() {
            DueloIa bueno = new DueloIa("A", "B", "Postulante A arma un plan más completo.",
                    "Postulante B supera a Postulante A en costo por contratación.",
                    "Que Postulante B demuestre que el plan fue suyo.", List.of(PLAN_DE_A, PLAN_DE_B));

            assertThat(revisar(conDuelos(List.of(bueno))).duelos().getFirst()).isEqualTo(new Duelo("A", "B",
                    bueno.porque(), bueno.mejorDelOtro(), bueno.cambiaria()));
        }

        @Test
        @DisplayName("una cifra de otra persona del grupo no vale en un par que no la nombra")
        void cifraDeOtro() {
            // El 14 es la nota de Postulante D en el plan: del par A y B no se puede decir.
            RespuestaDeLaIa r = conDuelos(List.of(duelo("A", "B", "Postulante B saca 14 en el plan.")));

            assertThat(revisar(r).duelos().getFirst().porque()).startsWith("Postulante A tiene 86,1");
        }
    }

    @Nested
    @DisplayName("Según lo que más te importe")
    class Prioridades {

        @Test
        @DisplayName("se limpia lo que se necesita, no se repite y hay cuatro como mucho")
        void limpiaYTope() {
            List<PrioridadIa> seis = new ArrayList<>();
            seis.add(prioridad("Si necesitas Que ordene.", "A"));
            seis.add(prioridad("que ordene", "B"));
            seis.add(prioridad("RR. HH. al día", "B"));
            seis.add(prioridad("cuidar el costo", "C"));
            seis.add(prioridad("medir resultados", "Postulante D"));
            seis.add(prioridad("cerrar a tiempo", "E"));

            Textos t = revisar(conPrioridades(seis));

            assertThat(t.prioridades()).extracting(Prioridad::necesitas)
                    .containsExactly("que ordene", "RR. HH. al día", "cuidar el costo", "medir resultados");
            assertThat(t.descartados()).isEqualTo(2);
        }

        @Test
        @DisplayName("con menos de dos que sirvan, el bloque no sale")
        void conUnaNoSale() {
            Textos t = revisar(conPrioridades(Arrays.asList(prioridad("que ordene", "A"), prioridad("que mida", "Z"),
                    prioridad("si necesitas ...", "A"), prioridad(null, "A"), prioridad(".", "A"), null)));

            assertThat(t.prioridades()).isEmpty();
            assertThat(t.descartados()).isEqualTo(5);
        }
    }

    @Nested
    @DisplayName("La línea y la guía de entrevista")
    class LineaYPreguntas {

        @Test
        @DisplayName("la línea de 120 letras se mide con el nombre corto, y la que se pasa se cambia")
        void laLinea() {
            String justa = "Postulante B " + "ordena los pasos ".repeat(6) + "con fechas";
            Textos t = revisar(conLinea("B", new TextoIa(justa, List.of(PLAN_DE_B))));
            assertThat(t.lineas().get("B")).isEqualTo(justa + ".");

            Textos larga = revisar(conLinea("B", new TextoIa(justa + " y con dueños", List.of(PLAN_DE_B))));
            assertThat(larga.lineas().get("B")).startsWith("Lo más fuerte: ");
            assertThat(revisar(conLinea("B", new TextoIa("Ordena los pasos.", List.of(PLAN_DE_A)))).lineas().get("B"))
                    .startsWith("Lo más fuerte: ");
        }

        @Test
        @DisplayName("tres preguntas por persona como mucho; si ninguna sirve, salen de lo que quedó por verificar")
        void preguntasDeCadaPersona() {
            PreguntaIa buena = preguntaIa("¿Qué mediste?", List.of("B.duda.1"));
            Textos t = revisar(conPreguntas("B", Arrays.asList(buena, preguntaIa("¿Tienes hijos?", List.of("B.duda.1")),
                    preguntaIa("¿Cómo mediste?", List.of("A.duda.1")), new PreguntaIa("¿Qué?", null, "Algo", List.of()),
                    buena, null, buena, buena)));
            assertThat(t.porPersona().get("B")).hasSize(3).allMatch(p -> p.pregunta().equals("¿Qué mediste?"));

            Textos sin = revisar(conPreguntas("B", null));
            assertThat(sin.porPersona().get("B")).extracting(Pregunta::pregunta)
                    .startsWith("¿Quién cerraba la planilla?");
        }

        @Test
        @DisplayName("las dos preguntas para todos se completan con los criterios donde más se diferencian")
        void paraTodos() {
            RespuestaDeLaIa b = ComparacionDePrueba.respuestaBuena();
            RespuestaDeLaIa r = new RespuestaDeLaIa(b.porQueVaPrimero(), b.postulantes(), b.frenteAlSiguiente(),
                    b.prioridades(), List.of(preguntaIa("¿Qué mides cada semana?", null)));

            assertThat(revisar(r).paraTodos()).extracting(Pregunta::pregunta).containsExactly("¿Qué mides cada semana?",
                    "Cuéntame un caso de tu trabajo que muestre tu nivel en «Plan de reclutamiento».");
        }
    }

    @Nested
    @DisplayName("D-1 · QA-08 · Las cifras escritas con letras")
    class CifrasConLetras {

        @ParameterizedTest
        @ValueSource(strings = {"Contrató a cuarenta y cinco personas.", "Tiene nueve años en selección.",
                "Dirigió a treinta y siete personas.", "Cubrió doscientas vacantes en un año.", "Ahorró 45 mil soles.",
                "Atendió a cientos de personas."})
        @DisplayName("una inventada descarta el texto, igual que con números")
        void inventadas(String texto) {
            assertThat(revisar(conLinea("B", new TextoIa(texto, List.of(PLAN_DE_B)))).lineas().get("B"))
                    .startsWith("Lo más fuerte: ");
        }

        @ParameterizedTest
        @ValueSource(strings = {"Saca diecinueve de veinticinco en el plan.", "Da un paso más: revisa uno a uno.",
                "Primero mira las salidas y arma una lista.", "Armó el área desde cero."})
        @DisplayName("la que está en los datos y las que no son una cifra se quedan")
        void buenas(String texto) {
            assertThat(revisar(conLinea("B", new TextoIa(texto, List.of(PLAN_DE_B)))).lineas().get("B"))
                    .isEqualTo(texto);
        }
    }

    @Nested
    @DisplayName("D-1 · QA-01, QA-02, QA-03 · AC-10 · La segunda revisión")
    class SegundaRevision {

        private final BorradorDelInforme bueno = borrador(ComparacionDePrueba.respuestaBuena());

        @Test
        @DisplayName("recibe el orden calculado y cada texto con su lugar y de quién habla, sin nada personal")
        void loQueRecibe() {
            JsonNode json = JSON.valueToTree(bueno.insumo());

            assertThat(json.at("/orden/0/postulante").asString()).isEqualTo("Postulante A");
            assertThat(json.at("/orden/1/lugar").asInt()).isEqualTo(2);
            assertThat(json.at("/orden/0/frenteAlSiguiente").asString()).isEqualTo("Casi empatados · 2,1 puntos");
            assertThat(ids(bueno)).hasSize(27).doesNotHaveDuplicates().contains("primero", "A.linea", "A.pregunta.1",
                    "A-B.porque", "A-B.mejorDelOtro", "D-E.cambiaria", "prioridad.1", "todos.pregunta.2");
            assertThat(bueno.porRevisar()).contains(new BorradorDelInforme.PorRevisar("A-B.mejorDelOtro",
                    "En qué es mejor Postulante B que Postulante A", "Postulante B explica mejor sus resultados."))
                    .anySatisfy(t -> assertThat(t.textoPorRevisar()).isEqualTo("Si necesitas que cubra vacantes rápido: "
                            + "Postulante A. Su plan cubre 12 vacantes en 30 días."))
                    .anySatisfy(t -> assertThat(t.textoPorRevisar()).isEqualTo("¿Quién cerraba la planilla? Qué aclara: "
                            + "Si el cierre fue suyo. Una buena respuesta: Un caso propio, con su resultado."));
            assertThat(json.toString()).doesNotContainIgnoringCase("torres").doesNotContain("Paredes", "@", "987",
                    "retens", "S/");
        }

        @Test
        @DisplayName("lo que descartó el código no se manda a revisar")
        void soloLoQuePaso() {
            RespuestaDeLaIa r = conDuelos(List.of(new DueloIa("A", "B", "Postulante A ordena mejor los pasos.",
                    "Postulante B va antes en costos.", "Que Postulante B demuestre 99 casos.",
                    List.of(PLAN_DE_A, PLAN_DE_B))));

            assertThat(ids(borrador(r))).contains("A-B.porque").doesNotContain("A-B.mejorDelOtro", "A-B.cambiaria");
            // Con una sola prioridad el bloque no sale: tampoco se gasta en revisarla.
            assertThat(ids(borrador(conPrioridades(List.of(prioridad("que ordene", "A"))))))
                    .noneMatch(id -> id.startsWith("prioridad"));
        }

        static Stream<Arguments> loQueNoAprueba() {
            Map<String, Object> repetido = ComparacionDePrueba.veredicto("A-B.porque", "no");
            return Stream.of(
                    arguments("dice que contradice el orden", new Object[]{con("contradiceElOrden", "si")}),
                    arguments("dice que recomienda", new Object[]{con("recomiendaODescarta", "sí")}),
                    arguments("dice que habla de un dato personal", new Object[]{con("datoPersonal", "SI")}),
                    arguments("duda", new Object[]{con("contradiceElOrden", "duda")}),
                    arguments("contesta otra cosa", new Object[]{con("datoPersonal", "no lo sé")}),
                    arguments("no contesta con texto", new Object[]{con("datoPersonal", false)}),
                    arguments("le falta una respuesta", new Object[]{Map.of("id", "A-B.porque",
                            "contradiceElOrden", "no", "datoPersonal", "no")}),
                    arguments("no vino su veredicto", new Object[0]),
                    arguments("vino dos veces", new Object[]{repetido, repetido}),
                    arguments("vino con un identificador que no es", new Object[]{
                            ComparacionDePrueba.veredicto("A-B.porqué", "no")}),
                    arguments("vino sin identificador", new Object[]{Map.of("contradiceElOrden", "no")}),
                    arguments("no se entiende", new Object[]{"A-B.porque: no", null, 3}));
        }

        private static Map<String, Object> con(String pregunta, Object dice) {
            Map<String, Object> salida = new LinkedHashMap<>(ComparacionDePrueba.veredicto("A-B.porque", "no"));
            salida.put(pregunta, dice);
            return salida;
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("loQueNoAprueba")
        @DisplayName("el texto que no se aprueba expresamente se cambia por la frase con datos, y los demás se quedan")
        void noAprobado(String porque, Object[] enSuLugar) {
            Textos t = bueno.aprobados(salvo(bueno, "A-B.porque", enSuLugar)).orElseThrow();

            assertThat(t.duelos().getFirst().porque()).as(porque).isEqualTo(
                    FrasesConDatos.duelo(datos.personas().get(0), datos.personas().get(1), datos).porque());
            assertThat(t.duelos().getFirst().mejorDelOtro()).isEqualTo("Postulante B explica mejor sus resultados.");
            assertThat(t.porQueVaPrimero()).isEqualTo(BUENO);
            assertThat(t.descartados()).isEqualTo(1);
        }

        @Test
        @DisplayName("cada parte rechazada tiene su salida: su frase, sus dudas pendientes o el bloque fuera")
        void cadaParte() {
            List<Object> soloUno = List.of(ComparacionDePrueba.veredicto("D-E.porque", "no"));

            Textos t = bueno.aprobados(new RevisionDeLaIa(soloUno)).orElseThrow();

            assertThat(t.porQueVaPrimero()).isEqualTo(FrasesConDatos.porQueVaPrimero(datos));
            assertThat(t.lineas().get("B")).isEqualTo(FrasesConDatos.linea(datos.personas().get(1)));
            assertThat(t.prioridades()).isEmpty();
            assertThat(t.paraTodos()).isEqualTo(FrasesConDatos.paraTodos(datos));
            assertThat(t.porPersona().get("B")).isEqualTo(FrasesConDatos.porPersona(datos.personas().get(1), 3));
            assertThat(t.duelos().getLast().porque()).isEqualTo("Postulante D ordena mejor los pasos.");
            assertThat(t.descartados()).isEqualTo(26);
        }

        @Test
        @DisplayName("el que quedó de reserva y no se mandó a revisar no ocupa el lugar de uno rechazado")
        void laReservaNoEntra() {
            List<PrioridadIa> cinco = List.of(prioridad("que ordene", "A"), prioridad("que mida", "B"),
                    prioridad("que publique", "C"), prioridad("que cierre", "D"), prioridad("que avise", "E"));
            BorradorDelInforme b = borrador(conPrioridades(cinco));
            assertThat(ids(b)).contains("prioridad.4").doesNotContain("prioridad.5");

            List<Object> veredictos = new ArrayList<>(ComparacionDePrueba.apruebaTodo(b.insumo()).veredictos());
            veredictos.removeIf(v -> v.equals(ComparacionDePrueba.veredicto("prioridad.1", "no")));
            veredictos.add(ComparacionDePrueba.veredicto("prioridad.5", "no"));

            // La quinta trae veredicto, pero nadie la mandó a revisar: ni siquiera así entra.
            assertThat(b.aprobados(new RevisionDeLaIa(veredictos)).orElseThrow().prioridades())
                    .extracting(Prioridad::necesitas).containsExactly("que mida", "que publique", "que cierre");
        }

        @Test
        @DisplayName("si no aprueba ninguno, o no trae veredictos, no hay informe que guardar")
        void ninguno() {
            assertThat(bueno.aprobados(null)).isEmpty();
            assertThat(bueno.aprobados(new RevisionDeLaIa(null))).isEmpty();
            assertThat(bueno.aprobados(new RevisionDeLaIa(List.of()))).isEmpty();
            assertThat(bueno.aprobados(new RevisionDeLaIa(List.of(ComparacionDePrueba.veredicto("otro", "no")))))
                    .isEmpty();
        }

        @Test
        @DisplayName("la respuesta se lee del json tal como llega, también si una entrada viene mal")
        void delJson() {
            RevisionDeLaIa r = JSON.readValue("""
                    {"veredictos": [
                      {"id": " A.linea ", "contradiceElOrden": "No", "recomiendaODescarta": "no", "datoPersonal": " no "},
                      "B.linea", 7, null, ["C.linea"],
                      {"id": 4, "contradiceElOrden": "no", "recomiendaODescarta": "no", "datoPersonal": "no"},
                      {"id": "D.linea", "contradiceElOrden": null, "recomiendaODescarta": "no", "datoPersonal": "no"}]}""",
                    RevisionDeLaIa.class);

            assertThat(r.aprobados()).containsExactly("A.linea");
        }
    }

    @Test
    @DisplayName("si de toda la respuesta no se puede usar nada, no hay informe: es un fallo")
    void nadaSirve() {
        assertThat(revisar(null)).isNull();
        assertThat(revisar(new RespuestaDeLaIa(null, null, null, null, null))).isNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {"Ordena los pasos (y mide", "Dice «ordeno", "Ordena,", "Ordena y", "Sabe de", "Ordena..."})
    @DisplayName("un texto a medias está cortado")
    void cortado(String texto) {
        assertThat(RevisionDeTextos.estaCortado(texto)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"Ordena los pasos.", "Supera a Postulante A", "Saca 23 de 25", "Dice «ordeno»", "¿Mide?"})
    @DisplayName("uno entero, no")
    void entero(String texto) {
        assertThat(RevisionDeTextos.estaCortado(texto)).isFalse();
    }

    // ================================================================== ayudas

    /** Lo que se guarda si la segunda revisión aprueba todo lo que pasó la del código. */
    private Textos revisar(RespuestaDeLaIa r) {
        return RevisionDeTextos.comprobar(datos, insumo, r)
                .flatMap(b -> b.aprobados(ComparacionDePrueba.apruebaTodo(b.insumo()))).orElse(null);
    }

    private BorradorDelInforme borrador(RespuestaDeLaIa r) {
        return RevisionDeTextos.comprobar(datos, insumo, r).orElseThrow();
    }

    private static List<String> ids(BorradorDelInforme b) {
        return b.porRevisar().stream().map(BorradorDelInforme.PorRevisar::id).toList();
    }

    /** Todo aprobado, menos ese texto, del que se dice otra cosa. */
    private static RevisionDeLaIa salvo(BorradorDelInforme b, String id, Object... enSuLugar) {
        List<Object> veredictos = new ArrayList<>(ids(b).stream().filter(i -> !i.equals(id))
                .map(i -> (Object) ComparacionDePrueba.veredicto(i, "no")).toList());
        veredictos.addAll(Arrays.asList(enSuLugar));
        return new RevisionDeLaIa(veredictos);
    }

    private static RespuestaDeLaIa con(TextoIa porQueVaPrimero) {
        RespuestaDeLaIa b = ComparacionDePrueba.respuestaBuena();
        return new RespuestaDeLaIa(porQueVaPrimero, b.postulantes(), b.frenteAlSiguiente(), b.prioridades(),
                b.preguntasParaTodos());
    }

    private static RespuestaDeLaIa conDuelos(List<DueloIa> duelos) {
        RespuestaDeLaIa b = ComparacionDePrueba.respuestaBuena();
        return new RespuestaDeLaIa(b.porQueVaPrimero(), b.postulantes(), duelos, b.prioridades(),
                b.preguntasParaTodos());
    }

    private static DueloIa duelo(String va, String sigue, String porque) {
        return new DueloIa(va, sigue, porque, "Calcula mejor el costo.", "Que lo demuestre.",
                List.of("B.prueba.costo-por-contratacion"));
    }

    private static RespuestaDeLaIa conPrioridades(List<PrioridadIa> prioridades) {
        RespuestaDeLaIa b = ComparacionDePrueba.respuestaBuena();
        return new RespuestaDeLaIa(b.porQueVaPrimero(), b.postulantes(), b.frenteAlSiguiente(), prioridades,
                b.preguntasParaTodos());
    }

    private static PrioridadIa prioridad(String necesitas, String quien) {
        String letra = quien.substring(quien.length() - 1);
        return new PrioridadIa(necesitas, quien, "Ordena los pasos.", List.of(letra + ".orden"));
    }

    private static PreguntaIa preguntaIa(String pregunta, List<String> basadoEn) {
        return new PreguntaIa(pregunta, "Si fue suyo", "Un caso propio", basadoEn);
    }

    private static RespuestaDeLaIa conLinea(String letra, TextoIa linea) {
        return conPostulante(letra, new PostulanteIa(linea, List.of(preguntaIa("¿Qué mediste?",
                List.of(letra + ".duda.1")))));
    }

    private static RespuestaDeLaIa conPreguntas(String letra, List<PreguntaIa> preguntas) {
        return conPostulante(letra, new PostulanteIa(new TextoIa("Ordena los pasos.", List.of(letra + ".orden")),
                preguntas));
    }

    private static RespuestaDeLaIa conPostulante(String letra, PostulanteIa suyo) {
        RespuestaDeLaIa b = ComparacionDePrueba.respuestaBuena();
        Map<String, PostulanteIa> suyos = new LinkedHashMap<>(b.postulantes());
        suyos.put(letra, suyo);
        return new RespuestaDeLaIa(b.porQueVaPrimero(), suyos, b.frenteAlSiguiente(), b.prioridades(),
                b.preguntasParaTodos());
    }
}
