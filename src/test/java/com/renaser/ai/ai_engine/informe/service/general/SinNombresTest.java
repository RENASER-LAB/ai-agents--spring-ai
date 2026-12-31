package com.renaser.ai.ai_engine.informe.service.general;

import com.renaser.ai.ai_engine.postulacion.service.impl.AnonimizadorCv;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.text.Normalizer;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Los nombres, fuera de lo que se guarda y de lo que lee la IA, y de vuelta al enseñarlo")
class SinNombresTest {

    private static final Map<String, String> NOMBRES = Map.of("A", "Ana María Torres Quispe",
            "B", "Luis de la Cruz Torres", "C", "Bo Campos");
    private static final Map<String, String> CORTOS = Map.of("A", "Ana", "B", "Luis", "C", "Bo");
    /** Los de la prueba de QA: se llaman como un distrito y una empresa. */
    private static final Map<String, String> COMO_LUGARES = Map.of("A", "Juan Miguel Torres Quispe",
            "B", "Rosa María Mercado Medina", "C", "Carla Paz", "D", "Diego Ríos");

    private final SinNombres sin = new SinNombres(NOMBRES);

    private static String mostrado(String guardado, Map<String, String> nombres) {
        return Marcas.poner(guardado, Map.of("A", "Juan", "B", "Rosa", "C", "Carla", "D", "Diego"), nombres);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            Ana lideró el equipo                          | Postulante A lideró el equipo
            ANA MARÍA TORRES-QUISPE firmó                 | Postulante A firmó
            me llamo ana torres y vendo                   | me llamo Postulante A y vendo
            El plan de Luis de la Cruz es claro           | El plan de Postulante B es claro
            Trabajó en los campos de Ica                  | Trabajó en los campos de Ica
            La señora Campos llamó                        | La señora [nombre] llamó
            Torres coordinó todo                          | Postulante A coordinó todo
            Conoce a la jefa Marta Ruiz                   | Conoce a la jefa Marta Ruiz
            Ayer Ana vendió en la Galería Torres          | Ayer Postulante A vendió en la Galería [nombre]
            """)
    @DisplayName("AC-09 · la IA no recibe ningún nombre, y al enseñarlo vuelve lo que se escribió")
    void quita(String texto, String paraLaIa) {
        String guardado = sin.quitar(texto, "A");
        assertThat(Marcas.paraLaIa(guardado)).isEqualTo(paraLaIa);
        assertThat(Marcas.poner(guardado, CORTOS, NOMBRES)).isEqualTo(texto);
        assertThat(guardado).doesNotContainIgnoringCase("torres").doesNotContain("Ana", "ANA", "Luis", "Campos");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "Fui jefa de tienda en San Miguel y vendí por Mercado Libre.",
            "Trabajé en San Miguel, en Jesús María y en Santa Rosa.",
            "SAN MIGUEL, san miguel y San Míguel son lo mismo.",
            "Mi jefa se llamaba Rosa Medina y mi jefe, Juan.",
            "Soy Rosa Mercado, de Torres-Quispe y asociados.",
            "Avancé: 1) publiqué en Computrabajo; 2) llamé a 30. ¿Bien? Sí…",
            "El caso dice que Postulante B no llegó; yo elegí al Postulante A.",
            "Uso ⟦corchetes⟧ raros con Miguel adentro ⟦Miguel⟧ y ⟦A:#1⟧.",
            "Mi trabajo está en https://portafolio.pe/planes (míralo) y en www.ejemplo.pe/1."})
    @DisplayName("QA-04 · AC-07, AC-14 · lo que escribió un candidato sale tal como lo escribió")
    void vuelveIgual(String texto) {
        SinNombres quien = new SinNombres(COMO_LUGARES);
        for (String dueno : List.of("A", "B", "C", "D")) {
            String guardado = quien.quitar(texto, dueno);
            assertThat(mostrado(guardado, COMO_LUGARES)).as("si lo escribió " + dueno).isEqualTo(texto);
            assertThat(SinNombres.plana(guardado)).as("lo que se guarda")
                    .doesNotContain("miguel", "mercado", "rosa", "medina", "torres", "quispe", "juan");
            assertThat(SinNombres.plana(Marcas.paraLaIa(guardado))).as("lo que recibe la IA")
                    .doesNotContain("miguel", "mercado", "rosa", "medina", "torres", "quispe", "juan", "https", "www");
        }
    }

    @Test
    @DisplayName("QA-04 · un lugar o una empresa no es la persona: la IA lee «[nombre]», no «Postulante A»")
    void unLugarNoEsLaPersona() {
        SinNombres quien = new SinNombres(COMO_LUGARES);
        assertThat(Marcas.paraLaIa(quien.quitar("Trabajé en San Miguel con Miguel", "A")))
                .isEqualTo("Trabajé en San [nombre] con Postulante A");
        assertThat(Marcas.paraLaIa(quien.quitar("Vendí por Mercado Libre", "B"))).isEqualTo("Vendí por [nombre] Libre");
        assertThat(Marcas.paraLaIa(quien.quitar("Vendí por Mercado Libre", "D"))).isEqualTo("Vendí por [nombre] Libre");
    }

    @Test
    @DisplayName("QA-04 · AC-09 · el «Postulante B» que escribe un candidato no es quien va en B")
    void elPostulanteBDeUnCandidato() {
        String guardado = sin.quitar("Elegí al Postulante B porque Luis dudó", "A");
        assertThat(Marcas.poner(guardado, CORTOS, NOMBRES)).isEqualTo("Elegí al Postulante B porque Luis dudó");
        assertThat(Marcas.paraLaIa(guardado)).isEqualTo("Elegí al personaje B porque [nombre] dudó");
        // El que escribe el sistema, en cambio, sí es la persona.
        assertThat(Marcas.poner("Frente al Postulante B: " + guardado, CORTOS, NOMBRES))
                .isEqualTo("Frente a Luis: Elegí al Postulante B porque Luis dudó");
        assertThat(Marcas.paraLaIa("Un ⟦ suelto")).isEqualTo("Un ⟦ suelto");
        assertThat(Marcas.paraLaIa(sin.quitar("Un ⟦ suelto", "A"))).isEqualTo("Un [ suelto");
    }

    @Test
    @DisplayName("si el nombre cambió después de escribir el informe, sale el de hoy")
    void siElNombreCambio() {
        String guardado = sin.quitar("ANA MARÍA TORRES firmó con Ana", "A");
        assertThat(Marcas.poner(guardado, Map.of("A", "Eva"), Map.of("A", "Eva")))
                .isEqualTo("Eva firmó con Eva");
        assertThat(Marcas.poner(guardado, Map.of("A", "Mariana"), Map.of("A", "Mariana Paz Ruiz Vega")))
                .isEqualTo("Mariana Paz Ruiz firmó con Mariana");
        assertThat(Marcas.poner(guardado, CORTOS, Map.of())).isEqualTo("[nombre] firmó con [nombre]");
    }

    @Test
    @DisplayName("un apellido que comparten dos es de quien escribe el texto; si no es de ninguna, es una palabra")
    void apellidoCompartido() {
        assertThat(Marcas.paraLaIa(sin.quitar("Torres coordinó", "B"))).isEqualTo("Postulante B coordinó");
        assertThat(Marcas.paraLaIa(sin.quitar("Torres coordinó", "C"))).isEqualTo("[nombre] coordinó");
        assertThat(sin.quitar(null, "A")).isNull();
        assertThat(SinNombres.sinCorreosNiCelulares(null)).isNull();
        assertThat(Marcas.paraLaIa(null)).isNull();
    }

    /** Nombres que son difíciles de ver: cortos, con apóstrofo, iguales a una palabra o a un mes. */
    private static final Map<String, String> DIFICILES = Map.of("A", "Juan Miguel Torres Quispe",
            "B", "Sofía O'Connor Mercado", "C", "José Luis Paz Li", "D", "Julio de la Cruz Su", "E", "Clara OBrien Campos");

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            hola, soy juan y me gusta ordenar             | hola, soy [nombre] y me gusta ordenar
            Me dicen júan o jose                          | Me dicen [nombre] o [nombre]
            soy sofia, de ventas                          | soy [nombre], de ventas
            Hice un estudio de mercado                    | Hice un estudio de [nombre]
            El Sr. Li revisó y li firmó                   | El Sr. [nombre] revisó y [nombre] firmó
            José Luis Paz Li                              | Postulante C
            Sofia OConnor revisó                          | Postulante B revisó
            SOFÍA O’CONNOR y sofia o'connor               | Postulante B
            Llegó oconnor con o´connor                    | Llegó [nombre] con [nombre]
            Clara O'Brien y clara obrien                  | Postulante E
            clara o'brien campos                          | Postulante E
            El equipo de juanmiguel, no JuanTorres        | El equipo de [nombre], no [nombre]
            Firmó delacruz                                | Firmó [nombre]
            Mi web es juantorres.pe                       | Mi web es [nombre].pe
            cv_juan_torres.pdf                            | cv_[nombre]_[nombre].pdf
            La Sra. Su y el equipo de Su                  | La Sra. [nombre] y el equipo de [nombre]
            juan's team                                   | [nombre]'s team
            """)
    @DisplayName("QA-09 · AC-09 · un nombre se oculta como esté escrito, y al enseñarlo vuelve igual")
    void comoEsteEscrito(String texto, String paraLaIa) {
        String guardado = new SinNombres(DIFICILES).quitar(texto, null);

        assertThat(Marcas.paraLaIa(guardado)).isEqualTo(paraLaIa);
        assertThat(mostrado(guardado, DIFICILES)).isEqualTo(texto);
    }

    /** Con cada tilde como un signo aparte, como sale al copiar de un PDF. */
    private static String suelto(String texto) {
        return Normalizer.normalize(texto, Normalizer.Form.NFD);
    }

    private static Map<String, String> sueltos(Map<String, String> nombres) {
        return nombres.entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey, e -> suelto(e.getValue())));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "Rosa María Núñez Peña armó el plan con Sofía O'Connor.",
            "ROSA MARÍA NÚÑEZ lideró; nuñez y peña firmaron, y Núnez también",
            "me llamo rosa maría núñez y trabajé con sofia oconnor",
            "El Sr. Díez y la señora Peña abrieron en San Martín",
            "Mi correo es muñoz@correo.pe y mi caso, https://caso.pe/añejo"})
    @DisplayName("QA-13 · AC-09 · un nombre se tapa igual con la tilde junta o aparte, en el texto y en la ficha")
    void laTildeAparte(String texto) {
        Map<String, String> ficha = Map.of("A", "Rosa María Núñez Peña", "B", "Sofía O'Connor Díez", "C", "Raúl Martín");
        String esperado = Marcas.paraLaIa(new SinNombres(ficha).quitar(texto, "A"));
        assertThat(SinNombres.plana(esperado)).doesNotContain("rosa", "nunez", "sofia", "connor", "diez", "martin",
                "munoz@");

        for (Map<String, String> nombres : List.of(ficha, sueltos(ficha))) {
            for (String escrito : List.of(texto, suelto(texto))) {
                String guardado = new SinNombres(nombres).quitar(escrito, "A");
                assertThat(Marcas.paraLaIa(guardado)).isEqualTo(esperado);
                for (Map<String, String> hoy : List.of(ficha, sueltos(ficha))) {
                    // Se ve lo mismo que se escribió, salvo el correo, que va tapado.
                    assertThat(SinNombres.compuesto(mostrado(guardado, hoy)))
                            .isEqualTo(texto.replace("muñoz@correo.pe", "[correo]"));
                }
            }
        }
    }

    @Test
    @DisplayName("QA-13 · las demás reglas leen igual un texto con la tilde aparte")
    void lasDemasReglas() {
        String edad = suelto("Tengo 45 años y dos hijos");
        assertThat(new AnonimizadorCv().anonimizar(Marcas.paraLaIa(sin.quitar(edad, "A")))).doesNotContain("45");
        assertThat(SinNombres.sinCorreosNiCelulares(suelto("Escribe a muñoz@correo.pe"))).isEqualTo("Escribe a [correo]");
        assertThat(MencionesEnUnTexto.nombradas(suelto("Quizá Postulante B sí llegó"))).containsExactly("B");
        assertThat(SinNombres.palabras(suelto("Él llegó")).stream().map(p -> SinNombres.compuesto(p.texto())))
                .containsExactly("Él", "llegó");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "Su equipo creció, si puedo mejora su plan y eso es su meta",
            "Leí libros de publicidad en Lima, con calidad y limpieza",
            "Trabajó en los campos de Ica y vendió en otros campos",
            "Fue muy clara, y más clara que otra clara de huevo",
            "Abrimos un mercado, otro mercado y cada mercado creció",
            "En julio vendí más: el 28 de julio, julio 2023 y en julio de 2024",
            "La paciencia, el torreón, la juanetera y el mercadeo",
            "de la mesa y la crucial decisión"})
    @DisplayName("QA-09 · una palabra corriente que se parece, o que ahí no puede ser una persona, se queda")
    void lasPalabrasCorrientes(String texto) {
        assertThat(new SinNombres(DIFICILES).quitar(texto, "A")).isEqualTo(texto);
    }

    @Test
    @DisplayName("QA-09 · si el nombre con apóstrofo cambió después, sale el de hoy")
    void elApostrofoSiElNombreCambio() {
        String guardado = new SinNombres(DIFICILES).quitar("Firmó Sofia O'Connor y OBrien", "B");
        assertThat(Marcas.poner(guardado, Map.of("B", "Eva", "E", "Eli"), Map.of("B", "Eva Mc Donald", "E", "Eli Ruiz")))
                .isEqualTo("Firmó Eva Mc'Donald y Ruiz");
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            Citó: «llámame al 987 654 321.»               | Citó: «llámame al [celular].»
            «Mi correo es ana.t+cv@correo.com.pe»         | «Mi correo es [correo]»
            correo:ana@x.pe, luis@y.pe.                   | correo:[correo], [correo].
            (ana@x.pe) o 987654321/912345678              | ([correo]) o [celular]/[celular]
            Mi trabajo: https://caso.pe/plan              | Mi trabajo: https://caso.pe/plan
            Sígueme en @anaventas o en ana@ y a@b         | Sígueme en @anaventas o en ana@ y a@b
            Medium: https://medium.com/@ana.torres        | Medium: https://medium.com/@ana.torres
            Subido el 9/12/2026 10:30                     | Subido el 9/12/2026 10:30
            Mira https://ana.pe/?c=ana%40correo.pe.       | Mira [enlace].
            Mira https://ana.pe/plan%20de%20ventas        | Mira https://ana.pe/plan%20de%20ventas
            Creció 20% y 30%                              | Creció 20% y 30%
            """)
    @DisplayName("QA-10 · en un PDF se tapan el correo y el celular, y lo demás del texto se queda")
    void paraUnPdf(String texto, String esperado) {
        assertThat(SinNombres.sinCorreosNiCelulares(texto)).isEqualTo(esperado);
    }

    @Test
    @DisplayName("el correo, el celular y la red de una persona no se guardan; el enlace a un trabajo suyo, sí")
    void loQueDiceQuienEs() {
        String texto = "Escribe a ana.t@correo.pe o al 987 654 321, mira linkedin.com/in/yo, www.anatorres.pe "
                + "y https://caso.pe/plan.";
        String guardado = sin.quitar(texto, "A");
        assertThat(Marcas.poner(guardado, CORTOS, NOMBRES)).isEqualTo("Escribe a [correo] o al [celular], mira "
                + "[enlace], [enlace] y https://caso.pe/plan.");
        assertThat(Marcas.paraLaIa(guardado)).isEqualTo("Escribe a [correo] o al [celular], mira [enlace], "
                + "[enlace] y [enlace].");
        assertThat(sin.quitar("https://caso.pe/⟧ y https://caso.pe/987654321", "A")).isEqualTo("[enlace] y [enlace]");
        assertThat(sin.quitar("https://caso.pe/?c=yo%40correo.pe", "A")).isEqualTo("[enlace]");
    }

    @Test
    @DisplayName("AC-10 · se descubre si la IA cita algo tapado")
    void citaLoTapado() {
        assertThat(List.of("Trabajó en San [nombre]", "Elige al personaje B", "Dice ⟦A:#1⟧", "[DATO NO UTILIZABLE]"))
                .allMatch(Marcas::citaLoTapado);
        assertThat(List.of("Arma un plan", "Describe a un personaje", "Es un personaje clave", "personaje "))
                .noneMatch(Marcas::citaLoTapado);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            Escríbeme a ana.t@correo.pe, gracias          | Escríbeme a [correo], gracias
            Mi perfil: https://linkedin.com/in/ana.       | Mi perfil: [enlace].
            Mira www.ana.pe y wa.me/51987654321           | Mira [enlace] y [enlace]
            Llámame al +51 987 654 321 hoy                | Llámame al [celular] hoy
            Mi número es 987-654-321.                     | Mi número es [celular].
            Vendí 987654 unidades en 2024                 | Vendí 987654 unidades en 2024
            Costó 123456789 soles                         | Costó 123456789 soles
            El arroba @ solo no es un correo              | El arroba @ solo no es un correo
            987654321 912345678 o 987 654 321, 5 veces    | [celular] [celular] o [celular], 5 veces
            Llama al (+51) 987–654–321 o 0051 987654321   | Llama al [celular] o [celular]
            Cel987654321 (de noche) y (51 987654321)      | Cel[celular] (de noche) y ([celular])
            Sus notas: 9.5 8.7 6.5 4.3 2.1                | Sus notas: 9.5 8.7 6.5 4.3 2.1
            Fue en 987. 654 personas (+                   | Fue en 987. 654 personas (+
            Llama al 987654321,912345678                  | Llama al [celular],[celular]
            """)
    @DisplayName("quita correos, celulares y enlaces, y deja las demás cifras")
    void quitaElContacto(String texto, String esperado) {
        assertThat(SinNombres.sinContacto(texto)).isEqualTo(esperado);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            Postulante A va antes                         | Ana va antes
            El Postulante B y la Postulante A             | Luis y Ana
            Del Postulante B se sabe poco                 | De Luis se sabe poco
            Falta preguntarle al postulante A             | Falta preguntarle a Ana
            Postulante Z no existe                        | Postulante Z no existe
            Cada postulante a la vacante                  | Cada postulante a la vacante
            """)
    @DisplayName("vuelve a poner el nombre corto y se lleva el artículo que sobra")
    void pone(String texto, String esperado) {
        assertThat(Marcas.poner(texto, Map.of("A", "Ana", "B", "Luis"), NOMBRES)).isEqualTo(esperado);
        assertThat(Marcas.poner(null, Map.of(), Map.of())).isNull();
    }

    @Test
    @DisplayName("el nombre corto es el primero; si se repite, con lo que haga falta para distinguirlos")
    void cortos() {
        assertThat(SinNombres.cortos(List.of("Ana Torres Quispe", "Luis Paz", "Ana Torres Vega"), List.of(1, 2, 7)))
                .containsExactly("Ana Torres Quispe", "Luis", "Ana Torres Vega");
        assertThat(SinNombres.cortos(List.of("Ana Paz", "Ana Paz", "Ana"), List.of(1, 4, 5)))
                .containsExactly("Ana Paz (1.º)", "Ana Paz (4.º)", "Ana");
    }
}
