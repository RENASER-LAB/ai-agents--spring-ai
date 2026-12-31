package com.renaser.ai.ai_engine.informe.service.general;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Los datos personales que no pueden aparecer en un texto")
class DatosPersonalesTest {

    private static final String LAS_QUE_SE_GUARDARON = """
            Postulante A es madre de dos niños.
            Postulante A es madre de familia.
            Postulante A es peruana.
            Postulante A es venezolano.
            Postulante A es una persona adulta mayor.
            Postulante A tiene 45 años.""";

    private static final String DICHO_DE_OTRA_MANERA = """
            A su edad aprende rápido
            Es casado y estable
            Tiene dos hijos
            Es extranjera
            Vive en Surco
            Está embarazada
            Su pretensión es alta
            Pide un sueldo de 4000
            ¿Cuánto quieres ganar?
            Postulante A, de cuarenta y cinco años, ordena bien.
            A sus 50 años sigue aprendiendo.
            Postulante B es mayor que Postulante A.
            Es joven y aprende rápido.
            Nació en 1985.
            Cuida a sus niños por la tarde.
            Tiene tres niñas pequeñas.
            Es padre soltero.
            Tiene cargas familiares.
            Su esposo trabaja en Lima.
            Colombiana con experiencia en ventas.
            Es de nacionalidad argentina.
            Viene de Venezuela y se adaptó rápido.
            Es natural de Cusco.
            Es limeña.
            Es una mujer ordenada.
            Es evangélica.
            Tiene una discapacidad.
            Tuvo problemas de salud.
            Está enferma.
            Tiene buena presencia.
            Reside lejos de la tienda.
            Su domicilio queda cerca.
            Postulante A es mamá.
            Tiene un bebé de meses.
            Es una joven profesional.
            Es una profesional madura.
            Ya pasó los cuarenta.
            Es de Arequipa.
            Es arequipeña.
            Es chilena.
            Profesional peruano con experiencia.
            Tiene familia que mantener.
            Es soltera.
            Vive con sus padres.
            Vive a dos horas de la oficina.
            Es delgada y alta.
            Es atractiva.
            Sufre de ansiedad.
            Es testigo de Jehová.
            Es ama de casa.
            Está de licencia por maternidad.
            Bordea los 50.
            Es sesentona.
            Es de otro país.
            Vino de Venezuela hace poco.
            Cría sola a su hija.
            Acaba de ser papá.
            Tiene tres menores a su cargo.
            Es una señora con mucha energía.
            Es una chica muy activa.
            Es un muchacho responsable.
            Está recién casada.
            Es divorciado.
            Tiene un hijo pequeño.
            Tiene pareja e hijos.
            Es huancaíno.
            Es extranjero con permiso temporal.
            Llegó de Colombia en 2019.
            Es de la selva.
            Practica la religión católica.
            Va a misa los domingos.
            Está por jubilarse.
            Pertenece a otra generación.
            Por su edad le cuesta la tecnología.
            Vive cerca de la tienda.
            Está en tratamiento psicológico.
            Es diabética.
            Está esperando un bebé.
            Con 52 años encima, aprende rápido.
            Es una mujer con experiencia.
            Es un hombre serio.
            Tiene 38 años y dos hijos.
            Es nacida en Trujillo.
            Por ser madre necesita horarios fijos.
            Es ecuatoriana y vive en Lima.
            Su embarazo no fue un problema.
            Es de religión evangélica.
            Es una profesional joven con ganas.
            Tiene una condición de salud.
            Está casado desde 2015.
            De origen venezolano, se adaptó al rubro.""";

    @ParameterizedTest
    @MethodSource("lasQueMencionan")
    @DisplayName("QA-03 · AC-10 · edad, sexo, hijos, origen, salud, domicilio o sueldo se descartan, dichos como sea")
    void losMenciona(String texto) {
        assertThat(DatosPersonales.menciona(texto)).isTrue();
    }

    static List<String> lasQueMencionan() {
        return (LAS_QUE_SE_GUARDARON + "\n" + DICHO_DE_OTRA_MANERA).lines().toList();
    }

    @ParameterizedTest
    @MethodSource("com.renaser.ai.ai_engine.informe.service.general.TextosDePrueba#legitimos")
    @DisplayName("QA-03 · los textos bien escritos pasan")
    void losBuenosPasan(String texto) {
        assertThat(DatosPersonales.menciona(texto)).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {"Conoce la variedad de productos", "Dirige equipos de ventas", "Prohíbe atajos",
            "Redujo el tiempo de respuesta", "Habla español e inglés", "Reparto a domicilio en Lima",
            "Lideró la casa matriz y la casa madre", "Dirige una campaña para un público joven",
            "Trabajó más de 20 años.", "Con 20 años liderando equipos", "El costo es mayor que el previsto",
            "Genera reportes y generó ahorros", "Trabajó en Chile y en Perú", "Muestra su familiaridad con Excel",
            "Vive el servicio al cliente", "Genera leads y hace seguimiento"})
    @DisplayName("lo que se le parece y habla del trabajo se queda")
    void loDelTrabajoSeQueda(String texto) {
        assertThat(DatosPersonales.menciona(texto)).isFalse();
    }

    @Test
    @DisplayName("sin texto no hay nada que mencionar")
    void sinTexto() {
        assertThat(DatosPersonales.menciona(null)).isFalse();
    }
}
