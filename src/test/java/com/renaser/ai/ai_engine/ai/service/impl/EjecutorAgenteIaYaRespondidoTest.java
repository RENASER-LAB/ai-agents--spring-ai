package com.renaser.ai.ai_engine.ai.service.impl;

import com.renaser.ai.ai_engine.ai.model.EjecucionIa;
import com.renaser.ai.ai_engine.ai.model.TrabajoIa;
import com.renaser.ai.ai_engine.ai.repository.AgenteRepository;
import com.renaser.ai.ai_engine.ai.repository.EjecucionIaRepository;
import com.renaser.ai.ai_engine.ai.repository.InstruccionIaRepository;
import com.renaser.ai.ai_engine.ai.repository.TarifaModeloRepository;
import com.renaser.ai.ai_engine.ai.service.ClienteModelo;
import com.renaser.ai.ai_engine.ai.service.EjecutorAgenteIa.Ejecutado;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Un trabajo de dos llamadas que se reintenta porque falló la segunda: la primera ya está pagada y su
 * respuesta está en la bitácora.
 */
@DisplayName("La respuesta de una llamada anterior del mismo trabajo")
class EjecutorAgenteIaYaRespondidoTest {

    private record Respuesta(String texto) {
    }

    private final EjecucionIaRepository ejecuciones = mock(EjecucionIaRepository.class);
    private final ClienteModelo modelo = mock(ClienteModelo.class);
    private final EjecutorAgenteIaImpl ejecutor = new EjecutorAgenteIaImpl(mock(AgenteRepository.class),
            mock(InstruccionIaRepository.class), ejecuciones, modelo,
            new CalculadoraCostoIa(mock(TarifaModeloRepository.class)), JsonMapper.builder().build(),
            new FechaDeHoyParaLaIa());
    private final TrabajoIa trabajo = TrabajoIa.builder().id(9L).agenteCodigo("INFORME_GENERAL").build();

    private Optional<Ejecutado<Respuesta>> yaRespondido(String objetivo) {
        return ejecutor.yaRespondido(trabajo, objetivo, Respuesta.class);
    }

    @Test
    @DisplayName("se lee de la bitácora, con su identificador y sin llamar al modelo")
    void seReaprovecha() {
        when(ejecuciones.findFirstByTrabajoIaIdAndEsExitosaTrueOrderByIdDesc(9L)).thenReturn(Optional.of(
                EjecucionIa.builder().id(41L).objetivo("Escribir").respuesta("```json\n{\"texto\":\"ya\"}\n```").build()));

        assertThat(yaRespondido("Escribir")).contains(new Ejecutado<>(41L, new Respuesta("ya")));
        // La última que salió bien fue la de escribir: la de revisar no se ha hecho.
        assertThat(yaRespondido("Revisar")).isEmpty();
        verifyNoInteractions(modelo);
    }

    @Test
    @DisplayName("si el trabajo todavía no tiene ninguna que saliera bien, no hay nada que reaprovechar")
    void sinNinguna() {
        when(ejecuciones.findFirstByTrabajoIaIdAndEsExitosaTrueOrderByIdDesc(9L)).thenReturn(Optional.empty());

        assertThat(yaRespondido("Escribir")).isEmpty();
    }
}
