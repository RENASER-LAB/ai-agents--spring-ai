package com.renaser.ai.ai_engine.informe.service.general;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.text.Normalizer;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("QA-08 · Las cifras de un texto, en números o en letras")
class CifrasDeUnTextoTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            Contrató a cuarenta y cinco personas            | 45
            CUARENTA Y CINCO personas                       | 45
            cubrió doscientas vacantes                      | 200
            veintitrés tiendas y dieciséis cajas            | 23 16
            veintiún meses                                  | 21
            veinte y cinco casos                            | 25
            ciento veinte llamadas                          | 120
            novecientos noventa y nueve                     | 999
            mil quinientos soles                            | 1500
            dos mil veinticuatro                            | 2024
            ciento un mil doscientos uno                    | 101201
            tres millones cuatrocientos mil doce            | 3400012
            un millón de visitas                            | 1000000
            mil millones                                    | 1000000000
            entre veinte y treinta días                     | 20 30
            diez, once y doce                               | 10 11 12
            treinta doscientas                              | 30 200
            una docena de tiendas                           | 12
            cuarenta por ciento menos                       | 40
            el cien por ciento                              | 100
            45 mil soles                                    | 45000
            45 mil doscientos soles                         | 45200
            3 millones                                      | 3000000
            3 mil millones de soles                         | 3000000000
            de cero a cuarenta ventas                       | 0 40
            tuvo cero reclamos                              | 0
            2,5 millones                                    | 25
            Saca 23 de 25                                   | 23 25
            S/ 31 400                                       | 31400
            miles de clientes y cientos de tiendas          | miles cientos
            dos tiendas. Mil gracias                        | 2 1000
            una decena de cajas                             | 10
            una veintena de tiendas                         | 20
            una treintena de vendedores                     | 30
            una cuarentena de clientes                      | 40
            Atendió a otra cuarentena de nuevos clientes    | 40
            una quincena de personas                        | 15
            una cincuentena de personas                     | 50
            una sesentena, una setentena y una ochentena    | 60 70 80
            una noventena de pedidos                        | 90
            UNA CENTENA de clientes                         | 100
            un centenar de clientes                         | 100
            un millar de visitas                            | 1000
            dos docenas de tiendas                          | 24
            2 docenas de tiendas                            | 24
            tres veintenas y cinco centenares               | 60 500
            cuarenta millares de visitas                    | 40000
            media docena de tiendas                         | 6
            medio centenar de tiendas                       | 50
            medio millar y medio millón                     | 500 500000
            docena y media de cajas                         | 18
            un millón y medio de soles                      | 1500000
            dos millones y medio de soles                   | 2500000
            2 millones y medio de soles                     | 2500000
            un millón y media docena                        | 1000000 6
            dos billones y un millardo                      | 2000000000000 1000000000
            una década de experiencia y dos lustros         | 10
            cuarentaicinco personas                         | 45
            treintaidós, treintiuno y treintaiuna           | 32 31
            Noventainueve casos y sesentiocho cajas         | 99 68
            cincuentaiún mil doscientos veintidós           | 51222
            ciento cuarentaicinco                           | 145
            veintenas de tiendas y docenas de cajas         | veintenas docenas
            centenares de clientes, centenas de cajas       | cientos
            millares de clientes y millones de visitas      | miles millones
            """)
    @DisplayName("se leen los números cardinales")
    void lee(String texto, String esperadas) {
        assertThat(CifrasDeUnTexto.de(texto)).containsExactlyInAnyOrder(esperadas.split(" "));
    }

    @ParameterizedTest
    @ValueSource(strings = {"Da un paso más", "Una de las personas del equipo", "Uno a uno", "Va primero y en segundo lugar",
            "La tercera semana", "Armó el área desde cero", "Partió de cero", "Un tanto por ciento", "Sin ninguna cifra",
            "Un milagro en Cienfuegos", "", "Trabajó durante la cuarentena", "Cerró en cuarentena sin perder clientes",
            "La cuarentena de clientes", "Una cuarentena obligatoria", "Una cuarentena de emergencia",
            "Cuarentena", "Una cuarentena", "Una cuarentena de", "Una cuarentena, de clientes",
            "Paga la quincena de los trabajadores", "Cada quincena cierra la planilla", "Trabajó a medio tiempo",
            "Media jornada y medio ambiente", "Sirve como medio de pago", "Si hicieras la mitad de tu plan"})
    @DisplayName("un artículo, un ordinal o una forma de hablar no son una cifra")
    void noSonCifras(String texto) {
        assertThat(CifrasDeUnTexto.de(texto)).isEmpty();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            una cuarentena de dos semanas      | 2
            siete años y medio en selección    | 7 y medio
            7 años y medio en selección        | 7 y medio
            nueve y media                      | 9 y medio
            sacó 9 y medio                     | 9 y medio
            tiendas y medio local              | ''
            un año y medio                     | y medio
            una veintitantas tiendas           | 20 y tantos
            """)
    @DisplayName("QA-14 · la mitad de más y los «tantos» también cuentan")
    void lasQueNoSonExactas(String texto, String esperadas) {
        assertThat(String.join(" ", CifrasDeUnTexto.de(texto).stream().sorted().toList())).isEqualTo(esperadas);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            Dirigió a 24 personas                 | dos docenas de personas
            Dirigió a dos docenas de personas     | 24 personas
            Dirigió a dos docenas de personas     | veinticuatro personas
            Contrató a 50 personas                | una cincuentena de personas
            Contrató a una treintena de personas  | treinta personas
            Atendió a centenares de clientes      | cientos de clientes
            Trabajó 10 años en ventas             | una década en ventas
            Trabajó 2,5 años en ventas            | dos años y medio en ventas
            Trabajó 2 años y 6 meses en ventas    | dos años y medio en ventas
            Trabajó 2 años y medio en ventas      | dos años y medio en ventas
            Fueron cuarentaicinco casos           | cuarenta y cinco casos
            """)
    @DisplayName("QA-14 · la misma cifra dicha de otra manera se queda")
    void laMismaDeOtraManera(String datos, String deLaIa) {
        assertThat(CifrasDeUnTexto.permitidas(datos)).containsAll(CifrasDeUnTexto.de(deLaIa));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            Atendió docenas de casos en 2 tiendas  | dos docenas de casos
            Sacó 100 puntos                        | medio centenar de tiendas
            Ganó un millón                         | millones de soles
            Trabajó 2 años en ventas               | dos años y medio en ventas
            Sacó 84.5 y trabajó 2 años             | dos años y medio en ventas
            Contrató a 40 personas                 | cuarentaicinco personas
            """)
    @DisplayName("QA-14 · y la que no está en los datos, no")
    void laQueNoEsta(String datos, String deLaIa) {
        assertThat(CifrasDeUnTexto.permitidas(datos).containsAll(CifrasDeUnTexto.de(deLaIa))).isFalse();
    }

    @Test
    @DisplayName("QA-13 · se leen igual con la tilde como signo aparte")
    void conLaTildeAparte() {
        for (String texto : new String[]{"veintitrés tiendas", "un millón de visitas", "treintaidós casos",
                "una década", "dieciséis"}) {
            assertThat(CifrasDeUnTexto.de(Normalizer.normalize(texto, Normalizer.Form.NFD))).as(texto).isNotEmpty()
                    .isEqualTo(CifrasDeUnTexto.de(texto));
        }
    }

    @Test
    @DisplayName("una cifra de los datos vale en letras y en números, y también sus trozos")
    void permitidas() {
        Set<String> datos = CifrasDeUnTexto.permitidas("Vendió S/ 45 200 con doscientas visitas y 12 mil llamadas. "
                + "Atendió a miles de clientes.");

        assertThat(datos).contains("45200", "45", "200", "12", "12000", "miles");
        for (String bueno : new String[]{"cuarenta y cinco mil doscientos", "200 visitas",
                "doce mil llamadas", "12 mil llamadas", "12000", "miles de clientes"}) {
            assertThat(datos).as(bueno).containsAll(CifrasDeUnTexto.de(bueno));
        }
        for (String malo : new String[]{"cuarenta y seis", "46 mil", "cientos de clientes", "doce millones"}) {
            assertThat(datos.containsAll(CifrasDeUnTexto.de(malo))).as(malo).isFalse();
        }
    }
}
