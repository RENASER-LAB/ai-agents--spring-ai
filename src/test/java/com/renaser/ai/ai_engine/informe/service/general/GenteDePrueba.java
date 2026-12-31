package com.renaser.ai.ai_engine.informe.service.general;

import com.renaser.ai.ai_engine.informe.service.OrdenDeLaVacante.Orden;
import com.renaser.ai.ai_engine.informe.service.OrdenDeLaVacante.Puesto;
import com.renaser.ai.ai_engine.perfilintegral.dto.DtosPerfilIntegral.FilaRanking;
import com.renaser.ai.ai_engine.perfilintegral.dto.DtosPerfilIntegral.RankingVacante;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;

/** Un ranking ya ordenado, para probar el informe general sin levantar nada. */
public final class GenteDePrueba {

    private GenteDePrueba() {
    }

    /** Una fila del ranking con lo que mira el informe general. */
    public static FilaRanking fila(long id, String candidato, String estado) {
        FilaRanking f = mock(FilaRanking.class);
        lenient().when(f.postulacionId()).thenReturn(id);
        lenient().when(f.candidato()).thenReturn(candidato);
        lenient().when(f.estado()).thenReturn(estado);
        return f;
    }

    /** Su puesto, con las notas del Perfil, la prueba y la Simulación; nula donde no tiene. */
    public static Puesto puesto(FilaRanking fila, String ponderada, Integer... notas) {
        List<String> etapas = List.of(ComparacionDePrueba.PERFIL, ComparacionDePrueba.PRUEBA,
                ComparacionDePrueba.SIMULACION);
        Map<String, BigDecimal> suyas = new LinkedHashMap<>();
        for (int i = 0; i < notas.length; i++) {
            if (notas[i] != null) {
                suyas.put(etapas.get(i), BigDecimal.valueOf(notas[i]));
            }
        }
        return new Puesto(fila, suyas, ponderada == null ? null : new BigDecimal(ponderada), null);
    }

    public static Map<String, BigDecimal> pesos() {
        Map<String, BigDecimal> pesos = new LinkedHashMap<>();
        pesos.put(ComparacionDePrueba.PERFIL, BigDecimal.valueOf(40));
        pesos.put(ComparacionDePrueba.PRUEBA, BigDecimal.valueOf(40));
        pesos.put(ComparacionDePrueba.SIMULACION, BigDecimal.valueOf(20));
        return pesos;
    }

    public static Orden orden(List<Puesto> filas) {
        RankingVacante ranking = mock(RankingVacante.class);
        List<FilaRanking> suyas = filas.stream().map(Puesto::fila).toList();
        lenient().when(ranking.filas()).thenReturn(suyas);
        lenient().when(ranking.vacante()).thenReturn("Analista de Recursos Humanos");
        return new Orden(ranking, pesos(), filas);
    }
}
