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
