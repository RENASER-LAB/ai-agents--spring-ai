package com.renaser.ai.ai_engine.informe.service.general;

import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Comparacion;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.CriterioComparado;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.EtapaComparada;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.NotaDeCriterio;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Persona;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.UnaryOperator;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("AC-11 · Qué cambió desde que se generó")
class CambiosDelInformeTest {

    private static final List<Long> CINCO = List.of(11L, 12L, 13L, 14L, 15L);
    private static final Map<Long, String> NOMBRES = Map.of(11L, "Ana", 12L, "Luis", 13L, "Elena", 14L, "Marco",
            15L, "Rosa", 16L, "Iván", 17L, "Nora");

    private final Comparacion antes = ComparacionDePrueba.cinco();

    @Test
    @DisplayName("al día no dice nada, aunque una nota se guarde ahora con más ceros")
    void alDia() {
        assertThat(entre(antes, CINCO)).isEmpty();
        Comparacion conCeros = conNota(antes, 0, ComparacionDePrueba.PRUEBA, new BigDecimal("91.00"));
        assertThat(entre(conCeros, CINCO)).isEmpty();
        assertThat(HuellaDeLaComparacion.de(conCeros)).isEqualTo(HuellaDeLaComparacion.de(antes));
    }

    @Test
    @DisplayName("una nota que cambió, que apareció o que se quitó, con el nombre de la etapa y de la persona")
    void notas() {
        Comparacion ahora = conNota(antes, 0, ComparacionDePrueba.PRUEBA, BigDecimal.valueOf(79));
        ahora = conNota(ahora, 4, ComparacionDePrueba.PRUEBA, BigDecimal.valueOf(60));
        ahora = conNota(ahora, 1, ComparacionDePrueba.SIMULACION, null);
        ahora = conNota(ahora, 2, ComparacionDePrueba.PERFIL, new BigDecimal("72.4"));

        assertThat(entre(ahora, CINCO)).containsExactly("La prueba de Ana pasó de 91 a 79.",
                "La Simulación de Luis ya no tiene nota.", "El Perfil Integral de Elena pasó de 72 a 72,4.",
                "Rosa ya tiene nota en la prueba: 60.");
        assertThat(HuellaDeLaComparacion.de(ahora)).isNotEqualTo(HuellaDeLaComparacion.de(antes));
    }

    @Test
    @DisplayName("un criterio que cambió sin mover la nota de su etapa también se dice")
    void criterios() {
        List<CriterioComparado> criterios = new ArrayList<>(antes.criterios());
        CriterioComparado plan = criterios.get(1);
        Map<String, NotaDeCriterio> notas = new LinkedHashMap<>(plan.notas());
        notas.put("A", new NotaDeCriterio("21", "/ 25", 84, true, "Ajuste", "Ordena"));
        notas.remove("B");
        criterios.set(1, new CriterioComparado(plan.etapa(), plan.clave(), plan.nombre(), null, 1, notas));
        Comparacion ahora = new Comparacion(false, 8, antes.etapas(), antes.personas(), criterios, List.of());

        assertThat(entre(ahora, CINCO)).containsExactly(
                "La nota de Ana en «Plan de reclutamiento» pasó de 23 a 21.",
                "Cambió «Plan de reclutamiento» de Luis.");
        assertThat(HuellaDeLaComparacion.de(ahora)).isNotEqualTo(HuellaDeLaComparacion.de(antes));
    }

    @Test
    @DisplayName("si entran otros entre los primeros, dice quién entra y quién sale")
    void otrosPrimeros() {
        assertThat(entre(antes, List.of(11L, 12L, 13L, 14L, 16L)))
                .containsExactly("Ahora Iván está entre los 5 primeros, y Rosa no.");
        assertThat(entre(antes, List.of(11L, 12L, 13L, 16L, 17L)))
                .containsExactly("Ahora Iván y Nora están entre los 5 primeros, y Marco y Rosa no.");
        assertThat(entre(antes, List.of(11L, 12L, 13L, 14L)))
                .containsExactly("Rosa ya no está entre los 4 primeros.");
        assertThat(entre(antes, List.of(11L, 12L, 13L)))
                .containsExactly("Marco y Rosa ya no están entre los 3 primeros.");
    }

    @Test
    @DisplayName("quien dejó de continuar se dice una vez, y quien entra en su lugar también")
    void yaNoContinua() {
        List<String> cambios = CambiosDelInforme.entre(antes, sin(antes, 4), List.of(11L, 12L, 13L, 14L, 16L),
                Set.of(11L, 12L, 13L, 14L, 16L), NOMBRES::get);

        assertThat(cambios).containsExactly("Rosa ya no continúa en el proceso.",
                "Ahora Iván está entre los 5 primeros.");
        assertThat(CambiosDelInforme.entre(antes, null, null, Set.of(11L), NOMBRES::get)).hasSize(4);
    }

    @Test
    @DisplayName("el orden y los pesos; en una selección a mano, además, el lugar que tienen en la vacante")
    void ordenYPesos() {
        List<Persona> cambiadas = new ArrayList<>(antes.personas());
        cambiadas.set(0, conLugar(antes.personas().get(0), 2));
        cambiadas.set(1, conLugar(antes.personas().get(1), 1));
        List<EtapaComparada> etapas = new ArrayList<>(antes.etapas());
        etapas.set(1, new EtapaComparada(ComparacionDePrueba.PERFIL, "Perfil Integral", BigDecimal.valueOf(50)));
        Comparacion ahora = new Comparacion(false, 8, etapas, cambiadas, antes.criterios(), List.of());

        assertThat(entre(ahora, CINCO))
                .containsExactly("Cambió cuánto pesa cada etapa en la vacante.", "Ahora Luis va antes que Ana.");
        assertThat(entre(ahora, null)).containsExactly("Cambió cuánto pesa cada etapa en la vacante.",
                "Ahora Luis va antes que Ana.", "Ana pasó del 1.º al 2.º lugar.", "Luis pasó del 2.º al 1.º lugar.");
    }

    // ================================================================== ayudas

    private List<String> entre(Comparacion ahora, List<Long> primeros) {
        Function<Long, String> nombre = NOMBRES::get;
        return CambiosDelInforme.entre(antes, ahora, primeros,
                Set.of(11L, 12L, 13L, 14L, 15L, 16L, 17L), nombre);
    }

    private static Comparacion conNota(Comparacion c, int cual, String etapa, BigDecimal nota) {
        return cambiar(c, cual, p -> {
            Map<String, BigDecimal> notas = new LinkedHashMap<>(p.notas());
            if (nota == null) {
                notas.remove(etapa);
            } else {
                notas.put(etapa, nota);
            }
            return new Persona(p.letra(), p.postulacionId(), p.lugar(), p.ponderada(), p.hechas(), p.total(), p.faltan(),
                    notas, p.experiencia(), p.fuertes(), p.fortalecer(), p.criticos(), p.porVerificar(), p.requisitos(),
                    p.logros(), p.masFuerte(), p.masRiesgoso());
        });
    }

    private static Persona conLugar(Persona p, int lugar) {
        return new Persona(p.letra(), p.postulacionId(), lugar, p.ponderada(), p.hechas(), p.total(), p.faltan(),
                p.notas(), p.experiencia(), p.fuertes(), p.fortalecer(), p.criticos(), p.porVerificar(), p.requisitos(),
                p.logros(), p.masFuerte(), p.masRiesgoso());
    }

    private static Comparacion cambiar(Comparacion c, int cual, UnaryOperator<Persona> como) {
        List<Persona> personas = new ArrayList<>(c.personas());
        personas.set(cual, como.apply(personas.get(cual)));
        return new Comparacion(c.soloCv(), c.calificados(), c.etapas(), personas, c.criterios(), c.preguntas());
    }

    private static Comparacion sin(Comparacion c, int cual) {
        List<Persona> personas = new ArrayList<>(c.personas());
        personas.remove(cual);
        return new Comparacion(c.soloCv(), c.calificados(), c.etapas(), personas, c.criterios(), c.preguntas());
    }
}
