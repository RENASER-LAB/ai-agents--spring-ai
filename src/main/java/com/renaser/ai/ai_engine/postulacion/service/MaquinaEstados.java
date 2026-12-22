package com.renaser.ai.ai_engine.postulacion.service;

import com.renaser.ai.ai_engine.postulacion.entity.EstadoPostulacion;
import com.renaser.ai.ai_engine.postulacion.entity.Postulacion;
import com.renaser.ai.ai_engine.postulacion.entity.TransicionEstado;
import com.renaser.ai.ai_engine.postulacion.repository.EstadoPostulacionRepository;
import com.renaser.ai.ai_engine.postulacion.repository.PostulacionRepository;
import com.renaser.ai.ai_engine.postulacion.repository.TransicionEstadoRepository;

import com.renaser.ai.ai_engine.auditoria.service.ServicioAuditoria;
import com.renaser.ai.ai_engine.notificacion.entity.AvisoPortal;
import com.renaser.ai.ai_engine.notificacion.entity.PlantillaCorreoVacante;
import com.renaser.ai.ai_engine.notificacion.repository.PlantillaCorreoVacanteRepository;
import com.renaser.ai.ai_engine.notificacion.service.DireccionDelCandidato;
import com.renaser.ai.ai_engine.postulacion.service.ServicioEnlaceAcceso;
import com.renaser.ai.ai_engine.prueba.repository.VersionPlantillaPruebaRepository;
import com.renaser.ai.ai_engine.parametro.service.ServicioParametros;
import com.renaser.ai.ai_engine.notificacion.service.ServicioCorreo;
import com.renaser.ai.ai_engine.usuario.entity.Persona;
import com.renaser.ai.ai_engine.usuario.repository.PersonaRepository;
import com.renaser.ai.ai_engine.usuario.entity.Usuario;
import com.renaser.ai.ai_engine.usuario.repository.UsuarioRepository;
import com.renaser.ai.ai_engine.seguridad.dto.ContextoUsuario;
import com.renaser.ai.ai_engine.vacante.entity.Vacante;
import com.renaser.ai.ai_engine.vacante.repository.VacanteRepository;
import com.renaser.ai.ai_engine.perfilintegral.repository.VersionBancoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

// El estado siguiente SE CALCULA, no se busca en una tabla de transiciones: el momento
// siguiente de la etapa actual, o la entrada de la etapa que sigue EN EL RECORRIDO DE LA
// VACANTE (V95). Cada etapa dice por qué momento se entra (DefinicionDeEtapa): la decisión, por
// POR_CONFIRMAR. Ver docs/03-ESTADOS-POSTULACION.md.
@Service
@Slf4j
public class MaquinaEstados {

    // El orden de los momentos dentro de una etapa es fijo por diseño
    private static final List<String> MOMENTOS =
            List.of("POR_HABILITAR", "TURNO_CANDIDATO", "CALIFICANDO", "POR_CONFIRMAR");

    /**
     * Lo que vale {@code {{enlacePrueba}}} en el aviso de la prueba: nada. El caso se abre al
     * empezar, en el portal (10/10/2026). Ver {@code loDeLaPrueba}.
     */
    private static final String SIN_ENUNCIADO_EN_EL_CORREO = "";

    /**
     * Cómo se entera el candidato de esta transición. Tres casos y no dos.
     *
     * <p>Hasta la V60 esto era un booleano, y el booleano confundía dos cosas muy distintas
     * bajo el mismo «no se avisa»: que el equipo decidiera <b>no contárselo</b> —porque ya
     * habló con esa persona por otro lado— y que el correo no salga porque <b>la noticia va
     * por otro canal</b>. La diferencia no es de matiz: al primero se le añade la coletilla
     * «sin avisar al candidato» en el motivo que pinta el historial, y ponérsela al segundo
     * deja escrito en la ficha que a alguien no se le dijo nada cuando sí se le dijo.
     */
    public enum AvisoDeLaTransicion {
        /** El correo de siempre, que es lo que toca casi siempre. */
        CORREO,
        /**
         * A propósito no se le cuenta nada, por ningún canal.
         *
         * <p>Queda marcado en el motivo y en la auditoría: quien abra esa postulación dentro
         * de seis meses tiene que poder saber que nunca se le avisó.
         */
        NINGUNO,
        /**
         * Sin correo porque lo cuenta la campana del portal.
         *
         * <p>Incluye la contratación y el cierre por vacante eliminada (V60). En este último
         * caso el correo se calla para no mandar un
         * «tu postulación se cerró» genérico que no explica nada, y en su lugar sale un aviso
         * propio —{@code VACANTE_ELIMINADA}— con lo que de verdad pasó. Sin coletilla,
         * porque al candidato <b>sí</b> se le está contando; lo que de verdad llegó se sabe
         * por el resultado de los avisos, que el panel cuenta aparte.
         */
        POR_LA_CAMPANA
    }

    private final EstadoPostulacionRepository estados;
    private final PostulacionRepository postulaciones;
    private final TransicionEstadoRepository transiciones;
    private final UsuarioRepository usuarios;
    private final PersonaRepository personas;
    private final VacanteRepository vacantes;
    private final ServicioAuditoria auditoria;
    private final ServicioCorreo correo;
    private final DireccionDelCandidato direcciones;
    private final ServicioEnlaceAcceso enlaces;
    private final PlantillaCorreoVacanteRepository plantillasPorVacante;
    private final VersionPlantillaPruebaRepository versionesDePrueba;
    private final ServicioParametros parametros;
    /** La prueba escrita en el editor (V67), para su aviso. Nulo en las pruebas de siempre. */
    private final VersionBancoRepository versionesBanco;
    /** Hasta cuándo tiene esta persona su prueba (V70), para {@code {{plazo}}}. Puede ser nulo. */
    private final FechaLimiteDeLaPersona fechasLimite;
    /** La pareja de cada correo en la campana del portal (V70). Puede ser nulo. */
    private final AvisoDeEtapaEnLaCampana campana;
    /**
     * Los «te toca» por WhatsApp y el cierre del vínculo al terminar (V73). Puede ser nulo: las
     * pruebas del correo y de la campana no lo necesitan.
     */
    private final com.renaser.ai.ai_engine.whatsapp.service.AvisosPorWhatsapp whatsapp;

    /** El constructor de siempre: el que usan las pruebas unitarias del aviso. */
    public MaquinaEstados(EstadoPostulacionRepository estados, PostulacionRepository postulaciones,
                          TransicionEstadoRepository transiciones, UsuarioRepository usuarios,
                          PersonaRepository personas, VacanteRepository vacantes,
                          ServicioAuditoria auditoria, ServicioCorreo correo,
                          DireccionDelCandidato direcciones, ServicioEnlaceAcceso enlaces,
                          PlantillaCorreoVacanteRepository plantillasPorVacante,
                          VersionPlantillaPruebaRepository versionesDePrueba,
                          ServicioParametros parametros) {
        this(estados, postulaciones, transiciones, usuarios, personas, vacantes, auditoria, correo,
                direcciones, enlaces, plantillasPorVacante, versionesDePrueba, parametros, null);
    }

    /** El de la V67: con la prueba del editor y sin campana. */
    public MaquinaEstados(EstadoPostulacionRepository estados, PostulacionRepository postulaciones,
                          TransicionEstadoRepository transiciones, UsuarioRepository usuarios,
                          PersonaRepository personas, VacanteRepository vacantes,
                          ServicioAuditoria auditoria, ServicioCorreo correo,
                          DireccionDelCandidato direcciones, ServicioEnlaceAcceso enlaces,
                          PlantillaCorreoVacanteRepository plantillasPorVacante,
                          VersionPlantillaPruebaRepository versionesDePrueba,
                          ServicioParametros parametros, VersionBancoRepository versionesBanco) {
        this(estados, postulaciones, transiciones, usuarios, personas, vacantes, auditoria, correo,
                direcciones, enlaces, plantillasPorVacante, versionesDePrueba, parametros,
                versionesBanco, null, null);
    }

    /** El de la V70: con la campana y sin WhatsApp. Lo usan las pruebas de la campana. */
    @SuppressWarnings("java:S107") // Ya los tenía: cada uno es una pieza del aviso, no un parámetro suelto.
    public MaquinaEstados(EstadoPostulacionRepository estados, PostulacionRepository postulaciones,
                          TransicionEstadoRepository transiciones, UsuarioRepository usuarios,
                          PersonaRepository personas, VacanteRepository vacantes,
                          ServicioAuditoria auditoria, ServicioCorreo correo,
                          DireccionDelCandidato direcciones, ServicioEnlaceAcceso enlaces,
                          PlantillaCorreoVacanteRepository plantillasPorVacante,
                          VersionPlantillaPruebaRepository versionesDePrueba,
                          ServicioParametros parametros, VersionBancoRepository versionesBanco,
                          FechaLimiteDeLaPersona fechasLimite, AvisoDeEtapaEnLaCampana campana) {
        this(estados, postulaciones, transiciones, usuarios, personas, vacantes, auditoria, correo,
                direcciones, enlaces, plantillasPorVacante, versionesDePrueba, parametros,
                versionesBanco, fechasLimite, campana, null);
    }

    @Autowired
    @SuppressWarnings("java:S107") // Ya los tenía: cada uno es una pieza del aviso, no un parámetro suelto.
    public MaquinaEstados(EstadoPostulacionRepository estados, PostulacionRepository postulaciones,
                          TransicionEstadoRepository transiciones, UsuarioRepository usuarios,
                          PersonaRepository personas, VacanteRepository vacantes,
                          ServicioAuditoria auditoria, ServicioCorreo correo,
                          DireccionDelCandidato direcciones, ServicioEnlaceAcceso enlaces,
                          PlantillaCorreoVacanteRepository plantillasPorVacante,
                          VersionPlantillaPruebaRepository versionesDePrueba,
                          ServicioParametros parametros, VersionBancoRepository versionesBanco,
                          FechaLimiteDeLaPersona fechasLimite, AvisoDeEtapaEnLaCampana campana,
                          com.renaser.ai.ai_engine.whatsapp.service.AvisosPorWhatsapp whatsapp) {
        this.fechasLimite = fechasLimite;
        this.campana = campana;
        this.whatsapp = whatsapp;
        this.estados = estados;
        this.postulaciones = postulaciones;
        this.transiciones = transiciones;
        this.usuarios = usuarios;
        this.personas = personas;
        this.vacantes = vacantes;
        this.auditoria = auditoria;
        this.correo = correo;
        this.direcciones = direcciones;
        this.enlaces = enlaces;
        this.plantillasPorVacante = plantillasPorVacante;
        this.versionesDePrueba = versionesDePrueba;
        this.parametros = parametros;
        this.versionesBanco = versionesBanco;
    }

    // ============ El cálculo, puro y testeable ============

    /**
     * El estado que sigue a {@code actual} en un recorrido: el momento siguiente de su etapa o, si
     * la etapa se acabó, la entrada de la etapa que sigue <b>en el recorrido de la vacante</b>
     * (V95), no en el orden del catálogo. Después de la última, nada: salir de la última etapa es
     * una decisión de persona, no un avance.
     *
     * <p>Cada etapa se entra por su primer momento salvo que su pieza diga otro
     * ({@link DefinicionDeEtapa#momentoDeEntrada}): la Decisión entra por «por confirmar», porque
     * su turno del candidato existe solo para el ámbar.
     *
     * <p>Un estado de una etapa que el recorrido no tiene no avanza: no se inventa a dónde ir.
     */
    public static Optional<EstadoPostulacion> calcularSiguiente(Recorrido recorrido,
                                                                List<EstadoPostulacion> catalogo,
                                                                EstadoPostulacion actual) {
        if (actual.isEsFinal() || recorrido.etapas().isEmpty()) {
            return Optional.empty();
        }

        // La entrada (POSTULADA) no tiene etapa: su siguiente es la entrada de la primera
        if (actual.getEtapaCodigo() == null) {
            return entradaDe(catalogo, recorrido, recorrido.etapas().get(0));
        }

        // ¿Hay un momento posterior dentro de la misma etapa?
        int momentoActual = MOMENTOS.indexOf(actual.getMomentoCodigo());
        Optional<EstadoPostulacion> siguienteMomento = catalogo.stream()
                .filter(e -> actual.getEtapaCodigo().equals(e.getEtapaCodigo()))
                .filter(e -> MOMENTOS.indexOf(e.getMomentoCodigo()) > momentoActual)
                .min(Comparator.comparing(e -> MOMENTOS.indexOf(e.getMomentoCodigo())));
        if (siguienteMomento.isPresent()) {
            return siguienteMomento;
        }

        // Se acabó la etapa: la entrada de la que sigue en el recorrido, o nada.
        return recorrido.despuesDe(actual.getEtapaCodigo())
                .flatMap(siguiente -> entradaDe(catalogo, recorrido, siguiente));
    }

    private static Optional<EstadoPostulacion> entradaDe(List<EstadoPostulacion> catalogo,
                                                         Recorrido recorrido, String etapa) {
        Optional<String> momento = recorrido.momentoDeEntrada(etapa);
        if (momento.isPresent()) {
            return catalogo.stream()
                    .filter(e -> etapa.equals(e.getEtapaCodigo())
                            && momento.get().equals(e.getMomentoCodigo()))
                    .findFirst();
        }
        return catalogo.stream()
                .filter(e -> etapa.equals(e.getEtapaCodigo()))
                .min(Comparator.comparing(e -> MOMENTOS.indexOf(e.getMomentoCodigo())));
    }

    /**
     * Si esta postulacion ya termino su recorrido: contratado, no continua o cerrada.
     *
     * <p>Existe para que quien vaya a moverla pueda preguntar antes en vez de chocar contra
     * la excepcion. Lo usa el cierre por plazo vencido, que barre evaluaciones sin mirar si
     * el candidato sigue en carrera.
     */
    public boolean yaTermino(Postulacion postulacion) {
        return postulacion.getEstadoCodigo() != null
                && estados.findById(postulacion.getEstadoCodigo())
                        .map(EstadoPostulacion::isEsFinal).orElse(false);
    }

    /**
     * Si esta postulacion sigue en la etapa en la que quien pregunta cree que esta.
     *
     * <p>Existe por los trabajos que tardan. Un agente empieza a calificar con la postulacion
     * en su etapa y termina minutos despues, cuando una persona ya la ha movido desde el
     * panel; si al cerrar la mueve igual, la devuelve a una bandeja que ya habia dejado atras
     * —y al candidato le quita el turno que ya le habian dado, sin que nadie lo pida ni lo
     * vea. Preguntar antes es lo que separa «guardar lo que califique» de «mandar donde crei
     * que estaba».
     *
     * <p>Se compara la ETAPA y no el estado exacto a proposito: dentro de una etapa moverse
     * es normal —una recalificacion pedida desde el panel se cierra estando ya en
     * POR_CONFIRMAR— y exigir el estado de partida romperia ese camino en silencio.
     */
    public boolean sigueEnLaEtapa(Postulacion postulacion, String etapaCodigo) {
        return postulacion.getEstadoCodigo() != null
                && estados.findById(postulacion.getEstadoCodigo())
                        .map(e -> etapaCodigo.equals(e.getEtapaCodigo())).orElse(false);
    }

    // ============ Las operaciones con efectos ============

    /**
     * El estado siguiente de {@code codigoActual} en este recorrido. Ver {@link AvanceDelRecorrido},
     * que es quien arma el recorrido de la vacante y entra a la etapa.
     */
    public Optional<EstadoPostulacion> siguiente(String codigoActual, Recorrido recorrido) {
        List<EstadoPostulacion> catalogo = estados.findAllByOrderByOrden();
        EstadoPostulacion actual = catalogo.stream()
                .filter(e -> e.getCodigo().equals(codigoActual))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No existe el estado " + codigoActual));
        return calcularSiguiente(recorrido, catalogo, actual);
    }

    // Toda transición pasa por aquí: valida, escribe el registro inmutable, actualiza la
    // postulación, audita, y avisa al candidato si el estado nuevo lo amerita.
    @Transactional
    /**
     * Mover una postulación avisando al candidato, que es lo que toca casi siempre.
     *
     * <p>Es la firma de toda la vida y la que usan los veintitantos sitios que mueven una
     * postulación. Delega en la de abajo con {@code avisar = true}: el aviso es el
     * comportamiento por defecto y callarse tiene que ser una decisión explícita de quien
     * llama, nunca un descuido de quien añadió un parámetro.
     */
    public void transicionar(Postulacion postulacion, String estadoNuevoCodigo,
                             ContextoUsuario quien, String motivo,
                             boolean esSistema, boolean esPorLote, String motivoCierre) {
        transicionar(postulacion, estadoNuevoCodigo, quien, motivo, esSistema, esPorLote,
                motivoCierre, true);
    }

    /**
     * Mover una postulación, con la opción de NO avisar al candidato.
     *
     * <p><b>{@code avisar = false} silencia los avisos al candidato.</b> Todo lo demás ocurre igual:
     * el estado cambia, la transición se guarda y la auditoría se escribe. Es para los casos en
     * que el equipo ya habló con esa persona por otro lado y una carta automática de rechazo
     * llegaría después de la conversación, diciendo lo mismo peor.
     *
     * <p>⚠️ <b>Que no se avisara tiene que poder leerse después.</b> Sin dejar rastro, quien
     * abra esa postulación dentro de seis meses ve «no continúa» con su motivo y da por hecho
     * que al candidato se le dijo — y si llama preguntando, nadie en el equipo sabrá que nunca
     * se le avisó. Por eso queda en dos sitios: marcado en el motivo que se guarda —que es lo
     * que pinta el historial de la ficha— y en el registro de auditoría.
     */
    public void transicionar(Postulacion postulacion, String estadoNuevoCodigo,
                             ContextoUsuario quien, String motivo,
                             boolean esSistema, boolean esPorLote, String motivoCierre,
                             boolean avisar) {
        transicionar(postulacion, estadoNuevoCodigo, quien, motivo, esSistema, esPorLote,
                motivoCierre, avisar ? AvisoDeLaTransicion.CORREO : AvisoDeLaTransicion.NINGUNO);
    }

    /**
     * La firma completa: la misma transición diciendo <b>cómo</b> se entera el candidato.
     *
     * <p>Ver {@link AvisoDeLaTransicion}. Lo único que cambia entre los tres casos es el
     * correo y lo que queda escrito sobre él; el estado, la transición guardada y la
     * auditoría ocurren igual en los tres.
     */
    public void transicionar(Postulacion postulacion, String estadoNuevoCodigo,
                             ContextoUsuario quien, String motivo,
                             boolean esSistema, boolean esPorLote, String motivoCierre,
                             AvisoDeLaTransicion avisoSolicitado) {
        // El resultado de contratación se anuncia en el portal y se registra con ese canal.
        // Una transición silenciosa debe seguir siéndolo.
        boolean contratacion = "CONTRATADO".equals(estadoNuevoCodigo);
        AvisoDeLaTransicion aviso = contratacion && avisoSolicitado == AvisoDeLaTransicion.CORREO
                ? AvisoDeLaTransicion.POR_LA_CAMPANA : avisoSolicitado;
        EstadoPostulacion nuevo = estados.findById(estadoNuevoCodigo)
                .orElseThrow(() -> new IllegalArgumentException("No existe el estado " + estadoNuevoCodigo));

        // De un estado final no se sale. Hasta ahora esto lo comprobaba cada quien llamara
        // —y quien se olvidaba, resucitaba a un contratado o a un retirado sin que nada
        // fallara—. Comprobar el origen aquí lo hace cierto una vez y para todos: la
        // postulación de alguien que ya se fue no vuelve a la bandeja de nadie.
        if (postulacion.getEstadoCodigo() != null) {
            boolean yaTermino = estados.findById(postulacion.getEstadoCodigo())
                    .map(EstadoPostulacion::isEsFinal).orElse(false);
            if (yaTermino) {
                throw new IllegalStateException(
                        "La postulación " + postulacion.getId() + " ya terminó en «"
                                + postulacion.getEstadoCodigo() + "»: de un estado final no "
                                + "se sale, y menos hacia «" + estadoNuevoCodigo + "»");
            }
        }

        if (!esSistema && (motivo == null || motivo.isBlank())) {
            // La base también lo impide (CHECK), pero el error debe ser legible
            throw new IllegalArgumentException("Toda transición manual exige un motivo escrito");
        }

        String estadoAnterior = postulacion.getEstadoCodigo();

        // La marca va en el motivo porque es lo único de la transición que el historial de la
        // ficha pinta: `transicion_estado` no tiene columna para esto y una columna nueva es
        // una migración. Separada con « · » y al final, para que se lea como lo que es —un
        // hecho añadido— y no como parte de lo que escribió la persona.
        //
        // ⚠️ Solo la lleva NINGUNO. Callar el correo porque la noticia sale por la campana
        // (V60) no es «no avisar»: poner ahí la coletilla dejaría escrito en el historial de
        // la ficha que a esa persona no se le dijo nada, cuando sí se le dijo y por un canal
        // que además se queda quieto hasta que entra a verlo.
        String motivoGuardado = aviso != AvisoDeLaTransicion.NINGUNO
                || motivo == null || motivo.isBlank()
                ? motivo
                : motivo + " · sin avisar al candidato";

        TransicionEstado transicion = TransicionEstado.builder()
                .postulacionId(postulacion.getId())
                .estadoAnteriorCodigo(estadoAnterior)
                .estadoNuevoCodigo(estadoNuevoCodigo)
                .usuarioId(quien == null ? null : quien.usuarioId())
                .rolId(quien == null || quien.rolIds().isEmpty() ? null : quien.rolIds().get(0))
                .esSistema(esSistema)
                .esPorLote(esPorLote)
                .motivo(motivoGuardado)
                // Cómo se enteró (V70). Es lo que mira el recordatorio para no contarle a nadie
                // lo que el equipo decidió no contarle, y lo que separa los turnos abiertos
                // después del despliegue de los de antes (esos lo tienen vacío).
                .avisoAlCandidato(aviso.name())
                .ocurridaEn(Instant.now())
                .creadoEn(Instant.now())
                .build();
        // Es una fila nueva (sin id), así que `save` la persiste tal cual y JPA le rellena el id
        // a esta misma instancia: de aquí sale el id con el que el aviso por WhatsApp se liga
        // a su transición.
        transiciones.save(transicion);

        postulacion.setEstadoCodigo(estadoNuevoCodigo);
        postulacion.setMovidoEn(Instant.now());
        if (nuevo.isEsFinal()) {
            postulacion.setMotivoCierre(motivoCierre);
        }
        postulaciones.save(postulacion);

        auditoria.registrar(postulacion.getOrganizacionId(), quien,
                "transicion_estado", "postulacion", postulacion.getId(),
                Map.of("estado", estadoAnterior == null ? "" : estadoAnterior),
                // El valor nuevo se serializa entero a JSON, así que el «no se avisó» cabe sin
                // tocar el esquema. Solo se escribe cuando es cierto: un `avisado: true` en las
                // decenas de miles de transiciones normales sería ruido en cada fila.
                //
                // Los dos silencios se anotan distinto: NO_ENVIADO es «nadie se lo contó» y
                // POR_LA_CAMPANA es «se lo contamos por dentro del portal, no por correo».
                switch (aviso) {
                    case CORREO -> Map.of("estado", estadoNuevoCodigo);
                    case NINGUNO -> Map.of("estado", estadoNuevoCodigo,
                            "avisoAlCandidato", "NO_ENVIADO");
                    case POR_LA_CAMPANA -> Map.of("estado", estadoNuevoCodigo,
                            "avisoAlCandidato", "POR_LA_CAMPANA");
                },
                motivoGuardado);

        if (aviso == AvisoDeLaTransicion.CORREO) {
            avisarAlCandidato(postulacion, nuevo, motivoCierre, transicion.getId());
        } else if (contratacion && aviso == AvisoDeLaTransicion.POR_LA_CAMPANA && campana != null) {
            vacantes.findByIdAndOrganizacionIdAndEliminadaEnIsNull(
                            postulacion.getVacanteId(), postulacion.getOrganizacionId())
                    .ifPresent(vacante -> campana.publicar(postulacion,
                            AvisoPortal.CONTRATACION_CONFIRMADA, nuevo, vacante.getTitulo(), null));
        }

        // Un proceso que termina cierra su vínculo de WhatsApp (V73), avisando o sin avisar: los
        // avisos «te toca» no llevan cierres, y desde ahí el bot contesta «no tienes procesos
        // activos». Desde la V76, si el vínculo estaba activo, deja aquí mismo —en esta
        // transacción— su resultado consultable y su evento final. Si el equipo decidió no
        // contárselo (NINGUNO), el evento sale sin autorización de aviso.
        if (nuevo.isEsFinal() && whatsapp != null) {
            whatsapp.alTerminar(postulacion, transicion.getOcurridaEn(),
                    aviso != AvisoDeLaTransicion.NINGUNO);
        }
    }

    // ============ La única salida de un estado final ============

    /** El único cierre que se puede deshacer: el del requisito indispensable no marcado. */
    public static final String CIERRE_QUE_SE_REABRE = "REQUISITO_OBJETIVO";

    /**
     * Si esta postulación está cerrada por un requisito y, por tanto, se puede reabrir. Mira la
     * entidad tal como está; la comprobación definitiva, con la fila bloqueada, la hace
     * {@link #reabrirPorRequisito}.
     */
    public static boolean cerradaPorRequisito(Postulacion postulacion) {
        return postulacion != null
                && "NO_CONTINUA".equals(postulacion.getEstadoCodigo())
                && CIERRE_QUE_SE_REABRE.equals(postulacion.getMotivoCierre());
    }

    /**
     * Devuelve a POSTULADA una postulación que se cerró al postular por un requisito
     * indispensable no marcado. Es <b>la única excepción</b> a «de un estado final no se sale», y
     * por eso no es una opción de {@link #transicionar}, que sigue negándose para todo lo demás.
     *
     * <p>Por qué esta y ninguna otra: ese cierre lo decide el sistema solo, con lo que la persona
     * marcó en un formulario, y quien cumple y se equivoca de casilla quedaba fuera sin remedio
     * —no podía volver a postular, porque solo hay una postulación por persona y vacante—. Los
     * demás cierres los decide alguien con la información delante (el equipo, la decisión, el
     * propio candidato al retirarse) y deshacerlos sería otra cosa.
     *
     * <p>Lo que hace: comprueba con la fila bloqueada, escribe la transición NO_CONTINUA →
     * POSTULADA con quien reabrió y su motivo, borra el motivo de cierre y deja auditoría. No
     * avisa ni entra a ninguna etapa: lo que sigue es {@link TrasLosRequisitos}, exactamente
     * como si hubiera marcado bien al postular, y después {@link #avisarQueSigue}.
     *
     * @throws IllegalArgumentException sin motivo escrito
     * @throws IllegalStateException    si no está cerrada por un requisito (también si otra
     *                                  petición la acaba de reabrir)
     */
    @Transactional
    public void reabrirPorRequisito(Postulacion postulacion, ContextoUsuario quien, String motivo) {
        if (quien == null) {
            // Reabrir es siempre una decisión de alguien: no hay barrido que deba hacerlo solo.
            throw new IllegalArgumentException("Reabrir una postulación lo hace una persona");
        }
        if (motivo == null || motivo.isBlank()) {
            throw new IllegalArgumentException("Reabrir una postulación exige un motivo escrito");
        }
        exigirCerradaPorRequisito(postulacion);
        // Lo de la memoria puede ser viejo: con la fila bloqueada se vuelve a mirar en la base.
        // Si otra petición la reabrió mientras tanto, aquí ya no dice NO_CONTINUA y esta se
        // planta sin escribir nada — ni una segunda transición ni una segunda evaluación.
        String estadoEnLaBase = postulaciones.estadoBloqueandoLaFila(postulacion.getId());
        String cierreEnLaBase = postulaciones.motivoCierreDeLaBase(postulacion.getId());
        if (!"NO_CONTINUA".equals(estadoEnLaBase) || !CIERRE_QUE_SE_REABRE.equals(cierreEnLaBase)) {
            throw new IllegalStateException("Esta postulación ya no está cerrada por un "
                    + "requisito: alguien la acaba de mover. Vuelve a abrir su ficha");
        }

        String motivoGuardado = "Reabierta: " + motivo.trim();
        transiciones.save(TransicionEstado.builder()
                .postulacionId(postulacion.getId())
                .estadoAnteriorCodigo("NO_CONTINUA")
                .estadoNuevoCodigo("POSTULADA")
                .usuarioId(quien.usuarioId())
                .rolId(quien.rolIds().isEmpty() ? null : quien.rolIds().get(0))
                .esSistema(false)
                .esPorLote(false)
                .motivo(motivoGuardado)
                // Se le cuenta por correo justo después (avisarQueSigue o el aviso de su etapa).
                .avisoAlCandidato(AvisoDeLaTransicion.CORREO.name())
                .ocurridaEn(Instant.now())
                .creadoEn(Instant.now())
                .build());

        postulacion.setEstadoCodigo("POSTULADA");
        // Sin motivo de cierre: ya no está cerrada, y dejarlo haría que el panel y los informes
        // la siguieran contando entre las descartadas por requisito.
        postulacion.setMotivoCierre(null);
        postulacion.setMovidoEn(Instant.now());
        postulaciones.save(postulacion);

        auditoria.registrar(postulacion.getOrganizacionId(), quien,
                "reabrir_postulacion", "postulacion", postulacion.getId(),
                Map.of("estado", "NO_CONTINUA", "motivoCierre", CIERRE_QUE_SE_REABRE),
                Map.of("estado", "POSTULADA"),
                motivoGuardado);
    }

    /**
     * Que esté cerrada por un requisito, o un 409 que dice por qué esta no —y no un texto sobre
     * estados finales—. Público para que quien reabre lo pregunte antes de mirar la vacante: un
     * «esta no se reabre» es más útil que un «la vacante está cerrada» sobre una que nunca
     * se habría podido reabrir.
     */
    public static void exigirCerradaPorRequisito(Postulacion postulacion) {
        if (cerradaPorRequisito(postulacion)) {
            return;
        }
        if (postulacion == null || !"NO_CONTINUA".equals(postulacion.getEstadoCodigo())) {
            throw new IllegalStateException("Solo se reabre una postulación que no continúa por "
                    + "un requisito indispensable, y esta está en «"
                    + (postulacion == null ? "" : postulacion.getEstadoCodigo()) + "»");
        }
        throw new IllegalStateException("Solo se reabre una postulación que no continúa por un "
                + "requisito indispensable no marcado, y esta se cerró por otro motivo ("
                + postulacion.getMotivoCierre() + ")");
    }

    /**
     * El correo «tu postulación sigue» tras una reapertura, si el paso al que entró no lo manda
     * ya.
     *
     * <p>Si le toca a él (el Perfil Integral con evaluación), el aviso de esa etapa ya salió al
     * entrar —correo, campana y WhatsApp, como a cualquiera que postula— y aquí no se repite. Si
     * espera al equipo (la vacante sin evaluación), nada le habría contado que sigue en carrera
     * tras el «no continúa» que recibió, así que sale el correo de siempre,
     * {@code POSTULACION_AVANZA}, con el texto que la vacante haya elegido.
     *
     * <p>Solo el correo: la campana y el WhatsApp de ese aviso dicen «te toca», y aquí no le toca
     * nada. Sin plantilla nueva a propósito: una plantilla nueva es una migración.
     */
    public void avisarQueSigue(Postulacion postulacion) {
        EstadoPostulacion actual = estados.findById(postulacion.getEstadoCodigo()).orElse(null);
        if (actual == null || "CANDIDATO".equals(actual.getEsperaA())) {
            return;
        }
        Destinatario destinatario = destinatarioDe(postulacion);
        if (destinatario == null) {
            return;
        }
        enviarCorreo(postulacion, actual, "POSTULACION_AVANZA", destinatario, Map.of());
    }

    /**
     * El texto que usa esta vacante para este aviso, o el de siempre.
     *
     * <p>No comprueba que la plantilla elegida exista: eso se valida al configurarla, y si
     * aun así faltara, {@code ServicioCorreo} lo anota y la postulación sigue — que es lo
     * mismo que ya hace cuando falta cualquier plantilla. Un aviso perdido es malo; frenar
     * una transición por un texto es peor.
     */
    private String plantillaDeLaVacante(Long vacanteId, String porDefecto) {
        if (vacanteId == null) {
            return porDefecto;
        }
        return plantillasPorVacante.findByVacanteIdAndAvisoCodigo(vacanteId, porDefecto)
                .map(PlantillaCorreoVacante::getPlantillaCodigo)
                .orElse(porDefecto);
    }

    private void avisarAlCandidato(Postulacion postulacion, EstadoPostulacion nuevo, String motivoCierre,
                                   Long transicionId) {
        String plantilla;
        if ("NO_CONTINUA".equals(nuevo.getCodigo())) {
            plantilla = "POSTULACION_NO_CONTINUA";
        } else if ("CERRADA".equals(nuevo.getCodigo())) {
            plantilla = "RETIRO_CANDIDATO".equals(motivoCierre) ? "RETIRO_CONFIRMADO" : "POSTULACION_CERRADA";
        } else if ("PRUEBA_TURNO_CANDIDATO".equals(nuevo.getCodigo())) {
            // La prueba del puesto tiene aviso propio: es el unico momento del recorrido en
            // que el candidato necesita algo mas que entrar —el enunciado en PDF y a donde
            // mandar lo que haga—, y meterlo en el aviso generico lo dejaria fuera de sitio
            // en las otras cinco etapas.
            plantilla = "PRUEBA_DISPONIBLE";
        } else if ("CANDIDATO".equals(nuevo.getEsperaA())) {
            // Le toca a él: hay que avisarle. Los estados internos no generan correo.
            plantilla = "POSTULACION_AVANZA";
        } else {
            return;
        }

        Destinatario destinatario = destinatarioDe(postulacion);
        if (destinatario == null) return;
        Vacante laVacante = destinatario.laVacante();

        // Se mira el aviso que TOCABA, no el texto elegido: lo que decide qué variables hay
        // que rellenar es el momento del recorrido, no cómo se llame la plantilla.
        Map<String, String> variables = enviarCorreo(postulacion, nuevo, plantilla, destinatario,
                "PRUEBA_DISPONIBLE".equals(plantilla) ? loDeLaPrueba(postulacion, laVacante) : Map.of());

        // La campana recibe lo mismo que el correo, ni más ni menos: el aviso que TOCABA, con
        // su texto corto. Se publica al confirmarse la transición, nunca antes.
        if (campana != null) {
            campana.publicar(postulacion, plantilla, nuevo, destinatario.vacante(),
                    variables.get("plazo"));
        }

        // Y por WhatsApp, si es un «te toca» y ya escribió al bot (V73). Independiente de los dos
        // de arriba: se encola después del commit, en su transacción, y nunca lanza.
        if (whatsapp != null) {
            whatsapp.alAvisar(postulacion, plantilla, nuevo,
                    new com.renaser.ai.ai_engine.whatsapp.service.AvisosPorWhatsapp.DeLaTransicion(
                            transicionId, destinatario.nombre(), destinatario.vacante(),
                            laVacante == null ? null : laVacante.getInstrumentoEtapaTecnica()));
        }
    }

    /** A quién va un aviso y de qué vacante: se resuelve una vez y lo usan correo, campana y WhatsApp. */
    private record Destinatario(Usuario usuario, String nombre, Vacante laVacante, String vacante) {
    }

    /** El destinatario del aviso, o {@code null} si la postulación no tiene usuario. */
    private Destinatario destinatarioDe(Postulacion postulacion) {
        Usuario usuario = usuarios.findById(postulacion.getUsuarioId()).orElse(null);
        if (usuario == null) return null;
        String nombre = personas.findById(usuario.getPersonaId())
                .map(Persona::getNombre).orElse("");
        // Una sola vez: el título va en el correo y en la campana, y la prueba lee de ella su
        // instrumento y su fecha.
        Vacante laVacante = vacantes.findById(postulacion.getVacanteId()).orElse(null);
        String vacante = laVacante == null || laVacante.getTitulo() == null ? "" : laVacante.getTitulo();
        return new Destinatario(usuario, nombre == null ? "" : nombre, laVacante, vacante);
    }

    /**
     * El correo de un aviso, con el texto que la vacante haya elegido para él.
     *
     * <p>Lo comparten el aviso de cada transición y el de la reapertura
     * ({@link #avisarQueSigue}), para que los dos rellenen las mismas variables, usen el mismo
     * texto elegido por la vacante y lleguen a la misma dirección.
     *
     * @param plantilla el aviso que TOCA (no el texto elegido): de él dependen las variables
     * @param extra     las variables propias de ese aviso, además de las de siempre
     * @return las variables con que salió
     */
    private Map<String, String> enviarCorreo(Postulacion postulacion, EstadoPostulacion nuevo,
                                             String plantilla, Destinatario destinatario,
                                             Map<String, String> extra) {
        // Y si ESTA vacante eligió otro texto para este aviso, sale el suyo. Sin fila, el de
        // siempre: una plantilla es una por organización, y hasta que existió esto cambiar el
        // texto de una convocatoria se lo cambiaba a todas (V31).
        //
        // Se guardan las DOS: `plantilla` sigue siendo el aviso que toca —de él dependen las
        // variables que hay que rellenar— y `plantillaAUsar` es el texto que sale. Mezclarlas
        // costó un correo con «{{plazo}}» y «{{whatsapp}}» a la vista: al sustituir el código
        // antes de mirarlo, la prueba dejaba de reconocerse como tal.
        String plantillaAUsar = plantillaDeLaVacante(postulacion.getVacanteId(), plantilla);

        // La direccion de la cuenta no siempre se puede entregar: a los candidatos que
        // entraron como una carpeta de curriculums se les invento una. Ver DireccionDelCandidato.
        String destino = direcciones.de(destinatario.usuario(), postulacion.getId());

        // Y el aviso lleva por donde entrar, no solo la noticia: la dirección de su proceso,
        // que pide su correo y su contraseña.
        //
        // Hasta el 15/10/2026 aquí se creaba un enlace que abría la cuenta sin contraseña
        // (V26), para los candidatos de la carga de currículums que no sabían la suya. Desde
        // la V61 pueden recuperarla, y el usuario quitó esos enlaces de los correos el
        // 03/10/2026; pero se seguían creando —uno vivo por correo, 30 días— y los
        // recordatorios de la V70 los volvieron a pegar. El enlace sin contraseña ya solo lo
        // genera el equipo desde el panel.
        String enlace = Objects.requireNonNullElse(enlaces.enlaceAlProceso(postulacion.getUuid()), "");

        Map<String, String> variables = new java.util.HashMap<>(Map.of(
                "nombre", destinatario.nombre(),
                "vacante", destinatario.vacante(),
                "estado", nuevo.getNombre(),
                "enlace", enlace,
                "codigo", String.valueOf(postulacion.getUuid())));
        variables.putAll(extra);

        // ⚠️ El correo y la campana son independientes (V70): si uno falla, el otro sale igual
        // y la transición se queda hecha. Por eso el correo va en su try y la campana después,
        // fuera de él.
        try {
            correo.enviar(postulacion.getOrganizacionId(), destinatario.usuario().getId(), destino,
                    plantillaAUsar, variables);
        } catch (RuntimeException e) {
            log.error("No se pudo mandar el correo «{}» de la postulación {}: {}. La campana "
                    + "sale igual y la transición se queda hecha", plantillaAUsar,
                    postulacion.getId(), e.getMessage());
        }
        return variables;
    }

    /**
     * Lo que el aviso de la prueba necesita y los demas no: el plazo y a donde mandar lo que se
     * haga.
     *
     * <p>⚠️ <b>{@code {{enlacePrueba}}} va siempre vacía desde el 10/10/2026.</b> Llevaba el
     * enlace del enunciado ({@code url_consigna}, firmado para durar toda la convocatoria), y eso
     * es el caso entero antes de empezar: el candidato lo podía leer y trabajar sin que corriera
     * el reloj. La decisión es que el caso se lee dentro del reloj y que no haya otra vía, así
     * que el correo ya no lo reparte, ni en la plantilla ni en la prueba del editor; llega al
     * pulsar «Empezar» en el portal. La variable se sigue rellenando —vacía— para que un texto
     * viejo que aún la nombre no salga con «{{enlacePrueba}}» a la vista. Los textos activos ya
     * no la usaban (v3 de PRUEBA_DISPONIBLE, V70).
     */
    private Map<String, String> loDeLaPrueba(Postulacion postulacion, Vacante vacante) {
        String plazo = "";

        // La prueba escrita en el editor (V67): su tiempo está en su versión.
        //
        // Y {{plazo}} dice el tiempo Y la fecha límite que rige para esta persona (V70): «90
        // minutos desde que la empieces, hasta el vie 10/10 a las 23:59». Hasta la V70 solo
        // decía los minutos o los días, nunca la fecha —que desde el editor nuevo es la que
        // cierra la prueba— y en una «Sin cronómetro» salía vacío.
        if (vacante != null && "PRUEBA_PROPIA".equals(vacante.getInstrumentoEtapaTecnica())
                && versionesBanco != null) {
            var propia = versionesBanco.pruebaPropiaDe(vacante.getId(), "PUBLICADA").orElse(null);
            plazo = PlazoDeLaPrueba.dicho(
                    propia == null ? null : propia.getModalidad(),
                    propia == null ? null : propia.getDuracionMinutos(),
                    propia == null ? null : propia.getPlazoDias(),
                    fechaQueRige(postulacion, vacante));
            return Map.of("enlacePrueba", SIN_ENUNCIADO_EN_EL_CORREO, "plazo", plazo,
                    "whatsapp", parametros.texto(postulacion.getOrganizacionId(), "whatsapp_evidencia", ""));
        }

        var version = Optional.ofNullable(vacante)
                .map(Vacante::getVersionPlantillaPruebaId)
                .flatMap(versionesDePrueba::findById);
        if (version.isPresent()) {
            var v = version.get();
            // Las dos modalidades cuentan el tiempo distinto: una da dias para entregar y la
            // otra minutos de reloj. Se dice en las palabras de la que sea.
            plazo = v.getPlazoDias() != null ? v.getPlazoDias() + " dias"
                  : v.getDuracionMinutos() != null ? v.getDuracionMinutos() + " minutos"
                  : "";
        }

        // La plantilla y el cuestionario técnico lo rellenan como siempre. Lo único que cambia
        // (V70) es que el hueco nunca sale vacío: sin minutos ni días, la fecha que rija, y si
        // tampoco hay, «sin fecha límite». Un «Tienes .» en un correo es peor que cualquiera.
        if (plazo.isBlank()) {
            plazo = PlazoDeLaPrueba.dicho(null, null, null, fechaQueRige(postulacion, vacante));
        }

        return Map.of(
                "enlacePrueba", SIN_ENUNCIADO_EN_EL_CORREO,
                "plazo", plazo,
                // Un telefono cambia cuando cambia quien atiende, asi que es parametro y no
                // texto de la plantilla: se edita desde el panel, sin desplegar.
                "whatsapp", parametros.texto(postulacion.getOrganizacionId(),
                        "whatsapp_evidencia", ""));
    }

    /**
     * La fecha límite que rige para esta persona: la de su intento (que ya lleva su plazo propio
     * o la de la vacante) y, si no hay, la de la vacante. Ver {@link FechaLimiteDeLaPersona}.
     */
    private Instant fechaQueRige(Postulacion postulacion, Vacante vacante) {
        if (fechasLimite != null) {
            return fechasLimite.deSuPrueba(postulacion, vacante);
        }
        return vacante == null ? null : vacante.getPruebaCierraEn();
    }
}
