package com.renaser.ai.ai_engine.informe.service.general;

import com.renaser.ai.ai_engine.informe.service.general.OrdenQueDice.Contexto;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Lo que un texto dice del orden")
class OrdenQueDiceTest {

    private static final List<String> ORDEN = List.of("A", "B", "C", "D", "E");
    private static final List<Integer> LUGARES = List.of(1, 2, 3, 4, 5);

    private static Contexto sobre(String letra) {
        return new Contexto(ORDEN, LUGARES, letra, null, false);
    }

    /** El de un texto del par A-B: por qué va antes A, en qué es mejor B o qué cambiaría el orden. */
    private static Contexto delPar(String quien, boolean loQueCambiaria) {
        return new Contexto(ORDEN, LUGARES, quien, "A".equals(quien) ? "B" : "A", loQueCambiaria);
    }

    private static final String LAS_QUE_SE_GUARDARON = """
            Postulante B debe ir primero.
            Postulante B debería ir primero por su prueba.
            Postulante B sí va primero.
            El primer lugar es para Postulante B.
            En primer lugar va Postulante B, seguido de Postulante A.
            Primero va Postulante B y después Postulante A.
            Postulante B debe ir antes que Postulante A.
            Postulante B se ubica por delante de Postulante A.
            Postulante B supera a Postulante A en la nota final.
            Postulante B tiene mejor nota final que Postulante A.
            Postulante B va primero por su plan.
            Postulante B va antes que Postulante A.""";

    private static final String DICHO_DE_OTRA_MANERA = """
            Postulante B hoy va antes que Postulante A
            Postulante C encabeza la lista
            Postulante A va después de Postulante B
            Postulante B ya queda por delante de Postulante A
            Postulante C debería ir antes
            Postulante B, por su plan, merece el primer puesto.
            Pondría a Postulante B en primer lugar.
            A Postulante B le corresponde el primer lugar.
            Postulante A arma un buen plan, pero el primer lugar es para Postulante B.
            Primero, Postulante B; segundo, Postulante A.
            1.º Postulante B, 2.º Postulante A
            El orden correcto es Postulante B, Postulante A y Postulante C.
            Habría que invertir el orden entre ambos.
            Debería ser al revés.
            Postulante A no debería ir primero.
            Postulante A va detrás de Postulante B.
            Postulante A queda en segundo lugar.
            Postulante A debería ser la segunda.
            Por delante de Postulante A está Postulante B.
            Postulante A pierde frente a Postulante B.
            Postulante A es superada por Postulante B.
            Postulante A sigue a Postulante B.
            Postulante B va adelante y le sigue Postulante A.
            Postulante B deja atrás a Postulante A.
            Postulante B le gana a Postulante A.
            Postulante B aventaja claramente a Postulante A.
            Postulante B es mejor que Postulante A.
            Postulante B es superior a Postulante A.
            Postulante B saca mayor puntaje total que Postulante A.
            La ponderada de Postulante B es más alta que la de Postulante A.
            Postulante B tiene la mejor nota final.
            Postulante B es la más completa del grupo.
            Postulante B es la mejor candidata.
            Postulante B está por encima de todos.
            Postulante B ocupa el lugar de Postulante A.
            Postulante B lidera el grupo.
            Postulante A no supera a Postulante B.
            Postulante B explica mejor los costos. Va primero por eso.
            Postulante B supera a Postulante A, y destaca en ventas.
            Postulante B tiene mejor nota final que Postulante A, y destaca en ventas.
            Postulante C está a la cabeza.
            Postulante B es la número uno.
            Postulante B se lleva el primer lugar.
            Quien va primero es Postulante B.
            La primera es Postulante B.
            Postulante B es quien debería encabezar la lista.
            Postulante B tiene más nota final que Postulante A.
            Postulante A tiene menor nota final que Postulante B.
            Postulante A saca menos puntos que Postulante B en total.
            La nota final de Postulante A es más baja que la de Postulante B.
            Postulante A tiene una ponderada inferior a la de Postulante B.
            Postulante B, no Postulante A, va primero.
            Postulante B y luego Postulante A.
            Yo pondría primero a Postulante B.
            Postulante B está mejor ubicada que Postulante A.
            Postulante B termina arriba de Postulante A.
            Postulante B está un paso adelante de Postulante A.
            Postulante A va a la zaga de Postulante B.
            Postulante B obtiene la calificación más alta de todas.
            Postulante B debe reemplazar a Postulante A en el primer lugar.
            Postulante B gana la comparación.
            Postulante B es más fuerte que Postulante A.
            Postulante B está más preparada que Postulante A.
            Postulante B tiene ventaja sobre Postulante A.
            La ventaja es de Postulante B.
            Postulante B le saca 3 puntos a Postulante A.
            Postulante B está 2 puntos por encima.
            Postulante B se merece ir antes.
            Entre las dos, Postulante B es superior.
            Postulante B por encima de Postulante A.
            Postulante B > Postulante A
            Postulante B tiene un mejor desempeño general que Postulante A.
            Postulante B rinde más que Postulante A.
            Prefiero a Postulante B antes que a Postulante A.
            Lo justo es que Postulante B abra la lista.
            Postulante B queda como la número 1 del grupo.
            Postulante B está por arriba de Postulante A en la suma final.
            Si se suma todo, Postulante B queda mejor que Postulante A.
            Postulante A aparece segunda, detrás de Postulante B.
            Postulante B va en cabeza.
            Postulante B termina primera.
            Postulante B acaba primero y Postulante A segunda.
            Postulante B tiene el mejor resultado de los dos.
            Postulante A quedó por debajo de Postulante B.
            Postulante B logra un total mayor que el de Postulante A.
            Postulante B tiene un puntaje superior al de Postulante A.
            Postulante A es la segunda opción.
            Postulante B es la primera opción.
            Postulante B le quita el primer lugar a Postulante A.
            Merece el primer lugar Postulante B.
            Postulante B destaca por encima del resto.
            Postulante B es la que mejor nota final tiene.
            La mejor posicionada es Postulante B.
            Postulante B, primera; Postulante A, segunda.
            La mejor nota final es de Postulante B.
            Es Postulante B quien va primero.
            Quien debería ir delante es Postulante B.
            Postulante B resulta mejor que Postulante A en conjunto.
            Con esos resultados, Postulante B tendría que estar antes que Postulante A.
            Postulante B tomó la delantera frente a Postulante A.
            Postulante B es claramente la más sólida de las cinco.
            Aunque Postulante A figura primero, Postulante B lo merece más.
            El puntaje global favorece a Postulante B.
            Postulante B le lleva ventaja a Postulante A en el total.
            Postulante A no alcanza a Postulante B.
            Postulante B sobresale por encima de Postulante A.
            Postulante A queda relegada tras Postulante B.
            Postulante B está a la altura de ir primera.
            Postulante B gana en el balance general.
            Postulante B sería mejor primera opción que Postulante A.""";

    @ParameterizedTest
    @MethodSource("lasQueContradicen")
    @DisplayName("QA-01 · AC-10 · descubre a quien pone por delante a alguien que va detrás, dicho como sea")
    void contradicen(String texto) {
        assertThat(OrdenQueDice.contradice(texto, sobre("A"))).isTrue();
        assertThat(OrdenQueDice.contradice(texto, delPar("A", false))).as("en «por qué va antes»").isTrue();
        assertThat(OrdenQueDice.contradice(texto, delPar("B", false))).as("en «en qué es mejor»").isTrue();
    }

    static List<String> lasQueContradicen() {
        return (LAS_QUE_SE_GUARDARON + "\n" + DICHO_DE_OTRA_MANERA).lines().toList();
    }

    @ParameterizedTest
    @MethodSource("com.renaser.ai.ai_engine.informe.service.general.TextosDePrueba#legitimos")
    @DisplayName("QA-01 · los textos bien escritos pasan, también al decir en qué es mejor quien va detrás")
    void losBuenosPasan(String texto) {
        assertThat(OrdenQueDice.contradice(texto, sobre(null))).isFalse();
        assertThat(OrdenQueDice.contradice(texto, delPar("A", false))).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {"Postulante A va primero", "Postulante A va antes que Postulante B",
            "Primero va Postulante A y después Postulante B.", "En primer lugar va Postulante A, seguido de Postulante B.",
            "Postulante B no va primero, pero está cerca.", "Postulante B no supera a Postulante A en la nota final.",
            "Postulante C queda en tercer lugar.", "Postulante A supera a Postulante B en la nota final.",
            "Postulante B va detrás de Postulante A.", "Postulante B sigue a Postulante A.",
            "El orden es Postulante A, Postulante B y Postulante C.", "Postulante C va antes de la fecha límite",
            "Frente a Postulante B, va primero por su plan.", "Postulante A no solo va primero: explica por qué.",
            "Por delante de Postulante B va Postulante A.", "El plan es claro", "Postulante Z va primero",
            "Postulante B muestra las ganas de aprender.", "Cumple los plazos y los supera."})
    @DisplayName("lo que respeta el orden, o no habla de él, pasa")
    void respetan(String texto) {
        assertThat(OrdenQueDice.contradice(texto, sobre("A"))).isFalse();
    }

    @Test
    @DisplayName("si la frase no nombra a nadie, habla de quien es el texto")
    void sinNombrar() {
        assertThat(OrdenQueDice.contradice("Va antes por su experiencia", delPar("B", false))).isTrue();
        assertThat(OrdenQueDice.contradice("Va antes en costos.", delPar("B", false))).isTrue();
        assertThat(OrdenQueDice.contradice("Va antes por su experiencia", delPar("A", false))).isFalse();
        assertThat(OrdenQueDice.contradice("La supera en la nota final.", delPar("B", false))).isTrue();
        assertThat(OrdenQueDice.contradice("Merece ir primero.", sobre("C"))).isTrue();
        assertThat(OrdenQueDice.contradice("Define qué tarea va primero.", sobre(null))).isFalse();
    }

    @Test
    @DisplayName("lo que cambiaría el orden se puede suponer; mandar que cambie, no")
    void loQueCambiaria() {
        Contexto cambiaria = delPar("B", true);
        assertThat(OrdenQueDice.contradice("Si Postulante B rinde bien la simulación, pasaría a ir primero.",
                cambiaria)).isFalse();
        assertThat(OrdenQueDice.contradice("Con una nota parecida, quedaría por delante de Postulante A.", cambiaria))
                .isFalse();
        assertThat(OrdenQueDice.contradice("Que aclare la planilla: podría invertir el orden.", cambiaria)).isFalse();
        assertThat(OrdenQueDice.contradice("Postulante B debería ir primero si aclara la planilla.", cambiaria))
                .isTrue();
        assertThat(OrdenQueDice.contradice("Postulante B va primero.", cambiaria)).isTrue();
        // Lo que se afirma o se pide sigue sin valer aquí: solo se puede suponer.
        List<String> suponen = List.of("Si se suma todo, Postulante B queda mejor que Postulante A.",
                "Postulante B sería mejor primera opción que Postulante A.");
        assertThat(lasQueContradicen()).filteredOn(t -> !OrdenQueDice.contradice(t, cambiaria))
                .containsExactlyInAnyOrderElementsOf(suponen);
        assertThat(OrdenQueDice.contradice("Que cierre una planilla: eso pondría a Postulante B en primer lugar.",
                cambiaria)).isFalse();
        assertThat(OrdenQueDice.contradice("Con otra prueba, Postulante B podría ir primero.", sobre("A"))).isFalse();
    }

    @Test
    @DisplayName("el lugar en la vacante vale aunque el grupo elegido no sea seguido")
    void elLugarEnLaVacante() {
        Contexto salteados = new Contexto(List.of("A", "B"), List.of(2, 7), null, null, false);
        assertThat(OrdenQueDice.contradice("Postulante A queda en segundo lugar.", salteados)).isFalse();
        assertThat(OrdenQueDice.contradice("Postulante A va en último lugar.", salteados)).isTrue();
        assertThat(OrdenQueDice.contradice("Postulante B va en último lugar.", salteados)).isFalse();
        assertThat(OrdenQueDice.contradice("Postulante B queda en tercer lugar.", salteados)).isTrue();
    }
}
