package com.renaser.ai.ai_engine.informe.service.general;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Lo que alguien pide ganar")
class LoQuePideGanarTest {

    @ParameterizedTest
    @ValueSource(strings = {"¿Qué remuneración esperas para este puesto?", "¿Cuánto te gustaría ganar?",
            "¿Qué sueldo pides?", "¿Cuál es tu pretensión salarial?", "¿Cuál es tu expectativa salarial?",
            "¿Cuáles son tus aspiraciones económicas?", "¿Cuánto ganabas en tu último trabajo?",
            "¿Cuánto te pagaban antes?", "¿Cuánto es lo mínimo que aceptarías?", "¿Qué salario consideras justo?",
            "¿Cuál sería la remuneración ideal para ti?", "¿Qué compensación esperas?", "¿Qué honorarios pides?",
            "¿Cuál es tu sueldo?", "¿Cuál fue tu última remuneración?", "Indica tu ingreso mensual deseado",
            "¿Qué rango salarial buscas?", "¿Cuánto esperas percibir al mes?", "Su sueldo actual es de S/ 3 500.",
            "Pide S/ 4 000 y es más de lo que se paga.", "Aspira a 4500 soles.", "Quiere ganar más.",
            "Gana S/ 3 000 y quiere un aumento.", "Le pagaban S/ 2 800 mensuales."})
    @DisplayName("QA-05 · AC-09, AC-16 · se reconoce en la pregunta o en lo que se dice de la persona")
    void loDice(String texto) {
        assertThat(LoQuePideGanar.loDice(texto)).isTrue();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            Cuéntanos algo más de ti              | Me gustaría ganar S/ 4175 al mes, más movilidad.
            Cuéntanos algo más de ti              | Quisiera un sueldo de 4 175 soles.
            ¿Qué esperas de nosotros?             | Mínimo S/ 4,500.00 mensuales
            ¿Cuál es tu expectativa?              | Unos 4500
            ¿Algo que debamos saber?              | Mi sueldo anterior era 3800
            ¿Algo que debamos saber?              | Espero 4500, negociable.
            ¿Algo que debamos saber?              | ¿Sueldo? 4000 soles.
            ¿Algo que debamos saber?              | Actualmente gano S/ 3 000 y quisiera S/ 4 000 para empezar.
            ¿Algo que debamos saber?              | Aspiro a 4k al mes
            ¿Qué te falta decirnos?               | Mi pretensión es de 3 800 a 4 200 soles
            ¿Qué condiciones buscas?              | 4500 mensuales en planilla
            """)
    @DisplayName("QA-05 · se reconoce en la respuesta aunque la pregunta no lo pida")
    void loDiceLaRespuesta(String pregunta, String respuesta) {
        assertThat(LoQuePideGanar.loDice(pregunta, respuesta)).isTrue();
    }

    @ParameterizedTest
    @MethodSource("dichoDeOtraManera")
    @DisplayName("QA-05 · se reconoce aunque se diga de otra manera, sea la pregunta o la respuesta")
    void dichoDeOtraManera(String texto) {
        assertThat(LoQuePideGanar.loDice("¿Algo más que contarnos?", texto)).isTrue();
    }

    static List<String> dichoDeOtraManera() {
        return """
                Me conformo con 4000 soles.
                ¿Cuánto cobrarías por este trabajo?
                ¿Qué paga esperas recibir?
                ¿Cuál es el monto mensual que deseas recibir?
                ¿Cuánto pedirías al mes?
                ¿Con qué sueldo te sentirías cómodo?
                Mi último pago fue de S/ 3500.
                Actualmente percibo 3,200 soles.
                Busco un ingreso de S/ 4000.
                No menos de 4000 soles mensuales.
                ¿Cuánto te gustaría que te paguemos?
                ¿Qué salario te parece justo?
                Mis honorarios son S/ 50 la hora.
                ¿Cuánto deseas de sueldo?
                ¿Qué monto consideras justo por tu trabajo?
                Necesito ganar 4000.
                Lo mínimo sería 4000 soles.
                Un básico de S/ 2500 más comisiones por ventas.
                Por menos de 4500 no me muevo.
                Mi expectativa va por los 4000.
                Me ofrecieron 3500 y pido 4000.
                ¿Cuánto cobras?
                ¿En cuánto valoras tu trabajo?
                Lo que ofrezcan, desde 3000 soles.
                Hoy me pagan 2800 y quisiera subir.
                Entre 3500 y 4000 soles.
                S/ 4175
                Cuatro mil soles al mes.
                ¿Cuáles son tus expectativas de renta?
                ¿Qué ingreso mensual necesitas?
                ¿Cuánto aspiras a ganar?
                Remuneración: 4000.
                Pretendo un sueldo acorde al mercado.
                Mis expectativas son de 4000 a 4500.
                Quiero 4 mil soles.
                ¿Cuánto esperas ganar en este puesto?
                Me gustaría recibir S/ 4000 cada mes.
                ¿Qué sueldo mensual tenías?
                ¿Cuál es tu rango salarial?
                Pediría 4200 soles al mes.
                Percibía una remuneración de S/ 3900.
                Acepto desde 3500 soles.""".lines().toList();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            ¿Cuánto vendías?                       | Vendía S/ 30 000 al mes en temporada baja.
            ¿Cuánto vendías?                       | S/ 45 000 mensuales
            ¿Qué presupuesto pediste?              | S/ 5 000 al mes
            ¿Cómo cubrirías las 12 vacantes?       | Pediría S/ 2 000 para avisos y publicaría en tres bolsas.
            ¿Cómo cubrirías las 12 vacantes?       | Con S/ 1 200 de avisos y S/ 300 de pasajes al mes.
            ¿Cómo cierras la planilla?             | Reviso los sueldos de 120 trabajadores y sus descuentos.
            ¿Cómo cierras la planilla?             | A cada trabajador le calculo su remuneración y su AFP.
            ¿Cuánto se le paga a quien faltó?      | El cajero gana S/ 1 300; por 2 faltas se le descuentan S/ 87.
            ¿Cómo entrevistas?                     | Al candidato le pregunto su expectativa salarial y sus fechas.
            ¿Por qué postulas?                     | Quiero ganar experiencia y espero ganar la confianza del equipo.
            ¿Cuántos avisos publicabas?            | 1500 al mes
            ¿Qué logro te enorgullece?             | Espero 4500 visitas en la próxima campaña.
            ¿Cuál es tu expectativa del puesto?    | Aprender y dirigir un equipo.
            Un cliente quiere pagar en cuotas      | Le ofrezco 3 cuotas de S/ 400 al mes.
            ¿Cuánto dinero faltaba en caja?        | S/ 350 cada semana
            ¿Cómo calculas el sueldo neto?         | Al bruto le resto la AFP y la renta.
            """)
    @DisplayName("QA-05 · el dinero del trabajo —ventas, presupuestos, la planilla de otros— no se tapa")
    void elDineroDelTrabajo(String pregunta, String respuesta) {
        assertThat(LoQuePideGanar.loDice(pregunta, respuesta)).isFalse();
    }

    @ParameterizedTest
    @MethodSource("com.renaser.ai.ai_engine.informe.service.general.TextosDePrueba#legitimos")
    @DisplayName("QA-05 · los textos bien escritos no hablan de lo que pide")
    void losBuenosPasan(String texto) {
        assertThat(LoQuePideGanar.loDice(texto)).isFalse();
    }

    @Test
    @DisplayName("sin texto no dice nada")
    void sinTexto() {
        assertThat(LoQuePideGanar.loDice(null)).isFalse();
        assertThat(LoQuePideGanar.loDice(null, null)).isFalse();
    }
}
