package com.renaser.ai.ai_engine.informe.service.general;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.text.Normalizer;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("QA · D-1 · nombres con la tilde escrita aparte y cifras dichas con una sola palabra")
class ReglasDelInformeGeneralQaTest {

    private final SinNombres sin = new SinNombres(Map.of("A", "Rosa María Núñez Peña", "B", "Luis García Soto"));

    @ParameterizedTest
    @ValueSource(strings = {"Rosa María Núñez Peña armó el plan.", "El plan lo armó Núñez con su equipo.",
            "me llamo rosa maría núñez", "Trabajé con Luis García en dos tiendas."})
    @DisplayName("QA-13 · AC-09 · un nombre de la ficha se tapa igual si la tilde viene aparte de la letra")
    void tildeAparte(String texto) {
        String suelto = Normalizer.normalize(texto, Normalizer.Form.NFD);
        assertThat(Marcas.paraLaIa(sin.quitar(texto, "A"))).doesNotContainPattern("(?iu)n[uú][ñn]ez|garc[ií]a");
        String paraLaIa = Marcas.paraLaIa(sin.quitar(suelto, "A"));
        assertThat(Normalizer.normalize(paraLaIa, Normalizer.Form.NFC)).doesNotContainPattern("(?iu)n[uú][ñn]ez|garc[ií]a");
    }

    @ParameterizedTest
    @ValueSource(strings = {"Dirigió a una cincuentena de personas.", "Contrató a una treintena de vendedores.",
            "Atendió a una centena de clientes."})
    @DisplayName("QA-14 · AC-10 · una cifra dicha con una sola palabra también tiene que estar en los datos")
    void unaSolaPalabra(String texto) {
        assertThat(CifrasDeUnTexto.de(texto)).isNotEmpty();
    }
}
