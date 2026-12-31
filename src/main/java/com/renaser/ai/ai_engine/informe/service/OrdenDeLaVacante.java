package com.renaser.ai.ai_engine.informe.service;

import com.renaser.ai.ai_engine.perfilintegral.dto.DtosPerfilIntegral.FilaRanking;
import com.renaser.ai.ai_engine.perfilintegral.dto.DtosPerfilIntegral.RankingVacante;
import com.renaser.ai.ai_engine.perfilintegral.entity.NotaEtapa;
import com.renaser.ai.ai_engine.perfilintegral.repository.NotaEtapaRepository;
import com.renaser.ai.ai_engine.perfilintegral.service.ServicioPerfilIntegralPanel;
import com.renaser.ai.ai_engine.seguridad.dto.ContextoUsuario;
import com.renaser.ai.ai_engine.vacante.service.RecorridoDeLaVacante;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * En qué orden van los postulantes de una vacante: el único orden, el del visor de Informes, el de
 * su .zip y el del informe general.
 *
 * <p><b>Cuentan todas las etapas con nota a las que llegó cada persona</b> —Perfil Integral, prueba
 * del puesto, Simulación y Validación—, con el peso de cada una en la vacante; el de las que le
 * faltan se reparte entre las que tiene. Primero va quien tiene más etapas calificadas; a igual
 * número, la ponderada más alta; y a igual ponderada, la nota de la etapa más avanzada, después la
 * de la anterior. La nota del CV solo desempata al final.
 *
 * <p><b>Mientras nadie tenga nota más allá de la prueba, el orden es el de siempre</b>: arriba
 * quienes tienen las tres notas (CV, evaluación y prueba), por el ponderado de lo rendido del
 * RF-155, y debajo los demás en el orden del ranking; sin Prueba en el recorrido, por la nota del
 * Perfil Integral. Así el orden de una vacante de Perfil y prueba no cambió al llegar esta regla.
 *
 * <p>Una vacante sin pesos de etapa no tiene ponderada: queda en el orden del ranking.
 *
 * <p>⚠️ <b>Se calcula con todas las notas aunque quien mira no pueda ver alguna</b>: el orden es el
 * mismo para todos, y quien lo enseña tapa la nota que no se ve.
 */
public final class OrdenDeLaVacante {

    private static final String PERFIL = "PERFIL_INTEGRAL";
    private static final String PRUEBA = "PRUEBA_PUESTO";
    private static final Set<String> LAS_DE_SIEMPRE = Set.of(PERFIL, PRUEBA);

    private final ServicioPerfilIntegralPanel tandas;
    private final NotaEtapaRepository notasEtapa;
    private final RecorridoDeLaVacante recorridos;

    /** @param recorridos nulo en las pruebas que no lo necesitan: la vacante tiene la prueba. */
    public OrdenDeLaVacante(ServicioPerfilIntegralPanel tandas, NotaEtapaRepository notasEtapa,
                            RecorridoDeLaVacante recorridos) {
        this.tandas = tandas;
        this.notasEtapa = notasEtapa;
        this.recorridos = recorridos;
    }

    /**
     * Un postulante con lo que decide su lugar.
     *
     * @param notas     la nota de cada etapa que cuenta y a la que llegó, en el orden del recorrido
     * @param ponderada la ponderada de esas etapas, sobre 100; nula sin pesos o sin ninguna nota
     * @param combinada lo que se enseña como nota combinada en el visor: nula mientras le falten
     *                  las tres notas con las que se combina
     */
    public record Puesto(FilaRanking fila, Map<String, BigDecimal> notas, BigDecimal ponderada,
                         BigDecimal combinada) {

        public BigDecimal nota(String etapa) {
            return notas.get(etapa);
        }

        /** Cuántas de las etapas que cuentan tiene calificadas. */
        public int hechas() {
            return notas.size();
        }
    }

    /**
     * @param pesos cuánto pesa cada etapa que cuenta, sin repartir, en el orden del recorrido; vacío
     *              si la vacante no tiene pesos de etapa
     */
    public record Orden(RankingVacante ranking, Map<String, BigDecimal> pesos, List<Puesto> filas) {

        /** Si alguien ya tiene nota en una etapa posterior a la prueba: entonces cuentan todas. */
        public boolean masAllaDeLaPrueba() {
            return filas.stream().anyMatch(p -> cuentaMasAlla(p.notas()));
        }
    }

    private static boolean cuentaMasAlla(Map<String, BigDecimal> notas) {
        return !LAS_DE_SIEMPRE.containsAll(notas.keySet());
    }

    public Orden de(ContextoUsuario quien, Long vacanteId) {
        RankingVacante ranking = tandas.ranking(quien, vacanteId);
        List<Long> ids = ranking.filas().stream().map(FilaRanking::postulacionId).toList();
        if (ids.isEmpty()) {
            return new Orden(ranking, Map.of(), List.of());
        }
        Map<String, BigDecimal> pesos = tandas.pesosDeLasEtapas(quien, vacanteId);
        Map<Long, Map<String, BigDecimal>> notas = pesos.isEmpty() ? Map.of()
                : porPostulacion(notasEtapa.findByPostulacionIdIn(ids), pesos);
        if (notas.values().stream().anyMatch(OrdenDeLaVacante::cuentaMasAlla)) {
            return new Orden(ranking, pesos, conTodasLasEtapas(ranking, notas, pesos));
        }
        if (recorridos != null && !recorridos.tiene(vacanteId, PRUEBA)) {
            return new Orden(ranking, pesos, porLaNotaDelPerfil(ranking, pesos));
        }
        Map<Long, BigDecimal> pruebas = notasEtapa.findByPostulacionIdInAndEtapaCodigo(ids, PRUEBA).stream()
                .filter(n -> n.getPuntaje() != null)
                .collect(Collectors.toMap(NotaEtapa::getPostulacionId, NotaEtapa::getPuntaje, (a, b) -> a));
        return new Orden(ranking, pesos,
                porLaNotaCombinada(ranking, pruebas, tandas.ponderadosDeLoRendido(quien, vacanteId), pesos));
    }

    // ================================================================== las tres reglas

    /** Alguien llegó más allá de la prueba: más etapas primero y, a igual número, la ponderada. */
    static List<Puesto> conTodasLasEtapas(RankingVacante ranking, Map<Long, Map<String, BigDecimal>> notas,
                                          Map<String, BigDecimal> pesos) {
        List<Puesto> filas = new ArrayList<>();
        for (FilaRanking f : ranking.filas()) {
            Map<String, BigDecimal> suyas = notas.getOrDefault(f.postulacionId(), Map.of());
            BigDecimal ponderada = ponderar(suyas, pesos);
            filas.add(new Puesto(f, suyas, ponderada, suyas.size() > 1 ? ponderada : null));
        }
        Comparator<Puesto> regla = Comparator.comparing(Puesto::hechas, Comparator.reverseOrder())
                .thenComparing(Puesto::ponderada, deMayorAMenor());
        List<String> etapas = new ArrayList<>(pesos.keySet());
        for (int i = etapas.size() - 1; i >= 0; i--) {
            String etapa = etapas.get(i);
            regla = regla.thenComparing(p -> p.nota(etapa), deMayorAMenor());
        }
        // List.sort es estable: a igualdad completa se respeta el orden del ranking.
        filas.sort(regla.thenComparing(p -> p.fila().notaCurriculum(), deMayorAMenor()));
        return filas;
    }

    /**
     * El orden de Informes desde noviembre de 2026: arriba quienes tienen las tres notas, por la
     * combinada, luego por la de la prueba y luego por la del Perfil Integral; debajo, los demás en
     * el orden del ranking. Una prueba empezada sin calificar no es tercera nota.
     */
    static List<Puesto> porLaNotaCombinada(RankingVacante ranking, Map<Long, BigDecimal> pruebas,
                                           Map<Long, BigDecimal> combinadas, Map<String, BigDecimal> pesos) {
        List<Puesto> arriba = new ArrayList<>();
        List<Puesto> debajo = new ArrayList<>();
        for (FilaRanking f : ranking.filas()) {
            BigDecimal prueba = pruebas.get(f.postulacionId());
            BigDecimal combinada = combinadas == null ? null : combinadas.get(f.postulacionId());
            boolean lasTres = f.notaCurriculum() != null && f.notaEtapa() != null && prueba != null
                    && combinada != null;
            Map<String, BigDecimal> suyas = lasDeSiempre(f.notaEtapa(), prueba);
            Puesto p = new Puesto(f, suyas, ponderar(suyas, pesos), lasTres ? combinada : null);
            (lasTres ? arriba : debajo).add(p);
        }
        arriba.sort(Comparator.comparing(Puesto::combinada, Comparator.reverseOrder())
                .thenComparing(p -> p.nota(PRUEBA), Comparator.reverseOrder())
                .thenComparing(p -> p.nota(PERFIL), Comparator.reverseOrder()));
        arriba.addAll(debajo);
        return arriba;
    }

    /**
     * El orden de una vacante sin Prueba en su recorrido (V95): arriba quienes tienen la nota del
     * Perfil Integral, de mayor a menor —a igual nota, por la del CV—, y debajo los demás en el
     * orden del ranking.
     */
    static List<Puesto> porLaNotaDelPerfil(RankingVacante ranking, Map<String, BigDecimal> pesos) {
        List<Puesto> arriba = new ArrayList<>();
        List<Puesto> debajo = new ArrayList<>();
        for (FilaRanking f : ranking.filas()) {
            Map<String, BigDecimal> suyas = lasDeSiempre(f.notaEtapa(), null);
            (f.notaEtapa() != null ? arriba : debajo)
                    .add(new Puesto(f, suyas, ponderar(suyas, pesos), null));
        }
        arriba.sort(Comparator.comparing((Puesto p) -> p.nota(PERFIL), Comparator.reverseOrder())
                .thenComparing(p -> p.fila().notaCurriculum(), deMayorAMenor()));
        arriba.addAll(debajo);
        return arriba;
    }

    // ================================================================== las cuentas

    /**
     * La ponderada de las etapas con nota: cada nota por su peso, entre la suma de los pesos de esas
     * etapas. Dos decimales, como el ponderado del ranking. Nula si no hay ninguna que pese.
     */
    static BigDecimal ponderar(Map<String, BigDecimal> notas, Map<String, BigDecimal> pesos) {
        BigDecimal suma = BigDecimal.ZERO;
        BigDecimal pesan = BigDecimal.ZERO;
        for (Map.Entry<String, BigDecimal> e : notas.entrySet()) {
            BigDecimal peso = pesos.get(e.getKey());
            if (peso != null) {
                suma = suma.add(e.getValue().multiply(peso));
                pesan = pesan.add(peso);
            }
        }
        return pesan.signum() <= 0 ? null : suma.divide(pesan, 2, RoundingMode.HALF_UP);
    }

    private static Comparator<BigDecimal> deMayorAMenor() {
        return Comparator.nullsLast(Comparator.reverseOrder());
    }

    private static Map<String, BigDecimal> lasDeSiempre(BigDecimal perfil, BigDecimal prueba) {
        Map<String, BigDecimal> suyas = new LinkedHashMap<>();
        if (perfil != null) {
            suyas.put(PERFIL, perfil);
        }
        if (prueba != null) {
            suyas.put(PRUEBA, prueba);
        }
        return suyas;
    }

    /** Las notas de las etapas que cuentan, por postulación y en el orden del recorrido. */
    private static Map<Long, Map<String, BigDecimal>> porPostulacion(List<NotaEtapa> filas,
                                                                     Map<String, BigDecimal> pesos) {
        Map<Long, Map<String, BigDecimal>> sueltas = new HashMap<>();
        for (NotaEtapa n : filas) {
            if (n.getPuntaje() != null && pesos.containsKey(n.getEtapaCodigo())) {
                sueltas.computeIfAbsent(n.getPostulacionId(), id -> new HashMap<>())
                        .putIfAbsent(n.getEtapaCodigo(), n.getPuntaje());
            }
        }
        Map<Long, Map<String, BigDecimal>> salida = new HashMap<>();
        sueltas.forEach((id, suyas) -> {
            Map<String, BigDecimal> enOrden = new LinkedHashMap<>();
            pesos.keySet().stream().filter(suyas::containsKey).forEach(e -> enOrden.put(e, suyas.get(e)));
            salida.put(id, enOrden);
        });
        return salida;
    }
}
