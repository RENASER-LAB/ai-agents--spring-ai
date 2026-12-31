package com.renaser.ai.ai_engine.informe.service.general;

import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Comparacion;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.CriterioComparado;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.CriterioVista;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.EtapaComparada;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.EtapaVista;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.InformeGeneral;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Persona;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.PersonaVista;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.PreguntaComun;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.RespuestaComun;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

@DisplayName("El informe general con los nombres puestos")
class VistaDelInformeGeneralTest {

    private final Comparacion cinco = ComparacionDePrueba.cinco();

    @Test
    @DisplayName("QA-13 · dos que se llaman igual se distinguen aunque una ficha tenga la tilde como signo aparte")
    void laTildeAparteEnLaFicha() {
        String suelto = java.text.Normalizer.normalize("María Díaz León", java.text.Normalizer.Form.NFD);
        List<String> nombres = List.of(new VistaDelInformeGeneral.Alguien(suelto, null, true).nombre(),
                new VistaDelInformeGeneral.Alguien("María Soto", null, true).nombre());
        assertThat(nombres).containsExactly("María Díaz León", "María Soto");
        assertThat(SinNombres.cortos(nombres, List.of(1, 2))).containsExactly("María Díaz", "María Soto");
    }

    @Test
    @DisplayName("pone los nombres cortos en cada texto y no deja ningún «Postulante A»")
    void nombres() {
        InformeGeneral i = ComparacionDePrueba.informe(cinco, ComparacionDePrueba.textos(cinco), List.of());

        assertThat(i.titular()).isEqualTo("Ana va en primer lugar, con 2,1 puntos sobre Luis");
        assertThat(i.avisos()).containsExactly("A Rosa le faltan 2 etapas; su lugar puede cambiar");
        assertThat(i.textos().porQueVaPrimero()).startsWith("Ana tiene la prueba").endsWith("Luis la supera en el CV.");
        assertThat(i.textos().duelos().getFirst().nombreVa()).isEqualTo("Ana");
        assertThat(i.textos().duelos().getFirst().ventaja()).isEqualTo("Casi empatados · 2,1 puntos");
        assertThat(i.textos().prioridades().get(1).nombre()).isEqualTo("Luis");
        assertThat(new tools.jackson.databind.ObjectMapper().writeValueAsString(i)).doesNotContain("Postulante");
    }

    @Test
    @DisplayName("AC-06 · a quien le falta una etapa se le dice cuántas lleva, y su casilla no es un 0")
    void aQuienLeFalta() {
        InformeGeneral i = ComparacionDePrueba.informe(cinco, null, List.of());
        PersonaVista rosa = i.personas().get(4);

        assertThat(rosa.etapasHechas()).isEqualTo("2 de 4 etapas");
        assertThat(rosa.completa()).isFalse();
        assertThat(rosa.notas()).containsExactly(66, 68, null, null);
        assertThat(i.personas().getFirst().etapasHechas()).isNull();
        assertThat(i.personas().getFirst().frente()).isNull();
        assertThat(i.personas().get(1).parejos()).isTrue();
        assertThat(i.textos()).isNull();
        CriterioVista plan = i.criterios().get(1);
        assertThat(plan.notas().get(4)).isNull();
        assertThat(plan.sinNota()).containsExactly(null, null, null, null, "Aún sin nota");
        assertThat(i.preguntas().getFirst().respuestas()).hasSize(5).last().isNull();
        assertThat(i.preguntas().getFirst().deQue()).isEqualTo("la prueba");
    }

    @Test
    @DisplayName("dice cuánto pesa cada etapa, que el CV ya cuenta en el Perfil y cuál no cuenta")
    void pesos() {
        List<EtapaComparada> etapas = new ArrayList<>(cinco.etapas());
        etapas.add(new EtapaComparada("REFERENCIAS", "Referencias", null));
        InformeGeneral i = ComparacionDePrueba.informe(con(etapas, cinco.criterios()), null, List.of());

        assertThat(i.etapas()).extracting(EtapaVista::corto, EtapaVista::peso, EtapaVista::pesa).containsExactly(
                tuple("CV", "ya cuenta en Perfil Integral", false), tuple("Perfil", "pesa 40 %", true),
                tuple("Prueba", "pesa 40 %", true), tuple("Simul.", "pesa 20 %", true),
                tuple("Referencias", "no cuenta en la ponderada", false));

        InformeGeneral sinPesos = ComparacionDePrueba.informe(con(List.of(
                new EtapaComparada(ComparacionDePrueba.PERFIL, "Perfil Integral", null),
                new EtapaComparada(ComparacionDePrueba.PRUEBA, "Prueba del puesto", null)), List.of()), null, List.of());
        assertThat(sinPesos.etapas()).extracting(EtapaVista::peso).containsOnlyNulls();
    }

    @Test
    @DisplayName("si dos rindieron versiones distintas, lo dice en vez de juntarlas; un criterio que no se calificó es «Sin dato»")
    void versiones() {
        CriterioComparado conVersion = ComparacionDePrueba.criterio(ComparacionDePrueba.PRUEBA, "plan", "Plan", 100, 80,
                null);
        CriterioComparado v1 = new CriterioComparado(conVersion.etapa(), "plan-v1", "Plan", "Versión 1", 0,
                conVersion.notas());
        InformeGeneral i = ComparacionDePrueba.informe(con(cinco.etapas(), List.of(v1, conVersion)), null, List.of());

        assertThat(i.criterios().getFirst().version()).isEqualTo("Versión 1");
        assertThat(i.criterios().getFirst().sinNota())
                .containsExactly(null, "Otra versión", "Otra versión", "Otra versión", "Aún sin nota");
        assertThat(i.criterios().get(1).sinNota().get(1)).isEqualTo("Sin dato");
    }

    @Test
    @DisplayName("una pregunta de la evaluación lo dice, y a quien no está en el informe se le nombra entero")
    void evaluacionYNombres() {
        PreguntaComun deLaEvaluacion = new PreguntaComun("pregunta.1", ComparacionDePrueba.PERFIL, null, "¿Qué mides?",
                Map.of());
        InformeGeneral i = ComparacionDePrueba.informe(new Comparacion(false, 5, cinco.etapas(), cinco.personas(),
                List.of(), List.of(deLaEvaluacion)), null, List.of());
        assertThat(i.preguntas().getFirst().deQue()).isEqualTo("la evaluación");

        var nombre = VistaDelInformeGeneral.nombreDe(ComparacionDePrueba.dosSoloCv(), Map.of(
                11L, new VistaDelInformeGeneral.Alguien("Ana Torres", null, true),
                12L, new VistaDelInformeGeneral.Alguien("Luis Paredes", null, true),
                99L, new VistaDelInformeGeneral.Alguien("Iván Soto Paz", null, true)));
        assertThat(nombre.apply(11L)).isEqualTo("Ana");
        assertThat(nombre.apply(99L)).isEqualTo("Iván Soto Paz");
    }

    /** Ana se llama como media frase de lo que escribió, y además alguien escribió «Postulante B». */
    private static final String COMO_LO_ESCRIBIO = "Trabajé en Mercado Libre, en San Miguel y en Jesús María. "
            + "Soy Juan Miguel; en el caso, Postulante B era ROSA. Mi blog: https://ejemplo.test/notas";

    @Test
    @DisplayName("QA-04, QA-05 · AC-07, AC-09, AC-14 · lo que escribió alguien sale igual en la página y el PDF; a la IA le llega sin su nombre")
    void comoLoEscribio() throws java.io.IOException {
        List<String> nombres = List.of("Juan Miguel Torres Quispe", "Rosa María Mercado Medina");
        SinNombres sinNombres = new SinNombres(Map.of("A", nombres.get(0), "B", nombres.get(1)));
        String guardado = sinNombres.quitar(COMO_LO_ESCRIBIO, "A");
        List<Persona> dos = cinco.personas().subList(0, 2);
        Comparacion c = new Comparacion(false, 2, cinco.etapas(), dos, List.of(), List.of(new PreguntaComun(
                "pregunta.1", ComparacionDePrueba.PRUEBA, "Plan", sinNombres.quitar("¿Qué hiciste en San Miguel?", null),
                Map.of("A", new RespuestaComun(guardado, null)))));
        InformeGeneral i = ComparacionDePrueba.informe(c, ComparacionDePrueba.textos(c), List.of(), nombres, "Compras");

        assertThat(i.preguntas().getFirst().enunciado()).isEqualTo("¿Qué hiciste en San Miguel?");
        assertThat(i.preguntas().getFirst().respuestas().getFirst().respuesta()).isEqualTo(COMO_LO_ESCRIBIO);
        try (var pdf = org.apache.pdfbox.Loader.loadPDF(new PdfDelInformeGeneral().generar(i, List.of()))) {
            assertThat(new org.apache.pdfbox.text.PDFTextStripper().getText(pdf).replaceAll("\\s", ""))
                    .contains(COMO_LO_ESCRIBIO.replace(" ", ""));
        }

        tools.jackson.databind.ObjectMapper json = new tools.jackson.databind.ObjectMapper();
        assertThat(json.writeValueAsString(c)).doesNotContainIgnoringCase("miguel").doesNotContainIgnoringCase("juan")
                .doesNotContainIgnoringCase("rosa").doesNotContainIgnoringCase("mercado").doesNotContain("María");
        assertThat(json.writeValueAsString(ComparacionDePrueba.insumo(c).insumo()))
                .contains("personaje B era", "Soy Postulante A").doesNotContain("⟦")
                .doesNotContainIgnoringCase("miguel").doesNotContainIgnoringCase("juan")
                .doesNotContainIgnoringCase("rosa").doesNotContainIgnoringCase("mercado").doesNotContain("María");
    }

    private Comparacion con(List<EtapaComparada> etapas, List<CriterioComparado> criterios) {
        return new Comparacion(false, 5, etapas, cinco.personas(), criterios, List.of());
    }
}
