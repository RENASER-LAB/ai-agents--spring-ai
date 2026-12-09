package com.renaser.ai.ai_engine.ai.service.impl;

import com.renaser.ai.ai_engine.ai.model.TrabajoIa;
import com.renaser.ai.ai_engine.ai.repository.EjecucionIaRepository;
import com.renaser.ai.ai_engine.ai.repository.TrabajoIaRepository;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Lo que el registro pone de su parte en la recalificación de los bancos CAZATALENTOS: saber
 * quién ya se calificó con el formato vigente, y anotar la llamada que no pasa por la cola.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("El registro: la recalificación de los bancos CAZATALENTOS")
class RegistroTrabajosIaLlamadaSueltaTest {

    @Mock private TrabajoIaRepository trabajos;
    @Mock private EjecucionIaRepository ejecuciones;

    private RegistroTrabajosIa registro() {
        return new RegistroTrabajosIa(trabajos, ejecuciones);
    }

    @Test
    @DisplayName("busca la frase del formato vigente en el envío; sin ids no pregunta")
    void conElFormatoVigente() {
        when(ejecuciones.idsConEnvioQueLleva(Set.of(1L, 2L), AgenteEvaluador.MARCA_FORMATO_CRITERIOS))
                .thenReturn(List.of(1L));

        assertThat(registro().conElFormatoDeCriteriosVigente(Set.of(1L, 2L))).containsExactly(1L);
        assertThat(registro().conElFormatoDeCriteriosVigente(Set.of())).isEmpty();
        assertThat(registro().conElFormatoDeCriteriosVigente(null)).isEmpty();
        verify(ejecuciones).idsConEnvioQueLleva(any(), any());
    }

    @Test
    @DisplayName("la frase que se busca va en el formato del banco y no en el del cuestionario técnico")
    void laFraseEsDelFormatoDelBanco() {
        assertThat(AgenteEvaluador.FORMATO_CRITERIOS).contains(AgenteEvaluador.MARCA_FORMATO_CRITERIOS);
        assertThat(AgenteEvaluador.FORMATO_CRITERIOS_TECNICO)
                .doesNotContain(AgenteEvaluador.MARCA_FORMATO_CRITERIOS);
        // Se busca con LIKE: un comodín en la frase casaría envíos que no la llevan.
        assertThat(AgenteEvaluador.MARCA_FORMATO_CRITERIOS).doesNotContain("%", "_");
    }

    @Test
    @DisplayName("la marca es la de la plantilla (09/12/2026): lo calificado con el formato del 08/12 no sale al día")
    void laMarcaEsLaDeLaPlantilla() {
        // La frase del 08/12 sigue en el texto, pero ya no identifica la versión vigente: hay
        // envíos que la llevan y se hicieron sin la regla de la plantilla.
        assertThat(AgenteEvaluador.MARCA_FORMATO_CRITERIOS)
                .isEqualTo("Una plantilla generica no es un caso")
                .isNotEqualTo("C1 no exige fecha ni lugar");
        assertThat(AgenteEvaluador.FORMATO_CRITERIOS).contains("C1 no exige fecha ni lugar");
    }

    @Test
    @DisplayName("una plantilla de conductas en pasado no da C1, y sin C1 por plantilla tampoco C2 ni C4")
    void unaPlantillaNoEsUnCaso() {
        assertThat(AgenteEvaluador.FORMATO_CRITERIOS)
                .contains("Una plantilla generica no es un caso",
                        "aunque este en pasado o en primera persona",
                        "al menos un detalle propio de esa situacion",
                        "con quien o con que, que cambio, o un paso, herramienta o cifra",
                        "Sin ninguno, c1Episodio es false.",
                        "Nombrar a quien puede", "confirmarlo no es un detalle de lo que paso.",
                        // El arrastre a C2 y C4 es solo para el caso vivido: a una hipotética no se
                        // le pide un caso, y su C4 puede estar aunque C1 caiga.
                        "En una pregunta de CASO VIVIDO, si c1Episodio es false porque la respuesta es una",
                        "plantilla generica, c2Autoria y c4Incomodidad tambien son false")
                // Lo del 08/12 sigue: no se exige fecha ni lugar, ni un caso a la hipotética.
                .contains("aunque no diga cuando ni donde exactamente",
                        "A esas no se les puede exigir un caso",
                        "true aunque falten detalles");
        assertThat(AgenteEvaluador.FORMATO_CRITERIOS_TECNICO).doesNotContain("plantilla");
    }

    @Test
    @DisplayName("la llamada suelta nace TERMINADA y sin postulación: ni el barrido ni las barreras la ven")
    void anotaLaLlamadaSuelta() {
        when(trabajos.saveAndFlush(any(TrabajoIa.class))).thenAnswer(i -> i.getArgument(0));

        TrabajoIa t = registro().anotarLlamadaSuelta(2L, AgenteEvaluador.CODIGO_AGENTE,
                "recalificacion_cazatalentos", 1210L, "RECALIFICA");

        assertThat(t.getEstado()).isEqualTo("TERMINADO");
        assertThat(t.getPostulacionId()).isNull();
        assertThat(t.getOrganizacionId()).isEqualTo(2L);
        assertThat(t.getAgenteCodigo()).isEqualTo(AgenteEvaluador.CODIGO_AGENTE);
        assertThat(t.getModo()).isEqualTo("RECALIFICA");
        assertThat(t.getReferenciaTabla()).isEqualTo("recalificacion_cazatalentos");
        assertThat(t.getReferenciaId()).isEqualTo(1210L);
        assertThat(t.getIntentos()).isEqualTo(1);
        assertThat(t.getTomadoEn()).isNotNull().isEqualTo(t.getTerminadoEn()).isEqualTo(t.getCreadoEn());
    }

    @Test
    @DisplayName("si la llamada falla, el trabajo queda FALLIDO con su hora; uno que no existe no se toca")
    void marcaLaFallida() {
        TrabajoIa t = TrabajoIa.builder().id(900L).estado("TERMINADO").build();
        when(trabajos.findById(900L)).thenReturn(Optional.of(t));
        when(trabajos.findById(901L)).thenReturn(Optional.empty());

        registro().marcarLlamadaSueltaFallida(900L);
        registro().marcarLlamadaSueltaFallida(901L);

        ArgumentCaptor<TrabajoIa> guardado = ArgumentCaptor.forClass(TrabajoIa.class);
        verify(trabajos).save(guardado.capture());
        assertThat(guardado.getValue().getEstado()).isEqualTo("FALLIDO");
        assertThat(guardado.getValue().getTerminadoEn()).isNotNull();
        verifyNoInteractions(ejecuciones);
        verify(trabajos, never()).saveAndFlush(any());
    }
}
