package com.renaser.ai.ai_engine.informe.service.general;

import com.renaser.ai.ai_engine.informe.dto.DtosInforme;
import com.renaser.ai.ai_engine.informe.dto.DtosInforme.Anexo;
import com.renaser.ai.ai_engine.informe.dto.DtosInforme.Bloque;
import com.renaser.ai.ai_engine.informe.dto.DtosInforme.Criterio;
import com.renaser.ai.ai_engine.informe.dto.DtosInforme.Enlace;
import com.renaser.ai.ai_engine.informe.dto.DtosInforme.Evaluado;
import com.renaser.ai.ai_engine.informe.dto.DtosInforme.Informe;
import com.renaser.ai.ai_engine.informe.dto.DtosInforme.PreguntaAnexo;
import com.renaser.ai.ai_engine.informe.dto.DtosInforme.Punto;
import com.renaser.ai.ai_engine.informe.dto.DtosInforme.Resumen;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Comparacion;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.InformeGeneral;
import com.renaser.ai.ai_engine.informe.service.InformesDePrueba;
import com.renaser.ai.ai_engine.informe.service.PdfDelInforme;
import com.renaser.ai.ai_engine.informe.service.ServicioInformes;
import com.renaser.ai.ai_engine.informe.service.general.CapitulosDelInformeGeneral.Capitulo;
import com.renaser.ai.ai_engine.informe.service.general.CapitulosDelInformeGeneral.Detalle;
import com.renaser.ai.ai_engine.seguridad.dto.ContextoUsuario;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.interactive.action.PDActionURI;
import org.apache.pdfbox.pdmodel.interactive.annotation.PDAnnotation;
import org.apache.pdfbox.pdmodel.interactive.annotation.PDAnnotationLink;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("Los capítulos del PDF completo")
class CapitulosDelInformeGeneralTest {

    private final ServicioInformes informes = mock(ServicioInformes.class);
    private final PdfDelInforme pdf = mock(PdfDelInforme.class);
    private final CapitulosDelInformeGeneral capitulos = new CapitulosDelInformeGeneral(informes, pdf);
    private final ContextoUsuario quien = new ContextoUsuario(1L, 2L, 3L, "EQUIPO", List.of(), Map.of());

    @Test
    @DisplayName("AC-14 · cada persona lleva los informes de las etapas con nota, y sus enlaces salen del informe del CV")
    void deCadaPersona() {
        when(informes.informe(any(), anyLong(), anyString())).thenReturn(InformesDePrueba.evaluacion());
        when(informes.informe(any(), anyLong(), eq("CV"))).thenReturn(InformesDePrueba.cv(1));
        // El informe de la prueba de la primera hoy no se puede armar: su nota se está recalculando.
        when(informes.informe(any(), eq(11L), eq("PRUEBA"))).thenThrow(new IllegalStateException("Se está calificando"));
        when(pdf.generar(any())).thenReturn(new byte[]{1});
        InformeGeneral informe = ComparacionDePrueba.informe(ComparacionDePrueba.cinco(), null, List.of());

        List<Capitulo> salida = capitulos.de(quien, informe);

        assertThat(salida).hasSize(5);
        assertThat(salida.get(0).detalles()).extracting(Detalle::etapa)
                .containsExactly("CV", "PERFIL_INTEGRAL", "SIMULACION");
        assertThat(salida.get(0).detalles().getLast().informe()).isNull();
        assertThat(salida.get(0).enlaces()).extracting(Enlace::rotulo).contains("LinkedIn");
        assertThat(salida.get(1).detalles()).hasSize(4);
        // A quien le faltan la prueba y la Simulación no se le piden.
        assertThat(salida.get(4).detalles()).extracting(Detalle::etapa).containsExactly("CV", "PERFIL_INTEGRAL");
        verify(informes, never()).informe(any(), eq(15L), eq("PRUEBA"));
    }

    @Test
    @DisplayName("AC-05 · si la vacante solo mira el CV, el detalle del Perfil es el informe del CV")
    void soloCv() {
        when(informes.informe(any(), anyLong(), eq("CV"))).thenReturn(InformesDePrueba.cv(1));
        when(pdf.generar(any())).thenReturn(new byte[]{1});
        Comparacion dos = ComparacionDePrueba.dosSoloCv();

        List<Capitulo> salida = capitulos.de(quien, ComparacionDePrueba.informe(dos, null, List.of()));

        assertThat(salida).allSatisfy(c -> assertThat(c.detalles()).singleElement()
                .extracting(Detalle::etapa).isEqualTo("PERFIL_INTEGRAL"));
        verify(informes, never()).informe(any(), anyLong(), eq("EVALUACION"));
    }

    @Test
    @DisplayName("QA-05 · AC-16 · en el completo no sale lo que pide ganar; el PDF suelto de la etapa sigue igual")
    void sinLoQuePideGanar() throws IOException {
        Informe suelto = conSueldo();
        PdfDelInforme deVerdad = new PdfDelInforme();
        when(informes.informe(any(), anyLong(), anyString())).thenReturn(suelto);
        when(pdf.generar(any())).thenAnswer(i -> deVerdad.generar(i.getArgument(0)));

        List<Capitulo> salida = capitulos.de(quien, ComparacionDePrueba.informe(ComparacionDePrueba.dosSoloCv(), null,
                List.of()));

        assertThat(texto(salida.getFirst().detalles().getFirst().informe())).doesNotContain("4175", "987 654 321")
                .contains(InformeSinPretension.AVISO, "¿Qué remuneración esperas", "S/ 30 000 al mes", "[celular]",
                        "Negocia bien", "Trae la cifra.", "3 / 4");
        // Quien descarga ese informe por separado lo recibe como siempre.
        assertThat(texto(deVerdad.generar(suelto))).contains("Espero S/ 4175 al mes", "987 654 321",
                "Pidió S/ 4175 de sueldo", "Dio una cifra clara: 4175").doesNotContain(InformeSinPretension.AVISO);
        // Uno donde nadie habla de sueldo va igual.
        for (Informe otro : List.of(InformesDePrueba.cv(2), InformesDePrueba.evaluacion(),
                InformesDePrueba.prueba(List.of()))) {
            assertThat(InformeSinPretension.de(otro)).isEqualTo(otro);
        }
    }

    @Test
    @DisplayName("QA-10 · AC-16 · un celular o un correo no salen en ningún texto del completo, tampoco en la cita; el suelto sigue igual")
    void sinContactoEnNingunTexto() throws IOException {
        Informe suelto = conContactoEnTodo();
        PdfDelInforme deVerdad = new PdfDelInforme();
        when(informes.informe(any(), anyLong(), anyString())).thenReturn(suelto);
        when(pdf.generar(any())).thenAnswer(i -> deVerdad.generar(i.getArgument(0)));

        List<Capitulo> salida = capitulos.de(quien, ComparacionDePrueba.informe(ComparacionDePrueba.dosSoloCv(), null,
                List.of()));

        String completo = texto(salida.getFirst().detalles().getFirst().informe());
        assertThat(completo).contains("Citó: «cita [celular] o [correo]»").doesNotContain("987 654 321", "yo@correo.test");
        String delSuelto = texto(deVerdad.generar(suelto));
        assertThat(delSuelto).contains("Citó: «cita 987 654 321 o yo@correo.test»").doesNotContain("[celular]", "[correo]");
        // Todo lo que decía el suelto está en el completo, con el dato tapado.
        assertThat(completo).isEqualTo(delSuelto.replace("987 654 321", "[celular]").replace("yo@correo.test", "[correo]"));
        for (String donde : List.of("resumen", "perfil", "puesto", "detalle", "formacion", "habilidad", "texto",
                "ajuste", "punto", "sugerencia", "titulo", "explicacion", "enunciado", "respuesta", "demostro",
                "archivo", "aviso")) {
            assertThat(completo).as(donde).contains(donde + " [celular]");
        }
    }

    @Test
    @DisplayName("QA-12 · AC-16 · ningún enlace del completo lleva un celular o un correo; los demás, los firmados y el suelto siguen igual")
    void ningunEnlaceConContacto() throws IOException {
        List<Enlace> redes = List.of(new Enlace("Currículum (PDF)", "https://almacen.example/cv-987654321.pdf?firma=1", "CV"),
                new Enlace("Portafolio", "https://wa.me/51987654321", "WEB"),
                new Enlace("LinkedIn", "https://www.linkedin.com/in/ana-987654321", "LINKEDIN"),
                new Enlace("ana.pe", "https://ana.pe/?c=ana%40correo.pe", "WEB"));
        Informe cv = conEnlaces(InformesDePrueba.cv(1), redes, null);
        Informe prueba = conEnlaces(InformesDePrueba.evaluacion(), redes, new Anexo("Entregables", null, null, List.of(),
                "3 de 3 entregados", List.of(
                new DtosInforme.EntregableAnexo("Plan", "Subido el 9/12/2026", true, 5L, "https://almacen.example/987654321.pdf"),
                new DtosInforme.EntregableAnexo("Video", "Subido el 9/12/2026", true, null, "https://wa.me/51987654321"),
                new DtosInforme.EntregableAnexo("Tablero", "Subido el 9/12/2026", true, null, "https://drive.google.com/d/1a"))));
        PdfDelInforme deVerdad = new PdfDelInforme();
        when(informes.informe(any(), anyLong(), anyString())).thenReturn(prueba);
        when(informes.informe(any(), anyLong(), eq("CV"))).thenReturn(cv);
        when(pdf.generar(any())).thenAnswer(i -> deVerdad.generar(i.getArgument(0)));

        Comparacion cinco = ComparacionDePrueba.cinco();
        InformeGeneral informe = ComparacionDePrueba.informe(cinco, ComparacionDePrueba.textos(cinco), List.of());
        List<Capitulo> salida = capitulos.de(quien, informe);

        assertThat(salida.getFirst().enlaces()).extracting(Enlace::rotulo).containsExactly("Currículum (PDF)", "LinkedIn");
        byte[] completo = new PdfDelInformeGeneral().generar(informe, salida);
        assertThat(direcciones(completo)).contains("https://www.linkedin.com/in/ana-987654321",
                        "https://almacen.example/cv-987654321.pdf?firma=1", "https://almacen.example/987654321.pdf",
                        "https://drive.google.com/d/1a")
                .noneMatch(d -> d.contains("wa.me") || d.contains("correo.pe"));
        assertThat(texto(completo)).doesNotContain("Portafolio", "ana.pe");
        // El entregable sigue entregado, con su nombre, aunque no se abra desde aquí.
        assertThat(texto(salida.getFirst().detalles().get(1).informe())).contains("Video", "3 de 3 entregados")
                .doesNotContain("NO ENTREGADO");
        // Quien descarga el informe por separado recibe los mismos enlaces de siempre.
        assertThat(direcciones(deVerdad.generar(cv))).containsExactlyElementsOf(redes.stream().map(Enlace::url).toList());
        assertThat(direcciones(deVerdad.generar(prueba))).contains("https://wa.me/51987654321");
    }

    @Test
    @DisplayName("dos detalles son iguales si su PDF dice lo mismo, y al escribirlos sale cuánto pesa, no el archivo")
    void detallesIguales() {
        Detalle uno = new Detalle("CV", new byte[]{1, 2});
        Detalle igual = new Detalle("CV", new byte[]{1, 2});
        Object otraCosa = "CV";

        assertThat(uno).isEqualTo(igual).hasSameHashCodeAs(igual)
                .isNotEqualTo(new Detalle("CV", new byte[]{1, 3})).isNotEqualTo(new Detalle("CV", null))
                .isNotEqualTo(new Detalle("PRUEBA", new byte[]{1, 2})).isNotEqualTo(otraCosa)
                .hasToString("Detalle[etapa=CV, informe=2 bytes]");
        assertThat(new Detalle("SIMULACION", null)).hasToString("Detalle[etapa=SIMULACION, informe=ausente]");
    }

    private static Informe conEnlaces(Informe i, List<Enlace> enlaces, Anexo anexo) {
        return new Informe(i.etapa(), i.titulo(), i.empresa(), i.vacante(), i.postulacionId(), i.candidato(),
                i.correo(), i.generadoEn(), i.nota(), i.grupo(), i.datosClave(), i.recuentos(), i.experiencia(),
                i.resumen(), i.evaluado(), i.bloques(), enlaces, i.detalleTitulo(), i.detalle(), i.detallePie(),
                anexo, i.aviso(), i.textosEnCamino(), i.nombreArchivo());
    }

    /** Adónde llevan los enlaces a la web de un PDF, en su orden. */
    private static List<String> direcciones(byte[] archivo) throws IOException {
        List<String> salida = new ArrayList<>();
        try (PDDocument documento = Loader.loadPDF(archivo)) {
            for (PDPage pagina : documento.getPages()) {
                for (PDAnnotation nota : pagina.getAnnotations()) {
                    if (nota instanceof PDAnnotationLink enlace && enlace.getAction() instanceof PDActionURI web) {
                        salida.add(web.getURI());
                    }
                }
            }
        }
        return salida;
    }

    private static String con(String donde) {
        return donde + " 987 654 321 o yo@correo.test";
    }

    /** Un informe con el celular y el correo en cada texto que puede traerlos. */
    private static Informe conContactoEnTodo() {
        Informe i = InformesDePrueba.evaluacion();
        Evaluado evaluado = new Evaluado("Qué se evaluó", "sobre 100", List.of(new Criterio("Orden",
                BigDecimal.valueOf(80), BigDecimal.valueOf(100), "80", null, 80, "IA", true, con("ajuste"), con("texto"),
                con("texto"), null, null)), null);
        List<Bloque> bloques = List.of(new Bloque("DEMUESTRA", "Lo que demuestra", "BIEN", "Sin datos",
                List.of(new Punto(con("punto"), con("sugerencia"), null, null, null))));
        List<DtosInforme.Detalle> detalles = List.of(new DtosInforme.Detalle(1, con("titulo"), "Abierta", "3 / 4",
                false, null, con("explicacion"), con("cita"), List.of(), null));
        Anexo anexo = new Anexo("Respuestas", null, con("caso"), List.of(new PreguntaAnexo(1, con("enunciado"),
                "Abierta", con("respuesta"), con("demostro"), null)), null,
                List.of(new DtosInforme.EntregableAnexo(con("archivo"), con("subido"), true)));
        return new Informe(i.etapa(), i.titulo(), i.empresa(), i.vacante(), i.postulacionId(), i.candidato(),
                i.correo(), i.generadoEn(), i.nota(), i.grupo(), i.datosClave(), i.recuentos(),
                new DtosInforme.Experiencia("4 años", null, con("puesto"), con("detalle"), con("formacion"),
                        List.of(con("habilidad")), con("perfil")),
                new Resumen("Resumen", con("resumen")), evaluado, bloques, List.of(), i.detalleTitulo(), detalles, null,
                anexo, con("aviso"), false, i.nombreArchivo());
    }

    /** Un informe de la evaluación donde el sueldo sale en una respuesta, en un punto y en una explicación. */
    private static Informe conSueldo() {
        Informe i = InformesDePrueba.evaluacion();
        List<PreguntaAnexo> preguntas = List.of(
                new PreguntaAnexo(1, "¿Qué remuneración esperas para este puesto?", "Abierta",
                        "Espero S/ 4175 al mes.", "Pidió S/ 4175 de sueldo.", "Pide un sueldo de S/ 4175."),
                new PreguntaAnexo(2, "¿Cuánto vendías?", "Abierta", "S/ 30 000 al mes; llámame al 987 654 321.",
                        "Quiere ganar S/ 4175.", null), new PreguntaAnexo(3, "¿Algo más?", "Abierta", null, null, null));
        List<Bloque> bloques = List.of(new Bloque("DEMUESTRA", "Lo que demuestra", "BIEN", "Sin datos", List.of(
                new Punto("Negocia bien.", "Su sueldo actual es de S/ 4175.", null, null, null),
                new Punto("Aspira a un sueldo de S/ 4175.", "Lo dijo.", null, null, null))));
        List<DtosInforme.Detalle> detalles = List.of(
                new DtosInforme.Detalle(1, "¿Qué remuneración esperas para este puesto?", "Abierta", "3 / 4", true,
                        "La IA puso 2: pide S/ 4175 de sueldo", "Dio una cifra clara: 4175.", "4175 y movilidad",
                        List.of(), null),
                new DtosInforme.Detalle(2, "¿Cuánto vendías?", "Abierta", "4 / 4", false, null, "Trae la cifra.",
                        "S/ 30 000 al mes", List.of(), null));
        return new Informe(i.etapa(), i.titulo(), i.empresa(), i.vacante(), i.postulacionId(), i.candidato(),
                i.correo(), i.generadoEn(), i.nota(), i.grupo(), i.datosClave(), i.recuentos(), i.experiencia(),
                new Resumen("Resumen", "Pide S/ 4175 de sueldo."), i.evaluado(), bloques, i.enlaces(),
                i.detalleTitulo(), detalles, i.detallePie(), new Anexo("Respuestas", null, null, preguntas, null,
                List.of()), i.aviso(), i.textosEnCamino(), i.nombreArchivo());
    }

    private static String texto(byte[] archivo) throws IOException {
        try (PDDocument documento = Loader.loadPDF(archivo)) {
            return new PDFTextStripper().getText(documento).replaceAll("\\s++", " ");
        }
    }
}
