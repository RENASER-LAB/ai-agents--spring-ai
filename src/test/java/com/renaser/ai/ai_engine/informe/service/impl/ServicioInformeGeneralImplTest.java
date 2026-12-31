package com.renaser.ai.ai_engine.informe.service.impl;

import com.renaser.ai.ai_engine.ai.service.ColaCalificacionIa;
import com.renaser.ai.ai_engine.ai.service.ColaCalificacionIa.Seguimiento;
import com.renaser.ai.ai_engine.ai.exception.ResourceNotFoundException;
import com.renaser.ai.ai_engine.informe.dto.DtosInforme.ArchivoArmado;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.CandidatoVista;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Comparacion;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.EntradaAlInforme;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.InformeGeneral;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.PersonaVista;
import com.renaser.ai.ai_engine.informe.entity.InformeGeneralGuardado;
import com.renaser.ai.ai_engine.informe.service.OrdenDeLaVacante.Orden;
import com.renaser.ai.ai_engine.informe.service.OrdenDeLaVacante.Puesto;
import com.renaser.ai.ai_engine.informe.service.general.ArmadoDeLaComparacion;
import com.renaser.ai.ai_engine.informe.service.general.CapitulosDelInformeGeneral;
import com.renaser.ai.ai_engine.informe.service.general.ComparacionDePrueba;
import com.renaser.ai.ai_engine.informe.service.general.GenteDePrueba;
import com.renaser.ai.ai_engine.informe.service.general.GuardadoDelInformeGeneral;
import com.renaser.ai.ai_engine.informe.service.general.PdfDelInformeGeneral;
import com.renaser.ai.ai_engine.organizacion.entity.Organizacion;
import com.renaser.ai.ai_engine.organizacion.repository.OrganizacionRepository;
import com.renaser.ai.ai_engine.perfilintegral.dto.DtosPerfilIntegral.FilaRanking;
import com.renaser.ai.ai_engine.perfilintegral.entity.NotaEtapa;
import com.renaser.ai.ai_engine.perfilintegral.repository.NotaEtapaRepository;
import com.renaser.ai.ai_engine.perfilintegral.service.ServicioPerfilIntegralPanel;
import com.renaser.ai.ai_engine.postulacion.entity.Postulacion;
import com.renaser.ai.ai_engine.postulacion.repository.PostulacionRepository;
import com.renaser.ai.ai_engine.seguridad.dto.ContextoUsuario;
import com.renaser.ai.ai_engine.usuario.service.NombresDeUsuarios;
import com.renaser.ai.ai_engine.vacante.entity.Vacante;
import com.renaser.ai.ai_engine.vacante.service.AlcanceSobreLaVacante;
import com.renaser.ai.ai_engine.vacante.service.RecorridoDeLaVacante;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("El informe general de una vacante")
class ServicioInformeGeneralImplTest {

    private static final long VACANTE = 5L;
    private static final long EMPRESA = 1L;
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final List<String> PERMISOS = List.of("ver_embudo", "ver_perfil_integral",
            "ver_respuestas_evaluacion", "abrir_ficha_candidato");
    private static final String LOS_CINCO = "11-12-13-14-15";

    @Mock private AlcanceSobreLaVacante alcance;
    @Mock private ServicioPerfilIntegralPanel tandas;
    @Mock private NotaEtapaRepository notasEtapa;
    @Mock private RecorridoDeLaVacante recorridos;
    @Mock private PostulacionRepository postulaciones;
    @Mock private OrganizacionRepository organizaciones;
    @Mock private NombresDeUsuarios nombres;
    @Mock private ArmadoDeLaComparacion armado;
    @Mock private GuardadoDelInformeGeneral guardado;
    @Mock private ColaCalificacionIa cola;
    @Mock private CapitulosDelInformeGeneral capitulos;
    @Mock private PdfDelInformeGeneral generadorPdf;
    @InjectMocks private ServicioInformeGeneralImpl servicio;

    private final Comparacion cinco = ComparacionDePrueba.cinco();
    private final ContextoUsuario quien = conPermisos(PERMISOS);
    private final Vacante vacante = Vacante.builder().id(VACANTE).organizacionId(EMPRESA)
            .remuneracionTipo("FIJA").build();
    private final List<Puesto> filas = new ArrayList<>();

    private static ContextoUsuario conPermisos(List<String> permisos) {
        Map<String, String> suyos = new HashMap<>();
        permisos.forEach(p -> suyos.put(p, "TODO"));
        return new ContextoUsuario(7L, 2L, EMPRESA, "EQUIPO", List.of(1L), suyos);
    }

    /** Los cinco de siempre, más Iván y Nora detrás. */
    @BeforeEach
    void laVacante() {
        String[] nombresDeTodos = {"Ana Torres Quispe", "Luis Paredes Soto", "Elena Rivas Campos", "Marco Díaz León",
                "Rosa Medina Paz", "Iván Soto Paz", "Nora Salas Ruiz"};
        for (int i = 0; i < nombresDeTodos.length; i++) {
            filas.add(GenteDePrueba.puesto(GenteDePrueba.fila(11L + i, nombresDeTodos[i], "SIMULACION"),
                    String.valueOf(90 - i), 90 - i, 90 - i, 90 - i));
        }
        lenient().when(alcance.laVacanteVisible(any(), eq(VACANTE), anyString())).thenReturn(vacante);
        lenient().when(organizaciones.findById(EMPRESA)).thenReturn(Optional.of(
                Organizacion.builder().id(EMPRESA).nombre("Renaser Consulting").build()));
        lenient().when(armado.armar(eq(vacante), any())).thenAnswer(i -> {
            var elegidos = i.getArgument(1, com.renaser.ai.ai_engine.informe.service.general.ElegidosDeLaVacante
                    .Elegidos.class);
            return new Comparacion(false, elegidos.calificados(), cinco.etapas(), cinco.personas().stream()
                    .filter(p -> elegidos.ids().contains(p.postulacionId())).toList(), List.of(), List.of());
        });
        lenient().when(cola.comoVaElInformeGeneral(anyLong())).thenReturn(new Seguimiento("SIN_PEDIR", null));
        lenient().when(recorridos.catalogo()).thenReturn(List.of());
        lenient().when(recorridos.de(VACANTE)).thenReturn(List.copyOf(GenteDePrueba.pesos().keySet()));
        ordenar();
    }

    /** El orden sale de la regla de siempre, con las notas de cada uno. */
    private void ordenar() {
        Orden orden = GenteDePrueba.orden(filas);
        List<NotaEtapa> notas = new ArrayList<>();
        for (Puesto p : filas) {
            p.notas().forEach((etapa, nota) -> notas.add(NotaEtapa.builder().postulacionId(p.fila().postulacionId())
                    .etapaCodigo(etapa).puntaje(nota).build()));
        }
        lenient().when(tandas.ranking(any(), eq(VACANTE))).thenReturn(orden.ranking());
        lenient().when(tandas.pesosDeLasEtapas(any(), eq(VACANTE))).thenReturn(GenteDePrueba.pesos());
        lenient().when(notasEtapa.findByPostulacionIdIn(any())).thenReturn(notas);
    }

    private InformeGeneralGuardado informe(long id, String estado, String clave, boolean primeros) {
        boolean escrito = InformeGeneralGuardado.GENERADO.equals(estado);
        Instant hace = Instant.now().minus(Duration.ofHours(2));
        return InformeGeneralGuardado.builder().id(id).organizacionId(EMPRESA).vacanteId(VACANTE).estado(estado)
                .clavePersonas(clave).eranLosPrimeros(primeros).datos(JSON.writeValueAsString(cinco))
                .textos(escrito ? JSON.writeValueAsString(ComparacionDePrueba.textos(cinco)) : null)
                .pedidoPorUsuarioId(escrito ? 7L : null).pedidoEn(hace).generadoEn(escrito ? hace : null).build();
    }

    private void enCurso(InformeGeneralGuardado i, String como) {
        when(guardado.enCurso(VACANTE)).thenReturn(Optional.of(i));
        lenient().when(cola.comoVaElInformeGeneral(i.getId())).thenReturn(new Seguimiento(como, null));
    }

    @Nested
    @DisplayName("Quién puede verlo")
    class Permisos {

        @Test
        @DisplayName("AC-18 · sin alguno de los cuatro permisos no se ve, no se genera y no se descarga")
        void sinPermiso() {
            for (String falta : PERMISOS) {
                ContextoUsuario sinEse = conPermisos(PERMISOS.stream().filter(p -> !p.equals(falta)).toList());
                assertThatThrownBy(() -> servicio.ver(sinEse, VACANTE, null))
                        .isInstanceOf(AccessDeniedException.class).hasMessageContaining(falta);
                assertThatThrownBy(() -> servicio.generar(sinEse, VACANTE, null))
                        .isInstanceOf(AccessDeniedException.class);
                assertThatThrownBy(() -> servicio.pdf(sinEse, VACANTE, null, true))
                        .isInstanceOf(AccessDeniedException.class);
            }
            verifyNoInteractions(tandas, guardado, generadorPdf);
        }

        @Test
        @DisplayName("AC-18 · una vacante de otra empresa o que no alcanza con uno de los permisos no existe para él")
        void ajena() {
            when(alcance.laVacanteVisible(quien, VACANTE, "abrir_ficha_candidato"))
                    .thenThrow(new ResourceNotFoundException("Vacante", "id", VACANTE));

            assertThatThrownBy(() -> servicio.ver(quien, VACANTE, null)).isInstanceOf(ResourceNotFoundException.class);
            verifyNoInteractions(tandas, guardado);
        }

        @Test
        @DisplayName("AC-01 · el botón sabe si puede verlo y cuántos calificados hay, sin armar el ranking")
        void laEntrada() {
            when(postulaciones.findByVacanteIdOrderByCreadoEnDesc(VACANTE)).thenReturn(List.of(
                    Postulacion.builder().id(11L).estadoCodigo("SIMULACION").build(),
                    Postulacion.builder().id(12L).estadoCodigo("NO_CONTINUA").build(),
                    Postulacion.builder().id(13L).estadoCodigo("PERFIL_INTEGRAL").build()));
            when(notasEtapa.findByPostulacionIdIn(List.of(11L, 13L))).thenReturn(List.of(
                    NotaEtapa.builder().postulacionId(11L).etapaCodigo("PERFIL_INTEGRAL").puntaje(BigDecimal.TEN).build(),
                    NotaEtapa.builder().postulacionId(11L).etapaCodigo("PRUEBA_PUESTO").puntaje(BigDecimal.TEN).build(),
                    NotaEtapa.builder().postulacionId(13L).etapaCodigo("PERFIL_INTEGRAL").build(),
                    NotaEtapa.builder().postulacionId(13L).etapaCodigo("OTRA").puntaje(BigDecimal.TEN).build()));

            assertThat(servicio.entrada(quien, VACANTE)).isEqualTo(new EntradaAlInforme(true, 1));
            assertThat(servicio.entrada(conPermisos(List.of("ver_embudo")), VACANTE))
                    .isEqualTo(new EntradaAlInforme(false, 0));
            when(postulaciones.findByVacanteIdOrderByCreadoEnDesc(VACANTE)).thenReturn(List.of());
            assertThat(servicio.entrada(quien, VACANTE).calificados()).isZero();
            verifyNoInteractions(tandas);
        }

        @Test
        @DisplayName("la pretensión sale solo a quien puede verla, y solo si la vacante enseña su sueldo")
        void laPretension() {
            FilaRanking ana = filas.get(0).fila();
            when(ana.pretensionDeclarada()).thenReturn(new BigDecimal("4500"));
            when(ana.pretensionDeclaradaMoneda()).thenReturn("PEN");
            FilaRanking luis = filas.get(1).fila();
            when(luis.pretensionMin()).thenReturn(new BigDecimal("4000"));
            when(luis.pretensionMax()).thenReturn(new BigDecimal("5000"));
            when(luis.pretensionMoneda()).thenReturn("PEN");
            FilaRanking elena = filas.get(2).fila();
            when(elena.pretensionMax()).thenReturn(new BigDecimal("3800"));
            when(elena.pretensionMoneda()).thenReturn("PEN");

            assertThat(servicio.ver(quien, VACANTE, null)).satisfies(i -> {
                assertThat(i.vePretension()).isFalse();
                assertThat(i.personas()).extracting(PersonaVista::pretension).containsOnlyNulls();
            });

            var ranking = tandas.ranking(quien, VACANTE);
            when(ranking.puedeVerPretension()).thenReturn(true);
            InformeGeneral conPretension = servicio.ver(quien, VACANTE, null);
            assertThat(conPretension.vePretension()).isTrue();
            assertThat(conPretension.personas().get(0).pretension()).contains("500").doesNotContain(" a ");
            assertThat(conPretension.personas().get(1).pretension()).contains(" a ");
            assertThat(conPretension.personas().get(2).pretension()).contains("800");
            assertThat(conPretension.personas().get(3).pretension()).isNull();

            vacante.setRemuneracionTipo(null);
            assertThat(servicio.ver(quien, VACANTE, null).vePretension()).isFalse();
        }
    }

    @Nested
    @DisplayName("Ver")
    class Ver {

        @Test
        @DisplayName("AC-07 · sin generar enseña la comparación de hoy sin textos, y no llama a la IA")
        void sinGenerar() {
            InformeGeneral i = servicio.ver(quien, VACANTE, null);

            assertThat(i.estado()).isEqualTo("SIN_GENERAR");
            assertThat(i.textos()).isNull();
            assertThat(i.personas()).extracting(PersonaVista::nombre).startsWith("Ana Torres Quispe").hasSize(5);
            assertThat(i.sonLosPrimeros()).isTrue();
            assertThat(i.calificados()).isEqualTo(7);
            assertThat(i.empresa()).isEqualTo("Renaser Consulting");
            assertThat(i.candidatos()).extracting(CandidatoVista::postulacionId, CandidatoVista::lugar)
                    .contains(tuple(17L, 7));
            verify(cola, never()).encolarInformeGeneral(anyLong(), anyLong());
            verify(guardado, never()).abrir(any(), any(), any());
        }

        @Test
        @DisplayName("con menos de dos calificados no hay informe")
        void sinGente() {
            filas.subList(1, filas.size()).clear();
            ordenar();

            assertThatThrownBy(() -> servicio.ver(quien, VACANTE, null)).isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("al menos dos");
            assertThatThrownBy(() -> servicio.generar(quien, VACANTE, null)).isInstanceOf(IllegalStateException.class);
        }

        @Test
        @DisplayName("AC-13 · personas que no valen: un pedido mal hecho, sin decir de quién se trata")
        void personasQueNoValen() {
            assertThatThrownBy(() -> servicio.ver(quien, VACANTE, List.of(11L)))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> servicio.ver(quien, VACANTE, List.of(11L, 999L)))
                    .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("no está calificada");
        }

        @Test
        @DisplayName("QA-06 · AC-13 · una persona vacía es un pedido mal hecho al verlo, al generarlo y al descargarlo")
        void personaVacia() {
            List<Long> conHueco = Arrays.asList(null, 11L);

            assertThatThrownBy(() -> servicio.ver(quien, VACANTE, conHueco))
                    .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("viene vacía");
            assertThatThrownBy(() -> servicio.generar(quien, VACANTE, conHueco))
                    .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("viene vacía");
            assertThatThrownBy(() -> servicio.pdf(quien, VACANTE, conHueco, false))
                    .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("viene vacía");
        }

        @Test
        @DisplayName("AC-13 · elegir a las cinco primeras una a una es el informe de las primeras")
        void lasPrimerasUnaAUna() {
            assertThat(servicio.ver(quien, VACANTE, List.of(15L, 14L, 13L, 12L, 11L)).sonLosPrimeros()).isTrue();
            InformeGeneral dos = servicio.ver(quien, VACANTE, List.of(12L, 14L));
            assertThat(dos.sonLosPrimeros()).isFalse();
            assertThat(dos.primeros()).containsExactly(11L, 12L, 13L, 14L, 15L);
            assertThat(dos.paraGenerar()).containsExactly(12L, 14L);
        }

        @Test
        @DisplayName("AC-08 · con los mismos datos enseña los textos guardados, cuándo y quién lo pidió")
        void generado() {
            when(guardado.escritaCon(eq(VACANTE), eq(LOS_CINCO), any()))
                    .thenReturn(Optional.of(informe(70L, "GENERADO", LOS_CINCO, true)));
            when(nombres.de(7L)).thenReturn("Mariela Vega");

            InformeGeneral i = servicio.ver(quien, VACANTE, null);

            assertThat(i.estado()).isEqualTo("GENERADO");
            assertThat(i.generadoPor()).isEqualTo("Mariela Vega");
            assertThat(i.textos().porQueVaPrimero()).startsWith("Ana");
            assertThat(i.motivo()).isNull();
        }

        @Test
        @DisplayName("AC-11 · si los primeros cambiaron, enseña el de antes y dice quién entró y quién salió")
        void otrosPrimeros() {
            // Iván adelanta a Rosa.
            Puesto rosa = filas.remove(4);
            filas.add(rosa);
            filas.set(4, GenteDePrueba.puesto(filas.get(4).fila(), "87", 87, 87, 87));
            filas.set(6, GenteDePrueba.puesto(rosa.fila(), "50", 50, 50, 50));
            ordenar();
            when(guardado.ultimaEscrita(VACANTE, "11-12-13-14-16", true))
                    .thenReturn(Optional.of(informe(70L, "GENERADO", LOS_CINCO, true)));

            InformeGeneral i = servicio.ver(quien, VACANTE, null);

            assertThat(i.estado()).isEqualTo("GENERADO");
            assertThat(i.cambios()).anySatisfy(c -> assertThat(c).contains("Iván Soto Paz", "Rosa"));
            assertThat(i.personas()).extracting(PersonaVista::postulacionId).contains(15L);
            assertThat(i.paraGenerar()).containsExactly(11L, 12L, 13L, 14L, 16L);
        }

        @Test
        @DisplayName("quien deja de continuar se queda en el informe ya escrito, y se avisa")
        void yaNoContinua() {
            filas.set(1, GenteDePrueba.puesto(GenteDePrueba.fila(12L, "Luis Paredes Soto", "NO_CONTINUA"), "89", 89, 89,
                    89));
            ordenar();
            when(guardado.ultimaEscrita(VACANTE, LOS_CINCO, false))
                    .thenReturn(Optional.of(informe(70L, "GENERADO", LOS_CINCO, true)));

            InformeGeneral i = servicio.ver(quien, VACANTE, List.of(11L, 12L, 13L, 14L, 15L));

            assertThat(i.cambios()).contains("Luis ya no continúa en el proceso.");
            assertThat(i.personas().get(1).sigue()).isFalse();
            assertThat(i.paraGenerar()).containsExactly(11L, 13L, 14L, 15L);
            assertThat(i.candidatos()).extracting(CandidatoVista::postulacionId).doesNotContain(12L);
        }

        @Test
        @DisplayName("mientras se escribe lo dice, también al que entra después; el de otro grupo no se mezcla")
        void escribiendo() {
            enCurso(informe(71L, "ESCRIBIENDO", LOS_CINCO, true), "EN_CURSO");

            assertThat(servicio.ver(quien, VACANTE, null).estado()).isEqualTo("ESCRIBIENDO");
            assertThat(servicio.ver(quien, VACANTE, List.of(11L, 12L)).estado()).isEqualTo("SIN_GENERAR");
        }

        @Test
        @DisplayName("AC-17 · una detenida o a la que se le perdió el trabajo es un fallo que se puede reintentar")
        void detenida() {
            InformeGeneralGuardado parada = informe(71L, "ESCRIBIENDO", LOS_CINCO, true);
            enCurso(parada, "DETENIDA");
            when(guardado.ultimoIntento(VACANTE, LOS_CINCO)).thenReturn(Optional.of(parada));

            InformeGeneral i = servicio.ver(quien, VACANTE, null);
            assertThat(i.estado()).isEqualTo("ERROR");
            assertThat(i.motivo()).isEqualTo("La IA no pudo terminar.");
            assertThat(i.textos()).isNull();

            when(cola.porQueNoSePuedeUsarLaIa(EMPRESA)).thenReturn("Se acabó el cupo del mes.");
            assertThat(servicio.ver(quien, VACANTE, null).motivo()).isEqualTo("Se acabó el cupo del mes.");

            when(cola.comoVaElInformeGeneral(71L)).thenReturn(new Seguimiento("SIN_PEDIR", null));
            assertThat(servicio.ver(quien, VACANTE, null).estado()).isEqualTo("ERROR");
            // Recién abierta todavía puede no tener su trabajo.
            parada.setPedidoEn(Instant.now());
            assertThat(servicio.ver(quien, VACANTE, null).estado()).isEqualTo("ESCRIBIENDO");
        }

        @Test
        @DisplayName("AC-17 · si falla volver a generar, se conserva el anterior y se dice que no se pudo")
        void fallaVolverAGenerar() {
            when(guardado.ultimaEscrita(VACANTE, LOS_CINCO, true))
                    .thenReturn(Optional.of(informe(70L, "GENERADO", LOS_CINCO, true)));
            InformeGeneralGuardado fallido = informe(72L, "FALLIDO", LOS_CINCO, true);
            fallido.setMotivo("No terminó de escribirse.");
            when(guardado.ultimoIntento(VACANTE, LOS_CINCO)).thenReturn(Optional.of(fallido));

            InformeGeneral i = servicio.ver(quien, VACANTE, null);

            assertThat(i.estado()).isEqualTo("GENERADO");
            assertThat(i.textos()).isNotNull();
            assertThat(i.motivo()).isEqualTo("No terminó de escribirse.");

            // Uno anterior al que se enseña ya no importa.
            fallido.setId(60L);
            assertThat(servicio.ver(quien, VACANTE, null).motivo()).isNull();
        }
    }

    @Nested
    @DisplayName("Generar")
    class Generar {

        private void abre() {
            when(guardado.abrir(any(), any(), any())).thenAnswer(i -> {
                InformeGeneralGuardado nuevo = i.getArgument(0);
                nuevo.setId(80L);
                return nuevo;
            });
        }

        @Test
        @DisplayName("AC-08 · abre uno y lo encola una sola vez, con quién lo pidió")
        void pide() {
            abre();
            when(cola.encolarInformeGeneral(EMPRESA, 80L)).thenReturn(true);

            servicio.generar(quien, VACANTE, List.of(12L, 14L));

            verify(guardado).abrir(argThat(i -> "12-14".equals(i.getClavePersonas()) && !i.isEranLosPrimeros()
                    && Long.valueOf(7L).equals(i.getPedidoPorUsuarioId())), any(), isNull());
            verify(cola).encolarInformeGeneral(EMPRESA, 80L);
            verify(guardado, never()).fallar(anyLong(), anyString());
        }

        @Test
        @DisplayName("AC-08 · con los mismos datos y personas devuelve el que ya hay, sin gastar")
        void yaEstaba() {
            when(guardado.escritaCon(eq(VACANTE), eq(LOS_CINCO), any()))
                    .thenReturn(Optional.of(informe(70L, "GENERADO", LOS_CINCO, true)));

            assertThat(servicio.generar(quien, VACANTE, null).estado()).isEqualTo("GENERADO");
            verify(guardado, never()).abrir(any(), any(), any());
            verify(cola, never()).encolarInformeGeneral(anyLong(), anyLong());
        }

        @Test
        @DisplayName("si ya se está escribiendo otro en la vacante, devuelve ese y no abre otro")
        void yaHayUno() {
            enCurso(informe(71L, "ESCRIBIENDO", LOS_CINCO, false), "EN_CURSO");

            InformeGeneral i = servicio.generar(quien, VACANTE, List.of(16L, 17L));

            assertThat(i.estado()).isEqualTo("ESCRIBIENDO");
            assertThat(i.personas()).extracting(PersonaVista::postulacionId).containsExactly(11L, 12L, 13L, 14L, 15L);
            verify(guardado, never()).abrir(any(), any(), any());
        }

        @Test
        @DisplayName("dos personas pulsan a la vez: la base deja pasar una y la otra ve esa misma")
        void aLaVez() {
            InformeGeneralGuardado elOtro = informe(71L, "ESCRIBIENDO", LOS_CINCO, true);
            when(guardado.enCurso(VACANTE)).thenReturn(Optional.empty(), Optional.of(elOtro));
            when(guardado.abrir(any(), any(), any())).thenThrow(new DataIntegrityViolationException("uno solo"));

            assertThat(servicio.generar(quien, VACANTE, null).estado()).isEqualTo("ESCRIBIENDO");
            verify(cola, never()).encolarInformeGeneral(anyLong(), anyLong());
        }

        @Test
        @DisplayName("si la otra acabó mientras tanto, enseña cómo quedó")
        void laOtraYaAcabo() {
            when(guardado.abrir(any(), any(), any())).thenThrow(new DataIntegrityViolationException("uno solo"));

            assertThat(servicio.generar(quien, VACANTE, null).estado()).isEqualTo("SIN_GENERAR");
        }

        @Test
        @DisplayName("una que se quedó parada se cierra al pedir otra")
        void cierraLaParada() {
            InformeGeneralGuardado parada = informe(71L, "ESCRIBIENDO", LOS_CINCO, true);
            enCurso(parada, "DETENIDA");
            abre();
            when(cola.encolarInformeGeneral(EMPRESA, 80L)).thenReturn(true);

            servicio.generar(quien, VACANTE, null);

            verify(guardado).abrir(any(), any(), eq(parada));
        }

        @Test
        @DisplayName("AC-17 · sin cupo o con la empresa suspendida se dice y no se abre nada")
        void sinCupo() {
            when(cola.porQueNoSePuedeUsarLaIa(EMPRESA)).thenReturn("Se acabó el cupo del mes.");

            assertThatThrownBy(() -> servicio.generar(quien, VACANTE, null)).isInstanceOf(IllegalStateException.class)
                    .hasMessage("Se acabó el cupo del mes.");
            verify(guardado, never()).abrir(any(), any(), any());
        }

        @Test
        @DisplayName("si no se pudo encolar, queda como fallido y no «escribiendo» para siempre")
        void noSeEncolo() {
            abre();
            when(cola.encolarInformeGeneral(EMPRESA, 80L)).thenReturn(false);

            servicio.generar(quien, VACANTE, null);

            verify(guardado).fallar(80L, "La IA no pudo terminar.");
        }
    }

    @Nested
    @DisplayName("Descargar")
    class Descargar {

        @Test
        @DisplayName("sin generar no hay PDF")
        void sinGenerar() {
            assertThatThrownBy(() -> servicio.pdf(quien, VACANTE, null, true)).isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("todavía no está generado");
            verifyNoInteractions(generadorPdf);
        }

        @Test
        @DisplayName("AC-15 · el completo lleva los capítulos y «Solo la comparación» no los arma")
        void losDos() {
            when(guardado.escritaCon(eq(VACANTE), eq(LOS_CINCO), any()))
                    .thenReturn(Optional.of(informe(70L, "GENERADO", LOS_CINCO, true)));
            when(generadorPdf.generar(any(), any())).thenReturn(new byte[]{1, 2});

            ArchivoArmado uno = servicio.pdf(quien, VACANTE, null, false);
            assertThat(uno.nombre()).startsWith("Informe general - Analista de Recursos Humanos - ").endsWith(".pdf");
            assertThat(uno.tipo()).isEqualTo("application/pdf");
            verifyNoInteractions(capitulos);
            verify(generadorPdf).generar(any(), eq(List.of()));

            servicio.pdf(quien, VACANTE, null, true);
            verify(capitulos).de(eq(quien), any());
            verify(cola, never()).encolarInformeGeneral(anyLong(), anyLong());
            verify(armado, never()).armar(isNull(), any());
            verify(guardado, never()).ultimaEscrita(anyLong(), anyString(), anyBoolean());
        }
    }
}
