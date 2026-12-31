package com.renaser.ai.ai_engine.informe.service.general;

import com.renaser.ai.ai_engine.informe.dto.DtosInforme.Anexo;
import com.renaser.ai.ai_engine.informe.dto.DtosInforme.Bloque;
import com.renaser.ai.ai_engine.informe.dto.DtosInforme.Criterio;
import com.renaser.ai.ai_engine.informe.dto.DtosInforme.Evaluado;
import com.renaser.ai.ai_engine.informe.dto.DtosInforme.Experiencia;
import com.renaser.ai.ai_engine.informe.dto.DtosInforme.Informe;
import com.renaser.ai.ai_engine.informe.dto.DtosInforme.Nota;
import com.renaser.ai.ai_engine.informe.dto.DtosInforme.PreguntaAnexo;
import com.renaser.ai.ai_engine.informe.dto.DtosInforme.Punto;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Comparacion;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.CriterioComparado;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.EtapaComparada;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Persona;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.PreguntaComun;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.PuntoComparado;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.RespuestaComun;
import com.renaser.ai.ai_engine.informe.service.ArmadoDelInforme;
import com.renaser.ai.ai_engine.informe.service.ArmadoDelInforme.Armado;
import com.renaser.ai.ai_engine.informe.service.EtapaDelInforme;
import com.renaser.ai.ai_engine.informe.service.LoComunDelInforme;
import com.renaser.ai.ai_engine.informe.service.LoComunDelInforme.Base;
import com.renaser.ai.ai_engine.informe.service.OrdenDeLaVacante.Puesto;
import com.renaser.ai.ai_engine.perfilintegral.entity.Evaluacion;
import com.renaser.ai.ai_engine.perfilintegral.entity.HallazgoPerfil;
import com.renaser.ai.ai_engine.perfilintegral.entity.NotaCriterio;
import com.renaser.ai.ai_engine.perfilintegral.entity.NotaEtapa;
import com.renaser.ai.ai_engine.perfilintegral.repository.EvaluacionRepository;
import com.renaser.ai.ai_engine.perfilintegral.repository.NotaCriterioRepository;
import com.renaser.ai.ai_engine.perfilintegral.repository.NotaEtapaRepository;
import com.renaser.ai.ai_engine.perfilintegral.service.CalificacionPorCriterio;
import com.renaser.ai.ai_engine.pesos.entity.Etapa;
import com.renaser.ai.ai_engine.postulacion.entity.Postulacion;
import com.renaser.ai.ai_engine.postulacion.entity.TransicionEstado;
import com.renaser.ai.ai_engine.postulacion.repository.PostulacionRepository;
import com.renaser.ai.ai_engine.postulacion.repository.TransicionEstadoRepository;
import com.renaser.ai.ai_engine.prueba.entity.IntentoPrueba;
import com.renaser.ai.ai_engine.prueba.repository.IntentoPruebaRepository;
import com.renaser.ai.ai_engine.vacante.entity.Vacante;
import com.renaser.ai.ai_engine.vacante.service.RecorridoDeLaVacante;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** De lo que ya está guardado a la comparación: qué se junta, qué no se inventa y qué no se cuela. */
@DisplayName("El armado de la comparación")
class ArmadoDeLaComparacionTest {

    private static final long VACANTE = 5L;
    private static final long ANA = 11L;
    private static final long LUIS = 12L;
    private static final long ELENA = 13L;

    private final ArmadoDelInforme informes = mock(ArmadoDelInforme.class);
    private final LoComunDelInforme comun = mock(LoComunDelInforme.class);
    private final CalificacionPorCriterio porCriterio = mock(CalificacionPorCriterio.class);
    private final NotaCriterioRepository notasCriterio = mock(NotaCriterioRepository.class);
    private final NotaEtapaRepository notasEtapa = mock(NotaEtapaRepository.class);
    private final PostulacionRepository postulaciones = mock(PostulacionRepository.class);
    private final TransicionEstadoRepository transiciones = mock(TransicionEstadoRepository.class);
    private final IntentoPruebaRepository intentos = mock(IntentoPruebaRepository.class);
    private final EvaluacionRepository evaluaciones = mock(EvaluacionRepository.class);
    private final RecorridoDeLaVacante recorridos = mock(RecorridoDeLaVacante.class);
    private final ArmadoDeLaComparacion armado = new ArmadoDeLaComparacion(informes, comun, porCriterio, notasCriterio,
            notasEtapa, postulaciones, transiciones, intentos, evaluaciones, recorridos);

    private final Map<Long, Postulacion> gente = new HashMap<>();
    private final List<NotaEtapa> notas = new ArrayList<>();
    private final List<Puesto> filas = new ArrayList<>();
    private final Vacante vacante = Vacante.builder().id(VACANTE).aplicaEvaluacion(true).build();

    @BeforeEach
    void laVacante() {
        when(recorridos.de(VACANTE)).thenReturn(List.of("PERFIL_INTEGRAL", "PRUEBA_PUESTO", "SIMULACION", "VALIDACION",
                "DECISION"));
        when(recorridos.catalogo()).thenReturn(List.of(etapa("VALIDACION", "Validación")));
        when(informes.armar(any(), any(), eq(false))).thenReturn(Optional.empty());
        when(postulaciones.findAllById(any())).thenAnswer(i -> List.copyOf(gente.values()));
        when(notasEtapa.findByPostulacionIdIn(anyList())).thenReturn(notas);
        when(evaluaciones.findById(anyLong())).thenAnswer(i -> Optional.of(
                Evaluacion.builder().versionBancoNivelId(1L).versionBancoAlineacionId(2L).build()));
        persona(ANA, "Ana Torres Quispe", 90, 80, 70);
        persona(LUIS, "Luis Paredes Soto", 80, 70, null);
    }

    private static Etapa etapa(String codigo, String nombre) {
        Etapa e = new Etapa();
        e.setCodigo(codigo);
        e.setNombre(nombre);
        return e;
    }

    private void persona(long id, String nombre, Integer... suyas) {
        Postulacion p = Postulacion.builder().id(id).evaluacionId(id * 10).build();
        gente.put(id, p);
        Puesto puesto = GenteDePrueba.puesto(GenteDePrueba.fila(id, nombre, "SIMULACION"), "80", suyas);
        filas.add(puesto);
        puesto.notas().forEach((e, n) -> notas.add(
                NotaEtapa.builder().postulacionId(id).etapaCodigo(e).puntaje(n).build()));
        hallazgos(id);
    }

    private void hallazgos(long id, HallazgoPerfil... hallazgos) {
        when(comun.leer(gente.get(id))).thenReturn(new Base(gente.get(id), vacante, null, "Renaser", "x", null, null,
                null, List.of(), null, List.of(hallazgos), List.of(), null));
    }

    private static HallazgoPerfil hallazgo(String tipo, String texto) {
        return HallazgoPerfil.builder().tipo(tipo).descripcion(texto).build();
    }

    private Comparacion armar() {
        return armado.armar(vacante, ElegidosDeLaVacante.primeros(GenteDePrueba.orden(filas)));
    }

    private void conInforme(long id, EtapaDelInforme etapa, Informe informe) {
        when(informes.armar(gente.get(id), etapa, false)).thenReturn(Optional.of(new Armado(informe, null)));
    }

    private static Informe informe(List<Criterio> criterios, List<Bloque> bloques, List<PreguntaAnexo> preguntas,
                                   Experiencia experiencia) {
        return new Informe("X", "X", "Renaser", "Analista", 1L, "Ana", "ana@ejemplo.test", null,
                new Nota(BigDecimal.valueOf(74), "74", "de 100", null), null, List.of(), List.of(), experiencia, null,
                new Evaluado("Qué se evaluó", null, criterios, null), bloques, List.of(), null, List.of(), null,
                preguntas == null ? null : new Anexo("Respuestas", null, null, preguntas, null, List.of()), null, false,
                "x.pdf");
    }

    private static Criterio criterio(String nombre, String nota, int sobre, String explicacion) {
        BigDecimal valor = nota == null ? null : new BigDecimal(nota);
        return new Criterio(nombre, valor, BigDecimal.valueOf(sobre), nota, sobre == 100 ? null : "/ " + sobre,
                valor == null ? null : valor.multiply(BigDecimal.valueOf(100)).intValue() / sobre, "IA", false, null,
                null, explicacion, null, null);
    }

    private static Bloque bloque(String codigo, Punto... puntos) {
        return new Bloque(codigo, codigo, "BIEN", "Sin datos", List.of(puntos));
    }

    private static Punto punto(String texto, String detalle, String etiqueta) {
        return new Punto(texto, detalle, null, etiqueta, null);
    }

    private static PreguntaAnexo abierta(int n, String enunciado, String criterio, String respuesta) {
        return new PreguntaAnexo(n, enunciado, "Abierta" + (criterio == null ? "" : " · " + criterio), respuesta,
                n == 1 ? "Lo que demostró." : null, "La explicación.");
    }

    // ================================================================== las etapas

    @Test
    @DisplayName("AC-04 · compara el CV y las etapas que pesan; la que no pesa, solo si alguien tiene nota; la Decisión nunca")
    void lasEtapas() {
        assertThat(armar().etapas()).extracting(EtapaComparada::codigo, EtapaComparada::nombre).containsExactly(
                tuple("CV", "CV"), tuple("PERFIL_INTEGRAL", "Perfil Integral"),
                tuple("PRUEBA_PUESTO", "Prueba del puesto"), tuple("SIMULACION", "Simulación"));

        notas.add(NotaEtapa.builder().postulacionId(ANA).etapaCodigo("VALIDACION").puntaje(BigDecimal.TEN).build());
        notas.add(NotaEtapa.builder().postulacionId(ANA).etapaCodigo("DECISION").puntaje(BigDecimal.TEN).build());
        assertThat(armar().etapas()).extracting(EtapaComparada::codigo).endsWith("VALIDACION").doesNotContain("DECISION");
        assertThat(armar().etapas().getLast().peso()).isNull();
    }

    @Test
    @DisplayName("AC-06 · la etapa que falta no tiene nota y se cuenta como que falta, no como 0")
    void loQueFalta() {
        notas.add(NotaEtapa.builder().postulacionId(LUIS).etapaCodigo("SIMULACION").build());

        Persona luis = armar().personas().get(1);

        assertThat(luis.notas()).doesNotContainKey("SIMULACION").containsEntry("PRUEBA_PUESTO", BigDecimal.valueOf(70));
        assertThat(luis.faltan()).containsExactly("SIMULACION");
        assertThat(luis.hechas()).isEqualTo(2);
        assertThat(luis.total()).isEqualTo(3);
        // Sin informe del CV, la nota es la del ranking si la hay, y la experiencia dice «Sin dato».
        assertThat(luis.notas()).doesNotContainKey("CV");
        assertThat(luis.experiencia().total()).isEqualTo("Sin dato");
    }

    @Test
    @DisplayName("AC-05 · si la vacante no aplica evaluación y nadie la tiene, el Perfil es el CV y no se repite")
    void soloCv() {
        vacante.setAplicaEvaluacion(false);
        assertThat(armar().soloCv()).isFalse();

        gente.values().forEach(p -> p.setEvaluacionId(null));
        conInforme(ANA, EtapaDelInforme.CV, informe(List.of(criterio("Logros", "88", 100, "Con cifras.")), List.of(),
                null, null));
        Comparacion c = armar();

        assertThat(c.soloCv()).isTrue();
        assertThat(c.etapas().getFirst()).satisfies(e -> {
            assertThat(e.codigo()).isEqualTo("PERFIL_INTEGRAL");
            assertThat(e.nombre()).isEqualTo("CV");
        });
        assertThat(c.criterios()).extracting(CriterioComparado::etapa).containsExactly("PERFIL_INTEGRAL");
    }

    // ================================================================== los criterios

    @Test
    @DisplayName("junta el mismo criterio de la misma versión, el de más diferencia primero, y salta el que no tiene nota")
    void criterios() {
        conInforme(ANA, EtapaDelInforme.PRUEBA, informe(List.of(criterio("Orden", "17.5", 20, "Ana ordenó los pasos."),
                criterio("Plan de reclutamiento", "90", 100, "Completo."), criterio("Costos", null, 20, null)),
                List.of(), null, null));
        conInforme(LUIS, EtapaDelInforme.PRUEBA, informe(List.of(criterio("orden ", "17", 20, "Bien."),
                criterio("Plan de reclutamiento", "40", 100, "Sin fechas.")), List.of(), null, null));

        List<CriterioComparado> criterios = armar().criterios();

        assertThat(criterios).extracting(CriterioComparado::nombre, CriterioComparado::clave,
                CriterioComparado::diferencia, CriterioComparado::version).containsExactly(
                tuple("Plan de reclutamiento", "plan-de-reclutamiento", 50, null), tuple("Orden", "orden", 2, null));
        assertThat(criterios.get(1).notas().get("A")).satisfies(n -> {
            assertThat(n.nota()).isEqualTo("17,5");
            assertThat(Marcas.paraLaIa(n.porque())).isEqualTo("Postulante A ordenó los pasos.");
        });
    }

    @Test
    @DisplayName("dos versiones de la prueba no se mezclan aunque el criterio se llame igual")
    void versiones() {
        conInforme(ANA, EtapaDelInforme.PRUEBA, informe(List.of(criterio("Plan", "90", 100, null)), List.of(), null,
                null));
        conInforme(LUIS, EtapaDelInforme.PRUEBA, informe(List.of(criterio("Plan", "40", 100, null)), List.of(), null,
                null));
        when(intentos.findByPostulacionId(ANA)).thenReturn(Optional.of(
                IntentoPrueba.builder().versionPlantillaPruebaId(3L).build()));
        when(intentos.findByPostulacionId(LUIS)).thenReturn(Optional.of(
                IntentoPrueba.builder().versionBancoId(3L).build()));

        assertThat(armar().criterios()).extracting(CriterioComparado::clave, CriterioComparado::version,
                CriterioComparado::diferencia).containsExactly(tuple("plan-v1", "Versión 1", 0),
                tuple("plan-v2", "Versión 2", 0));
    }

    @Test
    @DisplayName("la Simulación se lee con su propia rúbrica, y la marca del anonimizador no se enseña")
    void laSimulacion() {
        var rubrica = List.of(com.renaser.ai.ai_engine.perfilintegral.entity.Criterio.builder().id(100L).build());
        when(porCriterio.rubricaGlobalDe("SIMULACION")).thenReturn(rubrica);
        when(porCriterio.verNotas(ANA, rubrica)).thenReturn(List.of(
                vista(100L, "Trato", 80.0, 100.0, "Escuchó [DATO NO UTILIZABLE] antes de responder."),
                vista(101L, "Cierre", 15.0, 20.0, "Cerró a tiempo."), vista(102L, "Sin calificar", null, null, null)));
        when(notasCriterio.findByPostulacionId(ANA)).thenReturn(List.of(NotaCriterio.builder().criterioId(101L)
                .ajustadaPorUsuarioId(7L).motivoAjuste("Vi la grabación").build()));

        List<CriterioComparado> criterios = armar().criterios();

        assertThat(criterios).extracting(CriterioComparado::nombre).containsExactly("Trato", "Cierre");
        assertThat(criterios.get(0).notas().get("A").porque()).isNull();
        assertThat(criterios.get(1).notas().get("A")).satisfies(n -> {
            assertThat(n.sobre()).isEqualTo("/ 20");
            assertThat(n.porcentaje()).isEqualTo(75);
            assertThat(n.ajustada()).isTrue();
            assertThat(n.motivoAjuste()).isEqualTo("Vi la grabación");
        });
        verify(porCriterio, never()).calcularNotaEtapa(any(), any(), any());
    }

    private static CalificacionPorCriterio.Vista vista(long id, String nombre, Double puntaje, Double maximo,
                                                       String explicacion) {
        return new CalificacionPorCriterio.Vista(id, nombre, maximo, puntaje, explicacion, "IA");
    }

    // ================================================================== las preguntas

    @Test
    @DisplayName("compara hasta tres respuestas abiertas que dieron todos los que llegaron, del criterio que más separa")
    void preguntas() {
        persona(ELENA, "Elena Rivas Campos", 60, null, null);
        List<Criterio> deAna = List.of(criterio("Plan", "90", 100, null), criterio("Orden", "50", 100, null));
        List<Criterio> deLuis = List.of(criterio("Plan", "40", 100, null), criterio("Orden", "55", 100, null));
        conInforme(ANA, EtapaDelInforme.PRUEBA, informe(deAna, List.of(), List.of(
                abierta(1, "¿Cómo ordenas?", "Orden", "Ana ordena por fecha."), abierta(2, "¿Tu plan?", "Plan", "Con metas."),
                abierta(3, "¿Cuánto quieres ganar?", "Orden", "4000 soles"), abierta(4, "¿Algo más?", null, "Nada."),
                abierta(5, "¿Y otra?", null, "Tampoco."), abierta(6, "Solo Ana", null, "Sí."),
                new PreguntaAnexo(7, "Cerrada", "Opción única", "A", null, null)), null));
        conInforme(LUIS, EtapaDelInforme.PRUEBA, informe(deLuis, List.of(), List.of(
                abierta(1, "¿Cómo ordenas?", "Orden", "Por cliente."), abierta(2, "¿Tu plan?", "Plan", "Publicar avisos."),
                abierta(3, "¿Cuánto quieres ganar?", "Orden", "Lo justo"), abierta(4, "¿Algo más?", null, "No."),
                abierta(5, "¿Y otra?", null, "No."), abierta(6, "Solo Ana", null, " "),
                new PreguntaAnexo(7, "Cerrada", "Opción única", "B", null, null)), null));

        List<PreguntaComun> preguntas = armar().preguntas();

        assertThat(preguntas).extracting(PreguntaComun::clave, PreguntaComun::enunciado, PreguntaComun::criterio)
                .containsExactly(tuple("pregunta.1", "¿Tu plan?", "Plan"), tuple("pregunta.2", "¿Cómo ordenas?", "Orden"),
                        tuple("pregunta.3", "¿Algo más?", null));
        assertThat(preguntas.get(1).respuestas()).containsOnlyKeys("A", "B");
        assertThat(Marcas.paraLaIa(preguntas.get(1).respuestas().get("A").respuesta()))
                .isEqualTo("Postulante A ordena por fecha.");
        assertThat(preguntas.get(1).respuestas().get("A").demostro()).isEqualTo("Lo que demostró.");
        assertThat(preguntas.get(0).respuestas().get("A").demostro()).isEqualTo("La explicación.");
    }

    @Test
    @DisplayName("si solo respondió uno no hay con quién comparar")
    void unSoloQueRespondio() {
        conInforme(ANA, EtapaDelInforme.EVALUACION, informe(List.of(), List.of(),
                List.of(abierta(1, "¿Cómo ordenas?", null, "Por fecha.")), null));
        assertThat(armar().preguntas()).isEmpty();

        conInforme(LUIS, EtapaDelInforme.EVALUACION, informe(List.of(), List.of(), null, null));
        assertThat(armar().preguntas()).isEmpty();
    }

    @Test
    @DisplayName("QA-04 · AC-07, AC-09 · una respuesta con un lugar que se llama como alguien se guarda sin el nombre y vuelve igual")
    void unLugarQueSeLlamaComoAlguien() {
        String deLuis = "En San Miguel, como Ana, elegí al Postulante B y vendí por Mercado Torres.";
        conInforme(ANA, EtapaDelInforme.PRUEBA, informe(List.of(), List.of(), List.of(
                abierta(1, "¿Qué harías en la tienda Torres?", null, "Lo que hizo Luis Paredes.")), null));
        conInforme(LUIS, EtapaDelInforme.PRUEBA, informe(List.of(), List.of(), List.of(
                abierta(1, "¿Qué harías en la tienda Torres?", null, deLuis)), null));

        Comparacion c = armar();
        PreguntaComun pregunta = c.preguntas().getFirst();

        Map<String, String> nombres = Map.of("A", "Ana Torres Quispe", "B", "Luis Paredes Soto");
        Map<String, String> cortos = Map.of("A", "Ana", "B", "Luis");
        assertThat(new ObjectMapper().writeValueAsString(c)).doesNotContain("Ana", "Luis", "Paredes", "Torres");
        assertThat(Marcas.poner(pregunta.enunciado(), cortos, nombres)).isEqualTo("¿Qué harías en la tienda Torres?");
        assertThat(Marcas.poner(pregunta.respuestas().get("B").respuesta(), cortos, nombres)).isEqualTo(deLuis);
        assertThat(Marcas.paraLaIa(pregunta.respuestas().get("B").respuesta())).isEqualTo(
                "En San Miguel, como [nombre], elegí al personaje B y vendí por Mercado [nombre].");
    }

    @Test
    @DisplayName("QA-05 · AC-09, AC-16 · lo que pide ganar no entra, lo pregunten como lo pregunten")
    void loQuePideGanar() {
        List<PreguntaAnexo> deSueldo = List.of(
                abierta(2, "¿Qué remuneración esperas para este puesto?", null, "S/ 4175 al mes, más movilidad."),
                abierta(3, "¿Cuánto te gustaría ganar?", null, "Unos 4175."),
                abierta(4, "¿Algo más que contarnos?", null, "Me gustaría ganar S/ 4175 al mes."),
                new PreguntaAnexo(5, "¿Cuánto vendías?", "Abierta", "S/ 30 000 al mes.", "Pide S/ 4175 y lo dice.", null));
        conInforme(ANA, EtapaDelInforme.PRUEBA, informe(List.of(criterio("Trato", "80", 100, "Pide un sueldo de 4175.")),
                List.of(), deSueldo, null));
        conInforme(LUIS, EtapaDelInforme.PRUEBA, informe(List.of(), List.of(), deSueldo, null));

        Comparacion c = armar();

        assertThat(c.preguntas()).extracting(PreguntaComun::enunciado).containsExactly("¿Cuánto vendías?");
        assertThat(c.preguntas().getFirst().respuestas().get("A"))
                .isEqualTo(new RespuestaComun("S/ 30 000 al mes.", null));
        assertThat(c.criterios().getFirst().notas().get("A").porque()).isNull();
        assertThat(new ObjectMapper().writeValueAsString(c)).doesNotContain("4175");
    }

    @Test
    @DisplayName("QA-05 · AC-16 · en fuertes, por fortalecer y riesgos se mira también el detalle, y el punto se queda")
    void elDetalleDeUnPunto() {
        hallazgos(ANA, HallazgoPerfil.builder().tipo("RIESGO_DESARROLLABLE").descripcion("Poca planilla.")
                .sugerencia("Aclarar por qué espera ganar S/ 4175.").build(), HallazgoPerfil.builder()
                .tipo("RIESGO_DESARROLLABLE").descripcion("Mide poco.").sugerencia("Que lleve un tablero.").build(),
                hallazgo("RIESGO_CRITICO", "Su sueldo anterior era de S/ 4175."));
        conInforme(ANA, EtapaDelInforme.CV, informe(List.of(), List.of(
                bloque("DEMUESTRA", punto("Negocia bien.", "Negoció su sueldo actual: S/ 4175.", null),
                        punto("Vendió más.", "Subió las ventas a S/ 30 000 al mes.", null)),
                bloque("NO_CUADRA", punto("Dos fechas.", "Aspira a S/ 4175 al mes.", null))), null, null));

        Comparacion c = armar();
        Persona ana = c.personas().getFirst();

        assertThat(ana.fuertes()).extracting(PuntoComparado::texto, PuntoComparado::detalle).containsExactly(
                tuple("Negocia bien.", null), tuple("Vendió más.", "Subió las ventas a S/ 30 000 al mes."));
        assertThat(ana.fortalecer()).extracting(PuntoComparado::texto, PuntoComparado::detalle).containsExactly(
                tuple("Poca planilla.", null), tuple("Mide poco.", "Que lleve un tablero."));
        assertThat(ana.criticos()).isEmpty();
        assertThat(ana.porVerificar()).extracting(PuntoComparado::texto, PuntoComparado::detalle)
                .containsExactly(tuple("Dos fechas.", null));
        assertThat(new ObjectMapper().writeValueAsString(c)).doesNotContain("4175");
    }

    // ================================================================== la persona

    @Test
    @DisplayName("lo mejor, lo riesgoso, los requisitos que no cumple y la experiencia, sin su nombre ni nada de sueldo")
    void deLaPersona() {
        hallazgos(ANA, hallazgo("FORTALEZA", "Ana ordena bien."), hallazgo("FORTALEZA", "Pide un sueldo de 4000."),
                hallazgo("RIESGO_CRITICO", "Su último puesto no se pudo confirmar."),
                hallazgo("RIESGO_DESARROLLABLE", "Poca planilla."));
        conInforme(ANA, EtapaDelInforme.CV, informe(List.of(), List.of(
                bloque("DEMUESTRA", punto("Redujo 12 días.", null, null)),
                bloque("NO_CUADRA", punto("Jefa en 2022, pero practicante.", null, null)),
                bloque("PENDIENTE", punto("Excel", "¿Qué reporte armaste?", "Declarada"))), null,
                new Experiencia("4 años", null, "Analista", "Retail Sur · 2 años", " ", List.of(), null)));
        when(transiciones.findByPostulacionIdOrderByOcurridaEnAsc(ANA)).thenReturn(List.of(
                TransicionEstado.builder().motivo("Requisito objetivo no cumplido: Licencia A1").build(),
                TransicionEstado.builder().motivo("Requisito objetivo no cumplido: Licencia A1").build(),
                TransicionEstado.builder().motivo("La reabrió el equipo").build(), TransicionEstado.builder().build()));

        Comparacion c = armar();
        Persona ana = c.personas().getFirst();

        assertThat(ana.fuertes()).extracting(p -> Marcas.paraLaIa(p.texto()))
                .containsExactly("Postulante A ordena bien.");
        assertThat(Marcas.paraLaIa(ana.masFuerte())).isEqualTo("Postulante A ordena bien.");
        assertThat(ana.masRiesgoso()).isEqualTo("Su último puesto no se pudo confirmar.");
        assertThat(ana.requisitos()).containsExactly("Licencia A1");
        assertThat(ana.logros()).extracting(PuntoComparado::texto).containsExactly("Redujo 12 días.");
        assertThat(ana.porVerificar()).extracting(PuntoComparado::texto, PuntoComparado::estado).containsExactly(
                tuple("Jefa en 2022, pero practicante.", "No cuadra"), tuple("Excel", "Declarada"));
        assertThat(ana.experiencia().ultimoDetalle()).isEqualTo("Retail Sur · 2 años");
        assertThat(ana.experiencia().formacion()).isEqualTo("Sin dato");
        assertThat(ana.notas()).containsEntry("CV", BigDecimal.valueOf(74));
        assertThat(new ObjectMapper().writeValueAsString(c)).doesNotContain("Ana ", "Torres", "ejemplo.test", "4000");
    }

    @Test
    @DisplayName("sin fortalezas escritas usa lo que demuestra el CV y, si tampoco, el criterio donde sacó más")
    void sinFortalezas() {
        hallazgos(LUIS, hallazgo("RIESGO_DESARROLLABLE", "Poca planilla."));
        conInforme(ANA, EtapaDelInforme.CV, informe(List.of(), List.of(bloque("DEMUESTRA", punto("Redujo 12 días.", null,
                null))), null, null));
        conInforme(LUIS, EtapaDelInforme.PRUEBA, informe(List.of(criterio("Orden", "50", 100, null),
                criterio("Plan", "70", 100, null)), List.of(), null, null));

        List<Persona> personas = armar().personas();

        assertThat(personas.get(0).fuertes()).extracting(PuntoComparado::texto, PuntoComparado::estado)
                .containsExactly(tuple("Redujo 12 días.", "Demostrado"));
        assertThat(personas.get(0).masRiesgoso()).isNull();
        assertThat(personas.get(1).masFuerte()).isEqualTo("Su nota más alta está en «Plan»");
        assertThat(personas.get(1).masRiesgoso()).isEqualTo("Poca planilla.");
    }

    @Test
    @DisplayName("lo que sigue por verificar sale de la última etapa que rindió, sin lo resuelto ni el sueldo")
    void porVerificar() {
        conInforme(ANA, EtapaDelInforme.CV, informe(List.of(), List.of(
                bloque("PENDIENTE", punto("Duda del CV", null, "Declarada"))), null, null));
        conInforme(ANA, EtapaDelInforme.EVALUACION, informe(List.of(), List.of(
                bloque("PIDIO_EL_CV", punto("Excel", null, "Por contrastar"), punto("Inglés", null, "Resuelto")),
                bloque("PENDIENTE", punto("Muy ideal", "¿Cuál es tu sueldo?", null), punto("Un error propio", null, null))),
                null, null));
        assertThat(armar().personas().getFirst().porVerificar()).extracting(PuntoComparado::texto)
                .containsExactly("Excel", "Un error propio");

        conInforme(ANA, EtapaDelInforme.PRUEBA, informe(List.of(), List.of(
                bloque("PENDIENTE", punto("No entregó el cronograma", null, "No entregado"))), null, null));
        assertThat(armar().personas().getFirst().porVerificar()).extracting(PuntoComparado::texto)
                .containsExactly("No entregó el cronograma");
    }

    @Test
    @DisplayName("AC-07 · nunca pide los textos por etapa que falten: abrir el informe general no gasta IA")
    void noPideTextos() {
        armar();

        verify(informes, never()).armar(any(), any(), eq(true));
    }

    @Test
    @DisplayName("las claves de los criterios son legibles y no se repiten")
    void claves() {
        assertThat(ArmadoDeLaComparacion.slug("  Visión / Ñandú (2) ")).isEqualTo("vision-nandu-2");
        assertThat(ArmadoDeLaComparacion.slug("***")).isEqualTo("criterio");
        conInforme(ANA, EtapaDelInforme.PRUEBA, informe(List.of(criterio("Plan A", "90", 100, null),
                criterio("Plan-A", "80", 100, null)), List.of(), null, null));

        assertThat(armar().criterios()).extracting(CriterioComparado::clave).containsExactly("plan-a", "plan-a-2");
    }
}
