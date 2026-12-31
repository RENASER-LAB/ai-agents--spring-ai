package com.renaser.ai.ai_engine.informe.service.general;

import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Comparacion;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.CriterioComparado;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Duelo;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.EtapaComparada;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Persona;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Pregunta;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.PuntoComparado;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static com.renaser.ai.ai_engine.informe.service.general.ComparacionDePrueba.PERFIL;
import static com.renaser.ai.ai_engine.informe.service.general.ComparacionDePrueba.PRUEBA;
import static com.renaser.ai.ai_engine.informe.service.general.ComparacionDePrueba.SIMULACION;
import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Las frases que salen de los datos")
class FrasesConDatosTest {

    private final Comparacion cinco = ComparacionDePrueba.cinco();

    @Test
    @DisplayName("AC-12 · con 82 y 80 dice «Casi empatados», y con 3,1 dice cuántos puntos hay")
    void casiEmpatados() {
        Comparacion c = con("82", "80");
        assertThat(FrasesConDatos.ventaja(c.personas().get(0), c.personas().get(1), c).texto())
                .isEqualTo("Casi empatados · 2 puntos");
        assertThat(FrasesConDatos.frente(c.personas().get(0), c.personas().get(1), c))
                .isEqualTo("Casi empata con Postulante A, a 2 puntos");

        Comparacion tres = con("83", "80");
        assertThat(FrasesConDatos.ventaja(tres.personas().get(0), tres.personas().get(1), tres).parejos()).isTrue();
        Comparacion mas = con("83.1", "80");
        assertThat(FrasesConDatos.ventaja(mas.personas().get(0), mas.personas().get(1), mas))
                .isEqualTo(new FrasesConDatos.Ventaja("3,1 puntos", false));
        assertThat(FrasesConDatos.frente(mas.personas().get(0), mas.personas().get(1), mas))
                .isEqualTo("A 3,1 puntos de Postulante A");
    }

    @Test
    @DisplayName("el titular dice quién va primero y con cuánto, sin fingir una ventaja")
    void titular() {
        assertThat(FrasesConDatos.titular(con("86.1", "80")))
                .isEqualTo("Postulante A va en primer lugar, con 6,1 puntos sobre Postulante B");
        assertThat(FrasesConDatos.titular(con("81", "80"))).endsWith("con 1 punto sobre Postulante B");
        assertThat(FrasesConDatos.titular(con("80.04", "80")))
                .isEqualTo("Postulante A y Postulante B tienen la misma nota");
        assertThat(FrasesConDatos.titular(con("84", "82", "80"))).startsWith("Van muy parejos: Postulante A va");
        assertThat(FrasesConDatos.titular(con("84", "82", "60"))).startsWith("Postulante A va");
        // En el orden del ranking puede ir antes quien tiene menos nota, o no haber nota.
        assertThat(FrasesConDatos.titular(con("70", "80"))).isEqualTo("Postulante A va en primer lugar");
        assertThat(FrasesConDatos.titular(con(null, null))).isEqualTo("Postulante A va en primer lugar");
    }

    @Test
    @DisplayName("AC-06 · avisa a quién le falta una etapa, con su nombre o cuántas son, y que su lugar puede cambiar")
    void avisos() {
        assertThat(FrasesConDatos.avisos(cinco))
                .containsExactly("A Postulante E le faltan 2 etapas; su lugar puede cambiar");
        Comparacion c = conFaltas(List.of(), List.of(PRUEBA));
        assertThat(FrasesConDatos.avisos(c)).containsExactly("A Postulante B le falta la prueba; su lugar puede cambiar");
        assertThat(FrasesConDatos.titular(c))
                .isEqualTo("Postulante A va en primer lugar. A Postulante B le falta la prueba");
        assertThat(FrasesConDatos.frente(c.personas().get(0), c.personas().get(1), c))
                .isEqualTo("A Postulante B le falta la prueba; su lugar puede cambiar");
        assertThat(FrasesConDatos.avisos(conFaltas(List.of(PRUEBA), List.of(PRUEBA)))).isEmpty();
        Comparacion alReves = conFaltas(List.of(PRUEBA), List.of());
        assertThat(FrasesConDatos.ventaja(alReves.personas().get(0), alReves.personas().get(1), alReves).texto())
                .isEqualTo("Postulante B tiene más etapas calificadas");
        assertThat(FrasesConDatos.titular(alReves)).isEqualTo("Postulante A va en primer lugar");
    }

    @Test
    @DisplayName("en el orden del ranking lo dice, sin inventar una ventaja")
    void enElOrdenDelRanking() {
        Comparacion sinNota = con(null, null);
        assertThat(FrasesConDatos.frente(sinNota.personas().get(0), sinNota.personas().get(1), sinNota))
                .isEqualTo("En el orden del ranking");
        Comparacion menos = con("70", "80");
        assertThat(FrasesConDatos.frente(menos.personas().get(0), menos.personas().get(1), menos))
                .isEqualTo("Postulante B tiene 10 puntos más, pero va después en el ranking");
    }

    @Test
    @DisplayName("el par, con los datos: las notas, el criterio que más pesa a favor de cada uno y qué cambiaría")
    void duelo() {
        Duelo d = FrasesConDatos.duelo(cinco.personas().get(0), cinco.personas().get(1), cinco);

        assertThat(d.porque()).isEqualTo("Postulante A tiene 86,1 y Postulante B, 84,0. "
                + "Su mayor ventaja está en «Plan de reclutamiento».");
        assertThat(d.mejorDelOtro())
                .isEqualTo("Postulante B tiene mejor nota en «Costo por contratación»: 96 frente a 88.");
        assertThat(d.cambiaria()).isEqualTo("Que Postulante B aclare lo que tiene por verificar.");

        Duelo conFalta = FrasesConDatos.duelo(cinco.personas().get(3), cinco.personas().get(4), cinco);
        assertThat(conFalta.porque()).startsWith("Postulante D tiene 4 etapas calificadas y Postulante E, 2.");
        assertThat(conFalta.cambiaria()).isEqualTo("Lo que saque Postulante E en lo que todavía le falta.");
    }

    @Test
    @DisplayName("sin criterios en común ni ponderada, lo dice sin inventar")
    void dueloSinNada() {
        Comparacion c = con(null, null);
        Duelo d = FrasesConDatos.duelo(c.personas().get(0), c.personas().get(1), c);
        assertThat(d.porque()).isEqualTo("Postulante A va antes en el ranking de la vacante.");
        assertThat(d.mejorDelOtro()).isEqualTo("No hay un criterio en el que Postulante B tenga mejor nota.");
        assertThat(FrasesConDatos.porQueVaPrimero(c)).isEqualTo(d.porque() + " " + d.mejorDelOtro());
    }

    @Test
    @DisplayName("la línea de cada persona y sus preguntas salen de lo que ya estaba escrito")
    void deCadaPersona() {
        Persona b = cinco.personas().get(1);
        assertThat(FrasesConDatos.linea(b)).isEqualTo("Lo más fuerte: Arma un plan de reclutamiento completo. "
                + "La principal duda: Su respuesta sobre la planilla no coincide con su CV.");
        List<Pregunta> suyas = FrasesConDatos.porPersona(b, 2);
        assertThat(suyas).extracting(Pregunta::pregunta).containsExactly("¿Quién cerraba la planilla?",
                "¿Cuántos colaboradores tenía la última planilla que cerraste?");
        Persona vacia = new Persona("A", 1L, 1, null, 1, 1, List.of(), Map.of(), b.experiencia(), List.of(),
                List.of(new PuntoComparado("Ordena sola", "Que delegue.", null)), List.of(), List.of(), List.of(),
                List.of(), null, null);
        assertThat(FrasesConDatos.linea(vacia)).isNull();
        assertThat(FrasesConDatos.porPersona(vacia, 3)).extracting(Pregunta::pregunta)
                .containsExactly("¿Puedes contarme un caso concreto sobre este punto?");
    }

    @Test
    @DisplayName("las preguntas para todos salen de donde más se diferencian, dos como mucho")
    void paraTodos() {
        assertThat(FrasesConDatos.paraTodos(cinco)).hasSize(2)
                .first().extracting(Pregunta::pregunta, Pregunta::aclara).containsExactly(
                        "Cuéntame un caso de tu trabajo que muestre tu nivel en «Plan de reclutamiento».",
                        "Es uno de los criterios donde más se diferencian: 36 puntos entre la nota más alta y la más baja.");
        assertThat(FrasesConDatos.paraTodos(con("80", "70"))).isEmpty();
    }

    @Test
    @DisplayName("los nombres de las etapas: los conocidos, el del panel para una nueva y su código si no hay otro")
    void nombresDeEtapa() {
        assertThat(EtapasDelInformeGeneral.nombre(PERFIL, true, "x")).isEqualTo("CV");
        assertThat(EtapasDelInformeGeneral.nombre("REFERENCIAS", false, "Referencias")).isEqualTo("Referencias");
        assertThat(EtapasDelInformeGeneral.nombre("REFERENCIAS", false, " ")).isEqualTo("REFERENCIAS");
        assertThat(EtapasDelInformeGeneral.nombre("REFERENCIAS", false, null)).isEqualTo("REFERENCIAS");
        assertThat(EtapasDelInformeGeneral.corto(SIMULACION, false, "x")).isEqualTo("Simul.");
        assertThat(EtapasDelInformeGeneral.corto("REFERENCIAS", false, "Referencias")).isEqualTo("Referencias");
        assertThat(EtapasDelInformeGeneral.conArticulo("REFERENCIAS", false, "Referencias"))
                .isEqualTo("la etapa Referencias");
        assertThat(EtapasDelInformeGeneral.leFaltaEntero(List.of(PRUEBA), false, Map.of()))
                .isEqualTo("Le falta la prueba");
    }

    // ================================================================== ayudas

    /** Una comparación de personas con esas ponderadas y ningún criterio. */
    private Comparacion con(String... ponderadas) {
        List<Persona> personas = new ArrayList<>();
        for (int i = 0; i < ponderadas.length; i++) {
            Persona p = cinco.personas().get(i);
            personas.add(new Persona(p.letra(), p.postulacionId(), p.lugar(),
                    ponderadas[i] == null ? null : new BigDecimal(ponderadas[i]), 4, 4, List.of(), p.notas(),
                    p.experiencia(), p.fuertes(), p.fortalecer(), p.criticos(), p.porVerificar(), p.requisitos(),
                    p.logros(), p.masFuerte(), p.masRiesgoso()));
        }
        return new Comparacion(false, 5, cinco.etapas(), personas, List.of(), List.of());
    }

    private Comparacion conFaltas(List<String> deA, List<String> deB) {
        List<Persona> personas = new ArrayList<>();
        for (List<String> faltan : List.of(deA, deB)) {
            Persona p = cinco.personas().get(personas.size());
            personas.add(new Persona(p.letra(), p.postulacionId(), p.lugar(), p.ponderada(), 2 - faltan.size(), 2,
                    faltan, p.notas(), p.experiencia(), p.fuertes(), p.fortalecer(), p.criticos(), p.porVerificar(),
                    p.requisitos(), p.logros(), p.masFuerte(), p.masRiesgoso()));
        }
        List<EtapaComparada> etapas = cinco.etapas().subList(1, 3);
        List<CriterioComparado> ninguno = List.of();
        return new Comparacion(false, 2, etapas, personas, ninguno, List.of());
    }
}
