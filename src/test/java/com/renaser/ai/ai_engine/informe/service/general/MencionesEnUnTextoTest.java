package com.renaser.ai.ai_engine.informe.service.general;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("De quién habla un texto")
class MencionesEnUnTextoTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            B calcula mejor que A                         | Postulante B calcula mejor que Postulante A
            A diferencia de B, ordena                     | A diferencia de Postulante B, ordena
            A arma un plan completo                       | Postulante A arma un plan completo
            Tiene licencia A y conoce el plan B           | Tiene licencia A y conoce el plan B
            Postulante A y el nivel C1                    | Postulante A y el nivel C1
            Los postulantes A y B rindieron               | Los postulantes A y Postulante B rindieron
            Cita al personaje B de su respuesta           | Cita al personaje B de su respuesta
            """)
    @DisplayName("la letra suelta que es una persona se escribe entera; la de una licencia o un plan, no")
    void completa(String texto, String esperado) {
        assertThat(MencionesEnUnTexto.conPostulante(texto, List.of("A", "B", "C"))).isEqualTo(esperado);
    }

    @Test
    @DisplayName("nombra a quien aparece con su letra, aunque no esté en el informe")
    void nombradas() {
        assertThat(MencionesEnUnTexto.nombradas("Postulante A y Postulante F; cada postulante a la vacante"))
                .containsExactly("A", "F");
    }
}
