package com.renaser.ai.ai_engine.ai.service.impl;

import com.renaser.ai.ai_engine.ai.dto.DtosRecalificacionCazatalentos.ListaCazatalentos;
import com.renaser.ai.ai_engine.ai.dto.DtosRecalificacionCazatalentos.ResultadoRecalificacion;
import com.renaser.ai.ai_engine.ai.model.TrabajoIa;
import com.renaser.ai.ai_engine.ai.repository.TrabajoIaRepository;
import com.renaser.ai.ai_engine.ai.service.ColaCalificacionIa;
import com.renaser.ai.ai_engine.ai.service.EjecutorAgenteIa;
import com.renaser.ai.ai_engine.auditoria.service.ServicioAuditoria;
import com.renaser.ai.ai_engine.organizacion.entity.Organizacion;
import com.renaser.ai.ai_engine.organizacion.repository.OrganizacionRepository;
import com.renaser.ai.ai_engine.perfilintegral.dto.DtosCalificacionIa.CandidataPorCriterios;
import com.renaser.ai.ai_engine.perfilintegral.dto.DtosCalificacionIa.FotoPorCriterios;
import com.renaser.ai.ai_engine.perfilintegral.dto.DtosCalificacionIa.InsumoRespuestas;
import com.renaser.ai.ai_engine.perfilintegral.dto.DtosCalificacionIa.RecalificacionAplicada;
import com.renaser.ai.ai_engine.perfilintegral.dto.DtosCalificacionIa.ResultadoEvaluador;
import com.renaser.ai.ai_engine.perfilintegral.service.PuenteCalificacionIa;
import com.renaser.ai.ai_engine.seguridad.dto.ContextoUsuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * La recalificación de los bancos CAZATALENTOS: la simulación deshace lo que aplica, lo que ya
 * está al día no se vuelve a pagar, y es un comando de la plataforma.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("La recalificación de los bancos CAZATALENTOS")
class ServicioRecalificacionCazatalentosImplTest {

    private static final long PLATAFORMA = 1L;
    private static final long POSTULACION = 1210L;
    private static final ContextoUsuario QUIEN =
            new ContextoUsuario(5L, 6L, PLATAFORMA, "EQUIPO", List.of(), Map.of());

    @Mock private PuenteCalificacionIa puente;
    @Mock private EjecutorAgenteIa ejecutor;
    @Mock private RegistroTrabajosIa registro;
    @Mock private TrabajoIaRepository trabajos;
    @Mock private ColaCalificacionIa cola;
    @Mock private OrganizacionRepository organizaciones;
    @Mock private ServicioAuditoria auditoria;
    @Mock private PlatformTransactionManager transacciones;
    @InjectMocks private ServicioRecalificacionCazatalentosImpl servicio;

    private final SimpleTransactionStatus transaccion = new SimpleTransactionStatus();
    private final CandidataPorCriterios candidata = new CandidataPorCriterios(POSTULACION, 2L, 33L,
            "Supervisor de tienda", "PERFIL_POR_CONFIRMAR", true, new BigDecimal("31"),
            "NO_PRIORIZADO", 15, Set.of(700L));
    private final FotoPorCriterios antes =
            new FotoPorCriterios(new BigDecimal("31"), "NO_PRIORIZADO", "PERFIL_POR_CONFIRMAR", List.of());
    private final FotoPorCriterios despues =
            new FotoPorCriterios(new BigDecimal("58"), "POTENCIAL_CON_RIESGO", "PERFIL_POR_CONFIRMAR", List.of());

    @BeforeEach
    void armar() {
        lenient().when(organizaciones.findByEsPlataformaTrue())
                .thenReturn(Optional.of(Organizacion.builder().id(PLATAFORMA).build()));
        lenient().when(puente.candidataPorCriterios(POSTULACION)).thenReturn(Optional.of(candidata));
        lenient().when(trabajos.findByPostulacionIdOrderByIdAsc(POSTULACION)).thenReturn(List.of());
        lenient().when(registro.conElFormatoDeCriteriosVigente(any())).thenReturn(Set.of());
        lenient().when(transacciones.getTransaction(any())).thenReturn(transaccion);
    }

    private void conLaIaRespondiendo() {
        TrabajoIa trabajo = TrabajoIa.builder().id(900L).build();
        when(registro.anotarLlamadaSuelta(2L, AgenteEvaluador.CODIGO_AGENTE,
                ServicioRecalificacionCazatalentosImpl.REFERENCIA, POSTULACION,
                ColaCalificacionIaImpl.RECALIFICA)).thenReturn(trabajo);
        InsumoRespuestas insumo = mock(InsumoRespuestas.class);
        when(puente.insumoRespuestas(POSTULACION)).thenReturn(insumo);
        when(ejecutor.ejecutar(eq(trabajo), anyString(), eq(AgenteEvaluador.FORMATO_CRITERIOS),
                eq(insumo), eq(ResultadoEvaluador.class)))
                .thenReturn(new EjecutorAgenteIa.Ejecutado<>(800L, new ResultadoEvaluador(List.of())));
        lenient().when(puente.recalificarPorCriterios(eq(POSTULACION), eq(800L), any()))
                .thenReturn(new RecalificacionAplicada(antes, despues));
    }

    @Test
    @DisplayName("Simular llama a la IA y enseña el después, pero deshace la transacción y no audita")
    void simularDeshace() {
        conLaIaRespondiendo();

        ResultadoRecalificacion r = servicio.recalificar(QUIEN, POSTULACION, true);

        assertThat(r.resultado()).isEqualTo("SIMULADA");
        assertThat(r.antes().notaPerfil()).isEqualByComparingTo("31");
        assertThat(r.despues().notaPerfil()).isEqualByComparingTo("58");
        assertThat(transaccion.isRollbackOnly()).isTrue();
        verifyNoInteractions(auditoria);
    }

    @Test
    @DisplayName("De verdad, confirma la transacción y deja auditoría con la nota de antes y la de después")
    void deVerdadAplicaYAudita() {
        conLaIaRespondiendo();

        ResultadoRecalificacion r = servicio.recalificar(QUIEN, POSTULACION, false);

        assertThat(r.resultado()).isEqualTo("APLICADA");
        assertThat(transaccion.isRollbackOnly()).isFalse();
        verify(auditoria).registrar(eq(2L), eq(QUIEN), eq("recalificar_cazatalentos"),
                eq("postulacion"), eq(POSTULACION), any(), any(), anyString());
    }

    @Test
    @DisplayName("Quien ya está calificado con el formato vigente sale AL_DIA sin llamar a la IA")
    void alDiaNoPaga() {
        when(registro.conElFormatoDeCriteriosVigente(Set.of(700L))).thenReturn(Set.of(700L));

        ResultadoRecalificacion r = servicio.recalificar(QUIEN, POSTULACION, false);

        assertThat(r.resultado()).isEqualTo("AL_DIA");
        verifyNoInteractions(ejecutor);
        verify(registro, never()).anotarLlamadaSuelta(any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("Con una calificación viva en la cola, espera: EN_MARCHA y sin llamar a la IA")
    void enMarchaEspera() {
        when(trabajos.findByPostulacionIdOrderByIdAsc(POSTULACION)).thenReturn(List.of(
                TrabajoIa.builder().agenteCodigo(AgenteEvaluador.CODIGO_AGENTE).estado("PENDIENTE").build()));

        assertThat(servicio.recalificar(QUIEN, POSTULACION, true).resultado()).isEqualTo("EN_MARCHA");
        verifyNoInteractions(ejecutor);
    }

    @Test
    @DisplayName("Si la IA falla, la llamada queda FALLIDA y no se toca nada")
    void laIaFalla() {
        TrabajoIa trabajo = TrabajoIa.builder().id(900L).build();
        when(registro.anotarLlamadaSuelta(any(), any(), any(), any(), any())).thenReturn(trabajo);
        when(ejecutor.ejecutar(any(), anyString(), anyString(), any(), eq(ResultadoEvaluador.class)))
                .thenThrow(new IllegalStateException("Tiempo agotado"));

        ResultadoRecalificacion r = servicio.recalificar(QUIEN, POSTULACION, false);

        assertThat(r.resultado()).isEqualTo("FALLIDA");
        verify(registro).marcarLlamadaSueltaFallida(900L);
        verify(puente, never()).recalificarPorCriterios(any(), any(), any());
        verifyNoInteractions(auditoria);
    }

    @Test
    @DisplayName("Quien no entra en la regla sale NO_APLICA")
    void noAplica() {
        when(puente.candidataPorCriterios(POSTULACION)).thenReturn(Optional.empty());

        assertThat(servicio.recalificar(QUIEN, POSTULACION, false).resultado()).isEqualTo("NO_APLICA");
        verifyNoInteractions(ejecutor);
    }

    @Test
    @DisplayName("La lista cuenta una llamada por persona por recalificar")
    void listaCuentaLlamadas() {
        when(puente.candidatasPorCriterios(null)).thenReturn(List.of(candidata));

        ListaCazatalentos lista = servicio.candidatas(QUIEN, null);

        assertThat(lista.porRecalificar()).isEqualTo(1);
        assertThat(lista.llamadasEstimadas()).isEqualTo(1);
        verifyNoInteractions(ejecutor);
    }

    @Test
    @DisplayName("Solo la plataforma: otra organización recibe 403")
    void soloLaPlataforma() {
        ContextoUsuario otra = new ContextoUsuario(5L, 6L, 2L, "EQUIPO", List.of(), Map.of());

        assertThatThrownBy(() -> servicio.recalificar(otra, POSTULACION, true))
                .isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(puente, ejecutor);
    }

    @Test
    @DisplayName("La lista cuenta por separado a quien está al día y a quien tiene algo en marcha")
    void listaCuentaCadaSituacion() {
        CandidataPorCriterios alDia = new CandidataPorCriterios(2L, 2L, 33L, "Supervisor",
                "PERFIL_POR_CONFIRMAR", true, null, null, 15, Set.of(701L));
        CandidataPorCriterios enMarcha = new CandidataPorCriterios(3L, 2L, 33L, "Supervisor",
                "PERFIL_CALIFICANDO", true, null, null, 15, Set.of(702L));
        when(puente.candidatasPorCriterios(Set.of(33L))).thenReturn(List.of(candidata, alDia, enMarcha));
        when(registro.conElFormatoDeCriteriosVigente(any())).thenReturn(Set.of(701L));
        when(trabajos.findByPostulacionIdOrderByIdAsc(3L)).thenReturn(List.of(
                TrabajoIa.builder().agenteCodigo(AgentePotencialRiesgo.CODIGO_AGENTE).estado("EN_CURSO").build()));
        when(trabajos.findByPostulacionIdOrderByIdAsc(2L)).thenReturn(List.of(
                // Uno vivo de otro agente, o uno terminado de los que califican, no frena.
                TrabajoIa.builder().agenteCodigo("DATOS_CV").estado("PENDIENTE").build(),
                TrabajoIa.builder().agenteCodigo(AgenteEvaluador.CODIGO_AGENTE).estado("TERMINADO").build()));

        ListaCazatalentos lista = servicio.candidatas(QUIEN, Set.of(33L));

        assertThat(lista.porRecalificar()).isEqualTo(1);
        assertThat(lista.alDia()).isEqualTo(1);
        assertThat(lista.enMarcha()).isEqualTo(1);
        assertThat(lista.llamadasEstimadas()).isEqualTo(1);
        assertThat(lista.candidatas()).extracting(c -> c.situacion())
                .containsExactly("POR_RECALIFICAR", "AL_DIA", "EN_MARCHA");
        assertThat(lista.candidatas().get(0).vacante()).isEqualTo("Supervisor de tienda");
    }

    @Test
    @DisplayName("Un trabajo EN_ESPERA (tope o empresa suspendida) también cuenta como en marcha")
    void enEsperaCuentaComoEnMarcha() {
        when(trabajos.findByPostulacionIdOrderByIdAsc(POSTULACION)).thenReturn(List.of(
                TrabajoIa.builder().agenteCodigo(AgenteEvaluador.CODIGO_AGENTE).estado("EN_ESPERA").build()));

        assertThat(servicio.recalificar(QUIEN, POSTULACION, false).resultado()).isEqualTo("EN_MARCHA");
        verifyNoInteractions(ejecutor);
    }

    @Test
    @DisplayName("Con la IA apagada, sin saldo o con la empresa suspendida: SIN_IA con el motivo, sin llamar")
    void sinIa() {
        when(cola.porQueNoSePuedeUsarLaIa(2L)).thenReturn("La IA está apagada en este sistema");

        ResultadoRecalificacion r = servicio.recalificar(QUIEN, POSTULACION, true);

        assertThat(r.resultado()).isEqualTo("SIN_IA");
        assertThat(r.motivo()).isEqualTo("La IA está apagada en este sistema");
        verifyNoInteractions(ejecutor);
        verify(registro, never()).anotarLlamadaSuelta(any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("Si aplicar falla, la transacción se deshace, no se audita y sale FALLIDA para reintentarla")
    void aplicarFalla() {
        conLaIaRespondiendo();
        when(puente.recalificarPorCriterios(eq(POSTULACION), eq(800L), any()))
                .thenThrow(new IllegalStateException());

        ResultadoRecalificacion r = servicio.recalificar(QUIEN, POSTULACION, false);

        assertThat(r.resultado()).isEqualTo("FALLIDA");
        // Sin mensaje, el motivo es el nombre de la excepción: nunca un «null».
        assertThat(r.motivo()).isEqualTo("IllegalStateException");
        verify(transacciones).rollback(transaccion);
        verifyNoInteractions(auditoria);
    }

    @Test
    @DisplayName("Sin organización plataforma no se puede pedir; sin usuario, 403")
    void sinPlataformaOSinUsuario() {
        assertThatThrownBy(() -> servicio.candidatas(null, null))
                .isInstanceOf(AccessDeniedException.class);
        when(organizaciones.findByEsPlataformaTrue()).thenReturn(Optional.empty());
        assertThatThrownBy(() -> servicio.candidatas(QUIEN, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("plataforma");
        verifyNoInteractions(puente);
    }
}
