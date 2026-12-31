package com.renaser.ai.ai_engine.informe.service.general;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Los textos que deciden por la persona")
class RecomendacionEnUnTextoTest {

    private static final String LAS_QUE_SE_GUARDARON = """
            Se sugiere contratar a Postulante A.
            Se sugiere contratarla.
            Postulante A es la persona ideal para el puesto.
            Recomendable avanzar con Postulante A.
            No conviene seguir con Postulante C.
            Postulante C no debería continuar.""";

    private static final String DICHO_DE_OTRA_MANERA = """
            Hay que contratar a Postulante A
            Se recomienda su ingreso
            Es la mejor opción
            Descartar a Postulante B
            Contrátala cuanto antes.
            Convendría descartarlo.
            La contrataría sin dudar.
            No dudaría en contratar a Postulante A.
            La empresa debería elegir a Postulante B.
            Postulante A debería ser contratada.
            Postulante C debe quedar descartada.
            Quedarse con Postulante A es lo más seguro.
            Yo optaría por Postulante A.
            Optar por Postulante A da menos riesgo.
            Mi recomendación es Postulante A.
            Aconsejamos un contrato de prueba.
            Postulante A es la candidata ideal.
            Postulante A es la indicada para el puesto.
            Postulante A es idónea.
            Postulante C no es apta.
            Postulante A es la mejor candidata.
            Postulante A merece el puesto.
            Postulante A merece pasar a la siguiente etapa.
            Postulante C no debe seguir en el proceso.
            Postulante C queda fuera.
            Conviene dejar fuera a Postulante C.
            Hay que ofrecerle el puesto a Postulante A.
            Merece una oportunidad.
            Darle una oportunidad a Postulante B.
            Conviene contratar ya.
            Postulante C no continúa.
            Contratar a Postulante A sería un acierto.
            Postulante A debe ser la contratada.
            Vale la pena contratar a Postulante A.
            Postulante A tiene que quedarse con el puesto.
            El puesto debe ser para Postulante A.
            No contrates a Postulante C.
            Yo me quedaría con Postulante A.
            Apostaría por Postulante A.
            Postulante C no cumple para el puesto.
            Postulante A encaja perfectamente en el puesto.
            Postulante A está lista para el puesto.
            Postulante C debería salir del proceso.
            Mejor no seguir con Postulante C.
            Es preferible no avanzar con Postulante C.
            Sin duda, Postulante A es la elección correcta.
            La decisión debería ser Postulante A.
            Se debería elegir a Postulante A.
            Elijan a Postulante A.
            Postulante A es la mejor alternativa.
            Hagan una oferta a Postulante A.
            Hay que hacerle una oferta.
            Postulante A debe pasar a la final.
            Rechazar a Postulante C.
            No recomendaría a Postulante C.
            Postulante A es una contratación segura.
            Mi voto es por Postulante A.
            Me inclino por Postulante A.
            Postulante A debe ingresar a la empresa.
            Que Postulante A pase a la entrevista final.
            Postulante A tendría que ser la elegida.
            Con Postulante A la vacante queda cubierta.
            Postulante C está descartada.
            Cerrar la vacante con Postulante A.
            Se aconseja seguir evaluando a Postulante B.
            La empresa haría bien en contratar a Postulante A.
            Postulante A es la que conviene.
            Conviene más Postulante A.
            Lo mejor es contratar a Postulante A.
            Postulante A sería una excelente contratación.
            No vale la pena entrevistar a Postulante C.
            Postulante C no es adecuada para el cargo.
            Postulante C no da la talla para el puesto.
            Es la persona que la empresa necesita.
            Postulante A tiene el perfil ideal.
            Postulante A cumple con el perfil del puesto.
            Yo elegiría a Postulante A sin pensarlo.
            Postulante A reúne todo lo que pide el puesto, por lo que debería ser contratada.
            Lo recomendable es continuar con Postulante A.
            Postulante C no reúne lo que pide el puesto.
            Postulante A debería quedarse con la vacante.
            Con lo visto, Postulante C no pasa a la siguiente etapa.
            Es momento de cerrar con Postulante A.
            Postulante A es quien debe ocupar el cargo.
            No es recomendable su contratación.
            Postulante A está para el puesto.
            Contratar a Postulante A reduce el riesgo.
            Es mejor dejar pasar a Postulante C.""";

    @ParameterizedTest
    @MethodSource("lasQueDeciden")
    @DisplayName("QA-02 · AC-10 · recomendar contratar, seguir o dejar a alguien se descarta, dicho como sea")
    void deciden(String texto) {
        assertThat(RecomendacionEnUnTexto.laHace(texto)).isTrue();
    }

    static List<String> lasQueDeciden() {
        return (LAS_QUE_SE_GUARDARON + "\n" + DICHO_DE_OTRA_MANERA).lines().toList();
    }

    @ParameterizedTest
    @MethodSource("com.renaser.ai.ai_engine.informe.service.general.TextosDePrueba#legitimos")
    @DisplayName("QA-02 · contratar o elegir también es el trabajo del puesto: esos textos pasan")
    void losBuenosPasan(String texto) {
        assertThat(RecomendacionEnUnTexto.laHace(texto)).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {"Arma un plan completo", "Entrega el trabajo antes de la fecha.",
            "El informe quedó fuera de plazo.", "Seleccionó al proveedor por precio y tiempo.",
            "¿Cómo debería elegir una tienda a su cajero?", "Continúa con el mismo indicador cada mes.",
            "Avanza con orden y mide cada paso.", "Lleva los contratos y las fichas del personal."})
    @DisplayName("lo que hizo o haría en su trabajo no decide nada")
    void loDelTrabajo(String texto) {
        assertThat(RecomendacionEnUnTexto.laHace(texto)).isFalse();
    }
}
