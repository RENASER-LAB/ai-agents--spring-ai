package com.renaser.ai.ai_engine.arquitectura;

import com.tngtech.archunit.base.DescribedPredicate;
import com.renaser.ai.ai_engine.comun.config.ConfiguracionSwagger;
import com.renaser.ai.ai_engine.postulacion.entity.Postulacion;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * Las reglas de arquitectura que el proyecto ya tenía escritas, ahora comprobadas.
 *
 * <p>Todas salen del {@code CLAUDE.md} y de los documentos de {@code docs/}. Estaban en
 * prosa, y una regla en prosa se rompe sin que nadie se entere: alguien añade un import, el
 * código compila, las pruebas pasan y la frontera ya no existe. Estas pruebas no inventan
 * reglas nuevas, solo ponen a fallar las que ya estaban acordadas.
 *
 * <p><b>Por qué importa aquí más que en otros proyectos.</b> Este repositorio tiene dos
 * mitades que mantienen dos personas distintas —el motor de agentes bajo {@code ai/} y la
 * selección de personal en el resto— y la frontera entre ellas es un acuerdo, no un muro.
 * Sin algo que la vigile, el acuerdo dura hasta el primer atajo con prisa.
 */
@DisplayName("Las reglas de arquitectura que el proyecto ya tenía escritas")
class ArquitecturaTest {

    private static final String RAIZ = "com.renaser.ai.ai_engine";

    /**
     * Lo único que la selección puede usar del motor de agentes.
     *
     * <p>El CLAUDE.md decía «una sola clase». La lista creció al construir la criba, porque
     * la selección necesita encolar trabajos, y crecer está bien: lo que no puede es crecer
     * sin que nadie lo decida. Añadir una clase más falla esta prueba hasta que se escriba
     * aquí, y escribirla aquí obliga a mirar si la frontera sigue teniendo sentido.
     */
    private static final Set<String> ACORDADAS = Set.of(
            RAIZ + ".ai.exception.ResourceNotFoundException",
            RAIZ + ".ai.service.ColaCalificacionIa",
            RAIZ + ".ai.service.ColaCalificacionIa$Estado",
            // Cómo va una recalificación o una recomendación de preguntas propias (V66): la
            // cola es la única que sabe leer trabajo_ia y ejecucion_ia, y el panel lo pregunta.
            RAIZ + ".ai.service.ColaCalificacionIa$Seguimiento",
            RAIZ + ".ai.service.AgenteSeleccion",
            RAIZ + ".ai.service.EjecutorAgenteIa",
            RAIZ + ".ai.service.EjecutorAgenteIa$Ejecutado",
            RAIZ + ".ai.model.TrabajoIa",
            RAIZ + ".ai.service.impl.ColaCalificacionIaImpl",
            // Estos dos no los usa la selección: los nombra. El CLAUDE.md obliga a que
            // ManejadorErrores y ConfiguracionSwagger enumeren los controladores del motor,
            // para que sus errores no salgan como 500 y sus endpoints lleven candado. Es lo
            // contrario de una fuga: es la frontera declarándose.
            RAIZ + ".ai.controller.perfilintegral.AgentesIaPanelController");

    private static JavaClasses codigo;

    @BeforeAll
    static void leerElCodigo() {
        codigo = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages(RAIZ);
    }

    // ========================================================================
    // La frontera entre las dos mitades
    // ========================================================================

    /**
     * El CLAUDE.md dice que la selección usa <b>una sola clase</b> del motor de agentes, y
     * que conviene saber cuáles son porque si se mueven, se rompen.
     *
     * <p>Desde entonces la lista creció al construir la criba: la selección necesita
     * encolar trabajos. Se enumera aquí entera, y esta prueba es la que obliga a que crecer
     * sea una decisión y no un descuido: añadir una clase más falla hasta que alguien la
     * escriba en esta lista.
     */
    @Test
    void laSeleccionSoloCruzaLaFronteraPorLasClasesAcordadas() {
        DescribedPredicate<JavaClass> delMotorSinAcordar =
                new DescribedPredicate<>("del motor de agentes y no acordadas") {
                    @Override
                    public boolean test(JavaClass clase) {
                        return clase.getPackageName().startsWith(RAIZ + ".ai")
                                && !ACORDADAS.contains(clase.getFullName());
                    }
                };

        ArchRule regla = noClasses()
                .that().resideOutsideOfPackage(RAIZ + ".ai..")
                .should().dependOnClassesThat(delMotorSinAcordar)
                .because("la frontera con el motor de agentes es un acuerdo entre dos personas: "
                        + "cada clase nueva que se cruce tiene que estar escrita aquí y en el "
                        + "CLAUDE.md, o deja de ser una frontera");

        regla.check(codigo);
    }

    // ========================================================================
    // Las capas dentro de cada dominio
    // ========================================================================

    /**
     * Sin excepciones. Los dos controladores que se la saltaban ya no lo hacen.
     *
     * <p>Estuvieron nombrados aquí un tiempo, con su motivo escrito, y eso fue lo que hizo
     * que se arreglaran: una desviación a la vista se decide, una escondida tras un patrón
     * genérico se olvida. {@code CatalogoController} pide sus listas a
     * {@code ServicioCatalogo} y {@code PanelAuthController} el arranque del primer usuario
     * a {@code ServicioAccesoEquipo}.
     */
    @Test
    void ningunControladorHablaDirectamenteConUnRepositorio() {
        ArchRule regla = noClasses()
                .that().resideInAPackage("..controller..")
                .should().dependOnClassesThat().resideInAPackage("..repository..")
                .because("entre la petición y la base hay reglas que cumplir —permisos con "
                        + "alcance, transiciones, auditoría— y el servicio es donde viven. Un "
                        + "controlador que va directo se las salta todas sin que se note");

        regla.check(codigo);
    }

    @Test
    void ningunRepositorioSabeDeUnServicio() {
        ArchRule regla = noClasses()
                .that().resideInAPackage("..repository..")
                .should().dependOnClassesThat().resideInAPackage("..service..")
                .because("un repositorio que llama a un servicio cierra un círculo: nadie "
                        + "puede leer una consulta sin abrir media aplicación");

        regla.check(codigo);
    }

    // ========================================================================
    // La regla más cara de romper: el estado de una postulación
    // ========================================================================

    /**
     * «Toda transición pasa por {@code MaquinaEstados.transicionar}; nunca tocar
     * {@code postulacion.estado_codigo} a mano.» Es la primera regla del CLAUDE.md.
     *
     * <p>Saltársela no da error: la postulación cambia de estado y ya está. Lo que no pasa
     * es el registro inmutable de quién la movió y por qué, ni el correo al candidato, ni la
     * auditoría. Se descubre semanas después, cuando alguien pregunta por qué un candidato
     * está donde está y no hay forma de saberlo.
     */
    @Test
    void soloLaMaquinaDeEstadosCambiaElEstadoDeUnaPostulacion() {
        ArchRule regla = noClasses()
                .that().resideOutsideOfPackage(RAIZ + ".postulacion.service..")
                .and().resideOutsideOfPackage(RAIZ + ".portal..")
                .should().callMethod(Postulacion.class, "setEstadoCodigo", String.class)
                .because("cambiar el estado a mano se salta el registro de quién lo movió, el "
                        + "correo al candidato y la auditoría. El portal es la excepción "
                        + "acordada: ahí nace la postulación, y nacer no es una transición");

        regla.check(codigo);
    }

    // ========================================================================
    // Que cada cosa esté donde se la busca
    // ========================================================================

    @Test
    void cadaClaseEstaEnElPaqueteQueSuNombrePromete() {
        classes().that().haveSimpleNameEndingWith("Controller")
                .should().resideInAPackage("..controller..")
                .because("el CLAUDE.md describe un paquete por dominio con las mismas capas "
                        + "dentro, y quien busca un endpoint mira en controller")
                .check(codigo);

        classes().that().haveSimpleNameEndingWith("Repository")
                .should().resideInAPackage("..repository..")
                .check(codigo);
    }

    /**
     * La entidad no viaja por la API; lo que viaja es un dto.
     *
     * <p>También sin excepciones, y por lo mismo: al mover las consultas al servicio, las
     * entidades se quedaron detrás de él y los controladores solo ven dto.
     */
    @Test
    void lasEntidadesDeLaBaseNoSalenPorUnEndpoint() {
        ArchRule regla = noClasses()
                .that().resideInAPackage("..controller..")
                .should().dependOnClassesThat().resideInAPackage("..entity..")
                .because("una entidad que sale por la API convierte cualquier columna nueva en "
                        + "un cambio de contrato, y expone campos que nadie decidió publicar. "
                        + "Para eso están los dto");

        regla.check(codigo);
    }

    // ========================================================================
    // El candado de Swagger
    // ========================================================================

    /**
     * {@code ConfiguracionSwagger} avisa en su javadoc: «al añadir un controlador nuevo hay
     * que sumarlo aquí, o sus endpoints saldrán en Swagger sin candado». Un aviso en prosa
     * dura hasta el primer despiste; esta prueba lo convierte en compilación rota.
     *
     * <p>El motor de agentes ({@code ai/}) queda fuera de esta comprobación. Desde el
     * 24/08/2026 sus rutas piden token de equipo, y {@code ConfiguracionSwagger} les pone el
     * candado reconociéndolas por el <b>nombre del paquete</b> {@code ai.controller} — no por
     * clase, porque importarlas allí rompería la regla de la frontera de aquí arriba.
     *
     * <p><b>Ese reconocimiento no lo comprueba nadie</b>, y conviene decirlo en vez de
     * suponerlo: un controlador nuevo del motor colocado fuera de {@code ai.controller} se
     * quedaría sin candado en Swagger sin que falle ninguna prueba. Se acepta a sabiendas
     * porque ahí no nacen controladores casi nunca; si eso cambia, esta regla tendrá que
     * cubrir también {@code ai/}.
     */
    @Test
    void todoControladorNuevoEstaEnLaListaDelCandadoDeSwagger() {
        Set<String> cubiertos = ConfiguracionSwagger.paquetesConCandado();

        ArchRule regla = classes()
                .that().areAnnotatedWith(RestController.class)
                .and().resideOutsideOfPackage(RAIZ + ".ai..")
                .should(new ArchCondition<>("estar en un paquete que ConfiguracionSwagger enumera") {
                    @Override
                    public void check(JavaClass clase, ConditionEvents eventos) {
                        String paquete = clase.getPackageName();
                        boolean cubierto = cubiertos.stream()
                                .anyMatch(c -> paquete.equals(c) || paquete.startsWith(c + "."));
                        if (!cubierto) {
                            eventos.add(SimpleConditionEvent.violated(clase, clase.getFullName()
                                    + " no está en la lista de ConfiguracionSwagger: sus endpoints"
                                    + " saldrían en Swagger sin candado"));
                        }
                    }
                })
                .because("la lista de ConfiguracionSwagger es la que pone el candado del token "
                        + "en Swagger, y un controlador fuera de ella publica endpoints que "
                        + "parecen abiertos");

        regla.check(codigo);
    }

    // ========================================================================
    // Higiene
    // ========================================================================

    @Test
    void nadieEscribeEnLaConsolaAPelo() {
        ArchRule regla = noClasses()
                .should().accessField(System.class, "out")
                .orShould().accessField(System.class, "err")
                .because("lo que se imprime así no aparece en el registro, y el registro es lo "
                        + "único que queda cuando algo falla en producción");

        regla.check(codigo);
    }

    // ========================================================================
    // El aislamiento entre empresas (pieza B del multiempresa)
    // ========================================================================

    /**
     * Los repositorios de agregados «con dueño»: sus filas pertenecen a una organización,
     * directamente o a través de su padre. Buscar en ellos por id suelto desde un servicio
     * del panel es la fuga típica entre empresas — invisible mientras solo exista una.
     */
    private static final Set<String> REPOSITORIOS_CON_DUENO = Set.of(
            RAIZ + ".vacante.repository.VacanteRepository",
            RAIZ + ".vacante.repository.PuestoRepository",
            RAIZ + ".postulacion.repository.PostulacionRepository",
            RAIZ + ".solicitud.repository.SolicitudTalentoRepository",
            RAIZ + ".pesos.repository.VersionPesosRepository",
            RAIZ + ".perfilintegral.repository.PlantillaEvaluacionRepository",
            RAIZ + ".prueba.repository.PlantillaPruebaRepository",
            RAIZ + ".prueba.repository.VersionPlantillaPruebaRepository",
            RAIZ + ".archivo.repository.ArchivoRepository",
            RAIZ + ".simulacion.repository.SesionSimulacionRepository",
            RAIZ + ".simulacion.repository.InscripcionSesionRepository",
            RAIZ + ".decision.repository.BarreraCriticaRepository",
            RAIZ + ".consentimiento.repository.SolicitudBorradoRepository",
            RAIZ + ".usuario.repository.InvitacionRepository",
            // Las reseñas (V63) son de la empresa autora; sus respuestas y reportes cuelgan
            // de ellas. El panel entra por la contratación de su empresa y el portal por la
            // persona que pregunta: ninguno busca por id suelto.
            RAIZ + ".resena.repository.ResenaRepository",
            RAIZ + ".resena.repository.RespuestaResenaRepository",
            RAIZ + ".resena.repository.ReporteResenaRepository",
            // La gestión de personas (V64): la ficha y la sede son de la empresa. Se entra por
            // findByIdAndOrganizacionId; un findById suelto aquí sería la fuga entre empresas.
            RAIZ + ".colaborador.repository.ColaboradorRepository",
            RAIZ + ".organizacion.repository.SedeRepository");

    /**
     * Las llamadas {@code findById} sobre esos repositorios que SÍ están bien, una por una
     * y con su porqué. La lista es la aduana: una llamada nueva falla esta prueba hasta que
     * alguien la escriba aquí, y escribirla obliga a mirar si de verdad no filtra.
     *
     * <p>Casi todas se salvan por el mismo patrón — <b>derivar al padre</b>: la fila se
     * busca por id suelto, pero su id no vino del cliente sino de una fila ya validada
     * (la postulación de la organización, la inscripción de una sesión propia), o la
     * organización se comprueba acto seguido a través del padre. Lo ajeno termina en 404
     * igual. Los otros dos motivos, señalados en su grupo: el portal filtra por persona,
     * no por organización; y el borrado 29733 es de la plataforma y ya pasó su aduana.
     */
    private static final Set<String> LLAMADAS_SIN_DUENO_ACORDADAS = Set.of(
            // El guardián compartido, al que están migrando los laVisible de cada panel: la
            // postulación ya se resolvió con findByIdAndOrganizacionId y su vacante se pide por
            // id solo para saber de quién es. Es el mismo caso de los de abajo, en un solo
            // sitio. Ojo al escribirlo: tiene que ser vacantes.findById(...) literal, porque
            // esta regla recorre las LLAMADAS y una referencia a método (vacantes::findById)
            // se le escapa sin que nadie lo haya decidido.
            "AlcanceSobreLaVacante#alcanzaA",
            // El guardián laVisible de cada panel: la postulación ya se resolvió con
            // findByIdAndOrganizacionId; su vacante se pide por id solo para comprobar el
            // alcance SUS_VACANTES. Derivar al padre en su forma más pura.
            // Llegó con el desglose de la evaluación (PR #38, en paralelo al multiempresa):
            // mismo patrón exacto que los de arriba. La regla lo denunció al fusionar — que
            // es justo para lo que existe — y la lectura confirmó que deriva del padre.
            // Derivan de una postulación o vacante ya validada por su guardián: la
            // vacante de la postulación, el puesto de la vacante, la plantilla que la
            // vacante tiene asignada (y que se validó contra el dueño al asignarla).
            // (confirmarAvance salió de la lista en octubre de 2026: la vacante de la etapa
            // técnica se pide ya por su organización, en `laVacanteDe`.)
            "ServicioPostulacionesPanelImpl#ficha",
            // El pase automático de la V53. No hay usuario del que sacar la organización —lo
            // dispara el final de la calificación, no una persona— y por eso no puede pasar
            // por el guardián: no hay a quién preguntarle qué alcanza. La postulación se lee
            // por id porque el evento trae su id y nada más, y la vacante se deriva de ella,
            // que es el mismo patrón que los de arriba. Lo que sustituye al guardián es que
            // todo lo que se escribe sale de la propia postulación: su organización, su
            // vacante y su estado. Ver PaseAutomatico. Desde la V72 los dos momentos del pase
            // —al terminar la nota y tras recalcularla— comparten `avanzar`, y la vacante se
            // lee en `laQueLoDejaAvanzar`. Inertes mientras PaseAutomatico no reciba
            // ContextoUsuario, como las del tablón: quedan como constancia de la excepción.
            "PaseAutomatico#avanzar",
            "PaseAutomatico#laQueLoDejaAvanzar",
            // Cerrar el intento de la prueba, también de la V53: mira la vacante para saber
            // si califica sola. Aquí tampoco hay usuario —lo dispara el candidato al
            // entregar, o el barrido del reloj— y la vacante se deriva de la postulación
            // cuyo intento se está cerrando, que ya se resolvió por su propio camino.
            "ServicioPruebaImpl#cerrarIntento",
            "ServicioPerfilIntegralPanelImpl#pesosDe",
            "ServicioPerfilIntegralPanelImpl#ranking",
            "ServicioDecisionImpl#calcular",
            "ServicioDecisionImpl#decidir",
            "ServicioEvaluacionImpl#crearAlPostular",
            "ServicioEvaluacionImpl#pintar",
            // Las tres de dentro de una lambda. Ninguna se habia mirado nunca: la regla
            // reventaba antes de contarlas (ver sinEnvoltorioDeLambda), asi que llevaban
            // desde que se escribieron sin que nadie las leyera. Las tres derivan de un
            // padre ya validado, igual que las de arriba:
            //  · el puesto de la vacante de una postulacion que ya paso por su guardian;
            //  · la barrera critica, que ademas se filtra por la vacante de la postulacion
            //    en la misma linea —es la comprobacion del dueno, escrita ahi mismo—;
            //  · el archivo del CV de una postulacion de la persona cuyo borrado se esta
            //    ejecutando, en un metodo que exige rol de plataforma.
            "ServicioPerfilIntegralPanelImpl#lambda->PuestoRepository",
            "ServicioDecisionImpl#lambda->BarreraCriticaRepository",
            "ServicioBorradoDatosImpl#lambda->ArchivoRepository",
            // Qué instrumento rinde esta postulación en su etapa técnica (V43). La postulación
            // ya salió de `laVisible`, que resolvió alcance y organización; su vacante es por
            // fuerza de esa misma empresa, y solo se le pregunta una cosa: si es la prueba del
            // puesto o el cuestionario. Mismo caso que los `ficha` de aquí arriba.
            "ServicioCalificacionPruebaImpl#rindeElCuestionario",
            // El archivo de un entregable de la prueba, para decirle al panel si todavía está
            // guardado y con qué nombre. Se llega desde `verEntregables`, que ya pasó por
            // `laVisible` —alcance y organización resueltos— y desde ahí solo se leen archivos
            // que cuelgan de un `entregable` del intento de ESA postulación: el dueño lo fija
            // la cadena, no el `findById`. Mismo caso que la línea de arriba.
            "ServicioCalificacionPruebaImpl#pintarEntrega",
            // Los minutos del examen salieron de `pintar` a su propio método (V43): a él se
            // llega desde `pintar`, y a `pintar` desde `laMia`, que ya filtró por la persona
            // que pregunta. Es la misma decisión de la línea de arriba, y se anota aquí y no
            // se hereda porque esta regla mira el método que hace la llamada, no el camino.
            // Y el mismo caso para `laPlantilla`, que la V44 extrajo de `crearAlPostular`
            // cuando la plantilla dejó de elegirse en la vacante. La regla lo denunció al
            // perder el nombre que lo amparaba — que es exactamente para lo que existe — y la
            // lectura confirma que no cambió nada: laPlantilla busca la que la vacante fijó, ya
            // validada contra el dueño al asignarla, y su otra rama sí pasa por
            // DuenoDelInstrumento; minutosDe lee la plantilla de una evaluación que laMia() ya
            // resolvió contra quien pregunta.
            "ServicioEvaluacionImpl#laPlantilla",
            "ServicioEvaluacionImpl#minutosDe",
            "ServicioVacantesPanelImpl#asignarPlantillaEvaluacion",
            // El puesto de una vacante que laDeLaOrganizacion() ya validó: el mismo patrón,
            // línea por línea, que asignarPlantillaEvaluacion aquí arriba.
            "ServicioVacantesPanelImpl#exigirBancoDelNivel",
            "ServicioVacantesPanelImpl#definirCierrePrueba",
            "ServicioVacantesPanelImpl#fechaDeCierreDe",
            "ServicioPruebaImpl#laVersion",
            "CalificacionPorCriterio#calcularNotaEtapa",
            "CalificacionPorCriterio#maximosDe",
            // El destinatario de un aviso: salió de avisarAlCandidato (reapertura por requisito,
            // dic. 2026) para que el correo de la reapertura lo resuelva igual. La vacante es la
            // de una postulación que ya pasó por su guardián o la movió el sistema: mismo caso.
            "MaquinaEstados#destinatarioDe",
            "MaquinaEstados#loDeLaPrueba",
            // Buscan por id suelto Y COMPRUEBAN al dueño en la línea siguiente: son la
            // implementación misma del patrón, no una excepción a él.
            "ServicioSimulacionImpl#laInscripcion",
            "ServicioSimulacionImpl#inscribirse",
            "ServicioSimulacionImpl#marcarAsistencia",
            "ServicioSimulacionImpl#miSesion",
            "ServicioPlantillaPruebaImpl#laVersionVisible",
            "ServicioPlantillaPruebaImpl#laVersionEnBorrador",
            "ServicioVacantesPanelImpl#asignarPlantillaPrueba",
            "ServicioDecisionImpl#registrarBarreraDetectada",
            // El portal: el candidato es de la plataforma y sus cosas se filtran por
            // persona, no por organización. Y el tablón de vacantes publicadas es LA
            // excepción deliberada del spec B: se ve el de todas las empresas.
            //
            // Ojo: desde el corte del portal las dos entradas del tablón son INERTES —
            // la regla solo inspecciona clases con algún método que reciba
            // ContextoUsuario, y el tablón (público, sin token) no tiene ninguno. Se
            // quedan como constancia de la excepción deliberada, y por si el tablón
            // algún día recibe contexto y vuelve bajo el aduanero.
            "ServicioTablonPortalImpl#vacante",
            "ServicioPostulacionPortalImpl#postular",
            "ServicioPostulacionPortalImpl#comoResumen",
            // El texto legal de la empresa de una vacante PUBLICADA: es del tablón, la
            // misma excepción deliberada que #vacante, y con el mismo filtro de estado.
            "ServicioTablonPortalImpl#consentimientoDeVacante",
            // El borrado 29733 es de la plataforma: exigirPlataforma ya cerró la puerta
            // antes de estas búsquedas, y la solicitud cruza empresas a propósito.
            "ServicioBorradoDatosImpl#ejecutarBorrado",
            // La moderación de las reseñas (V63) es de la plataforma y cruza empresas por
            // diseño, como el borrado de aquí arriba: exigirPlataforma cierra la puerta antes.
            // El reporte se busca por su id, y su reseña y su respuesta derivan de él.
            "ServicioModeracionResenasImpl#resolver",
            "ServicioModeracionResenasImpl#laResenaDelReporte",
            // El botón de WhatsApp del portal (V73): el portal filtra por persona, no por
            // organización. La postulación ya pasó por laMia (es del usuario del token), y su
            // vacante se pide por id solo para poner el título en el mensaje ya escrito.
            "ServicioWhatsappPortalImpl#laVacanteDe");

    /**
     * Ningún servicio del panel busca por id suelto en un agregado con dueño.
     *
     * <p>La regla de la pieza B: toda consulta del panel entra por la organización de quien
     * pregunta ({@code findByIdAndOrganizacionId} o un guardián que derive al padre), y lo
     * ajeno responde 404. Esta prueba convierte el olvido en compilación rota: con una sola
     * empresa una consulta sin filtrar funciona idéntico, y nadie lo nota hasta que la
     * segunda empresa ve los datos de la primera.
     *
     * <p>Se vigilan los servicios que reciben {@link com.renaser.ai.ai_engine.seguridad.dto.ContextoUsuario}:
     * ahí hay un usuario de una organización concreta preguntando. Los procesos sin nadie
     * conectado (cola, barridos) toman la organización de cada trabajo y quedan fuera.
     *
     * <p><b>Lo que esta regla no ve</b>, dicho para que nadie lo suponga cubierto: escribir
     * una clave foránea ajena sin buscarla antes (no hay llamada que inspeccionar), y las
     * consultas derivadas con nombre distinto de {@code findById}. La prueba de las dos
     * empresas ({@code FlujoDosEmpresasIT}) es la otra mitad del vigilante.
     */
    @Test
    void ningunServicioDelPanelBuscaPorIdSueltoEnUnAgregadoConDueno() {
        ArchRule regla = classes()
                .that().resideInAPackage("..service..")
                .should(new ArchCondition<>("pasar por el guardián de organización al buscar por id") {
                    @Override
                    public void check(JavaClass clase, ConditionEvents eventos) {
                        boolean recibeContexto = clase.getMethods().stream()
                                .anyMatch(m -> m.getRawParameterTypes().stream()
                                        .anyMatch(t -> t.getName()
                                                .equals(RAIZ + ".seguridad.dto.ContextoUsuario")));
                        if (!recibeContexto) {
                            return;
                        }
                        for (var llamada : clase.getMethodCallsFromSelf()) {
                            // Se compara el dueño de la llamada porque findById vive en
                            // CrudRepository: lo que identifica al repositorio es el tipo
                            // sobre el que se invoca, no dónde está declarado el método.
                            if (!"findById".equals(llamada.getName())
                                    || !REPOSITORIOS_CON_DUENO.contains(
                                            llamada.getTargetOwner().getName())) {
                                continue;
                            }
                            String origen = sinEnvoltorioDeLambda(llamada.getOrigin().getName());
                            String donde = clase.getSimpleName() + "#" + origen;
                            // Cuando la lambda llega sin nombre de metodo no hay con que
                            // firmar el acuerdo por metodo: el numero de la lambda baila con
                            // cualquier edicion de la clase. Se firma por el repositorio al
                            // que llama, que no baila y sigue diciendo cual es la llamada.
                            String firma = origen.startsWith("lambda$")
                                    ? clase.getSimpleName() + "#lambda->"
                                            + llamada.getTargetOwner().getSimpleName()
                                    : donde;
                            if (LLAMADAS_SIN_DUENO_ACORDADAS.contains(firma)) {
                                continue;
                            }
                            eventos.add(SimpleConditionEvent.violated(clase, donde
                                    + " llama a " + llamada.getTargetOwner().getSimpleName()
                                    + ".findById sin pasar por la organización: con dos "
                                    + "empresas, eso lee datos de la otra"));
                        }
                    }
                })
                .because("toda consulta del panel entra por la organización de quien pregunta, "
                        + "y lo que no es suyo responde 404; el findById suelto es la fuga que "
                        + "una sola empresa jamás delata");

        regla.check(codigo);
    }

    /**
     * Una llamada dentro de una lambda llega como {@code lambda$metodo$0}: se firma con el
     * metodo.
     *
     * <p>No todas traen metodo. Segun quien compile, una lambda puede llegar como
     * {@code lambda$0} a secas —sin nada entre los dos {@code $}, porque no hay dos—, y
     * recortar a ciegas reventaba con un {@code StringIndexOutOfBounds} que tumbaba la regla
     * entera: en vez de contar las llamadas sospechosas, el test moria antes de mirar
     * ninguna. Sin nombre de metodo que sacar, se devuelve el origen tal cual.
     */
    private static String sinEnvoltorioDeLambda(String nombreDeOrigen) {
        int ultimo = nombreDeOrigen.lastIndexOf('$');
        if (nombreDeOrigen.startsWith("lambda$") && ultimo > "lambda$".length()) {
            return nombreDeOrigen.substring("lambda$".length(), ultimo);
        }
        return nombreDeOrigen;
    }
}
