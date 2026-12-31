package com.renaser.ai.ai_engine.informe.service.general;

import com.renaser.ai.ai_engine.informe.service.OrdenDeLaVacante.Orden;
import com.renaser.ai.ai_engine.informe.service.OrdenDeLaVacante.Puesto;
import com.renaser.ai.ai_engine.informe.service.general.ElegidosDeLaVacante.Calificado;
import com.renaser.ai.ai_engine.informe.service.general.ElegidosDeLaVacante.Elegido;
import com.renaser.ai.ai_engine.informe.service.general.ElegidosDeLaVacante.Elegidos;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static com.renaser.ai.ai_engine.informe.service.general.GenteDePrueba.fila;
import static com.renaser.ai.ai_engine.informe.service.general.GenteDePrueba.orden;
import static com.renaser.ai.ai_engine.informe.service.general.GenteDePrueba.puesto;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

@DisplayName("A quiénes compara el informe general")
class ElegidosDeLaVacanteTest {

    /** Ocho personas: la 3 dijo que no continúa, la 5 se cerró, la 8 no tiene nota y la 1 ya fue contratada. */
    private final Orden vacante = orden(gente());

    private static List<Puesto> gente() {
        List<Puesto> filas = new ArrayList<>();
        for (long id = 1; id <= 8; id++) {
            String estado = id == 3 ? "NO_CONTINUA" : id == 5 ? "CERRADA" : id == 1 ? "CONTRATADO" : "SIMULACION";
            filas.add(id == 8 ? puesto(fila(id, "P" + id, estado), null)
                    : puesto(fila(id, "P" + id, estado), "80", 80, 80));
        }
        return filas;
    }

    @Test
    @DisplayName("AC-02 · entran los calificados que siguen: quien no continúa o está cerrado no ocupa lugar")
    void losQueSiguen() {
        assertThat(ElegidosDeLaVacante.calificados(vacante)).extracting(Calificado::id, Calificado::lugar)
                .containsExactly(tuple(1L, 1), tuple(2L, 2), tuple(4L, 3), tuple(6L, 4), tuple(7L, 5));
        Elegidos primeros = ElegidosDeLaVacante.primeros(vacante);
        assertThat(primeros.ids()).containsExactly(1L, 2L, 4L, 6L, 7L);
        assertThat(primeros.calificados()).isEqualTo(5);
        assertThat(primeros.clave()).isEqualTo("1-2-4-6-7");
    }

    @Test
    @DisplayName("AC-02 · como mucho cinco; con dos, tres o cuatro van todos")
    void hastaCinco() {
        List<Puesto> doce = new ArrayList<>();
        for (long id = 1; id <= 12; id++) {
            doce.add(puesto(fila(id, "P" + id, "SIMULACION"), "80", 80));
        }
        assertThat(ElegidosDeLaVacante.primeros(orden(doce)).ids()).containsExactly(1L, 2L, 3L, 4L, 5L);
        assertThat(ElegidosDeLaVacante.primeros(orden(doce.subList(0, 3))).ids()).hasSize(3);
        assertThat(ElegidosDeLaVacante.primeros(orden(List.of())).ids()).isEmpty();
    }

    @Test
    @DisplayName("AC-13 · los elegidos van en el orden de la vacante y conservan su lugar, no el orden en que se marcaron")
    void conservanSuLugar() {
        Elegidos elegidos = ElegidosDeLaVacante.estos(vacante, List.of(7L, 2L, 7L));

        assertThat(elegidos.lista()).extracting(Elegido::letra, Elegido::id, Elegido::lugar)
                .containsExactly(tuple("A", 2L, 2), tuple("B", 7L, 5));
        assertThat(elegidos.porLetra(Elegido::lugar)).containsEntry("A", 2).containsEntry("B", 5);
    }

    @Test
    @DisplayName("AC-13 · menos de dos, más de cinco, sin nota, que ya no continúa o de otra vacante: no se compara")
    void noValen() {
        assertThatThrownBy(() -> ElegidosDeLaVacante.estos(vacante, List.of(1L, 1L)))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("de 2 a 5");
        assertThatThrownBy(() -> ElegidosDeLaVacante.estos(vacante, List.of(1L, 2L, 3L, 4L, 5L, 6L)))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("se pidieron 6");
        for (long ajena : new long[]{3L, 5L, 8L, 999L}) {
            assertThatThrownBy(() -> ElegidosDeLaVacante.estos(vacante, List.of(1L, ajena)))
                    .isInstanceOf(IllegalArgumentException.class).hasMessage(ElegidosDeLaVacante.NO_ESTAN);
        }
        // QA-06 · «?personas=,1» y {"personas": [null, 1]} llegan con un hueco.
        for (List<Long> conHueco : List.of(Arrays.asList(null, 1L), Arrays.asList(1L, 2L, null),
                Arrays.asList((Long) null))) {
            assertThatThrownBy(() -> ElegidosDeLaVacante.estos(vacante, conHueco))
                    .isInstanceOf(IllegalArgumentException.class).hasMessage(ElegidosDeLaVacante.HAY_VACIAS);
        }
    }
}
