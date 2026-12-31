package com.renaser.ai.ai_engine.informe.service;

import com.renaser.ai.ai_engine.informe.service.OrdenDeLaVacante.Orden;
import com.renaser.ai.ai_engine.informe.service.OrdenDeLaVacante.Puesto;
import com.renaser.ai.ai_engine.perfilintegral.dto.DtosPerfilIntegral.FilaRanking;
import com.renaser.ai.ai_engine.perfilintegral.dto.DtosPerfilIntegral.RankingVacante;
import com.renaser.ai.ai_engine.perfilintegral.entity.NotaEtapa;
import com.renaser.ai.ai_engine.perfilintegral.repository.NotaEtapaRepository;
import com.renaser.ai.ai_engine.perfilintegral.service.ServicioPerfilIntegralPanel;
import com.renaser.ai.ai_engine.vacante.service.RecorridoDeLaVacante;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * El orden único de Informes y del informe general. Lo más delicado es lo que NO cambia: en una
 * vacante de Perfil Integral y prueba tiene que ser el mismo que antes de esta regla.
 */
@DisplayName("El orden de los postulantes de una vacante")
class OrdenDeLaVacanteTest {

    private static final Long VACANTE = 5L;
    private static final String PERFIL = "PERFIL_INTEGRAL";
    private static final String PRUEBA = "PRUEBA_PUESTO";
    private static final String SIMULACION = "SIMULACION";
    private static final String VALIDACION = "VALIDACION";

    private final ServicioPerfilIntegralPanel tandas = mock(ServicioPerfilIntegralPanel.class);
    private final NotaEtapaRepository notasEtapa = mock(NotaEtapaRepository.class);
    private final RecorridoDeLaVacante recorridos = mock(RecorridoDeLaVacante.class);

    /** Un postulante de mentira: sus notas, o nulo donde no tiene. */
    private record P(Long id, Integer cv, Integer perfil, Integer prueba, Integer simulacion) {

        private static P de(long id, Integer cv, Integer perfil, Integer prueba, Integer simulacion) {
            return new P(id, cv, perfil, prueba, simulacion);
        }
    }

    @BeforeEach
    void conPrueba() {
        when(recorridos.tiene(anyLong(), eq(PRUEBA))).thenReturn(true);
    }

    @Nested
    @DisplayName("AC-04 · Con Simulación o Validación")
    class ConMasEtapas {

        @Test
        @DisplayName("la Simulación cuenta con su peso y va primero quien tiene más etapas; a quien no llegó no le resta")
        void cuentaLaSimulacion() {
            vacante(pesos(40, 40, 20), P.de(1, 70, 90, 90, null), P.de(2, 70, 70, 80, 60), P.de(3, 70, 70, 80, 90));

            Orden orden = orden();

            // La 1 tiene la ponderada más alta, pero le falta la Simulación: no se compara como igual.
            assertThat(orden.filas()).extracting(OrdenDeLaVacanteTest::id, Puesto::hechas, Puesto::ponderada)
                    .containsExactly(tuple(3L, 3, new BigDecimal("78.00")), tuple(2L, 3, new BigDecimal("72.00")),
                            tuple(1L, 2, new BigDecimal("90.00")));
            assertThat(orden.pesos().keySet()).containsExactly(PERFIL, PRUEBA, SIMULACION);
            assertThat(orden.masAllaDeLaPrueba()).isTrue();
        }

        @Test
        @DisplayName("a igual ponderada decide la etapa más avanzada, después la anterior y al final el CV")
        void desempates() {
            vacante(pesos(40, 40, 20), P.de(1, 60, 80, 70, 70), P.de(2, 60, 70, 80, 70), P.de(3, 60, 75, 65, 90),
                    P.de(4, 90, 70, 80, 70));

            // Las cuatro ponderan 74: la 3 gana por la Simulación; la 2 y la 4 por la prueba, y entre
            // ellas decide el CV.
            assertThat(orden().filas()).extracting(Puesto::ponderada).containsOnly(new BigDecimal("74.00"));
            assertThat(orden().filas()).extracting(OrdenDeLaVacanteTest::id).containsExactly(3L, 4L, 2L, 1L);
        }

        @Test
        @DisplayName("la nota combinada del visor sale con dos etapas o más; quien no tiene ninguna va al final")
        void combinadaYSinNotas() {
            vacante(pesos(40, 40, 20), P.de(1, null, null, null, null), P.de(2, 60, 70, null, null),
                    P.de(3, 60, 75, 65, 90));

            assertThat(orden().filas()).extracting(OrdenDeLaVacanteTest::id, Puesto::combinada)
                    .containsExactly(tuple(3L, new BigDecimal("74.00")), tuple(2L, null), tuple(1L, null));
            assertThat(orden().filas().getLast().ponderada()).isNull();
        }

        @Test
        @DisplayName("una nota de una etapa que no pesa en la vacante no cuenta ni cambia la regla")
        void laQueNoPesa() {
            vacante(pesos(50, 50, 0), P.de(1, 70, 80, 80, 10), P.de(2, 70, 90, 90, null));

            assertThat(orden().filas()).extracting(OrdenDeLaVacanteTest::id).containsExactly(2L, 1L);
            assertThat(orden().filas().getLast().hechas()).isEqualTo(2);
        }

        @Test
        @DisplayName("una vacante con Simulación en la que nadie ha llegado a ella sigue en el orden de siempre")
        void nadieHaLlegado() {
            vacante(pesos(40, 40, 20), P.de(1, 70, null, null, null), P.de(2, 70, 60, 50, null),
                    P.de(3, 70, 99, null, null));

            // La 1 va antes que la 3 porque así van en el ranking, como antes.
            assertThat(orden().filas()).extracting(OrdenDeLaVacanteTest::id).containsExactly(2L, 1L, 3L);
            assertThat(orden().masAllaDeLaPrueba()).isFalse();
        }
    }

    @Nested
    @DisplayName("AC-03 · Perfil Integral y prueba: el mismo orden que antes")
    class ComoAntes {

        @ParameterizedTest
        @ValueSource(longs = {1, 7, 42, 2026, 31337})
        @DisplayName("con doscientas vacantes al azar, el orden es idéntico al de la regla anterior")
        void igualQueAntes(long semilla) {
            Random azar = new Random(semilla);
            for (int v = 0; v < 40; v++) {
                P[] gente = new P[2 + azar.nextInt(14)];
                for (int i = 0; i < gente.length; i++) {
                    // Pocas notas distintas: así hay muchos empates, que es donde se rompería.
                    gente[i] = P.de(i + 1L, alguna(azar, 5), alguna(azar, 4), alguna(azar, 2), null);
                }
                boolean conPrueba = azar.nextInt(4) > 0;
                when(recorridos.tiene(anyLong(), eq(PRUEBA))).thenReturn(conPrueba);
                vacante(azar.nextInt(5) == 0 ? Map.of() : conPrueba ? pesos(40, 60, 0) : pesos(100, 0, 0), gente);

                assertThat(orden().filas()).extracting(OrdenDeLaVacanteTest::id)
                        .as("semilla %s, vacante %s", semilla, v).isEqualTo(laReglaAnterior(gente, conPrueba));
            }
        }

        private Integer alguna(Random azar, int deCada) {
            return azar.nextInt(deCada) == 0 ? null : 60 + 10 * azar.nextInt(4);
        }

        /** Copia congelada de la regla que tenía Informes hasta la V100. No se toca: es la referencia. */
        private List<Long> laReglaAnterior(P[] gente, boolean conPrueba) {
            Map<Long, BigDecimal> combinadas = tandas.ponderadosDeLoRendido(null, VACANTE);
            List<P> arriba = new ArrayList<>();
            List<P> debajo = new ArrayList<>();
            for (P p : gente) {
                boolean conNotas = conPrueba ? p.cv() != null && p.perfil() != null && p.prueba() != null
                        && combinadas.get(p.id()) != null : p.perfil() != null;
                (conNotas ? arriba : debajo).add(p);
            }
            if (conPrueba) {
                arriba.sort(Comparator.comparing((P p) -> combinadas.get(p.id()), Comparator.reverseOrder())
                        .thenComparing(P::prueba, Comparator.reverseOrder())
                        .thenComparing(P::perfil, Comparator.reverseOrder()));
            } else {
                arriba.sort(Comparator.comparing(P::perfil, Comparator.reverseOrder())
                        .thenComparing(P::cv, Comparator.nullsLast(Comparator.reverseOrder())));
            }
            arriba.addAll(debajo);
            return arriba.stream().map(P::id).toList();
        }
    }

    @Test
    @DisplayName("sin nadie en el ranking no se pregunta por pesos ni notas")
    void vacia() {
        vacante(pesos(40, 60, 0));

        assertThat(orden().filas()).isEmpty();
        assertThat(orden().pesos()).isEmpty();
    }

    @Test
    @DisplayName("sin pesos no hay ponderada y queda el orden del ranking")
    void sinPesos() {
        vacante(Map.of(), P.de(1, 60, 60, 60, 60), P.de(2, 90, 90, 90, 90));

        assertThat(orden().filas()).extracting(OrdenDeLaVacanteTest::id, Puesto::ponderada)
                .containsExactly(tuple(1L, null), tuple(2L, null));
    }

    // ================================================================== ayudas

    private Orden orden() {
        return new OrdenDeLaVacante(tandas, notasEtapa, recorridos).de(null, VACANTE);
    }

    private static Long id(Puesto p) {
        return p.fila().postulacionId();
    }

    private static Map<String, BigDecimal> pesos(int perfil, int prueba, int simulacion) {
        Map<String, BigDecimal> pesos = new LinkedHashMap<>();
        pesos.put(PERFIL, BigDecimal.valueOf(perfil));
        pesos.put(PRUEBA, BigDecimal.valueOf(prueba));
        pesos.put(SIMULACION, BigDecimal.valueOf(simulacion));
        pesos.values().removeIf(p -> p.signum() == 0);
        return pesos;
    }

    private void vacante(Map<String, BigDecimal> pesos, P... gente) {
        List<FilaRanking> filas = new ArrayList<>();
        List<NotaEtapa> notas = new ArrayList<>();
        Map<Long, BigDecimal> combinadas = new HashMap<>();
        for (P p : gente) {
            FilaRanking fila = mock(FilaRanking.class);
            when(fila.postulacionId()).thenReturn(p.id());
            when(fila.notaCurriculum()).thenReturn(grande(p.cv()));
            when(fila.notaEtapa()).thenReturn(grande(p.perfil()));
            filas.add(fila);
            sumar(notas, p.id(), PERFIL, p.perfil());
            sumar(notas, p.id(), PRUEBA, p.prueba());
            sumar(notas, p.id(), SIMULACION, p.simulacion());
            // Empezada y sin calificar: no es una nota.
            notas.add(NotaEtapa.builder().postulacionId(p.id()).etapaCodigo(VALIDACION).build());
            combinada(pesos, p).ifPresent(c -> combinadas.put(p.id(), c));
        }
        RankingVacante ranking = mock(RankingVacante.class);
        when(ranking.filas()).thenReturn(filas);
        when(tandas.ranking(any(), eq(VACANTE))).thenReturn(ranking);
        when(tandas.pesosDeLasEtapas(any(), eq(VACANTE))).thenReturn(pesos);
        when(tandas.ponderadosDeLoRendido(any(), eq(VACANTE))).thenReturn(combinadas);
        when(notasEtapa.findByPostulacionIdIn(anyList())).thenReturn(notas);
        when(notasEtapa.findByPostulacionIdInAndEtapaCodigo(anyList(), eq(PRUEBA)))
                .thenReturn(notas.stream().filter(n -> PRUEBA.equals(n.getEtapaCodigo())).toList());
    }

    /** El ponderado de lo rendido del ranking: Perfil y prueba por su peso, entre lo que pesan. */
    private static java.util.Optional<BigDecimal> combinada(Map<String, BigDecimal> pesos, P p) {
        BigDecimal suma = BigDecimal.ZERO;
        BigDecimal pesan = BigDecimal.ZERO;
        for (var nota : List.of(new Object[]{PERFIL, p.perfil()}, new Object[]{PRUEBA, p.prueba()})) {
            BigDecimal peso = pesos.get((String) nota[0]);
            if (nota[1] != null && peso != null) {
                suma = suma.add(grande((Integer) nota[1]).multiply(peso));
                pesan = pesan.add(peso);
            }
        }
        return pesan.signum() == 0 ? java.util.Optional.empty()
                : java.util.Optional.of(suma.divide(pesan, 2, RoundingMode.HALF_UP));
    }

    private static void sumar(List<NotaEtapa> notas, Long id, String etapa, Integer nota) {
        if (nota != null) {
            notas.add(NotaEtapa.builder().postulacionId(id).etapaCodigo(etapa).puntaje(grande(nota)).build());
        }
    }

    private static BigDecimal grande(Integer nota) {
        return nota == null ? null : BigDecimal.valueOf(nota);
    }
}
