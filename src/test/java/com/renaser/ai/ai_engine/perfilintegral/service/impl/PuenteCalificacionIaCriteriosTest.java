package com.renaser.ai.ai_engine.perfilintegral.service.impl;

import com.renaser.ai.ai_engine.perfilintegral.dto.DtosCalificacionIa.NotaRespuestaIa;
import com.renaser.ai.ai_engine.perfilintegral.dto.DtosCalificacionIa.ResultadoEvaluador;
import com.renaser.ai.ai_engine.perfilintegral.entity.NotaRespuesta;
import com.renaser.ai.ai_engine.perfilintegral.entity.Pregunta;
import com.renaser.ai.ai_engine.perfilintegral.entity.Respuesta;
import com.renaser.ai.ai_engine.perfilintegral.repository.NotaRespuestaRepository;
import com.renaser.ai.ai_engine.perfilintegral.repository.PreguntaDimensionRepository;
import com.renaser.ai.ai_engine.perfilintegral.repository.PreguntaRepository;
import com.renaser.ai.ai_engine.perfilintegral.repository.RespuestaRepository;
import com.renaser.ai.ai_engine.postulacion.entity.Postulacion;
import com.renaser.ai.ai_engine.postulacion.repository.PostulacionRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * El guardado de notas del EVALUADOR cuando el banco es CRITERIOS.
 *
 * <p>Las tres reglas que este camino no puede romper: el puntaje lo cuenta el código a
 * partir de los criterios (con la regla dura como dato), media tanda no es una nota —se
 * revienta para que la cola reintente—, y lo que una persona ajustó no se pisa pero sí
 * cuenta como calificado.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("El guardado de notas por criterios")
class PuenteCalificacionIaCriteriosTest {

    private static final Long POSTULACION = 1L;
    private static final Long EVALUACION = 30L;

    @Mock private PostulacionRepository postulaciones;
    @Mock private RespuestaRepository respuestas;
    @Mock private PreguntaRepository preguntas;
    @Mock private PreguntaDimensionRepository preguntaDimensiones;
    @Mock private NotaRespuestaRepository notasRespuesta;
    @Mock private CalificacionCriterios calificacionCriterios;
    @Mock private CalificacionCuestionarioTecnico calificacionTecnica;
    @Mock private com.renaser.ai.ai_engine.postulacion.repository.EstadoPostulacionRepository estadosPostulacion;
    // Para la recalificación, que recalcula la nota y el grupo sin mover a nadie.
    @Mock private com.renaser.ai.ai_engine.vacante.repository.VacanteRepository vacantes;
    @Mock private com.renaser.ai.ai_engine.vacante.repository.PuestoRepository puestos;
    @Mock private com.renaser.ai.ai_engine.perfilintegral.repository.EvaluacionRepository evaluaciones;
    @Mock private com.renaser.ai.ai_engine.perfilintegral.repository.NotaEtapaRepository notasEtapa;
    @Mock private com.renaser.ai.ai_engine.perfilintegral.repository.PerfilTalentoRepository perfiles;
    @Mock private com.renaser.ai.ai_engine.perfilintegral.repository.HallazgoPerfilRepository hallazgos;
    @Mock private com.renaser.ai.ai_engine.pesos.repository.PesoComponentePerfilRepository pesosComponente;
    @Mock private com.renaser.ai.ai_engine.perfilintegral.service.ServicioCalificacion calificacion;
    @Mock private com.renaser.ai.ai_engine.parametro.service.ServicioParametros parametros;
    @Mock private com.renaser.ai.ai_engine.postulacion.service.MaquinaEstados maquina;
    @Mock private org.springframework.context.ApplicationEventPublisher avisos;
    @Mock private com.renaser.ai.ai_engine.perfilintegral.repository.CriterioRepository criterios;
    @Mock private com.renaser.ai.ai_engine.perfilintegral.repository.PesoCriterioRepository pesosCriterio;
    @Mock private com.renaser.ai.ai_engine.perfilintegral.repository.NotaCriterioRepository notasCriterio;

    @InjectMocks
    private PuenteCalificacionIaImpl puente;

    private final Postulacion postulacion = Postulacion.builder()
            .id(POSTULACION).evaluacionId(EVALUACION).build();

    // Dos abiertas: R11 con la regla dura marcada, R18 normal.
    private final Pregunta r11 = Pregunta.builder().id(111L).codigo("R11").tipo("ABIERTA")
            .esPuntuable(true).logicaInterna("[TOPE_SIN_DATO=2] REGLA DURA…").build();
    private final Pregunta r18 = Pregunta.builder().id(118L).codigo("R18").tipo("ABIERTA")
            .esPuntuable(true).build();

    @BeforeEach
    void armar() {
        lenient().when(postulaciones.findById(POSTULACION)).thenReturn(Optional.of(postulacion));
        lenient().when(respuestas.findByEvaluacionId(EVALUACION)).thenReturn(List.of(
                Respuesta.builder().id(211L).preguntaId(111L).evaluacionId(EVALUACION)
                        .texto("Tenía 14 personas…").build(),
                Respuesta.builder().id(218L).preguntaId(118L).evaluacionId(EVALUACION)
                        .texto("Lo dejaría pasar.").build()));
        lenient().when(preguntas.findByIdIn(anyList())).thenReturn(List.of(r11, r18));
        lenient().when(preguntaDimensiones.findByPreguntaIdIn(anyList())).thenReturn(List.of());
        lenient().when(calificacionCriterios.metodoDe(postulacion)).thenReturn("CRITERIOS");
    }

    private static NotaRespuestaIa nota(Long respuestaId, boolean senal, boolean c1, boolean c2,
                                        boolean c3, boolean c4) {
        return new NotaRespuestaIa(respuestaId, null, "porque sí", "cita literal",
                new BigDecimal("80"), senal, c1, c2, c3, c4);
    }

    /** Con la cita de la señal de 0, que desde el 08/12/2026 es la que la sostiene. */
    private static NotaRespuestaIa conSenal(Long respuestaId, String citaDeLaSenal, boolean c1,
                                            boolean c2, boolean c3, boolean c4) {
        return new NotaRespuestaIa(respuestaId, null, "porque sí", "cita literal",
                new BigDecimal("80"), true, c1, c2, c3, c4, citaDeLaSenal);
    }

    @Test
    @DisplayName("El puntaje sale de contar los criterios, con la regla dura y la señal de 0")
    void cuentaLosCriterios() {
        when(notasRespuesta.findByRespuestaId(any())).thenReturn(Optional.empty());

        puente.guardarNotasAbiertas(POSTULACION, 77L, new ResultadoEvaluador(List.of(
                // R11: episodio suyo con incomodidad pero SIN cifra → contaría 3, el tope lo deja en 2.
                nota(211L, false, true, true, false, true),
                // R18: cumple la señal de 0, y la enseña en su respuesta → 0, aunque los
                // criterios estén.
                conSenal(218L, "«lo dejaría pasar»", true, true, true, true))));

        ArgumentCaptor<NotaRespuesta> guardadas = ArgumentCaptor.forClass(NotaRespuesta.class);
        verify(notasRespuesta, org.mockito.Mockito.times(2)).save(guardadas.capture());

        NotaRespuesta deR11 = guardadas.getAllValues().stream()
                .filter(n -> n.getRespuestaId().equals(211L)).findFirst().orElseThrow();
        assertThat(deR11.getPuntaje()).isEqualByComparingTo(new BigDecimal("2"));
        assertThat(deR11.getC1Episodio()).isTrue();
        assertThat(deR11.getC3Dato()).isFalse();
        assertThat(deR11.getCumpleSenalCero()).isFalse();
        assertThat(deR11.getEjecucionIaId()).isEqualTo(77L);

        NotaRespuesta deR18 = guardadas.getAllValues().stream()
                .filter(n -> n.getRespuestaId().equals(218L)).findFirst().orElseThrow();
        assertThat(deR18.getPuntaje()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(deR18.getCumpleSenalCero()).isTrue();

        // Con la tanda completa, la nota de etapa se recalcula.
        verify(calificacionCriterios).calificarEtapa(postulacion);
    }

    @Test
    @DisplayName("Media tanda no es una nota: si el agente omite una respuesta, se revienta y se reintenta")
    void mediaTandaRevienta() {
        when(notasRespuesta.findByRespuestaId(211L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> puente.guardarNotasAbiertas(POSTULACION, 77L,
                new ResultadoEvaluador(List.of(nota(211L, false, true, true, true, false)))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("sin calificar");
        verify(calificacionCriterios, never()).calificarEtapa(any());
    }

    @Test
    @DisplayName("Una nota sin los criterios declarados se descarta: aquí no valen números sueltos")
    void sinCriteriosNoVale() {
        // El agente contesta con puntaje (el contrato viejo) en un banco CRITERIOS.
        NotaRespuestaIa soloNumero = new NotaRespuestaIa(211L, new BigDecimal("3"),
                "porque sí", "cita", null, null, null, null, null, null);

        assertThatThrownBy(() -> puente.guardarNotasAbiertas(POSTULACION, 77L,
                new ResultadoEvaluador(List.of(soloNumero,
                        nota(218L, false, true, false, false, false)))))
                .isInstanceOf(IllegalStateException.class);
        // La descartada nunca se guardó.
        verify(notasRespuesta, never()).save(org.mockito.ArgumentMatchers.argThat(
                n -> n.getRespuestaId().equals(211L)));
    }

    @Test
    @DisplayName("Lo ajustado a mano no se pisa, pero cuenta como calificado")
    void loAjustadoCuentaSinPisarse() {
        when(notasRespuesta.findByRespuestaId(211L)).thenReturn(Optional.of(NotaRespuesta.builder()
                .respuestaId(211L).puntaje(new BigDecimal("4"))
                .ajustadaPorUsuarioId(9L).build()));
        when(notasRespuesta.findByRespuestaId(218L)).thenReturn(Optional.empty());

        puente.guardarNotasAbiertas(POSTULACION, 77L, new ResultadoEvaluador(List.of(
                nota(211L, false, true, false, false, false),
                nota(218L, false, true, true, true, true))));

        // Solo se guardó la 218: la ajustada quedó intacta y aun así la tanda está completa.
        ArgumentCaptor<NotaRespuesta> guardadas = ArgumentCaptor.forClass(NotaRespuesta.class);
        verify(notasRespuesta).save(guardadas.capture());
        assertThat(guardadas.getValue().getRespuestaId()).isEqualTo(218L);
        verify(calificacionCriterios).calificarEtapa(postulacion);
    }

    @Test
    @DisplayName("La señal de 0 sin cita no se aplica: cuentan los criterios, y queda guardada como no cumplida")
    void senalSinCitaNoSeAplica() {
        when(notasRespuesta.findByRespuestaId(any())).thenReturn(Optional.empty());

        // El caso de la pid 1210: los cuatro criterios y la señal a la vez, sin poder enseñarla.
        puente.guardarNotasAbiertas(POSTULACION, 77L, new ResultadoEvaluador(List.of(
                nota(211L, false, true, true, true, true),
                nota(218L, true, true, true, true, true))));

        ArgumentCaptor<NotaRespuesta> guardadas = ArgumentCaptor.forClass(NotaRespuesta.class);
        verify(notasRespuesta, org.mockito.Mockito.times(2)).save(guardadas.capture());
        NotaRespuesta deR18 = guardadas.getAllValues().stream()
                .filter(n -> n.getRespuestaId().equals(218L)).findFirst().orElseThrow();
        assertThat(deR18.getPuntaje()).isEqualByComparingTo("4");
        assertThat(deR18.getCumpleSenalCero()).isFalse();
        assertThat(deR18.getExplicacion()).contains("La señal de 0 no se aplicó");
    }

    @Test
    @DisplayName("Una cita de la señal que la respuesta no dice tampoco la sostiene")
    void senalConCitaInventadaNoSeAplica() {
        when(notasRespuesta.findByRespuestaId(any())).thenReturn(Optional.empty());

        puente.guardarNotasAbiertas(POSTULACION, 77L, new ResultadoEvaluador(List.of(
                // R11 responde «Tenía 14 personas…»; la cita habla de otra cosa.
                conSenal(211L, "no tengo errores que contar", true, true, true, true),
                nota(218L, false, true, false, false, false))));

        ArgumentCaptor<NotaRespuesta> guardadas = ArgumentCaptor.forClass(NotaRespuesta.class);
        verify(notasRespuesta, org.mockito.Mockito.times(2)).save(guardadas.capture());
        NotaRespuesta deR11 = guardadas.getAllValues().stream()
                .filter(n -> n.getRespuestaId().equals(211L)).findFirst().orElseThrow();
        assertThat(deR11.getPuntaje()).isEqualByComparingTo("4");
        assertThat(deR11.getCumpleSenalCero()).isFalse();
    }

    @Test
    @DisplayName("Recalificar por criterios guarda notas, nota y grupo, y no toca la etapa ni avisa a nadie")
    void recalificarNoMueveNiAvisa() {
        postulacion.setVacanteId(13L);
        postulacion.setOrganizacionId(1L);
        postulacion.setEstadoCodigo("PERFIL_POR_CONFIRMAR");
        postulacion.setGrupoPrioridad("NO_PRIORIZADO");
        when(vacantes.findById(13L)).thenReturn(Optional.of(
                com.renaser.ai.ai_engine.vacante.entity.Vacante.builder().id(13L)
                        .versionPesosId(2L).puestoId(4L).build()));
        when(puestos.findById(4L)).thenReturn(Optional.of(
                com.renaser.ai.ai_engine.vacante.entity.Puesto.builder().id(4L)
                        .nivelPuestoCodigo("SUPERVISION").build()));
        lenient().when(evaluaciones.findById(EVALUACION)).thenReturn(Optional.of(
                com.renaser.ai.ai_engine.perfilintegral.entity.Evaluacion.builder()
                        .id(EVALUACION).estado("TERMINADA").build()));
        when(pesosComponente.findByVersionPesosId(2L)).thenReturn(List.of(
                com.renaser.ai.ai_engine.pesos.entity.PesoComponentePerfil.builder()
                        .componente("EVALUACION").peso(new BigDecimal("100")).build()));
        // Antes: 40. Después de recalificar, el resumen de lo cerrado y las abiertas dan 70.
        com.renaser.ai.ai_engine.perfilintegral.entity.NotaEtapa fila =
                com.renaser.ai.ai_engine.perfilintegral.entity.NotaEtapa.builder()
                        .postulacionId(POSTULACION).etapaCodigo("PERFIL_INTEGRAL")
                        .puntaje(new BigDecimal("40")).build();
        when(notasEtapa.findByPostulacionIdAndEtapaCodigo(POSTULACION, "PERFIL_INTEGRAL"))
                .thenAnswer(i -> Optional.of(com.renaser.ai.ai_engine.perfilintegral.entity.NotaEtapa
                        .builder().puntaje(fila.getPuntaje()).build()))
                .thenAnswer(i -> Optional.of(fila));
        when(notasEtapa.save(any())).thenAnswer(i -> {
            fila.setPuntaje(((com.renaser.ai.ai_engine.perfilintegral.entity.NotaEtapa) i.getArgument(0))
                    .getPuntaje());
            return i.getArgument(0);
        });
        when(calificacion.resumenDeLoCerrado(POSTULACION)).thenReturn(
                new com.renaser.ai.ai_engine.perfilintegral.service.ServicioCalificacion.ResumenCerrado(
                        new BigDecimal("70"), 10));
        when(notasRespuesta.findByRespuestaId(any())).thenReturn(Optional.empty());
        when(parametros.entero(any(), any(), org.mockito.ArgumentMatchers.anyInt())).thenReturn(80, 65);

        var hecha = puente.recalificarPorCriterios(POSTULACION, 99L, new ResultadoEvaluador(List.of(
                nota(211L, false, true, true, true, true),
                nota(218L, false, true, true, true, true))));

        assertThat(hecha.antes().notaPerfil()).isEqualByComparingTo("40");
        assertThat(hecha.antes().grupo()).isEqualTo("NO_PRIORIZADO");
        assertThat(hecha.despues().notaPerfil()).isEqualByComparingTo("70");
        assertThat(hecha.despues().grupo()).isEqualTo("POTENCIAL_CON_RIESGO");
        assertThat(hecha.despues().estado()).isEqualTo("PERFIL_POR_CONFIRMAR");
        verify(notasRespuesta, org.mockito.Mockito.times(2)).save(any());
        // Ni transición (ni correo, ni WhatsApp, que salen de ellas) ni aviso al pase automático.
        org.mockito.Mockito.verifyNoInteractions(maquina, avisos);
    }

    @Test
    @DisplayName("Recalificar por criterios se niega con un banco que no es CRITERIOS")
    void recalificarSoloCriterios() {
        when(calificacionCriterios.metodoDe(postulacion)).thenReturn("PUNTOS");

        assertThatThrownBy(() -> puente.recalificarPorCriterios(POSTULACION, 99L,
                new ResultadoEvaluador(List.of())))
                .isInstanceOf(IllegalStateException.class);
        verify(notasRespuesta, never()).save(any());
    }

    @Test
    @DisplayName("El JSON del agente se lee con la cita de la señal, y sin ella queda nula (el formato anterior)")
    void elJsonTraeLaCitaDeLaSenal() {
        tools.jackson.databind.json.JsonMapper json = tools.jackson.databind.json.JsonMapper.builder().build();

        ResultadoEvaluador conCita = json.readValue("""
                {"notas":[{"respuestaId":218,"explicacion":"x","evidenciaCitada":"y","confianza":80,
                 "cumpleSenalCero":true,"c1Episodio":false,"c2Autoria":false,"c3Dato":false,
                 "c4Incomodidad":false,"evidenciaSenalCero":"Lo dejaría pasar."}]}
                """, ResultadoEvaluador.class);
        ResultadoEvaluador sinCita = json.readValue("""
                {"notas":[{"respuestaId":218,"explicacion":"x","evidenciaCitada":"y","confianza":80,
                 "cumpleSenalCero":true,"c1Episodio":false,"c2Autoria":false,"c3Dato":false,
                 "c4Incomodidad":false}]}
                """, ResultadoEvaluador.class);

        assertThat(conCita.notas().get(0).evidenciaSenalCero()).isEqualTo("Lo dejaría pasar.");
        assertThat(sinCita.notas().get(0).evidenciaSenalCero()).isNull();
    }

    @Test
    @DisplayName("El cuestionario técnico sigue como antes: su señal de 0 se aplica sin cita")
    void tecnicoAplicaLaSenalSinCita() {
        postulacion.setEvaluacionTecnicaId(EVALUACION);
        when(notasRespuesta.findByRespuestaId(any())).thenReturn(Optional.empty());

        puente.guardarNotasTecnicas(POSTULACION, 77L, new ResultadoEvaluador(List.of(
                nota(211L, false, true, true, true, true),
                nota(218L, true, true, true, true, true))));

        ArgumentCaptor<NotaRespuesta> guardadas = ArgumentCaptor.forClass(NotaRespuesta.class);
        verify(notasRespuesta, org.mockito.Mockito.times(2)).save(guardadas.capture());
        NotaRespuesta deR18 = guardadas.getAllValues().stream()
                .filter(n -> n.getRespuestaId().equals(218L)).findFirst().orElseThrow();
        assertThat(deR18.getPuntaje()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(deR18.getCumpleSenalCero()).isTrue();
        assertThat(deR18.getExplicacion()).doesNotContain("La señal de 0 no se aplicó");
    }

    // ============ A quién alcanza la recalificación de los bancos CAZATALENTOS ============

    private static final Long VACANTE = 13L;

    private com.renaser.ai.ai_engine.vacante.entity.Vacante vacante(Long id, String origen,
                                                                   java.time.Instant archivada) {
        return com.renaser.ai.ai_engine.vacante.entity.Vacante.builder().id(id).titulo("Supervisor")
                .estado("PUBLICADA").origenPreguntas(origen).archivadaEn(archivada).build();
    }

    private Postulacion otra(Long id, Long vacanteId, String estado) {
        return Postulacion.builder().id(id).vacanteId(vacanteId).evaluacionId(900L + id)
                .estadoCodigo(estado).build();
    }

    /** La postulación de la clase lista para recalificar: entregada, con retrato y notas de la IA. */
    private void entregadaConRetratoYNotasDeLaIa() {
        postulacion.setVacanteId(VACANTE);
        postulacion.setOrganizacionId(2L);
        postulacion.setEstadoCodigo("PERFIL_POR_CONFIRMAR");
        postulacion.setGrupoPrioridad("NO_PRIORIZADO");
        lenient().when(estadosPostulacion.findAllByOrderByOrden()).thenReturn(List.of(
                com.renaser.ai.ai_engine.postulacion.entity.EstadoPostulacion.builder()
                        .codigo("PERFIL_POR_CONFIRMAR").esFinal(false).build(),
                com.renaser.ai.ai_engine.postulacion.entity.EstadoPostulacion.builder()
                        .codigo("CERRADA").esFinal(true).build()));
        lenient().when(evaluaciones.findById(EVALUACION)).thenReturn(Optional.of(
                com.renaser.ai.ai_engine.perfilintegral.entity.Evaluacion.builder()
                        .id(EVALUACION).estado("TERMINADA").build()));
        lenient().when(perfiles.findByPostulacionId(POSTULACION)).thenReturn(Optional.of(
                com.renaser.ai.ai_engine.perfilintegral.entity.PerfilTalento.builder().id(5L).build()));
        // R11 calificada por la IA (ejecución 700); R18 ajustada a mano: no cuenta como de la IA.
        lenient().when(notasRespuesta.findByRespuestaIdIn(anyList())).thenReturn(List.of(
                NotaRespuesta.builder().respuestaId(211L).puntaje(new BigDecimal("2"))
                        .ejecucionIaId(700L).c1Episodio(true).c2Autoria(true).c3Dato(false)
                        .c4Incomodidad(false).cumpleSenalCero(false).build(),
                NotaRespuesta.builder().respuestaId(218L).puntaje(new BigDecimal("3"))
                        .ejecucionIaId(701L).ajustadaPorUsuarioId(9L).build()));
        lenient().when(notasEtapa.findByPostulacionIdAndEtapaCodigo(POSTULACION, "PERFIL_INTEGRAL"))
                .thenReturn(Optional.of(com.renaser.ai.ai_engine.perfilintegral.entity.NotaEtapa.builder()
                        .puntaje(new BigDecimal("31")).build()));
        lenient().when(maquina.sigueEnLaEtapa(postulacion, "PERFIL_INTEGRAL")).thenReturn(true);
    }

    @Test
    @DisplayName("La lista: solo vacantes abiertas con el banco de su nivel, sin archivar y sin contratados; dentro, solo quien sigue en curso")
    void laListaFiltraVacantesYPostulaciones() {
        entregadaConRetratoYNotasDeLaIa();
        var abierta = vacante(VACANTE, "NIVEL", null);
        var archivada = vacante(14L, "NIVEL", java.time.Instant.now());
        var propias = vacante(15L, "PROPIAS", null);
        var conContratado = vacante(16L, "NIVEL", null);
        when(vacantes.findByEstadoAndEliminadaEnIsNullOrderByPublicadaEnDesc("PUBLICADA"))
                .thenReturn(List.of(abierta, archivada, propias, conContratado));
        when(postulaciones.findByVacanteIdOrderByCreadoEnDesc(VACANTE))
                .thenReturn(List.of(postulacion, otra(2L, VACANTE, "CERRADA")));
        when(postulaciones.findByVacanteIdOrderByCreadoEnDesc(16L))
                .thenReturn(List.of(otra(3L, 16L, "CONTRATADO"), otra(4L, 16L, "PERFIL_POR_CONFIRMAR")));

        var lista = puente.candidatasPorCriterios(null);

        assertThat(lista).hasSize(1);
        var c = lista.get(0);
        assertThat(c.postulacionId()).isEqualTo(POSTULACION);
        assertThat(c.organizacionId()).isEqualTo(2L);
        assertThat(c.vacanteId()).isEqualTo(VACANTE);
        assertThat(c.vacante()).isEqualTo("Supervisor");
        assertThat(c.sigueEnElPerfil()).isTrue();
        assertThat(c.notaPerfil()).isEqualByComparingTo("31");
        assertThat(c.grupo()).isEqualTo("NO_PRIORIZADO");
        assertThat(c.abiertas()).isEqualTo(2);
        // Lo ajustado a mano no hace a nadie recalificable ni cuenta para saber si está al día.
        assertThat(c.ejecucionesDeLaIa()).containsExactly(700L);
        org.mockito.Mockito.verify(postulaciones, never()).findByVacanteIdOrderByCreadoEnDesc(14L);
        org.mockito.Mockito.verify(postulaciones, never()).findByVacanteIdOrderByCreadoEnDesc(15L);
    }

    @Test
    @DisplayName("La lista con «vacantes» solo mira esas")
    void laListaConVacantesSoloMiraEsas() {
        when(vacantes.findByEstadoAndEliminadaEnIsNullOrderByPublicadaEnDesc("PUBLICADA"))
                .thenReturn(List.of(vacante(VACANTE, "NIVEL", null)));
        when(estadosPostulacion.findAllByOrderByOrden()).thenReturn(List.of());

        assertThat(puente.candidatasPorCriterios(java.util.Set.of(99L))).isEmpty();
        org.mockito.Mockito.verify(postulaciones, never()).findByVacanteIdOrderByCreadoEnDesc(any());
    }

    @Test
    @DisplayName("Una a una: entra con la evaluación entregada, retrato y notas de la IA")
    void unaAUnaEntra() {
        entregadaConRetratoYNotasDeLaIa();
        when(vacantes.findById(VACANTE)).thenReturn(Optional.of(vacante(VACANTE, "NIVEL", null)));
        when(postulaciones.findByVacanteIdOrderByCreadoEnDesc(VACANTE)).thenReturn(List.of(postulacion));

        assertThat(puente.candidataPorCriterios(POSTULACION)).get()
                .extracting(c -> c.ejecucionesDeLaIa()).isEqualTo(java.util.Set.of(700L));
    }

    @Test
    @DisplayName("Una a una: no entra si la vacante no existe, está cerrada, eliminada o ya contrató")
    void unaAUnaPorLaVacante() {
        entregadaConRetratoYNotasDeLaIa();
        when(vacantes.findById(VACANTE)).thenReturn(Optional.empty());
        assertThat(puente.candidataPorCriterios(POSTULACION)).isEmpty();

        var cerrada = vacante(VACANTE, "NIVEL", null);
        cerrada.setEstado("CERRADA");
        when(vacantes.findById(VACANTE)).thenReturn(Optional.of(cerrada));
        assertThat(puente.candidataPorCriterios(POSTULACION)).isEmpty();

        var eliminada = vacante(VACANTE, "NIVEL", null);
        eliminada.setEliminadaEn(java.time.Instant.now());
        when(vacantes.findById(VACANTE)).thenReturn(Optional.of(eliminada));
        assertThat(puente.candidataPorCriterios(POSTULACION)).isEmpty();

        when(vacantes.findById(VACANTE)).thenReturn(Optional.of(vacante(VACANTE, "NIVEL", null)));
        when(postulaciones.findByVacanteIdOrderByCreadoEnDesc(VACANTE))
                .thenReturn(List.of(postulacion, otra(2L, VACANTE, "CONTRATADO")));
        assertThat(puente.candidataPorCriterios(POSTULACION)).isEmpty();
    }

    @Test
    @DisplayName("Una a una: no entra en estado final, sin CRITERIOS, sin entregar, sin retrato, sin abiertas o sin notas de la IA")
    void unaAUnaPorLaPostulacion() {
        entregadaConRetratoYNotasDeLaIa();
        when(vacantes.findById(VACANTE)).thenReturn(Optional.of(vacante(VACANTE, "NIVEL", null)));
        when(postulaciones.findByVacanteIdOrderByCreadoEnDesc(VACANTE)).thenReturn(List.of(postulacion));

        postulacion.setEstadoCodigo("CERRADA");
        assertThat(puente.candidataPorCriterios(POSTULACION)).isEmpty();
        postulacion.setEstadoCodigo("PERFIL_POR_CONFIRMAR");

        when(calificacionCriterios.metodoDe(postulacion)).thenReturn("PUNTOS");
        assertThat(puente.candidataPorCriterios(POSTULACION)).isEmpty();
        when(calificacionCriterios.metodoDe(postulacion)).thenReturn("CRITERIOS");

        when(evaluaciones.findById(EVALUACION)).thenReturn(Optional.of(
                com.renaser.ai.ai_engine.perfilintegral.entity.Evaluacion.builder()
                        .id(EVALUACION).estado("EN_CURSO").build()));
        assertThat(puente.candidataPorCriterios(POSTULACION)).isEmpty();
        when(evaluaciones.findById(EVALUACION)).thenReturn(Optional.of(
                com.renaser.ai.ai_engine.perfilintegral.entity.Evaluacion.builder()
                        .id(EVALUACION).estado("TERMINADA").build()));

        when(perfiles.findByPostulacionId(POSTULACION)).thenReturn(Optional.empty());
        assertThat(puente.candidataPorCriterios(POSTULACION)).isEmpty();
        when(perfiles.findByPostulacionId(POSTULACION)).thenReturn(Optional.of(
                com.renaser.ai.ai_engine.perfilintegral.entity.PerfilTalento.builder().id(5L).build()));

        // Todo ajustado a mano: nada que recalificar.
        when(notasRespuesta.findByRespuestaIdIn(anyList())).thenReturn(List.of(
                NotaRespuesta.builder().respuestaId(211L).ejecucionIaId(700L).ajustadaPorUsuarioId(9L).build()));
        assertThat(puente.candidataPorCriterios(POSTULACION)).isEmpty();

        // Sin abiertas con texto.
        when(respuestas.findByEvaluacionId(EVALUACION)).thenReturn(List.of());
        assertThat(puente.candidataPorCriterios(POSTULACION)).isEmpty();

        // Sin evaluación.
        postulacion.setEvaluacionId(null);
        assertThat(puente.candidataPorCriterios(POSTULACION)).isEmpty();
    }

    @Test
    @DisplayName("La foto de antes trae cada abierta con su pregunta, sus criterios y si se ajustó a mano")
    void laFotoDeAntesTraeLasRespuestas() {
        entregadaConRetratoYNotasDeLaIa();
        when(vacantes.findById(VACANTE)).thenReturn(Optional.of(
                com.renaser.ai.ai_engine.vacante.entity.Vacante.builder().id(VACANTE)
                        .versionPesosId(2L).puestoId(4L).build()));
        when(puestos.findById(4L)).thenReturn(Optional.of(
                com.renaser.ai.ai_engine.vacante.entity.Puesto.builder().id(4L)
                        .nivelPuestoCodigo("SUPERVISION").build()));
        when(notasRespuesta.findByRespuestaId(any())).thenReturn(Optional.empty());
        when(pesosComponente.findByVersionPesosId(2L)).thenReturn(List.of(
                com.renaser.ai.ai_engine.pesos.entity.PesoComponentePerfil.builder()
                        .componente("EVALUACION").peso(new BigDecimal("100")).build()));
        when(calificacion.resumenDeLoCerrado(POSTULACION)).thenReturn(
                new com.renaser.ai.ai_engine.perfilintegral.service.ServicioCalificacion.ResumenCerrado(
                        new BigDecimal("70"), 10));
        when(parametros.entero(any(), any(), org.mockito.ArgumentMatchers.anyInt())).thenReturn(80, 65);

        var hecha = puente.recalificarPorCriterios(POSTULACION, 99L, new ResultadoEvaluador(List.of(
                nota(211L, false, true, true, true, true),
                nota(218L, false, true, true, true, true))));

        var antes = hecha.antes();
        assertThat(antes.estado()).isEqualTo("PERFIL_POR_CONFIRMAR");
        assertThat(antes.respuestas()).hasSize(2);
        var deR11 = antes.respuestas().get(0);
        assertThat(deR11.respuestaId()).isEqualTo(211L);
        assertThat(deR11.pregunta()).isEqualTo("R11");
        assertThat(deR11.puntaje()).isEqualByComparingTo("2");
        assertThat(deR11.c1Episodio()).isTrue();
        assertThat(deR11.c3Dato()).isFalse();
        assertThat(deR11.ajustadaAMano()).isFalse();
        assertThat(antes.respuestas().get(1).ajustadaAMano()).isTrue();
        verifyNoMoreTransiciones();
    }

    private void verifyNoMoreTransiciones() {
        org.mockito.Mockito.verifyNoInteractions(avisos);
        org.mockito.Mockito.verify(maquina, never()).transicionar(any(), any(), any(), any(),
                org.mockito.ArgumentMatchers.anyBoolean(), org.mockito.ArgumentMatchers.anyBoolean(), any());
    }
}
