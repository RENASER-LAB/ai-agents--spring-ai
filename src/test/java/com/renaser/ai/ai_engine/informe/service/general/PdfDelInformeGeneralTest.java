package com.renaser.ai.ai_engine.informe.service.general;

import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Comparacion;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.InformeGeneral;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.PreguntaComun;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.RespuestaComun;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Textos;
import com.renaser.ai.ai_engine.informe.service.general.CapitulosDelInformeGeneral.Capitulo;
import com.renaser.ai.ai_engine.informe.service.general.CapitulosDelInformeGeneral.Detalle;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.interactive.action.PDActionURI;
import org.apache.pdfbox.pdmodel.interactive.annotation.PDAnnotation;
import org.apache.pdfbox.pdmodel.interactive.annotation.PDAnnotationLink;
import org.apache.pdfbox.pdmodel.interactive.documentnavigation.destination.PDPageDestination;
import org.apache.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineItem;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.pdfbox.text.PDFTextStripperByArea;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.awt.geom.Rectangle2D;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * El PDF del informe general, leído de vuelta: qué dice cada hoja, a dónde lleva cada enlace y que
 * nada se corta ni se escapa, con los informes por etapa de verdad dentro.
 */
@DisplayName("El PDF del informe general")
class PdfDelInformeGeneralTest {

    private static final List<String> PARTES = List.of("Lado a lado", "Criterio por criterio",
            "Uno frente al siguiente", "Según lo que más te importe", "La misma pregunta, distintas respuestas",
            "Qué preguntar a cada persona");

    private final PdfDelInformeGeneral pdf = new PdfDelInformeGeneral();
    private final Comparacion cinco = ComparacionDePrueba.cinco();
    private final InformeGeneral informe =
            ComparacionDePrueba.informe(cinco, ComparacionDePrueba.textos(cinco), List.of());

    @Nested
    @DisplayName("Completo")
    class Completo {

        private final byte[] archivo = pdf.generar(informe, ComparacionDePrueba.capitulos(informe));

        @Test
        @DisplayName("AC-14 · primero la comparación, apaisada, y después cada persona, vertical, con su resumen y sus informes")
        void ordenDeLasHojas() throws IOException {
            try (PDDocument d = Loader.loadPDF(archivo)) {
                int primeraVertical = 0;
                for (int i = 0; i < d.getNumberOfPages(); i++) {
                    boolean apaisada = d.getPage(i).getMediaBox().getWidth() > d.getPage(i).getMediaBox().getHeight();
                    if (!apaisada && primeraVertical == 0) {
                        primeraVertical = i + 1;
                    }
                    assertThat(apaisada).as("hoja %s", i + 1).isEqualTo(primeraVertical == 0);
                }
                assertThat(primeraVertical).isEqualTo(8);
                for (int i = 0; i < PARTES.size(); i++) {
                    assertThat(texto(d, i + 2)).contains(PARTES.get(i));
                }
                assertThat(texto(d, 8)).contains("Ana Torres Quispe", "Puntos fuertes", "Puntos a fortalecer",
                        "Por verificar en la entrevista", "Currículum", "LinkedIn", "ponderada", "Sigue pendiente");
                assertThat(texto(d, 9)).contains("INFORME DEL CURRÍCULUM");
                String todo = texto(d);
                assertThat(todo).contains("INFORME DE LA EVALUACIÓN", "INFORME DE LA PRUEBA", "Riesgo crítico",
                        "Requisitos que no cumple", "Disponibilidad para viajar", "ponderada, 2 de 4 etapas",
                        "aún sin nota");
            }
        }

        @Test
        @DisplayName("la primera hoja se entiende sola: quién va primero, por qué, los avisos y lo que falta, sin ningún 0")
        void laPrimeraHoja() throws IOException {
            try (PDDocument d = Loader.loadPDF(archivo)) {
                String primera = texto(d, 1);
                assertThat(primera).contains("Informe general", "Analista de Recursos Humanos", "Renaser Consulting",
                        "Generado el 30/12/2026, 14:32", "Ana va en primer lugar, con 2,1", "Casi empata con Ana",
                        "A Rosa le faltan 2 etapas; su lugar puede cambiar", "2 de 4 etapas", "Aún sin nota",
                        "Riesgo crítico: su", "No cumple:", "86,1",
                        "Este informe compara y explica. La decisión la toma una persona.", "Página 1 de "
                                + d.getNumberOfPages());
                assertThat(primera).doesNotContain("Desactualizado");
            }
        }

        @Test
        @DisplayName("AC-20 · todas las hojas menos la primera tienen «Inicio», su pie con la vacante y la fecha, y su número")
        void barraYPie() throws IOException {
            try (PDDocument d = Loader.loadPDF(archivo)) {
                for (int i = 2; i <= d.getNumberOfPages(); i++) {
                    assertThat(texto(d, i)).as("hoja %s", i).contains("Inicio",
                            "Analista de Recursos Humanos. Informe general, 30/12/2026",
                            "Página " + i + " de " + d.getNumberOfPages());
                    PDPage hoja = d.getPage(i - 1);
                    assertThat(enlaces(hoja)).filteredOn(e -> "Inicio".equals(loQueCubre(hoja, e)))
                            .singleElement().satisfies(e -> assertThat(paginaDe(d, e)).isEqualTo(1));
                }
                assertThat(texto(d, 1)).doesNotContain("Inicio");
            }
        }

        @Test
        @DisplayName("AC-20 · cada enlace abre la hoja que dice: los números del índice coinciden y las notas llevan a su etapa")
        void losEnlaces() throws IOException {
            try (PDDocument d = Loader.loadPDF(archivo)) {
                Map<String, Integer> indice = new LinkedHashMap<>();
                for (PDAnnotationLink e : enlaces(d.getPage(0))) {
                    String dice = loQueCubre(d.getPage(0), e);
                    String numero = numeroFinal(dice);
                    if (!numero.isEmpty() && (dice.contains("pág.") || PARTES.stream().anyMatch(dice::startsWith))) {
                        assertThat(paginaDe(d, e)).as(dice).isEqualTo(Integer.parseInt(numero));
                        indice.put(dice, paginaDe(d, e));
                    }
                }
                // Seis partes, cinco resúmenes y dieciocho etapas con nota.
                assertThat(indice).hasSizeGreaterThanOrEqualTo(6 + 5 + 18);
                int internos = 0;
                for (PDPage hoja : d.getPages()) {
                    for (PDAnnotationLink e : enlaces(hoja)) {
                        assertThat(e.getAction() instanceof PDActionURI || paginaDe(d, e) > 0).isTrue();
                        internos += e.getAction() == null ? 1 : 0;
                    }
                }
                assertThat(internos).isGreaterThan(300);

                // En «Lado a lado», la nota de la prueba de Luis abre su prueba.
                PDAnnotationLink prueba = enlaces(d.getPage(1)).stream()
                        .filter(e -> "85".equals(loQueCubre(d.getPage(1), e))).findFirst().orElseThrow();
                assertThat(texto(d, paginaDe(d, prueba))).contains("INFORME DE LA PRUEBA");
                // Y su simulación, que no tiene informe, la hoja con sus notas por criterio.
                PDAnnotationLink simulacion = enlaces(d.getPage(1)).stream()
                        .filter(e -> "78".equals(loQueCubre(d.getPage(1), e))).findFirst().orElseThrow();
                assertThat(texto(d, paginaDe(d, simulacion))).contains("Luis Paredes Soto", "Simulación", "78 de 100",
                        "El porqué de cada nota", "Manejo del cliente, 78.");
            }
        }

        @Test
        @DisplayName("AC-20 · los marcadores llevan las partes, las personas y dentro sus etapas")
        void losMarcadores() throws IOException {
            try (PDDocument d = Loader.loadPDF(archivo)) {
                Map<String, List<String>> marcadores = new LinkedHashMap<>();
                for (PDOutlineItem m : d.getDocumentCatalog().getDocumentOutline().children()) {
                    List<String> hijos = new ArrayList<>();
                    m.children().forEach(h -> hijos.add(h.getTitle()));
                    marcadores.put(m.getTitle(), hijos);
                    assertThat(m.findDestinationPage(d)).isNotNull();
                }
                assertThat(marcadores.keySet()).containsExactlyElementsOf(Stream.of(Stream.of("Para decidir"),
                        PARTES.stream(), Stream.of("1.º Ana Torres Quispe", "2.º Luis Paredes Soto",
                                "3.º Elena Rivas Campos", "4.º Marco Díaz León", "5.º Rosa Medina Paz"))
                        .flatMap(s -> s).toList());
                assertThat(marcadores.get("1.º Ana Torres Quispe")).containsExactly("Resumen", "CV", "Perfil Integral",
                        "Prueba del puesto", "Simulación");
                assertThat(marcadores.get("5.º Rosa Medina Paz")).containsExactly("Resumen", "CV", "Perfil Integral");
            }
        }

        @Test
        @DisplayName("los informes que ya existen conservan sus enlaces a la web y no quedan tapados por la barra")
        void losInformesDeDentro() throws IOException {
            try (PDDocument d = Loader.loadPDF(archivo)) {
                PDPage cv = d.getPage(8);
                List<PDAnnotationLink> web = enlaces(cv).stream().filter(e -> e.getAction() instanceof PDActionURI).toList();
                assertThat(web).isNotEmpty();
                float bajoLaBarra = cv.getMediaBox().getHeight() - HojasDelPdf.BARRA_VERTICAL;
                assertThat(web).allMatch(e -> e.getRectangle().getUpperRightY() < bajoLaBarra
                        && e.getRectangle().getLowerLeftY() > 0);
            }
        }

        @Test
        @DisplayName("AC-16 · no trae la pretensión ni el celular, y nada sale cortado")
        void nadaProhibido() throws IOException {
            try (PDDocument d = Loader.loadPDF(archivo)) {
                assertThat(informe.personas()).allMatch(p -> ComparacionDePrueba.PRETENSION.equals(p.pretension()));
                assertThat(texto(d)).doesNotContain("4 321", "4321", "retensión", "elular", "…");
            }
        }
    }

    @Test
    @DisplayName("AC-15 · «Solo la comparación» trae solo la primera parte, con su barra y sin enlaces a personas que no están")
    void soloLaComparacion() throws IOException {
        try (PDDocument d = Loader.loadPDF(pdf.generar(informe, List.of()))) {
            assertThat(d.getNumberOfPages()).isEqualTo(7);
            for (int i = 1; i <= 7; i++) {
                PDPage hoja = d.getPage(i - 1);
                assertThat(hoja.getMediaBox().getWidth()).isGreaterThan(hoja.getMediaBox().getHeight());
                assertThat(enlaces(hoja)).allSatisfy(e -> assertThat(paginaDe(d, e)).isBetween(1, 7));
            }
            assertThat(texto(d)).contains("Inicio", "Qué preguntar a cada persona").doesNotContain("pág.", "Resumen",
                    "INFORME DEL CURRÍCULUM");
            assertThat(d.getDocumentCatalog().getDocumentOutline().children()).hasSize(7);
        }
    }

    @Test
    @DisplayName("AC-11 · desactualizado, la primera hoja dice qué cambió y que los textos son los de antes")
    void desactualizado() throws IOException {
        InformeGeneral uno = ComparacionDePrueba.informe(cinco, ComparacionDePrueba.textos(cinco),
                List.of("La prueba de Ana pasó de 91 a 79."));
        try (PDDocument d = Loader.loadPDF(pdf.generar(uno, List.of()))) {
            assertThat(texto(d, 1)).contains("Desactualizado. La prueba de Ana pasó de 91 a 79.",
                    "Los textos siguen siendo los de antes.");
        }
        InformeGeneral muchos = ComparacionDePrueba.informe(cinco, ComparacionDePrueba.textos(cinco),
                List.of("Cambio uno.", "Cambio dos.", "Cambio tres.", "Cambio cuatro.", "Cambio cinco."));
        try (PDDocument d = Loader.loadPDF(pdf.generar(muchos, List.of()))) {
            assertThat(texto(d, 1)).contains("Cambio uno. Cambio dos. Y 3 cambios más.").doesNotContain("Cambio tres");
        }
    }

    @Test
    @DisplayName("AC-05 · una vacante que solo mira el CV no nombra otra etapa; lo que la IA no dejó no abre hoja")
    void soloCv() throws IOException {
        Comparacion c = ComparacionDePrueba.dosSoloCv();
        InformeGeneral dos = ComparacionDePrueba.informe(c, ComparacionDePrueba.sinPrioridades(c), List.of());
        List<Capitulo> capitulos = dos.personas().stream()
                .map(p -> new Capitulo(p, List.of(), List.of(new Detalle(ComparacionDePrueba.PERFIL, null)))).toList();
        try (PDDocument d = Loader.loadPDF(pdf.generar(dos, capitulos))) {
            String todo = texto(d);
            assertThat(todo).contains("es la única etapa", "Preguntas de entrevista para todos", "Resultados demostrables")
                    .doesNotContain("Perfil Integral", "valuación", "Simulación", "Según lo que más te importe",
                            "La misma pregunta", "Nota ponderada", "Aún sin nota", "Enlaces");
        }
    }

    @Test
    @DisplayName("sin criterios, preguntas ni textos de entrevista quedan las hojas que tienen algo que decir")
    void loMinimo() throws IOException {
        Comparacion c = new Comparacion(false, 5, cinco.etapas(), cinco.personas(), List.of(), List.of());
        Textos t = ComparacionDePrueba.textos(cinco);
        Textos pocos = new Textos(t.porQueVaPrimero(), t.lineas(), t.duelos(), List.of(), List.of(), Map.of(), 9);
        InformeGeneral i = ComparacionDePrueba.informe(c, pocos, List.of());
        List<Capitulo> capitulos = i.personas().stream()
                .map(p -> new Capitulo(p, List.of(), List.of(new Detalle(ComparacionDePrueba.SIMULACION, null))))
                .limit(2).toList();
        try (PDDocument d = Loader.loadPDF(pdf.generar(i, capitulos))) {
            assertThat(texto(d, 2)).contains("Lado a lado");
            assertThat(texto(d, 3)).contains("Uno frente al siguiente");
            assertThat(texto(d, 4)).contains("Ana Torres Quispe");
            assertThat(d.getNumberOfPages()).isEqualTo(7);
        }
    }

    @Test
    @DisplayName("AC-16 · con todo al máximo de largo no se corta nada: cada texto está entero y «Para decidir» sigue en una hoja")
    void textosMuyLargos() throws IOException {
        Comparacion c = ComparacionDePrueba.conTextosMuyLargos();
        InformeGeneral i = ComparacionDePrueba.informe(c, ComparacionDePrueba.textosMuyLargos(c),
                List.of("Cambio uno.", "Cambio dos.", "Cambio tres."), ComparacionDePrueba.NOMBRES_LARGOS,
                ComparacionDePrueba.VACANTE_LARGA);
        List<Capitulo> capitulos = i.personas().stream()
                .map(p -> new Capitulo(p, List.of(), List.of(new Detalle(ComparacionDePrueba.CV, null)))).toList();
        try (PDDocument d = Loader.loadPDF(pdf.generar(i, capitulos))) {
            String seguido = texto(d).replaceAll("\\s", "");
            List<String> marcas = new ArrayList<>();
            Matcher m = Pattern.compile("[a-záéíóúñA-E]+" + ComparacionDePrueba.FIN)
                    .matcher(new tools.jackson.databind.ObjectMapper().writeValueAsString(i));
            while (m.find()) {
                marcas.add(m.group());
            }
            assertThat(marcas).hasSizeGreaterThan(100);
            assertThat(marcas).allSatisfy(marca -> assertThat(seguido).contains(marca));
            assertThat(texto(d, 1)).contains("No cumple un", "Tiene un riesgo", "Simulación").doesNotContain("…");
            assertThat(texto(d, 2)).contains("Lado a lado");
            // Ninguna hoja se queda solo con su título.
            for (int p = 1; p <= d.getNumberOfPages(); p++) {
                assertThat(texto(d, p).split("\\s").length).as("palabras de la hoja %s", p).isGreaterThan(60);
            }
        }
    }

    @Test
    @DisplayName("QA-07 · QA-11 · AC-14 · cada pregunta va donde empiezan sus respuestas, y si siguen en otra hoja va su número")
    void cadaPreguntaConSusRespuestas() throws IOException {
        // De un renglón a dos folios: así una pregunta empieza en cualquier altura de la hoja.
        int[] palabras = {12, 260, 90, 45, 1400, 30, 150, 200, 8, 310, 70, 120, 20, 240, 60, 700, 35, 100};
        List<PreguntaComun> preguntas = new ArrayList<>();
        for (int i = 0; i < palabras.length; i++) {
            preguntas.add(pregunta(i, "¿Qué harías en el caso «c%02d»?".formatted(i), palabras[i]));
        }
        try (PDDocument d = Loader.loadPDF(conPreguntas(preguntas))) {
            for (int i = 0; i < palabras.length; i++) {
                String caso = "«c%02d»".formatted(i);
                List<Integer> suyas = hojasCon(d, "Nota%02dA".formatted(i));
                assertThat(hojasCon(d, caso)).as("hoja de la pregunta %s", i).containsExactly(suyas.getFirst());
                assertThat(hojasCon(d, "Respuestas a la pregunta " + (i + 1) + " ")).as("donde sigue la pregunta %s", i)
                        .isEqualTo(suyas.subList(1, suyas.size()));
                assertThat(texto(d, suyas.getFirst())).contains("Empieza%02dA".formatted(i), "Empieza%02dB".formatted(i));
                assertThat(texto(d)).contains("Acaba%02dA".formatted(i), "Acaba%02dB".formatted(i));
            }
            assertThat(hojasCon(d, "Nota04A")).hasSizeGreaterThan(2);
            assertThat(hojasCon(d, "Nota01A")).hasSize(1);
        }
    }

    @Test
    @DisplayName("QA-07 · QA-11 · AC-16 · un caso tan largo como una hoja sale entero una vez, y sus respuestas llevan su número")
    void unCasoMuyLargo() throws IOException {
        String caso = "Eres quien lleva las compras de una cadena de doce tiendas y mañana " + "falta un proveedor ".repeat(90)
                + "¿qué haces?";
        try (PDDocument d = Loader.loadPDF(conPreguntas(List.of(pregunta(0, "¿Qué mides?", 200),
                pregunta(1, caso, 900))))) {
            assertThat(texto(d)).containsOnlyOnce("¿qué haces?").containsOnlyOnce("Eres quien lleva las compras")
                    .doesNotContain("…", "...");
            List<Integer> suyas = hojasCon(d, "Nota01A");
            assertThat(suyas).hasSizeGreaterThan(1).allSatisfy(hoja -> assertThat(texto(d, hoja)).contains(
                    "Respuestas a la pregunta 2"));
        }
    }

    private byte[] conPreguntas(List<PreguntaComun> preguntas) {
        Comparacion c = new Comparacion(false, 2, cinco.etapas(), cinco.personas().subList(0, 2), List.of(), preguntas);
        return pdf.generar(ComparacionDePrueba.informe(c, ComparacionDePrueba.textos(c), List.of()), List.of());
    }

    /** Dos respuestas de ese largo, con una marca al empezar, otra cada pocas palabras y otra al acabar. */
    private static PreguntaComun pregunta(int i, String enunciado, int palabras) {
        Map<String, RespuestaComun> respuestas = new LinkedHashMap<>();
        for (String letra : List.of("A", "B")) {
            String cual = "%02d%s".formatted(i, letra);
            StringBuilder s = new StringBuilder("Empieza" + cual);
            for (int p = 0; p < palabras; p++) {
                s.append(p % 10 == 0 ? " Nota" + cual : " reviso");
            }
            respuestas.put(letra, new RespuestaComun(s.append(" Acaba").append(cual).append('.').toString(), null));
        }
        return new PreguntaComun("pregunta." + i, ComparacionDePrueba.PRUEBA, "Plan", enunciado, respuestas);
    }

    private static List<Integer> hojasCon(PDDocument d, String texto) throws IOException {
        List<Integer> salida = new ArrayList<>();
        for (int hoja = 1; hoja <= d.getNumberOfPages(); hoja++) {
            if (texto(d, hoja).contains(texto)) {
                salida.add(hoja);
            }
        }
        return salida;
    }

    // ================================================================== leer el archivo

    private static String texto(PDDocument d) throws IOException {
        return new PDFTextStripper().getText(d).replaceAll("\\s+", " ");
    }

    private static String texto(PDDocument d, int hoja) throws IOException {
        PDFTextStripper lector = new PDFTextStripper();
        lector.setSortByPosition(true);
        lector.setStartPage(hoja);
        lector.setEndPage(hoja);
        PDFTextStripper enOrden = new PDFTextStripper();
        enOrden.setStartPage(hoja);
        enOrden.setEndPage(hoja);
        return (enOrden.getText(d) + " " + lector.getText(d)).replaceAll("\\s+", " ");
    }

    private static List<PDAnnotationLink> enlaces(PDPage hoja) {
        List<PDAnnotationLink> salida = new ArrayList<>();
        try {
            for (PDAnnotation a : hoja.getAnnotations()) {
                if (a instanceof PDAnnotationLink enlace) {
                    salida.add(enlace);
                }
            }
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
        return salida;
    }

    /** La hoja a la que lleva un enlace interno, desde 1, o 0 si no lleva a ninguna. */
    private static int paginaDe(PDDocument d, PDAnnotationLink enlace) {
        try {
            return enlace.getDestination() instanceof PDPageDestination destino && destino.getPage() != null
                    ? d.getPages().indexOf(destino.getPage()) + 1 : 0;
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    /** El número con que acaba un texto, o vacío si no acaba en uno. */
    private static String numeroFinal(String texto) {
        int desde = texto.length();
        while (desde > 0 && Character.isDigit(texto.charAt(desde - 1))) {
            desde--;
        }
        return texto.substring(desde);
    }

    /** El texto que hay debajo de un enlace. */
    private static String loQueCubre(PDPage hoja, PDAnnotationLink enlace) {
        try {
            PDFTextStripperByArea lector = new PDFTextStripperByArea();
            lector.setSortByPosition(true);
            var r = enlace.getRectangle();
            lector.addRegion("zona", new Rectangle2D.Float(r.getLowerLeftX(),
                    hoja.getMediaBox().getHeight() - r.getUpperRightY(), r.getWidth(), r.getHeight()));
            lector.extractRegions(hoja);
            return lector.getTextForRegion("zona").replaceAll("\\s+", " ").strip();
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }
}
