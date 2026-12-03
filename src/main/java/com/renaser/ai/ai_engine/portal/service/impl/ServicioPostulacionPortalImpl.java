package com.renaser.ai.ai_engine.portal.service.impl;

import com.renaser.ai.ai_engine.ai.exception.ResourceNotFoundException;
import com.renaser.ai.ai_engine.archivo.entity.Archivo;
import com.renaser.ai.ai_engine.archivo.service.AlmacenArchivos;
import com.renaser.ai.ai_engine.consentimiento.entity.Consentimiento;
import com.renaser.ai.ai_engine.consentimiento.repository.ConsentimientoRepository;
import com.renaser.ai.ai_engine.consentimiento.service.TextosDeConsentimiento;
import com.renaser.ai.ai_engine.notificacion.service.ServicioCorreo;
import com.renaser.ai.ai_engine.organizacion.entity.Organizacion;
import com.renaser.ai.ai_engine.organizacion.repository.OrganizacionRepository;
import com.renaser.ai.ai_engine.perfilintegral.service.ServicioEvaluacion;
import com.renaser.ai.ai_engine.portal.dto.DtosPortal;
import com.renaser.ai.ai_engine.whatsapp.dto.DtosWhatsapp;
import com.renaser.ai.ai_engine.portal.dto.DtosPortal.MiPostulacion;
import com.renaser.ai.ai_engine.portal.dto.DtosPortal.MiPostulacionDetalle;
import com.renaser.ai.ai_engine.portal.dto.DtosPortal.PasoHistorial;
import com.renaser.ai.ai_engine.portal.service.ServicioPostulacionPortal;
import com.renaser.ai.ai_engine.postulacion.entity.Cv;
import com.renaser.ai.ai_engine.postulacion.entity.EnlaceCv;
import com.renaser.ai.ai_engine.postulacion.entity.EstadoPostulacion;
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
import com.renaser.ai.ai_engine.vacante.entity.Puesto;
import com.renaser.ai.ai_engine.vacante.entity.RequisitoObjetivo;
import com.renaser.ai.ai_engine.vacante.entity.Vacante;
import com.renaser.ai.ai_engine.vacante.repository.PuestoRepository;
import com.renaser.ai.ai_engine.vacante.repository.RequisitoObjetivoRepository;
import com.renaser.ai.ai_engine.vacante.repository.VacanteRepository;
import com.renaser.ai.ai_engine.vacante.service.Remuneracion;
import com.renaser.ai.ai_engine.vacante.service.VacanteEliminada;
import com.renaser.ai.ai_engine.notificacion.service.ServicioAvisosPortal;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * La postulación: ver {@link ServicioPostulacionPortal}. Postular toca de todo a
 * propósito —la postulación, su transición, el consentimiento firmado, el CV archivado,
 * el perfil y el correo—, porque todo eso nace junto y en la misma transacción; de ahí
 * que este servicio sea el ancho de los tres del portal.
 */
@Service
@RequiredArgsConstructor
public class ServicioPostulacionPortalImpl implements ServicioPostulacionPortal {

    /** El único estado en que una prueba sin completar cambia lo que el portal le dice. */
    private static final String ESTADO_PRUEBA_TURNO_CANDIDATO = "PRUEBA_TURNO_CANDIDATO";

    private final OrganizacionRepository organizaciones;
    private final PersonaRepository personas;
    private final UsuarioRepository usuarios;
    private final ConsentimientoRepository consentimientos;
    private final VacanteRepository vacantes;
    private final PuestoRepository puestos;
    private final RequisitoObjetivoRepository requisitos;
    private final ServicioEvaluacion evaluaciones;
    private final PostulacionRepository postulaciones;
    private final TransicionEstadoRepository transiciones;
    private final EstadoPostulacionRepository estados;
    private final CvRepository cvs;
    private final EnlaceCvRepository enlaces;
    private final MaquinaEstados maquina;
    private final com.renaser.ai.ai_engine.perfil.service.ServicioPropuestaPerfil propuestaPerfil;
    private final com.renaser.ai.ai_engine.perfil.service.ServicioLecturaCv lecturaCv;
    private final com.renaser.ai.ai_engine.ai.service.ColaCalificacionIa colaIa;
    private final AlmacenArchivos almacen;
    private final com.renaser.ai.ai_engine.archivo.repository.ArchivoRepository archivos;
    private final com.renaser.ai.ai_engine.perfil.repository.PerfilCandidatoRepository perfiles;
    private final ServicioCorreo correo;
    private final TextosDeConsentimiento textos;
    // Para el punto de cada fila de «mis postulaciones»: cuántos avisos de ese proceso
    // siguen sin ver. Ver ServicioAvisosPortal (V56).
    private final ServicioAvisosPortal avisos;
    // Para decirle al portal que su prueba del editor quedó sin completar (V67): el estado
    // no cambia y, sin esto, el portal le seguiría ofreciendo abrirla.
    private final com.renaser.ai.ai_engine.prueba.repository.IntentoPruebaRepository intentos;
    // La tarjeta de WhatsApp de cada proceso (V73): si se ofrece y en qué está.
    private final com.renaser.ai.ai_engine.whatsapp.service.ServicioWhatsappPortal whatsapp;
    // El interruptor de WhatsApp de la cuenta (V92): con él encendido, la postulación nueva se
    // vincula sola después del commit.
    private final com.renaser.ai.ai_engine.whatsapp.service.InterruptorWhatsapp interruptor;

    /**
     * El recorrido de cada vacante (V95), para que el portal pinte solo sus etapas. Por setter:
     * las pruebas construyen el servicio a mano, y sin él el resumen sale sin etapas.
     */
    private com.renaser.ai.ai_engine.vacante.service.RecorridoDeLaVacante recorridos;

    @org.springframework.beans.factory.annotation.Autowired
    void setRecorridos(com.renaser.ai.ai_engine.vacante.service.RecorridoDeLaVacante recorridos) {
        this.recorridos = recorridos;
    }

    /**
     * Las invitaciones de Drive (V97): al postular, las de esta vacante con su correo o su celular
     * se tachan después del commit. Por setter, como los recorridos: las pruebas construyen el
     * servicio a mano, y sin él simplemente no se tacha nada (el barrido vuelve a mirar).
     */
    private com.renaser.ai.ai_engine.invitados.service.TachadoDeInvitaciones invitacionesDeDrive;

    @org.springframework.beans.factory.annotation.Autowired
    void setInvitacionesDeDrive(
            com.renaser.ai.ai_engine.invitados.service.TachadoDeInvitaciones invitacionesDeDrive) {
        this.invitacionesDeDrive = invitacionesDeDrive;
    }

    @Override
    @Transactional
    public UUID postular(ContextoUsuario quien, Long vacanteId, MultipartFile cv,
                         String resultadoOrgulloso, String portafolio, String linkedin, String github,
                         List<Long> requisitosConfirmados, Boolean aceptaTratamiento,
                         java.math.BigDecimal pretensionMonto, String pretensionMoneda,
                         String ip, String userAgent) {
        // Sin aceptar el texto de la empresa no hay postulación, igual que sin aceptar el
        // de la plataforma no hay cuenta. Es la capa de la pieza D: al postular consiente
        // con ESA empresa, que es quien va a tratar sus datos en este proceso.
        if (!Boolean.TRUE.equals(aceptaTratamiento)) {
            throw new IllegalArgumentException("Hay que aceptar el tratamiento de datos de la "
                    + "empresa de esta vacante para postular");
        }
        // El candidato postula a la vacante de cualquier empresa: la vacante se busca en
        // el tablón entero, no en la organización del candidato (que es la plataforma).
        // Con el mismo colador del tablón: la vacante de una empresa suspendida no
        // recibe postulaciones ni con el id en la mano (pieza F) — esconderla de la
        // lista y aceptarle un POST directo sería un tablón de mentira.
        //
        // ⚠️ Y el colador de la V60, que es el que cierra el caso del formulario abierto
        // desde antes: alguien abrió «Postular» con la vacante viva, el equipo la eliminó
        // mientras escribía, y al enviar su POST sigue sabiendo la URL. Sin esta línea se le
        // crearía una postulación a una convocatoria que ya no existe —y que además nadie
        // volvería a mirar, porque no sale en ninguna bandeja.
        //
        // ⚠️⚠️ Y el colador NO basta con mirarlo: hay que sujetar la vacante mientras dura
        // esto. Postular no es una escritura corta —sube el currículum, firma el
        // consentimiento, manda a leer el CV—, y una eliminación cabe entera en ese hueco:
        // la que elimina lista a quién cerrar antes de que esta postulación exista, y esta
        // confirma sobre lo que leyó al empezar. Quedaba una postulación abierta sobre una
        // vacante retirada, sin cierre y sin aviso, que ni el candidato ni el panel pueden
        // ver. El cerrojo compartido de bloquearSiSigueViva ordena las dos peticiones sin
        // ponerle cola a quienes postulan a la vez; ver su comentario para los dos
        // desenlaces posibles.
        if (vacantes.bloquearSiSigueViva(vacanteId).isEmpty()) {
            throw new ResourceNotFoundException("Vacante", "id", vacanteId);
        }
        Vacante vacante = vacantes.findById(vacanteId)
                .filter(v -> "PUBLICADA".equals(v.getEstado()))
                .filter(v -> v.getEliminadaEn() == null)
                .orElseThrow(() -> new ResourceNotFoundException("Vacante", "id", vacanteId));
        // La empresa se resuelve una vez y se usa dos: para el colador de la suspendida y
        // para el nombre que va dentro del texto que se firma.
        Organizacion empresaDeLaVacante = organizaciones.findById(vacante.getOrganizacionId())
                .filter(Organizacion::isEsActiva)
                .orElseThrow(() -> new ResourceNotFoundException("Vacante", "id", vacanteId));
        if (postulaciones.existsByUsuarioIdAndVacanteId(quien.usuarioId(), vacanteId)) {
            throw new IllegalStateException("Ya postulaste a esta vacante");
        }
        if (resultadoOrgulloso == null || resultadoOrgulloso.isBlank()) {
            throw new IllegalArgumentException("Cuéntanos un resultado del que te sientas orgulloso: es obligatorio");
        }

        /*
         * El trato de la V55, y es simétrico en las dos direcciones.
         *
         * Si la vacante enseña lo que paga, quien postula tiene que decir lo que quiere ganar:
         * la empresa ya puso su presupuesto sobre la mesa y pedirle el suyo es el otro lado
         * del mismo gesto. Si la vacante lo esconde, no se le exige nada — y además se ignora
         * lo que mande, porque aceptarle un número mientras la empresa calla el suyo es
         * justamente el desequilibrio que esto viene a romper.
         *
         * ⚠️ Se comprueba contra la vacante COMO ESTÁ AHORA, no como estaba cuando abrió el
         * formulario. Es lo correcto —lo que se firma es el estado real— y es también por qué
         * el portal vuelve a pedir la vacante al enviar: quien tuvo la pantalla abierta
         * mientras la empresa encendía el sueldo recibe un 400 que se lo explica, en vez de
         * postular bajo unas reglas que ya no rigen.
         */
        java.math.BigDecimal pretension = null;
        String monedaPretension = null;
        if (Remuneracion.laEnsena(vacante)) {
            if (pretensionMonto == null) {
                throw new IllegalArgumentException("Esta vacante publica lo que paga ("
                        + Remuneracion.escribir(vacante) + "), así que necesitamos saber "
                        + "cuánto quieres ganar tú");
            }
            monedaPretension = Remuneracion.validarPretension(pretensionMonto, pretensionMoneda);
            pretension = pretensionMonto;
        }

        // La postulación nace en la organización DE LA VACANTE, no en la del candidato:
        // es lo que hace que el panel de cada empresa vea a sus candidatos y que el
        // aislamiento signifique algo. El mismo criterio arrastra todo lo que el panel de
        // la empresa debe ver: el CV archivado, la evaluación y sus avisos.
        Long organizacionDeLaVacante = vacante.getOrganizacionId();

        // Nace en POSTULADA: el único tramo donde el sistema decide solo, y únicamente
        // contra los requisitos objetivos configurados de antemano
        Postulacion postulacion = postulaciones.save(Postulacion.builder()
                .organizacionId(organizacionDeLaVacante)
                .uuid(UUID.randomUUID())
                .usuarioId(quien.usuarioId())
                .vacanteId(vacanteId)
                .estadoCodigo("POSTULADA")
                .rondasEvidenciaUsadas(0)
                // Los tres van juntos o los tres van vacíos: lo exige la restricción de la
                // V55, y por eso una postulación nunca puede acabar con un monto suelto del
                // que no se sepa la moneda ni el día en que se dijo.
                .pretensionMonto(pretension)
                .pretensionMoneda(monedaPretension)
                .pretensionDeclaradaEn(pretension == null ? null : Instant.now())
                .movidoEn(Instant.now())
                .creadoEn(Instant.now())
                .build());
        transiciones.save(TransicionEstado.builder()
                .postulacionId(postulacion.getId())
                .estadoNuevoCodigo("POSTULADA")
                .esSistema(true).esPorLote(false)
                .ocurridaEn(Instant.now()).creadoEn(Instant.now())
                .build());

        // El registro firmado del texto de LA EMPRESA DE LA VACANTE, amarrado a esta
        // postulación: versión exacta, IP y navegador, como el de la cuenta.
        //
        // Se guarda el texto YA COMPUESTO con el nombre de la empresa, y no solo la fila a
        // la que apunta: desde la V54 el texto de PROCESO es uno solo para todas y lleva un
        // hueco, así que dos candidatos de dos empresas firman la misma fila y han leído
        // cosas distintas. Lo que sostiene esto ante la autoridad es lo que leyó ella.
        Persona persona = personas.findById(quien.personaId()).orElse(null);
        var textoFirmado = textos.procesoDe(empresaDeLaVacante.getNombre());
        consentimientos.save(Consentimiento.builder()
                .personaId(quien.personaId())
                .textoConsentimientoId(textoFirmado.fuente().getId())
                .textoFirmado(textoFirmado.texto())
                .postulacionId(postulacion.getId())
                .nombreRegistrado(persona == null ? null
                        : (persona.getNombre() + " " + persona.getApellidos()).trim())
                .aceptadoEn(Instant.now())
                .ip(ip)
                .userAgent(userAgent)
                .creadoEn(Instant.now())
                .build());

        Archivo archivo = elCurriculumDeEstaPostulacion(quien, organizacionDeLaVacante, cv);
        Cv curriculum = cvs.save(Cv.builder()
                .postulacionId(postulacion.getId())
                .archivoOriginalId(archivo.getId())
                .resultadoOrgulloso(resultadoOrgulloso)
                .creadoEn(Instant.now())
                .build());
        guardarEnlace(curriculum.getId(), portafolio, "PORTAFOLIO");
        guardarEnlace(curriculum.getId(), linkedin, "OTRO");
        guardarEnlace(curriculum.getId(), github, "REPOSITORIO");

        // El perfil del candidato se alimenta de lo que acaba de pasar: los enlaces del
        // formulario se le proponen, y el curriculum se manda a leer — o se reutiliza la
        // lectura ya pagada, si esta persona ya postulo con el mismo archivo (RF-161).
        //
        // Van DENTRO de la transaccion de postular, y eso es una decision con precio: la
        // lectura tiene que ver la postulacion recien insertada (sus trabajos y su ficha
        // apuntan a ella por clave foranea), asi que aislarla en una transaccion aparte la
        // dejaria sin nada a lo que apuntar. El precio es que un fallo de base aqui —una
        // carrera por el UNIQUE del perfil entre dos postulaciones a la vez— si tumbaria la
        // postulacion; el try/catch de dentro atrapa el error de logica, no ese.
        propuestaPerfil.proponerEnlaces(quien.personaId(), linkedin, github, portafolio);
        // Y lo que acaba de decir que quiere ganar, si su perfil no tenía nada: la otra mitad
        // del modelo híbrido. El perfil prellena este formulario; este formulario rellena el
        // perfil de quien llegó sin banda. Propone y no pisa, como todo lo de aquí.
        propuestaPerfil.proponerPretension(quien.personaId(), pretension, monedaPretension);
        lecturaCv.trasPostular(quien.personaId(), postulacion.getId());

        Usuario usuario = usuarios.findById(quien.usuarioId()).orElseThrow();
        String nombre = persona == null ? "" : persona.getNombre();
        correo.enviar(organizacionDeLaVacante, usuario.getId(), usuario.getCorreo(), "POSTULACION_RECIBIDA",
                Map.of("nombre", nombre == null ? "" : nombre,
                       "vacante", vacante.getTitulo(),
                       "codigo", postulacion.getUuid().toString()));

        // Autodeclaración: el formulario preguntó por cada requisito activo y aquí llegan
        // los que el candidato confirmó. Cualquier requisito activo no confirmado detiene
        // la postulación, y la regla exacta queda escrita en la transición.
        List<RequisitoObjetivo> activos = requisitos.findByVacanteIdAndEsActivoTrue(vacanteId);
        Set<Long> confirmados = requisitosConfirmados == null
                ? Set.of() : new HashSet<>(requisitosConfirmados);
        List<RequisitoObjetivo> incumplidos = activos.stream()
                .filter(r -> !confirmados.contains(r.getId()))
                .toList();

        if (!incumplidos.isEmpty()) {
            String reglas = String.join(" · ", incumplidos.stream().map(RequisitoObjetivo::getRegla).toList());
            maquina.transicionar(postulacion, "NO_CONTINUA", null,
                    "Requisito objetivo no cumplido: " + reglas, true, false, "REQUISITO_OBJETIVO");
        } else if (!vacante.isAplicaEvaluacion()) {
            // Esta vacante no lleva banco de preguntas: no hay nada que el candidato deba
            // responder en el Perfil Integral. Va directo a la bandeja del equipo, que
            // decide a quién invitar a la prueba del puesto — su única evaluación.
            maquina.transicionar(postulacion, "PERFIL_POR_CONFIRMAR", null, null, true, false, null);

            /*
             * Y si además la vacante califica sola, se le pide la nota del currículum ya.
             *
             * ⚠️ **Solo aquí, en la rama sin banco, y hay dos razones.**
             *
             * La primera es que aquí no hay nada que esperar: el candidato ya hizo todo lo
             * que tenía que hacer. En una vacante CON banco le toca responderlo, y calificar
             * ahora le armaría el retrato con el currículum a solas y lo mandaría a «por
             * confirmar» antes de que contestara una sola pregunta.
             *
             * La segunda es el sitio exacto dentro del método: va DESPUÉS de comprobar los
             * requisitos indispensables. A quien no los cumple se le acaba de cerrar la
             * postulación unas líneas más arriba, y calificarle el currículum sería pagar el
             * modelo por alguien que ya está fuera.
             */
            if (vacante.isCalificacionAutomatica()) {
                // Y aquí se queda, en «por confirmar», hasta que esa nota termine: el pase a la
                // prueba la mira y exige que llegue a la mínima de la vacante (V72). Lo da
                // PaseAutomatico al cerrarse el Perfil Integral.
                colaIa.encolarCribaCv(postulacion.getId());
            }
        } else {
            // Su evaluación se crea aquí, no cuando entre a responderla: así queda atada a la
            // versión del banco que estaba publicada el día que postuló. Sin esto la
            // postulación quedaría esperando algo que el candidato no tendría cómo hacer.
            if (vacante.tienePreguntasPropias()) {
                // Las preguntas propias de la vacante (V66): se le fija la versión publicada
                // de la vacante y queda atado a ella (RF-138).
                postulacion.setEvaluacionId(evaluaciones.crearDePreguntasPropias(
                        organizacionDeLaVacante, quien.usuarioId(), vacante.getId()));
            } else {
                Puesto puesto = puestos.findById(vacante.getPuestoId())
                        .orElseThrow(() -> new IllegalStateException(
                                "La vacante apunta a un puesto que no existe"));
                // Con la versión fija de la vacante, si es una vieja que leía el banco de
                // RENASER (V74): rinde la misma que los de antes.
                postulacion.setEvaluacionId(evaluaciones.crearAlPostular(
                        organizacionDeLaVacante, quien.usuarioId(),
                        vacante.getPlantillaEvaluacionId(), puesto.getNivelPuestoCodigo(),
                        vacante.getVersionBancoFijaId()));
            }
            postulaciones.save(postulacion);

            maquina.transicionar(postulacion, "PERFIL_TURNO_CANDIDATO", null, null, true, false, null);
        }
        // Con WhatsApp encendido para la cuenta (V92), esta postulación queda vinculada sin que haga
        // nada. Después del commit y sin frenar nada: si el bot no contesta, queda para el sondeo.
        // Una que acaba de cerrarse por un requisito no se vincula: ya no tiene novedades.
        interruptor.alPostular(quien.personaId(), postulacion);
        // Si alguien la invitó por correo desde Drive (V97), esa invitación queda tachada: ya no le
        // toca el WhatsApp de las 24 horas. Después del commit y sin frenar nada.
        if (invitacionesDeDrive != null) {
            invitacionesDeDrive.alPostular(postulacion.getId(), vacanteId, usuario.getCorreo(),
                    persona == null ? null : persona.getTelefono(), postulacion.getCreadoEn());
        }
        return postulacion.getUuid();
    }

    /**
     * El currículum de esta postulación: el que suba ahora, o el que ya tiene en su perfil.
     *
     * <p><b>Subir uno aquí no le cambia el perfil.</b> Es la decisión de producto: mandar un
     * currículum a medida para una convocatoria no debe reescribir en silencio el que la
     * persona eligió dejar en su perfil.
     *
     * <p>⚠️ <b>Y por eso el del perfil se COPIA, no se comparte.</b> Un {@code archivo} lleva
     * sellada la organización de quien lo subió, y el panel lo busca con la de la vacante: el
     * currículum del perfil está sellado con la plataforma, así que compartir la fila haría
     * que la empresa de la vacante recibiera un 404 al abrirlo. Es exactamente el fallo que
     * arregló la V48, visto desde el otro lado.
     *
     * <p>⚠️ <b>Y esta copia sí cuesta una lectura de más, aunque el contenido sea el mismo.</b>
     * {@code ServicioLecturaCv} busca la ficha ya pagada en {@code dato_cv}, que son las
     * lecturas de las postulaciones; la del currículum del perfil no está ahí, vive en
     * {@code lectura_cv_perfil} — que guarda el estado, no lo que el modelo devolvió. Así que
     * quien leyó su currículum en su perfil y después postula con él lo paga dos veces. En la
     * otra dirección no: subir al perfil un currículum ya leído al postular no vuelve a pagar
     * (ver {@code yaSeLeyo} en {@code ServicioArchivosDelPerfilImpl}). Cerrar esta dirección
     * pide guardar el resultado crudo de la lectura del perfil, y eso es una migración.
     */
    private Archivo elCurriculumDeEstaPostulacion(ContextoUsuario quien,
                                                  Long organizacionDeLaVacante,
                                                  MultipartFile cv) {
        if (cv != null && !cv.isEmpty()) {
            return almacen.guardar(organizacionDeLaVacante, cv);
        }

        Long delPerfil = perfiles.findByPersonaId(quien.personaId())
                .map(com.renaser.ai.ai_engine.perfil.entity.PerfilCandidato::getCvArchivoId)
                .orElse(null);
        if (delPerfil == null) {
            throw new IllegalArgumentException("Necesitamos tu currículum: súbelo aquí, o "
                    + "guárdalo en tu perfil para no tener que subirlo cada vez");
        }
        // Con SU organización, no con la de la vacante: el currículum del perfil se selló con
        // la de quien lo subió, y es además el cerrojo que pide la regla de arquitectura.
        Archivo suyo = archivos.findByIdAndOrganizacionId(delPerfil, quien.organizacionId())
                .filter(a -> a.getBorradoEn() == null && a.getRuta() != null)
                .orElseThrow(() -> new IllegalArgumentException(
                        "El currículum de tu perfil ya no está guardado: vuelve a subirlo"));

        return almacen.copiarA(organizacionDeLaVacante, suyo);
    }

    private void guardarEnlace(Long cvId, String url, String tipo) {
        if (url != null && !url.isBlank()) {
            enlaces.save(EnlaceCv.builder().cvId(cvId).url(url.trim()).tipo(tipo).creadoEn(Instant.now()).build());
        }
    }

    // ============ Mis postulaciones ============

    @Override
    public List<MiPostulacion> misPostulaciones(ContextoUsuario quien) {
        List<Postulacion> todasLasMias =
                postulaciones.findByUsuarioIdOrderByCreadoEnDesc(quien.usuarioId());

        // Son pocas —las de una sola persona—, pero el catálogo de estados son dieciocho filas
        // fijas y se estaba pidiendo una por postulación. Traerlo entero cuesta lo mismo que
        // pedir uno, y así la pantalla no crece en consultas con lo que se postule nadie.
        Map<String, String> nombreEstado = estados.findAllByOrderByOrden().stream()
                .collect(Collectors.toMap(EstadoPostulacion::getCodigo,
                        EstadoPostulacion::getNombre, (a, b) -> a));
        List<Long> vacanteIds = todasLasMias.stream().map(Postulacion::getVacanteId)
                .filter(Objects::nonNull).distinct().toList();
        /*
         * ⚠️ Las vacantes ELIMINADAS ni siquiera entran en el mapa (V60), y con ellas se van
         * sus procesos de esta lista.
         *
         * La regla es la de la spec: el proceso deja de verse en el portal junto con la
         * vacante. No se borra nada —la postulación sigue en la base, con su historial y su
         * cierre anotado—, pero a esta persona ya se le contó por la campana que la empresa
         * retiró el puesto, y dejarle la fila la mandaría a un proceso que contesta 404.
         *
         * Se recorta la LISTA y no solo el título: una fila sin nombre de vacante se lee como
         * un fallo de la pantalla, no como un puesto retirado.
         */
        Map<Long, Vacante> porVacante = vacantes.findAllById(vacanteIds).stream()
                .filter(v -> v.getEliminadaEn() == null)
                .collect(Collectors.toMap(Vacante::getId, Function.identity()));
        List<Postulacion> mias = todasLasMias.stream()
                .filter(p -> p.getVacanteId() != null && porVacante.containsKey(p.getVacanteId()))
                .toList();
        // El nombre de cada empresa, por lo mismo que en el tablón: esta lista mezcla los
        // procesos del candidato en todas las empresas y cada uno dice de quién es.
        Map<Long, String> nombrePorOrganizacion = nombresDeOrganizacion(
                porVacante.values().stream().toList());
        // Los puntos de toda la lista en una sola consulta. Preguntarlo fila a fila
        // multiplicaría las consultas por el número de procesos que lleva la persona, en la
        // pantalla que abre cada vez que entra.
        Map<Long, Long> puntos = avisos.sinLeerPorPostulacion(quien.usuarioId(),
                mias.stream().map(Postulacion::getId).toList());
        // Las que quedaron sin completar, también de una sola consulta y por lo mismo.
        Set<Long> sinCompletar = sinCompletarEntre(mias);
        // Y la tarjeta de WhatsApp de cada una, también de una vez (V73).
        Map<Long, DtosWhatsapp.WhatsappDelProceso> tarjetas = whatsapp.tarjetasDe(quien.personaId(), mias);
        // Y el recorrido de cada vacante, de una vez (V95).
        Map<Long, List<DtosPortal.EtapaDelRecorrido>> etapasPorVacante = etapasDe(porVacante.keySet());

        return mias.stream()
                .map(p -> comoResumen(p, porVacante, nombreEstado, nombrePorOrganizacion,
                        puntos.getOrDefault(p.getId(), 0L), sinCompletar.contains(p.getId()),
                        tarjetas.getOrDefault(p.getId(), DtosWhatsapp.WhatsappDelProceso.NO_DISPONIBLE),
                        etapasPorVacante.getOrDefault(p.getVacanteId(), List.of())))
                .toList();
    }

    @Override
    public MiPostulacionDetalle miPostulacion(ContextoUsuario quien, UUID uuid) {
        Postulacion postulacion = laMia(quien, uuid);
        List<PasoHistorial> historial = transiciones
                .findByPostulacionIdOrderByOcurridaEnAsc(postulacion.getId()).stream()
                .map(t -> new PasoHistorial(t.getEstadoAnteriorCodigo(), t.getEstadoNuevoCodigo(),
                        t.isEsSistema(), t.getOcurridaEn()))
                .toList();
        return new MiPostulacionDetalle(comoResumen(postulacion, quien.personaId()), historial);
    }

    @Override
    @Transactional
    public void retirar(ContextoUsuario quien, UUID uuid) {
        Postulacion postulacion = laMia(quien, uuid);
        EstadoPostulacion estado = estados.findById(postulacion.getEstadoCodigo()).orElseThrow();
        if (estado.isEsFinal()) {
            throw new IllegalStateException("Esta postulación ya terminó: no se puede retirar");
        }
        // Retirarse NO borra los datos: eso se pide aparte, y es otra cosa
        maquina.transicionar(postulacion, "CERRADA", quien,
                "El candidato retiró su postulación desde el portal", false, false, "RETIRO_CANDIDATO");
    }

    // ============ ayudas ============

    private Map<Long, String> nombresDeOrganizacion(List<Vacante> deVacantes) {
        // SIN filtrar por activa a propósito: lo usa «mis postulaciones», y el candidato
        // que ya está dentro de un proceso conserva su vista aunque suspendan a la
        // empresa — él no paga el problema comercial de nadie (pieza F).
        List<Long> ids = deVacantes.stream().map(Vacante::getOrganizacionId).distinct().toList();
        return organizaciones.findAllById(ids).stream()
                .collect(Collectors.toMap(Organizacion::getId, Organizacion::getNombre));
    }

    /**
     * La postulación de quien pregunta, si su vacante sigue existiendo.
     *
     * <p>⚠️ <b>La segunda condición es de la V60.</b> El proceso deja de verse junto con la
     * vacante, y eso tiene que valer también para el enlace directo: la dirección del proceso
     * está en su navegador, en el correo que se le mandó y en los avisos viejos de su
     * campana. Enseñarlo sería abrir la ficha de un puesto que el portal ya no reconoce; el
     * portal traduce este 404 a «esta vacante ya no está disponible».
     *
     * <p>La pregunta es la de {@link VacanteEliminada#exigirQueSuProcesoSigaExistiendo}, la
     * misma que hacen la evaluación, el cuestionario técnico, la prueba del puesto y la
     * simulación: los enlaces de esas pantallas cuelgan del mismo código de postulación.
     */
    private Postulacion laMia(ContextoUsuario quien, UUID uuid) {
        Postulacion mia = postulaciones.findByUuid(uuid)
                .filter(p -> p.getUsuarioId().equals(quien.usuarioId()))
                .orElseThrow(() -> new ResourceNotFoundException("Postulación", "código", uuid));
        VacanteEliminada.exigirQueSuProcesoSigaExistiendo(mia, vacantes);
        return mia;
    }

    /** Una sola: la vacante y su estado se piden sueltos porque no hay tanda con la que ir. */
    private MiPostulacion comoResumen(Postulacion p, Long personaId) {
        Map<Long, Vacante> unaVacante = vacantes.findById(p.getVacanteId()).stream()
                .collect(Collectors.toMap(Vacante::getId, Function.identity()));
        Map<String, String> unEstado = estados.findById(p.getEstadoCodigo()).stream()
                .collect(Collectors.toMap(EstadoPostulacion::getCodigo, EstadoPostulacion::getNombre));
        /*
         * El detalle lleva la MISMA cuenta que la lista, y no un cero.
         *
         * No es para pintar un punto —abrir la postulación ya es verla—: es lo que decide si
         * el sueldo sale resaltado con su «actualizado el …». Quien llega aquí desde el aviso
         * viene justamente a ver qué cambió, y con un cero fijo el resaltado no se encendía
         * nunca: el recorrido entero para el que se construyó terminaba en una pantalla sin
         * ninguna marca.
         *
         * La fecha del cambio por sí sola no sirve para eso: una vacante que se movió hace un
         * año y a la que esta persona postuló ayer no tiene ninguna novedad que contarle.
         */
        // Del dueño de la postulación, que es quien pregunta: `laMia` ya comprobó que el
        // token y la postulación son de la misma persona antes de llegar aquí.
        long sinLeer = avisos
                .sinLeerPorPostulacion(p.getUsuarioId(), List.of(p.getId()))
                .getOrDefault(p.getId(), 0L);
        return comoResumen(p, unaVacante, unEstado,
                nombresDeOrganizacion(unaVacante.values().stream().toList()),
                sinLeer, sinCompletarEntre(List.of(p)).contains(p.getId()),
                whatsapp.tarjetasDe(personaId, List.of(p))
                        .getOrDefault(p.getId(), DtosWhatsapp.WhatsappDelProceso.NO_DISPONIBLE),
                etapasDe(unaVacante.keySet()).getOrDefault(p.getVacanteId(), List.of()));
    }

    /**
     * Los recorridos de estas vacantes, con el nombre de cada etapa (V95): dos consultas, haya una
     * vacante o veinte.
     */
    private Map<Long, List<DtosPortal.EtapaDelRecorrido>> etapasDe(java.util.Collection<Long> vacanteIds) {
        if (recorridos == null || vacanteIds.isEmpty()) {
            return Map.of();
        }
        Map<String, String> nombres = recorridos.catalogo().stream()
                .collect(Collectors.toMap(com.renaser.ai.ai_engine.pesos.entity.Etapa::getCodigo,
                        com.renaser.ai.ai_engine.pesos.entity.Etapa::getNombre, (a, b) -> a));
        Map<Long, List<DtosPortal.EtapaDelRecorrido>> porVacante = new java.util.HashMap<>();
        recorridos.de(vacanteIds).forEach((vacanteId, codigos) -> porVacante.put(vacanteId,
                codigos.stream()
                        .map(c -> new DtosPortal.EtapaDelRecorrido(c, nombres.getOrDefault(c, c)))
                        .toList()));
        return porVacante;
    }

    /**
     * De estas postulaciones, las que tienen su prueba del editor cerrada sin completar (V67).
     *
     * <p>Solo se pregunta por las que siguen en la etapa de la prueba: en las demás el portal
     * no tiene nada que corregir —el estado ya dice lo que toca— y así la consulta no corre
     * en la lista de quien no está rindiendo nada.
     */
    private Set<Long> sinCompletarEntre(List<Postulacion> deEstas) {
        List<Long> enLaPrueba = deEstas.stream()
                .filter(p -> ESTADO_PRUEBA_TURNO_CANDIDATO.equals(p.getEstadoCodigo()))
                .map(Postulacion::getId)
                .toList();
        if (enLaPrueba.isEmpty()) {
            return Set.of();
        }
        return intentos.findByPostulacionIdIn(enLaPrueba).stream()
                .filter(com.renaser.ai.ai_engine.prueba.entity.IntentoPrueba::isNoCompletada)
                .map(com.renaser.ai.ai_engine.prueba.entity.IntentoPrueba::getPostulacionId)
                .collect(Collectors.toSet());
    }

    // ============ La campana (V56) ============

    @Override
    public DtosPortal.MisAvisos misAvisos(ContextoUsuario quien) {
        List<com.renaser.ai.ai_engine.notificacion.entity.AvisoPortal> suyos =
                avisos.mios(quien.usuarioId());

        // El uuid de la postulación, no su id interno: es el identificador que el portal ya
        // usa para todo lo del candidato, y el único que sabe convertir en una dirección.
        // Se traen de una vez las que haga falta, que son pocas y casi siempre repetidas.
        List<Long> postulacionIds = suyos.stream()
                .map(com.renaser.ai.ai_engine.notificacion.entity.AvisoPortal::getPostulacionId)
                .filter(Objects::nonNull).distinct().toList();
        List<Postulacion> deLosAvisos = postulacionIds.isEmpty() ? List.of()
                : postulaciones.findAllById(postulacionIds);
        Map<Long, String> uuidPorId = deLosAvisos.stream()
                .collect(Collectors.toMap(Postulacion::getId, x -> x.getUuid().toString()));

        /*
         * Los avisos VIEJOS de una vacante eliminada se quedan, y dejan de llevar a ninguna
         * parte (V60).
         *
         * Borrarlos sería reescribir lo que se le dijo a esa persona: «te cambiamos el
         * sueldo» ocurrió, y el día que pregunte por qué le avisaron de algo que ya no existe
         * la respuesta tiene que seguir ahí. Pero el enlace sí tiene que apagarse: llevaría
         * al detalle de una vacante que el portal ya no reconoce, o a un proceso que contesta
         * 404, y el candidato lo leería como que se rompió algo suyo.
         *
         * Se miran los DOS caminos porque los avisos no son iguales: unos traen la vacante
         * (el cambio de convocatoria) y otros solo la postulación. De ahí se deduce la
         * vacante de cada uno, y una sola consulta dice cuáles de ellas están retiradas.
         */
        Map<Long, Long> vacanteDeLaPostulacion = deLosAvisos.stream()
                .filter(p -> p.getVacanteId() != null)
                .collect(Collectors.toMap(Postulacion::getId, Postulacion::getVacanteId));
        List<Long> vacantesDeLosAvisos = suyos.stream()
                .map(a -> vacanteDeCadaAviso(a, vacanteDeLaPostulacion))
                .filter(Objects::nonNull).distinct().toList();
        Set<Long> retiradas = vacantesDeLosAvisos.isEmpty() ? Set.of()
                : Set.copyOf(vacantes.idsEliminadasDe(vacantesDeLosAvisos));

        List<DtosPortal.AvisoDelPortal> lista = suyos.stream()
                .map(a -> {
                    Long suVacante = vacanteDeCadaAviso(a, vacanteDeLaPostulacion);
                    boolean sinEnlace = suVacante != null && retiradas.contains(suVacante);
                    return new DtosPortal.AvisoDelPortal(a.getId(), a.getTipo(), a.getTitulo(),
                            a.getCuerpo(),
                            sinEnlace || a.getPostulacionId() == null
                                    ? null : uuidPorId.get(a.getPostulacionId()),
                            sinEnlace ? null : a.getVacanteId(),
                            a.getLeidoEn(), a.getCreadoEn());
                })
                .toList();

        // El contador sale de la consulta y no de contar la lista: la lista podría venir
        // recortada algún día, y entonces el punto diría un número menor que el real.
        return new DtosPortal.MisAvisos(avisos.sinLeer(quien.usuarioId()), lista);
    }

    /**
     * De qué vacante habla un aviso: la suya, o la de su postulación.
     *
     * <p>Los avisos no son todos iguales —unos traen la vacante, otros solo la postulación, y
     * el de la eliminación no trae ninguna de las dos—, así que preguntar solo por
     * {@code vacanteId} dejaría enlazando la mitad de los avisos viejos de una vacante
     * retirada.
     */
    private Long vacanteDeCadaAviso(
            com.renaser.ai.ai_engine.notificacion.entity.AvisoPortal aviso,
            Map<Long, Long> vacanteDeLaPostulacion) {
        if (aviso.getVacanteId() != null) {
            return aviso.getVacanteId();
        }
        return aviso.getPostulacionId() == null ? null
                : vacanteDeLaPostulacion.get(aviso.getPostulacionId());
    }

    @Override
    @Transactional
    public int marcarAvisosLeidos(ContextoUsuario quien) {
        return avisos.marcarTodosLeidos(quien.usuarioId());
    }

    @Override
    @Transactional
    public void marcarAvisoLeido(ContextoUsuario quien, Long avisoId) {
        avisos.marcarLeido(quien.usuarioId(), avisoId);
    }

    private MiPostulacion comoResumen(Postulacion p, Map<Long, Vacante> porVacante,
                                      Map<String, String> nombrePorEstado,
                                      Map<Long, String> nombrePorOrganizacion,
                                      long avisosSinLeer, boolean pruebaSinCompletar,
                                      DtosWhatsapp.WhatsappDelProceso tarjetaWhatsapp,
                                      List<DtosPortal.EtapaDelRecorrido> etapas) {
        Optional<Vacante> vacante = Optional.ofNullable(porVacante.get(p.getVacanteId()));
        String titulo = vacante.map(Vacante::getTitulo).orElse("");
        String empresa = vacante.map(Vacante::getOrganizacionId)
                .map(id -> nombrePorOrganizacion.getOrDefault(id, "")).orElse("");
        // Si el código no está en el catálogo se enseña el código, igual que antes: es feo,
        // pero deja ver qué estado es en vez de un hueco en blanco.
        String nombreEstado = nombrePorEstado.getOrDefault(p.getEstadoCodigo(), p.getEstadoCodigo());
        long dias = Duration.between(p.getMovidoEn(), Instant.now()).toDays();
        return new MiPostulacion(p.getUuid().toString(), titulo, empresa, p.getEstadoCodigo(),
                nombreEstado, p.getGrupoPrioridad(), dias, p.getCreadoEn(),
                vacante.map(Vacante::getInstrumentoEtapaTecnica).orElse(null),
                avisosSinLeer,
                // Lo que paga HOY, con su marca de cuándo cambió: es lo que el portal resalta
                // cuando el aviso dice que se movió. Y lo que él pidió, que es suyo y por eso
                // viaja sin permiso de por medio — a diferencia del panel, donde hace falta
                // `ver_pretension`.
                vacante.map(RemuneracionQueVeElCandidato::de)
                        .orElse(DtosPortal.RemuneracionPublica.OCULTA),
                RemuneracionQueVeElCandidato.pretensionDe(p),
                pruebaSinCompletar,
                tarjetaWhatsapp,
                etapas);
    }
}
