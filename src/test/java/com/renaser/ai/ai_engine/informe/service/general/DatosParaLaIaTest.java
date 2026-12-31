package com.renaser.ai.ai_engine.informe.service.general;

import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Comparacion;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.CriterioComparado;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.EtapaComparada;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.ExperienciaComparada;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.NotaDeCriterio;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Persona;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.PuntoComparado;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("AC-09 · Lo que recibe la IA")
class DatosParaLaIaTest {

    private static final ObjectMapper JSON = new ObjectMapper();

    private final Comparacion datos = ComparacionDePrueba.cinco();

    @Test
    @DisplayName("lleva el puesto, el orden y lo de cada persona con su identificador, sin el correo ni el celular del aviso")
    void loQueLleva() {
        JsonNode json = JSON.valueToTree(ComparacionDePrueba.insumo(datos).insumo());

        assertThat(json.at("/puesto/titulo").asString()).isEqualTo("Analista de Recursos Humanos");
        assertThat(json.at("/puesto/descripcion").asString()).contains("[correo]", "[celular]")
                .doesNotContain("@", "987");
        assertThat(json.at("/puesto/pesos/0").asString()).isEqualTo("Perfil Integral: 40 %");
        assertThat(json.at("/orden/0/frenteAlSiguiente").asString()).isEqualTo("Casi empatados · 2,1 puntos");
        assertThat(json.at("/orden/4/leFaltan/0").asString()).isEqualTo("Prueba del puesto");
        assertThat(json.at("/orden/4/etapasCalificadas").asString()).isEqualTo("2 de 4");
        assertThat(json.at("/postulantes/A/postulante").asString()).isEqualTo("Postulante A");
        assertThat(json.at("/postulantes/A/notas").toString()).contains("A.prueba.plan-de-reclutamiento", "\"sobre\":\"25\"");
        assertThat(json.at("/postulantes/E/notas").toString()).doesNotContain("E.prueba");
        assertThat(json.at("/respuestasEnComun/0/respuestas/0/id").asString()).isEqualTo("A.pregunta.1");
    }

    @Test
    @DisplayName("lo que escribió el candidato va marcado como contenido suyo, y lo del sistema no")
    void contenidoDelCandidato() {
        JsonNode json = JSON.valueToTree(ComparacionDePrueba.insumo(datos).insumo());

        assertThat(json.at("/respuestasEnComun/0/respuestas/0/respuesta/contenidoDelCandidato").asString())
                .startsWith("Primero reviso");
        JsonNode experiencia = json.at("/postulantes/A/experiencia");
        assertThat(experiencia.at("/1/delCandidato/contenidoDelCandidato").asString())
                .isEqualTo("Analista de Selección, Grupo Andino, 2 años");
        assertThat(experiencia.at("/3/delCandidato/contenidoDelCandidato").asString()).startsWith("«Bajé la rotación");
        // La duda que cita el CV va como contenido; la que escribió el sistema, no.
        assertThat(json.at("/postulantes/B/dudasYRiesgos").toString())
                .contains("\"id\":\"B.riesgo.1\"", "\"contenidoDelCandidato\":\"«Manejo de planillas y nómina»\"");
        assertThat(json.at("/postulantes/D/dudasYRiesgos").toString()).contains("D.requisito.1",
                "Disponibilidad para viajar");
    }

    @Test
    @DisplayName("se le quitan la edad, el estado civil y el sexo a todo texto libre; en el informe siguen como estaban")
    void sinDatosPersonales() {
        String libre = "Ordena los pasos con sus 34 años y es casada.";
        Persona a = datos.personas().getFirst();
        Persona con = new Persona("A", 1L, 1, a.ponderada(), 4, 4, List.of(), a.notas(),
                new ExperienciaComparada("4 años", libre, null, libre), List.of(new PuntoComparado(libre, libre, null)),
                List.of(), List.of(), List.of(), List.of(libre), List.of(new PuntoComparado(libre, null, null)), null, null);
        CriterioComparado criterio = new CriterioComparado("REFERENCIAS", "trato", "Trato", "Versión 2", 0,
                Map.of("A", new NotaDeCriterio("80", null, 80, false, null, libre)));
        List<EtapaComparada> etapas = new ArrayList<>(datos.etapas());
        etapas.add(new EtapaComparada("REFERENCIAS", "Referencias", null));
        Comparacion c = new Comparacion(false, 2, etapas, List.of(con, datos.personas().get(1)), List.of(criterio),
                List.of());

        DatosParaLaIa insumo = ComparacionDePrueba.insumo(c);
        String todo = JSON.writeValueAsString(insumo.insumo());

        assertThat(todo).contains("Ordena los pasos", "Trato (Versión 2)", "A.referencias.trato")
                .contains("\"4 años\"").doesNotContain("34 años", "casada");
        assertThat(insumo.textoDe(Set.of("A"))).contains("Trato").doesNotContain("Postulante B");
        assertThat(insumo.existe("A.referencias.trato")).isTrue();
        assertThat(insumo.letraDe("puesto")).isNull();
    }
}
