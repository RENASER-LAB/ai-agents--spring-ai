package com.renaser.ai.ai_engine.portal.service.impl;

import com.renaser.ai.ai_engine.consentimiento.service.TextosDeConsentimiento;
import com.renaser.ai.ai_engine.archivo.entity.Archivo;
import com.renaser.ai.ai_engine.archivo.service.AlmacenArchivos;
import com.renaser.ai.ai_engine.consentimiento.repository.ConsentimientoRepository;
import com.renaser.ai.ai_engine.consentimiento.repository.TextoConsentimientoRepository;
import com.renaser.ai.ai_engine.notificacion.service.ServicioCorreo;
import com.renaser.ai.ai_engine.organizacion.repository.OrganizacionRepository;
import com.renaser.ai.ai_engine.perfilintegral.service.ServicioEvaluacion;
import com.renaser.ai.ai_engine.postulacion.entity.Cv;
import com.renaser.ai.ai_engine.postulacion.entity.Postulacion;
import com.renaser.ai.ai_engine.postulacion.entity.TransicionEstado;
import com.renaser.ai.ai_engine.postulacion.repository.CvRepository;
import com.renaser.ai.ai_engine.postulacion.repository.EnlaceCvRepository;
import com.renaser.ai.ai_engine.postulacion.repository.EstadoPostulacionRepository;
import com.renaser.ai.ai_engine.postulacion.repository.PostulacionRepository;
import com.renaser.ai.ai_engine.postulacion.repository.TransicionEstadoRepository;
import com.renaser.ai.ai_engine.postulacion.service.MaquinaEstados;
import com.renaser.ai.ai_engine.seguridad.dto.ContextoUsuario;
import com.renaser.ai.ai_engine.usuario.entity.Persona;
import com.renaser.ai.ai_engine.usuario.entity.Usuario;
import com.renaser.ai.ai_engine.usuario.repository.PersonaRepository;
import com.renaser.ai.ai_engine.usuario.repository.UsuarioRepository;
import com.renaser.ai.ai_engine.vacante.entity.Vacante;
import com.renaser.ai.ai_engine.vacante.repository.PuestoRepository;
import com.renaser.ai.ai_engine.vacante.repository.RequisitoObjetivoRepository;
import com.renaser.ai.ai_engine.vacante.repository.VacanteRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Postular a una vacante que prescinde del banco de preguntas (V30).
 *
 * <p>Lo que se protege: que el salto de etapa sea el correcto y que no quede basura a
 * medias. Si a un candidato de una vacante sin banco se le creara su evaluación igual,
 * quedaría una fila esperando respuestas que nadie va a dar — y el cierre por plazo
 * vencido la barrería como un abandono que nunca ocurrió.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("Postular a una vacante sin banco de preguntas")
class ServicioPostulacionPortalImplTest {

    private static final Long ORGANIZACION = 1L;
    /** La plataforma, que es de donde sale SIEMPRE el texto que se firma al postular. */
    private static final Long PLATAFORMA = 1L;
    private static final Long USUARIO = 21L;
    private static final Long PERSONA = 33L;
    private static final Long VACANTE = 40L;

    private static final ContextoUsuario QUIEN = new ContextoUsuario(
            USUARIO, PERSONA, ORGANIZACION, "CANDIDATO", List.of(), Map.of());

    @Mock private OrganizacionRepository organizaciones;
    @Mock private PersonaRepository personas;
    @Mock private UsuarioRepository usuarios;
    @Mock private ConsentimientoRepository consentimientos;
    @Mock private TextoConsentimientoRepository textosConsentimiento;
    @Mock private VacanteRepository vacantes;
    @Mock private PuestoRepository puestos;
    @Mock private RequisitoObjetivoRepository requisitos;
    @Mock private ServicioEvaluacion evaluaciones;
    @Mock private PostulacionRepository postulaciones;
    @Mock private TransicionEstadoRepository transiciones;
    @Mock private EstadoPostulacionRepository estados;
    @Mock private CvRepository cvs;
    @Mock private EnlaceCvRepository enlaces;
    @Mock private MaquinaEstados maquina;
    @Mock private com.renaser.ai.ai_engine.perfil.service.ServicioPropuestaPerfil propuestaPerfil;
    @Mock private com.renaser.ai.ai_engine.perfil.service.ServicioLecturaCv lecturaCv;
    @Mock private AlmacenArchivos almacen;
    @Mock private com.renaser.ai.ai_engine.archivo.repository.ArchivoRepository archivos;
    @Mock private com.renaser.ai.ai_engine.perfil.repository.PerfilCandidatoRepository perfiles;
    @Mock private ServicioCorreo correo;
    // Desde la V53, postular a una vacante que califica sola pide la nota del currículum al
    // momento. Aquí ninguna la enciende, así que ese camino no se toma.
    @Mock private com.renaser.ai.ai_engine.ai.service.ColaCalificacionIa colaIa;
    @Mock private MultipartFile cv;

    // La campana del portal (V56). Es un doble y no el real: estas pruebas miran postular,
    // y publicar avisos tiene las suyas propias.
    @Mock
    private com.renaser.ai.ai_engine.notificacion.service.ServicioAvisosPortal avisos;

    // El catálogo de ciudades del tablón (V62): aquí ninguna vacante tiene ciudad, así que
    // no se le pregunta nada; es un doble para poder construirlo.
    @Mock private com.renaser.ai.ai_engine.perfil.service.CatalogosDelPerfil catalogos;

    // Los intentos de la prueba, para saber si la del editor quedó sin completar (V67).
    @Mock private com.renaser.ai.ai_engine.prueba.repository.IntentoPruebaRepository intentos;

    // La tarjeta de WhatsApp (V73): sin stub devuelve un mapa vacío, es decir, «no disponible».
    @Mock private com.renaser.ai.ai_engine.whatsapp.service.ServicioWhatsappPortal whatsapp;

    // El interruptor de WhatsApp de la cuenta (V92): postular le avisa para vincular la nueva.
    @Mock private com.renaser.ai.ai_engine.whatsapp.service.InterruptorWhatsapp interruptor;

    // La presentación de las empresas en el tablón (V85): estas pruebas no la miran.
    @Mock private com.renaser.ai.ai_engine.portal.service.PresentacionEnElPortal presentacion;

    private ServicioPostulacionPortalImpl servicio;
    // El tablón, armado sobre los mismos dobles: la prueba de la suspendida vigila una
    // sola invariante —lo que el tablón esconde, postular tampoco lo acepta— y esa
    // invariante cruza los dos servicios desde el corte del portal.
    private ServicioTablonPortalImpl tablon;

    @BeforeEach
    void crearElServicio() {
        // El buscador del texto PROCESO va de verdad sobre el repositorio simulado: así
        // los stubs del repositorio siguen contando la historia completa de postular.
        TextosDeConsentimiento textoProceso = new TextosDeConsentimiento(textosConsentimiento,
                new com.renaser.ai.ai_engine.organizacion.service.DuenoDelInstrumento(organizaciones));
        // Lo que sigue a cumplir los requisitos va de verdad, sobre los mismos dobles: estas
        // pruebas miran qué pasa al postular, y desde la reapertura por requisito eso vive en
        // TrasLosRequisitos, compartido con el panel.
        var trasLosRequisitos = new com.renaser.ai.ai_engine.postulacion.service.TrasLosRequisitos(
                maquina, evaluaciones, puestos, postulaciones, colaIa);
        servicio = new ServicioPostulacionPortalImpl(organizaciones, personas, usuarios,
                consentimientos, vacantes, requisitos, postulaciones,
                transiciones, estados, cvs, enlaces, maquina, propuestaPerfil, lecturaCv,
                trasLosRequisitos, almacen, archivos, perfiles, correo, textoProceso, avisos, intentos,
                whatsapp, interruptor);
        tablon = new ServicioTablonPortalImpl(vacantes, organizaciones, requisitos, textoProceso,
                catalogos, presentacion);
    }

    /**
     * La vacante publicada de la organización pedida, con todo lo que postular necesita.
     *
     * <p>Todo con {@code lenient()} a propósito: las pruebas que cortan a mitad de camino
     * —sin texto publicado, por ejemplo— no llegan a usar los últimos pasos, y el modo
     * estricto de Mockito las tumbaría por stubs sin usar.
     */
    private void armarVacantePublicada(Long organizacionDeLaVacante) {
        armarVacantePublicada(organizacionDeLaVacante, "OCULTA");
    }

    /**
     * La misma vacante, diciendo o callando lo que paga.
     *
     * <p>El caso por defecto es {@code OCULTA} porque es como estaban todas las vacantes antes
     * de la V55: así las pruebas de siempre siguen contando exactamente lo que contaban, sin
     * que un requisito nuevo se les cuele por debajo.
     */
    private void armarVacantePublicada(Long organizacionDeLaVacante, String tipoRemuneracion) {
        // El pestillo de la V60: la vacante sigue viva y queda sujeta mientras dura
        // postular. Con los repositorios simulados solo se puede acreditar que se pide y
        // que su respuesta manda; que de verdad ordene las dos peticiones lo prueba
        // FlujoEliminacionVacanteIT con dos hilos y una base de verdad.
        org.mockito.Mockito.lenient().when(vacantes.bloquearSiSigueViva(VACANTE))
                .thenReturn(Optional.of(1));
        // La vacante se busca en el tablón entero (findById): el candidato es de la
        // plataforma y postula a la vacante de cualquier empresa.
        org.mockito.Mockito.lenient().when(vacantes.findById(VACANTE))
                .thenReturn(Optional.of(Vacante.builder()
                        .id(VACANTE).organizacionId(organizacionDeLaVacante).estado("PUBLICADA")
                        .titulo("Administrador").puestoId(5L)
                        .aplicaEvaluacion(false)
                        .remuneracionTipo(tipoRemuneracion)
                        .remuneracionMin("OCULTA".equals(tipoRemuneracion)
                                ? null : new java.math.BigDecimal("3000"))
                        .remuneracionMax("RANGO".equals(tipoRemuneracion)
                                ? new java.math.BigDecimal("4000") : null)
                        .remuneracionMoneda("OCULTA".equals(tipoRemuneracion) ? null : "PEN")
                        .build()));
        org.mockito.Mockito.lenient()
                .when(postulaciones.existsByUsuarioIdAndVacanteId(USUARIO, VACANTE)).thenReturn(false);
        org.mockito.Mockito.lenient()
                .when(postulaciones.save(any(Postulacion.class))).thenAnswer(inv -> {
                    Postulacion p = inv.getArgument(0);
                    p.setId(77L);
                    return p;
                });
        org.mockito.Mockito.lenient()
                .when(transiciones.save(any(TransicionEstado.class)))
                .thenAnswer(inv -> inv.getArgument(0));
        org.mockito.Mockito.lenient().when(almacen.guardar(eq(organizacionDeLaVacante), eq(cv)))
                .thenReturn(Archivo.builder().id(88L).build());
        org.mockito.Mockito.lenient().when(cvs.save(any(Cv.class))).thenAnswer(inv -> {
            Cv guardado = inv.getArgument(0);
            guardado.setId(99L);
            return guardado;
        });
        org.mockito.Mockito.lenient()
                .when(usuarios.findById(USUARIO)).thenReturn(Optional.of(Usuario.builder()
                        .id(USUARIO).personaId(PERSONA).correo("ana@ejemplo.pe").build()));
        org.mockito.Mockito.lenient()
                .when(personas.findById(PERSONA)).thenReturn(Optional.of(Persona.builder()
                        .id(PERSONA).nombre("Ana").apellidos("Rojas").build()));
        org.mockito.Mockito.lenient()
                .when(requisitos.findByVacanteIdAndEsActivoTrue(VACANTE)).thenReturn(List.of());
        // La empresa de la vacante está activa: postular pasa por el colador del tablón
        // (pieza F), y la prueba de la suspendida lo apaga encima de este stub.
        org.mockito.Mockito.lenient()
                .when(organizaciones.findById(organizacionDeLaVacante)).thenReturn(Optional.of(
                        com.renaser.ai.ai_engine.organizacion.entity.Organizacion.builder()
                                .id(organizacionDeLaVacante).nombre("La Empresa").esActiva(true)
                                .build()));
        // El texto PROCESO que firma quien postula. Sale SIEMPRE de la plataforma —desde la
        // V54 es uno solo para todas— y va con su hueco {EMPRESA}, porque se compone con el
        // nombre al leerlo: si el stub no lo llevara, la prueba no vería el paso que de
        // verdad importa. La organización de la vacante no tiene texto propio ni puede.
        org.mockito.Mockito.lenient().when(organizaciones.findByEsPlataformaTrue())
                .thenReturn(Optional.of(com.renaser.ai.ai_engine.organizacion.entity
                        .Organizacion.builder().id(PLATAFORMA).esPlataforma(true).build()));
        org.mockito.Mockito.lenient().when(textosConsentimiento
                .findFirstByOrganizacionIdAndTipoAndPublicadoEnIsNotNullOrderByPublicadoEnDesc(
                        PLATAFORMA, "PROCESO"))
                .thenReturn(Optional.of(com.renaser.ai.ai_engine.consentimiento.entity
                        .TextoConsentimiento.builder()
                        .id(500L).organizacionId(PLATAFORMA).tipo("PROCESO")
                        .texto("Acepto que {EMPRESA} trate mis datos para esta vacante.")
                        .build()));
    }

    // ============ El trato del sueldo (V55) ============

    /**
     * Las dos mitades del trato de la V55, que es simétrico:
     *
     * <ul>
     *   <li>La vacante <b>enseña</b> lo que paga → quien postula tiene que decir lo suyo.
     *   <li>La vacante lo <b>calla</b> → no se le exige nada, y se ignora lo que mande.
     * </ul>
     *
     * <p>Aceptarle un número mientras la empresa esconde el suyo es exactamente el
     * desequilibrio que esto vino a romper, y por eso la segunda mitad también se comprueba.
     */
    @Test
    @DisplayName("si la vacante publica lo que paga, sin decir cuánto quieres ganar no hay postulación")
    void elSueldoALaVistaExigeElPropio() {
        armarVacantePublicada(ORGANIZACION, "RANGO");

        assertThatThrownBy(() -> servicio.postular(QUIEN, VACANTE, cv, "Ordené la caja",
                null, null, null, null, true, null, null, "10.0.0.1", "Navegador"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("cuánto quieres ganar")
                // Y le dice lo que la vacante ofrece, para que el número que escriba lo escriba
                // sabiendo contra qué: el trato solo es un trato si los dos ven lo del otro.
                .hasMessageContaining("S/ 3 000 a 4 000");

        verify(postulaciones, never()).save(any(Postulacion.class));
    }

    @Test
    @DisplayName("con el sueldo a la vista, la pretensión declarada se guarda con su moneda y su fecha")
    void laPretensionSeGuardaConLaPostulacion() {
        armarVacantePublicada(ORGANIZACION, "FIJA");

        servicio.postular(QUIEN, VACANTE, cv, "Ordené la caja", null, null, null, null, true,
                new java.math.BigDecimal("3800"), "pen", "10.0.0.1", "Navegador");

        var captor = org.mockito.ArgumentCaptor.forClass(Postulacion.class);
        verify(postulaciones).save(captor.capture());
        Postulacion guardada = captor.getValue();
        assertThat(guardada.getPretensionMonto()).isEqualByComparingTo("3800");
        // Normalizada: «pen» y «PEN» son el mismo dinero, y guardar las dos grafías haría que
        // comparar dos pretensiones dependiera de cómo escribió cada uno.
        assertThat(guardada.getPretensionMoneda()).isEqualTo("PEN");
        assertThat(guardada.getPretensionDeclaradaEn()).isNotNull();
    }

    @Test
    @DisplayName("con el sueldo oculto no se exige nada, y lo que llegue se ignora")
    void elSueldoOcultoLibera() {
        armarVacantePublicada(ORGANIZACION, "OCULTA");

        servicio.postular(QUIEN, VACANTE, cv, "Ordené la caja", null, null, null, null, true,
                new java.math.BigDecimal("3800"), "PEN", "10.0.0.1", "Navegador");

        var captor = org.mockito.ArgumentCaptor.forClass(Postulacion.class);
        verify(postulaciones).save(captor.capture());
        // Se ignora a propósito: quedarse el número mientras la empresa calla el suyo sería
        // cobrarle al candidato una información por la que no recibió nada.
        assertThat(captor.getValue().getPretensionMonto()).isNull();
        assertThat(captor.getValue().getPretensionMoneda()).isNull();
        assertThat(captor.getValue().getPretensionDeclaradaEn()).isNull();
    }

    @Test
    @DisplayName("una pretensión absurda se para antes de crear nada")
    void laCifraAbsurdaNoPasa() {
        armarVacantePublicada(ORGANIZACION, "FIJA");

        assertThatThrownBy(() -> servicio.postular(QUIEN, VACANTE, cv, "Ordené la caja",
                null, null, null, null, true, new java.math.BigDecimal("0"), "PEN",
                "10.0.0.1", "Navegador"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("mayor que cero");

        verify(postulaciones, never()).save(any(Postulacion.class));
    }

    @Test
    @DisplayName("lo declarado se le propone al perfil como banda base")
    void loDeclaradoLlegaAlPerfil() {
        // La otra mitad del modelo híbrido: el perfil prellena el formulario, y el formulario
        // rellena el perfil de quien llegó sin banda. Quien ya tenía una no la pierde — eso lo
        // decide el propio servicio de propuestas, y tiene su prueba allí.
        armarVacantePublicada(ORGANIZACION, "FIJA");

        servicio.postular(QUIEN, VACANTE, cv, "Ordené la caja", null, null, null, null, true,
                new java.math.BigDecimal("3800"), "PEN", "10.0.0.1", "Navegador");

        verify(propuestaPerfil).proponerPretension(PERSONA, new java.math.BigDecimal("3800"), "PEN");
    }

    @Test
    @DisplayName("sin banco no se crea evaluación y la postulación va directa a la bandeja del equipo")
    void sinBancoVaDirectaALaBandeja() {
        armarVacantePublicada(ORGANIZACION);

        servicio.postular(QUIEN, VACANTE, cv, "Ordené la caja de tres sedes",
                null, null, null, null, true, null, null, "10.0.0.1", "Navegador");

        // El salto: directo a la bandeja del equipo, sin turno de candidato en el perfil
        verify(maquina).transicionar(any(Postulacion.class), eq("PERFIL_POR_CONFIRMAR"),
                isNull(), isNull(), eq(true), eq(false), isNull());
        // Y sin evaluación creada: no queda ninguna fila esperando respuestas
        verifyNoInteractions(evaluaciones);
    }

    @Test
    @DisplayName("postular firma el texto de LA EMPRESA de la vacante, amarrado a la postulación")
    void postularFirmaConLaEmpresaDeLaVacante() {
        // La organización del candidato es la plataforma (1L); la de la vacante, otra.
        // El registro firmado tiene que apuntar al texto de la EMPRESA — es lo que la ley
        // 29733 espera: cada quien que trata datos, nombrado y consentido.
        Long empresa = 2L;
        armarVacantePublicada(empresa);

        servicio.postular(QUIEN, VACANTE, cv, "Ordené la caja de tres sedes",
                null, null, null, null, true, null, null, "10.0.0.1", "Navegador");

        var captor = org.mockito.ArgumentCaptor.forClass(
                com.renaser.ai.ai_engine.consentimiento.entity.Consentimiento.class);
        verify(consentimientos).save(captor.capture());
        var firmado = captor.getValue();
        org.assertj.core.api.Assertions.assertThat(firmado.getTextoConsentimientoId()).isEqualTo(500L);
        org.assertj.core.api.Assertions.assertThat(firmado.getPostulacionId()).isEqualTo(77L);
        org.assertj.core.api.Assertions.assertThat(firmado.getPersonaId()).isEqualTo(PERSONA);
        org.assertj.core.api.Assertions.assertThat(firmado.getIp()).isEqualTo("10.0.0.1");
        org.assertj.core.api.Assertions.assertThat(firmado.getNombreRegistrado()).isEqualTo("Ana Rojas");
        // Y lo que se guarda es lo que ELLA leyó, con el nombre de la empresa ya puesto:
        // el texto de la fila lleva un hueco y lo firman candidatos de empresas distintas,
        // así que apuntar a la fila dejó de bastar para saber qué leyó cada uno.
        org.assertj.core.api.Assertions.assertThat(firmado.getTextoFirmado())
                .isEqualTo("Acepto que La Empresa trate mis datos para esta vacante.");
    }

    @Test
    @DisplayName("sin aceptar el tratamiento de datos no hay postulación, y no queda nada a medias")
    void sinAceptarElTratamientoNoHayPostulacion() {
        assertThatThrownBy(() -> servicio.postular(QUIEN, VACANTE, cv, "Un resultado",
                null, null, null, null, null, null, null, "10.0.0.1", "Navegador"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("aceptar el tratamiento");
        // Se corta ANTES de tocar nada: ni postulación, ni CV, ni consentimiento
        verifyNoInteractions(postulaciones, almacen, consentimientos);
    }

    @Test
    @DisplayName("sin el texto general de proceso, postular se frena con un error claro")
    void sinTextoPublicadoPostularSeFrena() {
        // Desde la V54 el general lo publica la migración y esto no debería pasar nunca.
        // Sigue siendo defensa en profundidad: sin texto, el candidato firmaría un permiso
        // que no existe, y eso no se resuelve dejándolo pasar.
        armarVacantePublicada(2L);
        when(textosConsentimiento
                .findFirstByOrganizacionIdAndTipoAndPublicadoEnIsNotNullOrderByPublicadoEnDesc(
                        PLATAFORMA, "PROCESO"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.postular(QUIEN, VACANTE, cv, "Un resultado",
                null, null, null, null, true, null, null, "10.0.0.1", "Navegador"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("nadie puede postular");
        verifyNoInteractions(consentimientos);
    }

    @Test
    @DisplayName("la vacante de una empresa suspendida no existe para el tablón ni recibe postulaciones")
    void laVacanteDeUnaSuspendidaNoExisteParaElTablon() {
        // Nadie debe postular a una empresa que no puede responder (pieza F). El detalle
        // responde 404, y postular con el id en la mano también: esconderla de la lista
        // y aceptar el POST directo sería un tablón de mentira.
        armarVacantePublicada(2L);
        when(organizaciones.findById(2L)).thenReturn(Optional.of(
                com.renaser.ai.ai_engine.organizacion.entity.Organizacion.builder()
                        .id(2L).nombre("Acme S.A.C.").esActiva(false).build()));

        assertThatThrownBy(() -> tablon.vacante(VACANTE))
                .isInstanceOf(com.renaser.ai.ai_engine.ai.exception.ResourceNotFoundException.class);
        assertThatThrownBy(() -> tablon.consentimientoDeVacante(VACANTE))
                .isInstanceOf(com.renaser.ai.ai_engine.ai.exception.ResourceNotFoundException.class);
        assertThatThrownBy(() -> servicio.postular(QUIEN, VACANTE, cv, "Un resultado",
                null, null, null, null, true, null, null, "10.0.0.1", "Navegador"))
                .isInstanceOf(com.renaser.ai.ai_engine.ai.exception.ResourceNotFoundException.class);
        verifyNoInteractions(consentimientos);
    }

    @Test
    @DisplayName("si la vacante se elimina mientras se postula, no se crea nada: ni siquiera se sube el CV")
    void laVacanteEliminadaAMitadDeLaOperacionNoDejaPostulacion() {
        // El pestillo no encuentra fila viva: alguien la eliminó y confirmó primero. Es el
        // caso de AC-17 que no se veía con una sola petición, porque la lectura de la
        // vacante sí la encontraba viva al empezar.
        armarVacantePublicada(ORGANIZACION);
        when(vacantes.bloquearSiSigueViva(VACANTE)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.postular(QUIEN, VACANTE, cv, "Abrí dos sedes",
                null, null, null, null, true, null, null, "10.0.0.1", "Navegador"))
                .isInstanceOf(com.renaser.ai.ai_engine.ai.exception.ResourceNotFoundException.class);

        // Ni postulación, ni consentimiento firmado, ni currículum en el almacén: quien
        // llega tarde se entera ANTES de que se escriba nada suyo.
        verify(postulaciones, never()).save(any(Postulacion.class));
        verifyNoInteractions(consentimientos);
        verify(almacen, never()).guardar(any(), any());
    }

    @Test
    @DisplayName("el candidato que ya estaba dentro sigue viendo su postulación, suspendida o no la empresa")
    void elCandidatoDentroSigueViendoLoSuyo() {
        // La suspensión congela a la EMPRESA; los candidatos no pagan su problema
        // comercial: sus postulaciones, estados e historial siguen a la vista (pieza F).
        when(postulaciones.findByUsuarioIdOrderByCreadoEnDesc(USUARIO)).thenReturn(List.of(
                com.renaser.ai.ai_engine.postulacion.entity.Postulacion.builder()
                        .id(77L).uuid(java.util.UUID.randomUUID()).usuarioId(USUARIO)
                        .organizacionId(2L).vacanteId(VACANTE).estadoCodigo("POSTULADA")
                        .movidoEn(java.time.Instant.now()).creadoEn(java.time.Instant.now())
                        .build()));
        when(estados.findAllByOrderByOrden()).thenReturn(List.of());
        when(vacantes.findAllById(List.of(VACANTE))).thenReturn(List.of(Vacante.builder()
                .id(VACANTE).organizacionId(2L).titulo("Analista").build()));
        // La empresa está suspendida y aun así su nombre se resuelve: la lista del
        // candidato no pasa por el colador del tablón.
        when(organizaciones.findAllById(List.of(2L))).thenReturn(List.of(
                com.renaser.ai.ai_engine.organizacion.entity.Organizacion.builder()
                        .id(2L).nombre("Acme S.A.C.").esActiva(false).build()));

        var mias = servicio.misPostulaciones(QUIEN);

        org.assertj.core.api.Assertions.assertThat(mias).hasSize(1);
        org.assertj.core.api.Assertions.assertThat(mias.get(0).vacante()).isEqualTo("Analista");
        org.assertj.core.api.Assertions.assertThat(mias.get(0).empresa()).isEqualTo("Acme S.A.C.");
    }

    @Test
    @DisplayName("la prueba del editor que venció con huecos viaja en su resumen, y solo se pregunta en la etapa de la prueba (V67)")
    void laPruebaSinCompletarViajaEnElResumen() {
        // Tres procesos: uno que venció con huecos, otro que la está rindiendo, y uno que ya
        // pasó de etapa. El estado de los dos primeros es el mismo; solo el intento los separa.
        java.time.Instant ahora = java.time.Instant.now();
        java.util.function.BiFunction<Long, String, Postulacion> postulacion = (id, estado) ->
                Postulacion.builder().id(id).uuid(java.util.UUID.randomUUID()).usuarioId(USUARIO)
                        .organizacionId(2L).vacanteId(VACANTE).estadoCodigo(estado)
                        .movidoEn(ahora).creadoEn(ahora).build();
        when(postulaciones.findByUsuarioIdOrderByCreadoEnDesc(USUARIO)).thenReturn(List.of(
                postulacion.apply(1L, "PRUEBA_TURNO_CANDIDATO"),
                postulacion.apply(2L, "PRUEBA_TURNO_CANDIDATO"),
                postulacion.apply(3L, "PRUEBA_CALIFICANDO")));
        when(estados.findAllByOrderByOrden()).thenReturn(List.of());
        when(vacantes.findAllById(List.of(VACANTE))).thenReturn(List.of(Vacante.builder()
                .id(VACANTE).organizacionId(2L).titulo("Analista").build()));
        when(organizaciones.findAllById(List.of(2L))).thenReturn(List.of());
        when(intentos.findByPostulacionIdIn(List.of(1L, 2L))).thenReturn(List.of(
                com.renaser.ai.ai_engine.prueba.entity.IntentoPrueba.builder()
                        .postulacionId(1L).noCompletada(true).build(),
                com.renaser.ai.ai_engine.prueba.entity.IntentoPrueba.builder()
                        .postulacionId(2L).noCompletada(false).build()));

        var mias = servicio.misPostulaciones(QUIEN);

        assertThat(mias).extracting(com.renaser.ai.ai_engine.portal.dto.DtosPortal.MiPostulacion::pruebaSinCompletar)
                .containsExactly(true, false, false);
        // Una sola consulta, y sin el que ya pasó de etapa: ahí el estado ya dice lo que toca
        verify(intentos).findByPostulacionIdIn(List.of(1L, 2L));
    }

    @Test
    @DisplayName("sin nadie en la etapa de la prueba, ni se pregunta por los intentos")
    void sinNadieEnLaPruebaNoSePreguntaPorIntentos() {
        when(postulaciones.findByUsuarioIdOrderByCreadoEnDesc(USUARIO)).thenReturn(List.of(
                Postulacion.builder().id(77L).uuid(java.util.UUID.randomUUID()).usuarioId(USUARIO)
                        .organizacionId(2L).vacanteId(VACANTE).estadoCodigo("POSTULADA")
                        .movidoEn(java.time.Instant.now()).creadoEn(java.time.Instant.now()).build()));
        when(estados.findAllByOrderByOrden()).thenReturn(List.of());
        when(vacantes.findAllById(List.of(VACANTE))).thenReturn(List.of(Vacante.builder()
                .id(VACANTE).organizacionId(2L).titulo("Analista").build()));
        when(organizaciones.findAllById(List.of(2L))).thenReturn(List.of());

        assertThat(servicio.misPostulaciones(QUIEN)).singleElement()
                .satisfies(m -> assertThat(m.pruebaSinCompletar()).isFalse());
        verifyNoInteractions(intentos);
    }

    @Test
    @DisplayName("cada proceso trae el recorrido de su vacante, en su orden y con el nombre de cada etapa (V95, AC-13)")
    void cadaProcesoTraeSuRecorrido() {
        var recorridos = org.mockito.Mockito.mock(com.renaser.ai.ai_engine.vacante.service.RecorridoDeLaVacante.class);
        servicio.setRecorridos(recorridos);
        when(postulaciones.findByUsuarioIdOrderByCreadoEnDesc(USUARIO)).thenReturn(List.of(
                Postulacion.builder().id(77L).uuid(java.util.UUID.randomUUID()).usuarioId(USUARIO)
                        .organizacionId(2L).vacanteId(VACANTE).estadoCodigo("PERFIL_POR_CONFIRMAR")
                        .movidoEn(java.time.Instant.now()).creadoEn(java.time.Instant.now()).build()));
        when(estados.findAllByOrderByOrden()).thenReturn(List.of());
        when(vacantes.findAllById(List.of(VACANTE))).thenReturn(List.of(Vacante.builder()
                .id(VACANTE).organizacionId(2L).titulo("Analista").build()));
        when(organizaciones.findAllById(List.of(2L))).thenReturn(List.of());
        when(recorridos.catalogo()).thenReturn(List.of(
                com.renaser.ai.ai_engine.pesos.entity.Etapa.builder().codigo("PERFIL_INTEGRAL").nombre("Perfil Integral").build(),
                com.renaser.ai.ai_engine.pesos.entity.Etapa.builder().codigo("SIMULACION").nombre("Simulación de trabajo").build(),
                com.renaser.ai.ai_engine.pesos.entity.Etapa.builder().codigo("PRUEBA_PUESTO").nombre("Prueba del puesto").build()));
        when(recorridos.de(org.mockito.ArgumentMatchers.<java.util.Collection<Long>>any())).thenReturn(
                Map.of(VACANTE, List.of("PERFIL_INTEGRAL", "SIMULACION", "PRUEBA_PUESTO")));

        assertThat(servicio.misPostulaciones(QUIEN)).singleElement()
                .satisfies(m -> assertThat(m.etapas())
                        .extracting(com.renaser.ai.ai_engine.portal.dto.DtosPortal.EtapaDelRecorrido::codigo,
                                com.renaser.ai.ai_engine.portal.dto.DtosPortal.EtapaDelRecorrido::nombre)
                        .containsExactly(
                                org.assertj.core.groups.Tuple.tuple("PERFIL_INTEGRAL", "Perfil Integral"),
                                org.assertj.core.groups.Tuple.tuple("SIMULACION", "Simulación de trabajo"),
                                org.assertj.core.groups.Tuple.tuple("PRUEBA_PUESTO", "Prueba del puesto")));
    }

    // ============ El currículum: el suyo, o el del perfil ============

    @Test
    @DisplayName("Sin adjuntar nada se copia el del perfil, sellado con la organización de la vacante")
    void sinAdjuntarSeCopiaElDelPerfil() {
        // ⚠️ Se COPIA, no se comparte la fila. El archivo lleva sellada la organización de
        // quien lo subió y el panel lo busca con la de la vacante: compartir la fila haría
        // que la empresa recibiera un 404 al abrir el currículum. Es el fallo que arregló la
        // V48, visto desde el otro lado.
        Long empresa = 9L;
        armarVacantePublicada(empresa);
        when(perfiles.findByPersonaId(PERSONA)).thenReturn(Optional.of(
                com.renaser.ai.ai_engine.perfil.entity.PerfilCandidato.builder()
                        .id(1L).personaId(PERSONA).cvArchivoId(500L).build()));
        Archivo suyo = Archivo.builder().id(500L).organizacionId(ORGANIZACION)
                .ruta("perfil/500.pdf").build();
        when(archivos.findByIdAndOrganizacionId(500L, ORGANIZACION)).thenReturn(Optional.of(suyo));
        when(almacen.copiarA(empresa, suyo)).thenReturn(Archivo.builder().id(501L)
                .organizacionId(empresa).ruta("postulacion/501.pdf").build());

        servicio.postular(QUIEN, VACANTE, null, "Ordené la caja de tres sedes", null, null, null, null, true, null, null,
                "10.0.0.1", "Navegador");

        verify(almacen).copiarA(empresa, suyo);
        verify(almacen, never()).guardar(any(), any(MultipartFile.class));
    }

    @Test
    @DisplayName("Con un archivo adjunto se usa ese, y no se mira el perfil siquiera")
    void conArchivoNoSeTocaElPerfil() {
        // El CV puntual de esta vacante no toca el perfil: es la decisión de producto, y sin
        // esta comprobación un «subir otro» acabaría reemplazando el suyo.
        armarVacantePublicada(ORGANIZACION);
        when(cv.isEmpty()).thenReturn(false);

        servicio.postular(QUIEN, VACANTE, cv, "Ordené la caja de tres sedes", null, null, null, null, true, null, null,
                "10.0.0.1", "Navegador");

        verify(almacen).guardar(ORGANIZACION, cv);
        verifyNoInteractions(perfiles);
        verify(almacen, never()).copiarA(any(), any());
    }

    @Test
    @DisplayName("Un adjunto vacío cuenta como no adjuntar: el navegador manda la parte igual")
    void elAdjuntoVacioNoCuenta() {
        armarVacantePublicada(ORGANIZACION);
        when(cv.isEmpty()).thenReturn(true);
        when(perfiles.findByPersonaId(PERSONA)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.postular(QUIEN, VACANTE, cv, "Ordené la caja de tres sedes", null, null, null,
                null, true, null, null, "10.0.0.1", "Navegador"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Necesitamos tu currículum");
    }

    @Test
    @DisplayName("Sin adjunto y sin currículum en el perfil se explica qué hacer, no se revienta")
    void sinAdjuntoYSinPerfilSeExplica() {
        armarVacantePublicada(ORGANIZACION);
        when(perfiles.findByPersonaId(PERSONA)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.postular(QUIEN, VACANTE, null, "Ordené la caja de tres sedes", null, null, null,
                null, true, null, null, "10.0.0.1", "Navegador"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("guárdalo en tu perfil");
    }

    @Test
    @DisplayName("Un perfil que apunta a un currículum ya borrado avisa de que lo vuelva a subir")
    void elCurriculumBorradoAvisa() {
        // La anonimización borra el contenido y deja la fila con la ruta en vacío (RF-41).
        // Copiar eso daría una postulación con un archivo sin bytes que nadie puede abrir.
        armarVacantePublicada(ORGANIZACION);
        when(perfiles.findByPersonaId(PERSONA)).thenReturn(Optional.of(
                com.renaser.ai.ai_engine.perfil.entity.PerfilCandidato.builder()
                        .id(1L).personaId(PERSONA).cvArchivoId(500L).build()));
        when(archivos.findByIdAndOrganizacionId(500L, ORGANIZACION)).thenReturn(Optional.of(
                Archivo.builder().id(500L).organizacionId(ORGANIZACION)
                        .borradoEn(java.time.Instant.now()).build()));

        assertThatThrownBy(() -> servicio.postular(QUIEN, VACANTE, null, "Ordené la caja de tres sedes", null, null, null,
                null, true, null, null, "10.0.0.1", "Navegador"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("vuelve a subirlo");

        verify(almacen, never()).copiarA(any(), any());
    }

    @Test
    @DisplayName("El currículum del perfil se busca con SU organización, no con la de la vacante")
    void seBuscaConSuOrganizacion() {
        // Es el cerrojo que pide la regla de arquitectura, y además lo correcto: buscarlo con
        // la de la vacante dejaría a cualquier empresa pedir el archivo de otra.
        armarVacantePublicada(9L);
        when(perfiles.findByPersonaId(PERSONA)).thenReturn(Optional.of(
                com.renaser.ai.ai_engine.perfil.entity.PerfilCandidato.builder()
                        .id(1L).personaId(PERSONA).cvArchivoId(500L).build()));
        when(archivos.findByIdAndOrganizacionId(500L, ORGANIZACION)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.postular(QUIEN, VACANTE, null, "Ordené la caja de tres sedes", null, null, null,
                null, true, null, null, "10.0.0.1", "Navegador"))
                .isInstanceOf(IllegalArgumentException.class);

        verify(archivos).findByIdAndOrganizacionId(500L, ORGANIZACION);
        verify(archivos, never()).findByIdAndOrganizacionId(500L, 9L);
    }

    // ============ Sin prueba al instante (V72) ============

    /** La vacante sin banco del arnés, con el pase automático encendido o apagado. */
    private Vacante conPaseAutomatico(boolean encendido) {
        armarVacantePublicada(ORGANIZACION);
        Vacante vacante = vacantes.findById(VACANTE).orElseThrow();
        vacante.setCalificacionAutomatica(encendido);
        return vacante;
    }

    @Test
    @DisplayName("sin banco y con pase automático: se queda en «por confirmar» y se encola la nota del CV, sin pasar a la prueba (AC-07)")
    void sinBancoConPaseEsperaLaNotaDelCv() {
        conPaseAutomatico(true);

        servicio.postular(QUIEN, VACANTE, cv, "Ordené la caja", null, null, null, null, true,
                null, null, "10.0.0.1", "Navegador");

        // La criba del CV se sigue encolando: es la nota que decidirá el pase al terminar
        verify(colaIa).encolarCribaCv(77L);
        verify(maquina).transicionar(any(), eq("PERFIL_POR_CONFIRMAR"), any(), any(), eq(true),
                eq(false), any());
        // Y no se mueve a la prueba: el pase espera la nota y exige la mínima (V72)
        verify(maquina, never()).transicionar(any(), eq("PRUEBA_TURNO_CANDIDATO"), any(), any(),
                org.mockito.ArgumentMatchers.anyBoolean(), org.mockito.ArgumentMatchers.anyBoolean(), any());
    }

    @Test
    @DisplayName("sin pase automático no se encola nada: espera a que el equipo confirme, como hoy (AC-08)")
    void sinPaseNoSePideNada() {
        conPaseAutomatico(false);

        servicio.postular(QUIEN, VACANTE, cv, "Ordené la caja", null, null, null, null, true,
                null, null, "10.0.0.1", "Navegador");

        verify(colaIa, never()).encolarCribaCv(any());
    }

    @Test
    @DisplayName("con un requisito incumplido, «no continúa» y ni nota ni prueba")
    void conRequisitoIncumplidoNada() {
        conPaseAutomatico(true);
        when(requisitos.findByVacanteIdAndEsActivoTrue(VACANTE)).thenReturn(List.of(
                com.renaser.ai.ai_engine.vacante.entity.RequisitoObjetivo.builder()
                        .id(4L).regla("Licencia A-IIb vigente").esActivo(true).build()));

        servicio.postular(QUIEN, VACANTE, cv, "Ordené la caja", null, null, null, null, true,
                null, null, "10.0.0.1", "Navegador");

        verify(maquina).transicionar(any(), eq("NO_CONTINUA"), any(), anyString(), eq(true),
                eq(false), eq("REQUISITO_OBJETIVO"));
        verify(colaIa, never()).encolarCribaCv(any());
    }
}
