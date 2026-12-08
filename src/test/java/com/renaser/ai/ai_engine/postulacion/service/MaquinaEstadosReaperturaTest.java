package com.renaser.ai.ai_engine.postulacion.service;

import com.renaser.ai.ai_engine.auditoria.service.ServicioAuditoria;
import com.renaser.ai.ai_engine.notificacion.repository.PlantillaCorreoVacanteRepository;
import com.renaser.ai.ai_engine.notificacion.service.DireccionDelCandidato;
import com.renaser.ai.ai_engine.notificacion.service.ServicioCorreo;
import com.renaser.ai.ai_engine.parametro.service.ServicioParametros;
import com.renaser.ai.ai_engine.postulacion.entity.EstadoPostulacion;
import com.renaser.ai.ai_engine.postulacion.entity.Postulacion;
import com.renaser.ai.ai_engine.postulacion.entity.TransicionEstado;
import com.renaser.ai.ai_engine.postulacion.repository.EstadoPostulacionRepository;
import com.renaser.ai.ai_engine.postulacion.repository.PostulacionRepository;
import com.renaser.ai.ai_engine.postulacion.repository.TransicionEstadoRepository;
import com.renaser.ai.ai_engine.prueba.repository.VersionPlantillaPruebaRepository;
import com.renaser.ai.ai_engine.seguridad.dto.ContextoUsuario;
import com.renaser.ai.ai_engine.usuario.entity.Persona;
import com.renaser.ai.ai_engine.usuario.entity.Usuario;
import com.renaser.ai.ai_engine.usuario.repository.PersonaRepository;
import com.renaser.ai.ai_engine.usuario.repository.UsuarioRepository;
import com.renaser.ai.ai_engine.vacante.entity.Vacante;
import com.renaser.ai.ai_engine.vacante.repository.VacanteRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * La única salida de un estado final: reabrir a quien se cerró al postular por un requisito
 * indispensable que no marcó.
 *
 * <p>Lo que se protege es que la excepción sea UNA y estrecha. Si «de un estado final no se
 * sale» se relajara para esto, un contratado o un retirado podrían volver a la bandeja por un
 * descuido de quien llame; por eso la regla general sigue negándose y solo este método, con
 * este cierre, abre la puerta.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("Reabrir una postulación cerrada por un requisito")
class MaquinaEstadosReaperturaTest {

    @Mock private EstadoPostulacionRepository estados;
    @Mock private PostulacionRepository postulaciones;
    @Mock private TransicionEstadoRepository transiciones;
    @Mock private UsuarioRepository usuarios;
    @Mock private PersonaRepository personas;
    @Mock private VacanteRepository vacantes;
    @Mock private ServicioAuditoria auditoria;
    @Mock private ServicioCorreo correo;
    @Mock private DireccionDelCandidato direcciones;
    @Mock private ServicioEnlaceAcceso enlaces;
    @Mock private PlantillaCorreoVacanteRepository plantillasPorVacante;
    @Mock private VersionPlantillaPruebaRepository versionesDePrueba;
    @Mock private ServicioParametros parametros;

    private MaquinaEstados maquina;

    private static final ContextoUsuario TALENTO = new ContextoUsuario(10L, 20L, 1L, "EQUIPO",
            List.of(3L), Map.of("mover_postulacion", "TODO"));

    @BeforeEach
    void montar() {
        maquina = new MaquinaEstados(estados, postulaciones, transiciones, usuarios, personas,
                vacantes, auditoria, correo, direcciones, enlaces, plantillasPorVacante,
                versionesDePrueba, parametros);
        when(estados.findById("NO_CONTINUA")).thenReturn(Optional.of(estado("NO_CONTINUA", "NADIE", true)));
        when(estados.findById("POSTULADA")).thenReturn(Optional.of(estado("POSTULADA", "SISTEMA", false)));
        when(estados.findById("PERFIL_POR_CONFIRMAR"))
                .thenReturn(Optional.of(estado("PERFIL_POR_CONFIRMAR", "TALENTO", false)));
        when(estados.findById("PERFIL_TURNO_CANDIDATO"))
                .thenReturn(Optional.of(estado("PERFIL_TURNO_CANDIDATO", "CANDIDATO", false)));
        when(postulaciones.estadoBloqueandoLaFila(1437L)).thenReturn("NO_CONTINUA");
        when(postulaciones.motivoCierreDeLaBase(1437L)).thenReturn("REQUISITO_OBJETIVO");

        Usuario usuario = new Usuario();
        usuario.setId(7L);
        usuario.setPersonaId(7L);
        when(usuarios.findById(anyLong())).thenReturn(Optional.of(usuario));
        Persona persona = new Persona();
        persona.setNombre("Ana");
        when(personas.findById(anyLong())).thenReturn(Optional.of(persona));
        when(vacantes.findById(anyLong())).thenReturn(Optional.of(
                Vacante.builder().id(40L).titulo("Cajero").build()));
        when(direcciones.de(any(), anyLong())).thenReturn("ana@ejemplo.test");
        when(enlaces.enlaceAlProceso(any())).thenReturn("https://ex.renaser.pe/procesos/abc");
        when(plantillasPorVacante.findByVacanteIdAndAvisoCodigo(anyLong(), anyString()))
                .thenReturn(Optional.empty());
    }

    private static EstadoPostulacion estado(String codigo, String esperaA, boolean esFinal) {
        return EstadoPostulacion.builder().codigo(codigo).nombre(codigo).esperaA(esperaA)
                .esFinal(esFinal).build();
    }

    private static Postulacion cerrada(String motivoCierre) {
        return Postulacion.builder().id(1437L).organizacionId(1L).usuarioId(7L).vacanteId(40L)
                .uuid(UUID.randomUUID()).estadoCodigo("NO_CONTINUA").motivoCierre(motivoCierre)
                .build();
    }

    @Test
    @DisplayName("Reabre: vuelve a POSTULADA sin motivo de cierre, con la transición firmada y auditada")
    void reabre() {
        Postulacion p = cerrada("REQUISITO_OBJETIVO");

        maquina.reabrirPorRequisito(p, TALENTO, "Sí tiene secundaria completa: marcó mal");

        assertThat(p.getEstadoCodigo()).isEqualTo("POSTULADA");
        assertThat(p.getMotivoCierre()).as("ya no está cerrada").isNull();
        verify(postulaciones).save(p);

        ArgumentCaptor<TransicionEstado> t = ArgumentCaptor.forClass(TransicionEstado.class);
        verify(transiciones).save(t.capture());
        assertThat(t.getValue().getEstadoAnteriorCodigo()).isEqualTo("NO_CONTINUA");
        assertThat(t.getValue().getEstadoNuevoCodigo()).isEqualTo("POSTULADA");
        assertThat(t.getValue().getUsuarioId()).as("la marca de quién").isEqualTo(10L);
        assertThat(t.getValue().getRolId()).isEqualTo(3L);
        assertThat(t.getValue().isEsSistema()).isFalse();
        assertThat(t.getValue().getMotivo()).isEqualTo("Reabierta: Sí tiene secundaria completa: marcó mal");

        verify(auditoria).registrar(eq(1L), eq(TALENTO), eq("reabrir_postulacion"),
                eq("postulacion"), eq(1437L), any(), any(), anyString());
        // Reabrir no avisa por su cuenta: lo que se le cuenta depende de a dónde entre después.
        verifyNoInteractions(correo);
    }

    @Test
    @DisplayName("Otro motivo de cierre no se reabre: 409 legible y nada escrito")
    void otroMotivoNo() {
        Postulacion p = cerrada("DECISION_PERSONA");

        assertThatThrownBy(() -> maquina.reabrirPorRequisito(p, TALENTO, "porque sí"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("otro motivo");
        assertThat(p.getEstadoCodigo()).isEqualTo("NO_CONTINUA");
        verifyNoInteractions(transiciones, auditoria);
    }

    @Test
    @DisplayName("Ni un contratado, ni un retirado, ni una postulación en curso")
    void otrosEstadosNo() {
        for (String estado : List.of("CONTRATADO", "CERRADA", "PERFIL_TURNO_CANDIDATO")) {
            Postulacion p = cerrada("REQUISITO_OBJETIVO");
            p.setEstadoCodigo(estado);
            assertThatThrownBy(() -> maquina.reabrirPorRequisito(p, TALENTO, "motivo"))
                    .as(estado)
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining(estado);
        }
        verifyNoInteractions(transiciones);
    }

    @Test
    @DisplayName("Sin motivo escrito no se reabre")
    void sinMotivoNo() {
        assertThatThrownBy(() -> maquina.reabrirPorRequisito(cerrada("REQUISITO_OBJETIVO"), TALENTO, "  "))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(transiciones);
    }

    @Test
    @DisplayName("Si otra petición ya la reabrió, la segunda se planta: ni otra transición ni otra evaluación")
    void unDobleClicNoReabreDosVeces() {
        // La entidad en memoria dice NO_CONTINUA, pero la base —ya bloqueada— dice otra cosa.
        when(postulaciones.estadoBloqueandoLaFila(1437L)).thenReturn("PERFIL_TURNO_CANDIDATO");
        when(postulaciones.motivoCierreDeLaBase(1437L)).thenReturn(null);

        assertThatThrownBy(() -> maquina.reabrirPorRequisito(cerrada("REQUISITO_OBJETIVO"), TALENTO, "x"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("acaba de mover");
        verifyNoInteractions(transiciones, auditoria);
    }

    @Test
    @DisplayName("La regla general sigue en pie: transicionar desde NO_CONTINUA lanza igual que antes")
    void laReglaGeneralNoSeRelaja() {
        Postulacion p = cerrada("REQUISITO_OBJETIVO");

        assertThatThrownBy(() -> maquina.transicionar(p, "POSTULADA", TALENTO, "motivo", false,
                false, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("de un estado final no se sale");
    }

    @Test
    @DisplayName("Tras reabrir a una vacante sin evaluación, sale el correo «tu postulación avanza», sin enlace con token")
    void avisaSiEsperaAlEquipo() {
        Postulacion p = cerrada(null);
        p.setEstadoCodigo("PERFIL_POR_CONFIRMAR");

        maquina.avisarQueSigue(p);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<String, String>> variables = ArgumentCaptor.forClass(Map.class);
        verify(correo).enviar(eq(1L), eq(7L), eq("ana@ejemplo.test"), eq("POSTULACION_AVANZA"),
                variables.capture());
        assertThat(variables.getValue()).containsEntry("nombre", "Ana")
                .containsEntry("vacante", "Cajero")
                .containsEntry("estado", "PERFIL_POR_CONFIRMAR");
        assertThat(variables.getValue().get("enlace")).doesNotContain("token");
    }

    @Test
    @DisplayName("Si le toca a ella, no se repite: el aviso de la etapa ya salió al entrar")
    void noRepiteSiLeTocaAElla() {
        Postulacion p = cerrada(null);
        p.setEstadoCodigo("PERFIL_TURNO_CANDIDATO");

        maquina.avisarQueSigue(p);

        verify(correo, never()).enviar(any(), any(), any(), any(), any());
    }
}
