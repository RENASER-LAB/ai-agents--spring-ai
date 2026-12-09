package com.renaser.ai.ai_engine.ai.controller.perfilintegral;

import com.renaser.ai.ai_engine.ai.dto.DtosRecalificacionCazatalentos.ListaCazatalentos;
import com.renaser.ai.ai_engine.ai.dto.DtosRecalificacionCazatalentos.ResultadoRecalificacion;
import com.renaser.ai.ai_engine.ai.service.ServicioRecalificacionCazatalentos;
import com.renaser.ai.ai_engine.seguridad.dto.ContextoUsuario;
import com.renaser.ai.ai_engine.seguridad.service.Permisos;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * El controlador solo enruta: la simulación y lo de verdad son el mismo servicio con el
 * interruptor al revés, y los tres caminos exigen el permiso de la plataforma.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("El controlador de la recalificación de los bancos CAZATALENTOS")
class RecalificacionCazatalentosControllerTest {

    private static final ContextoUsuario QUIEN =
            new ContextoUsuario(5L, 6L, 1L, "EQUIPO", List.of(), Map.of());

    @Mock private ServicioRecalificacionCazatalentos servicio;
    @Mock private Permisos permisos;
    @InjectMocks private RecalificacionCazatalentosController controlador;

    @BeforeEach
    void armar() {
        org.mockito.Mockito.lenient().when(permisos.actual()).thenReturn(QUIEN);
    }

    @Test
    @DisplayName("la lista pasa las vacantes pedidas")
    void lista() {
        ListaCazatalentos lista = new ListaCazatalentos(1, 0, 0, 1, List.of());
        when(servicio.candidatas(QUIEN, Set.of(33L))).thenReturn(lista);

        assertThat(controlador.candidatas(Set.of(33L))).isSameAs(lista);
    }

    @Test
    @DisplayName("la simulación pide simular, y lo de verdad no")
    void simularYDeVerdad() {
        ResultadoRecalificacion simulada = new ResultadoRecalificacion(7L, "SIMULADA", null, null, null);
        ResultadoRecalificacion aplicada = new ResultadoRecalificacion(7L, "APLICADA", null, null, null);
        when(servicio.recalificar(QUIEN, 7L, true)).thenReturn(simulada);
        when(servicio.recalificar(QUIEN, 7L, false)).thenReturn(aplicada);

        assertThat(controlador.simular(7L)).isSameAs(simulada);
        assertThat(controlador.recalificar(7L)).isSameAs(aplicada);
        verify(servicio).recalificar(QUIEN, 7L, true);
        verify(servicio).recalificar(QUIEN, 7L, false);
    }

    @Test
    @DisplayName("los tres caminos exigen administrar_plataforma")
    void exigenElPermiso() throws NoSuchMethodException {
        for (var metodo : List.of(
                RecalificacionCazatalentosController.class.getMethod("candidatas", Set.class),
                RecalificacionCazatalentosController.class.getMethod("simular", Long.class),
                RecalificacionCazatalentosController.class.getMethod("recalificar", Long.class))) {
            assertThat(metodo.getAnnotation(PreAuthorize.class).value())
                    .isEqualTo("@permisos.tiene('administrar_plataforma')");
        }
    }
}
