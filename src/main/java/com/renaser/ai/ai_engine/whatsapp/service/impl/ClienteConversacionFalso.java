package com.renaser.ai.ai_engine.whatsapp.service.impl;

import com.renaser.ai.ai_engine.whatsapp.service.ClienteConversacion;

import lombok.extern.slf4j.Slf4j;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Pattern;

/**
 * Un bot de mentira, en memoria (modo {@code falso}): para desarrollo, las pruebas de
 * integración y los E2E.
 *
 * <p>Contesta como el de verdad según el contrato: valida lo que recibe ({@code 400 validacion},
 * definitivo, si a una espera le falta el consentimiento o una revocación trae un motivo que no
 * existe) y reconoce los avisos por su {@code avisoId} (repetido con otro contenido,
 * {@code 409 aviso_distinto}). Así una prueba que pasa contra él pasa contra el contrato.
 *
 * <p>Apunta cada llamada que acepta —esperas con su consentimiento, avisos, revocaciones y, desde
 * la V97, los recordatorios a los invitados de Drive— con
 * el mismo cuerpo que llevaría al bot de verdad, y las enseña por
 * {@code GET /api/v1/integraciones/whatsapp/falso/registro} (firmada como las demás). No manda
 * nada a nadie: es lo que permite comprobar en un E2E que llegó un solo aviso, o que cambiar el
 * celular revocó el número anterior.
 *
 * <p>{@link #fallar(boolean)} lo pone a contestar como un bot caído, para probar los reintentos, y
 * {@link #responderComoVersion(int)} como un bot que todavía no tiene los eventos v2 (V76).
 */
@Slf4j
public class ClienteConversacionFalso implements ClienteConversacion {

    public static final String ESPERA = "ESPERA";
    public static final String AVISO = "AVISO";
    public static final String REVOCACION = "REVOCACION";
    /** Un evento v2 de {@code /v1/ex/resultados} (V76). */
    public static final String EVENTO = "EVENTO";
    /** Una vinculación sin mensaje de {@code /v1/ex/vinculaciones} (V92). */
    public static final String VINCULACION = "VINCULACION";
    /** Un recordatorio a un invitado de Drive de {@code /v1/ex/recordatorios} (V97). */
    public static final String RECORDATORIO = "RECORDATORIO";

    /** Lo que se le pidió al bot, en el orden en que llegó. */
    public record Llamada(String tipo, Instant recibidaEn, Map<String, Object> cuerpo) {}

    /** Tope de memoria: un servidor de desarrollo encendido días no crece sin fin. */
    private static final int MAXIMO = 2000;
    /** Como mucho una {@code avisos_activados} por número en este tiempo (spec 045 del CRM). */
    private static final java.time.Duration VENTANA_DE_LA_CONFIRMACION = java.time.Duration.ofHours(24);

    private static final Pattern E164 = Pattern.compile("^\\+[1-9]\\d{7,14}$");
    private static final int LARGO_DE_LA_REFERENCIA = 64;
    private static final int LARGO_DEL_NOMBRE = 60;
    private static final int LARGO_DE_LA_VACANTE = 60;
    private static final int LARGO_DEL_TEXTO = 1000;
    private static final int LARGO_DE_LA_PLATAFORMA = 60;

    private final List<Llamada> registro = new CopyOnWriteArrayList<>();
    /** El contenido de cada aviso aceptado, por su avisoId: la idempotencia del bot. */
    private final Map<String, Map<String, Object>> avisosAceptados = new ConcurrentHashMap<>();
    /** Lo mismo para los eventos v2, por su eventoId. */
    private final Map<String, Map<String, Object>> eventosAceptados = new ConcurrentHashMap<>();
    /** Y para los recordatorios a invitados (V97), por su recordatorioId. */
    private final Map<String, Map<String, Object>> recordatoriosAceptados = new ConcurrentHashMap<>();
    private volatile boolean caido;
    /**
     * Los números a los que {@code /vinculaciones} responde {@code 404 SIN_CONVERSACION}, como el
     * bot de antes de su spec 045 con un número que nunca le escribió. Por defecto ninguno: el bot
     * de hoy escribe primero a un número nuevo, y EX lo llama con cualquiera (09/12/2026). Es el
     * mando para probar que ese 404 es un fallo de activación más.
     */
    private final java.util.Set<String> sinConversacion = ConcurrentHashMap.newKeySet();
    /**
     * Los números dados de baja en este bot (V92): {@code NUEVA_POSTULACION} responde {@code 409
     * SUPRIMIDO}, y {@code ACTIVACION} levanta la baja, como el de verdad.
     */
    private final java.util.Set<String> suprimidos = ConcurrentHashMap.newKeySet();
    /**
     * Cuándo encoló este bot la última {@code avisos_activados} a cada número (spec 045 del CRM):
     * como mucho una cada 24 h, y con {@code NUEVA_POSTULACION} solo al número que nunca la tuvo.
     */
    private final Map<String, Instant> confirmadoEn = new ConcurrentHashMap<>();
    /**
     * Con qué versión del contrato contesta, como {@code CONVERSATION_EX_VERSION} en el bot: con
     * 1, {@code /v1/ex/resultados} responde {@code 404 ruta_no_disponible}.
     */
    private volatile int version = 2;

    @Override
    public void anunciar(Espera espera) {
        caidoSiToca();
        comun(espera.telefono(), espera.postulacionRef());
        exigir(espera.caducaEn() != null, "caducaEn");
        ConsentimientoDeLaEspera consentimiento = espera.consentimiento();
        exigir(consentimiento != null, "consentimiento");
        exigir("WHATSAPP".equals(consentimiento.tipo()), "consentimiento.tipo");
        exigir(lleno(consentimiento.version()), "consentimiento.version");
        exigir(lleno(consentimiento.texto()), "consentimiento.texto");
        exigir(consentimiento.aceptadoEn() != null, "consentimiento.aceptadoEn");
        apuntar(ESPERA, espera.comoCuerpo());
    }

    @Override
    public void avisar(Aviso aviso) {
        caidoSiToca();
        comun(aviso.telefono(), aviso.postulacionRef());
        exigir(aviso.avisoId() != null, "avisoId");
        exigir(TIPOS_DE_AVISO.contains(aviso.tipo()), "tipo");
        exigir(cabe(aviso.nombre(), LARGO_DEL_NOMBRE), "nombre");
        exigir(cabe(aviso.vacante(), LARGO_DE_LA_VACANTE), "vacante");
        exigir(lleno(aviso.texto()) && aviso.texto().length() <= LARGO_DEL_TEXTO, "texto");
        Map<String, Object> cuerpo = aviso.comoCuerpo();
        if (avisosAceptados.size() >= MAXIMO) {
            avisosAceptados.clear();
        }
        Map<String, Object> anterior = avisosAceptados.putIfAbsent(aviso.avisoId().toString(), cuerpo);
        if (anterior != null && !anterior.equals(cuerpo)) {
            throw new FalloDelBot("El bot falso respondió 409 aviso_distinto: el aviso "
                    + aviso.avisoId() + " ya llegó con otro contenido", false, "aviso_distinto");
        }
        apuntar(AVISO, cuerpo);
    }

    @Override
    public void revocar(Revocacion revocacion) {
        caidoSiToca();
        comun(revocacion.telefono(), revocacion.postulacionRef());
        exigir(MOTIVOS_DE_REVOCACION.contains(revocacion.motivo()), "motivo");
        apuntar(REVOCACION, revocacion.comoCuerpo());
    }

    /**
     * {@code /v1/ex/resultados} como el bot (C-4): el mismo orden de comprobación que
     * {@code /v1/ex/avisos} —primero la versión, después el cuerpo, después la idempotencia— y los
     * mismos límites que la consulta.
     */
    @Override
    public void publicarEvento(Evento evento) {
        caidoSiToca();
        if (version < 2) {
            throw new FalloDelBot("El bot falso respondió 404 ruta_no_disponible: está en la versión "
                    + version + " del contrato", false, "ruta_no_disponible");
        }
        comun(evento.telefono(), evento.postulacionRef());
        exigir(evento.eventoId() != null && evento.eventoId().version() == 7, "eventoId");
        exigir(TIPOS_DE_EVENTO.contains(evento.tipo()), "tipo");
        exigir(cabe(evento.nombre(), LARGO_DEL_NOMBRE), "nombre");
        exigir(cabe(evento.vacante(), LARGO_DE_LA_VACANTE), "vacante");
        exigir(evento.ocurridoEn() != null, "ocurridoEn");
        exigir(evento.avisoCaducaEn() != null && !evento.avisoCaducaEn()
                .isAfter(evento.ocurridoEn().plus(java.time.Duration.ofHours(24))), "aviso.caducaEn");
        if ("RESULTADO".equals(evento.tipo())) {
            ResultadoDelEvento resultado = evento.resultado();
            exigir(resultado != null && TIPOS_DE_RESULTADO.contains(resultado.tipo())
                    && resultado.fecha() != null && resultado.revision() > 0
                    && resultado.consultableHasta() != null
                    && (resultado.explicacion() == null || resultado.explicacion().length() <= 300),
                    "resultado");
            exigir(evento.convocatoria() == null, "convocatoria");
            exigir(evento.cierraVinculo(), "cierraVinculo");
        } else {
            ConvocatoriaDelEvento convocatoria = evento.convocatoria();
            exigir(convocatoria != null && convocatoria.cerradaEn() != null
                    && convocatoria.revision() > 0, "convocatoria");
            exigir(evento.resultado() == null, "resultado");
            exigir(!evento.cierraVinculo(), "cierraVinculo");
        }
        Map<String, Object> cuerpo = evento.comoCuerpo();
        if (eventosAceptados.size() >= MAXIMO) {
            eventosAceptados.clear();
        }
        Map<String, Object> anterior = eventosAceptados.putIfAbsent(evento.eventoId().toString(), cuerpo);
        if (anterior != null && !anterior.equals(cuerpo)) {
            throw new FalloDelBot("El bot falso respondió 409 evento_distinto: el evento "
                    + evento.eventoId() + " ya llegó con otro contenido", false, "evento_distinto");
        }
        apuntar(EVENTO, cuerpo);
    }

    /**
     * {@code /v1/ex/vinculaciones} como el bot (specs 034 y 045 del CRM): primero el cuerpo —con
     * los mismos límites que los avisos—, después si conoce el número. Vincula todas las que
     * recibe y las devuelve; repetida, lo mismo. Y dice si confirmó con {@code avisos_activados}:
     * con {@code ACTIVACION}, si no lo hizo en las últimas 24 h a ese número; con
     * {@code NUEVA_POSTULACION}, solo a un número que nunca tuvo su confirmación (para este bot,
     * uno con el que nunca habló).
     */
    @Override
    public VinculacionAceptada vincular(Vinculacion vinculacion) {
        caidoSiToca();
        exigir(vinculacion.telefono() != null && E164.matcher(vinculacion.telefono()).matches(), "telefono");
        exigir(cabe(vinculacion.nombre(), LARGO_DEL_NOMBRE), "nombre");
        exigir(MOTIVOS_DE_VINCULACION.contains(vinculacion.motivo()), "motivo");
        exigir(vinculacion.postulaciones() != null && !vinculacion.postulaciones().isEmpty(), "postulaciones");
        for (PostulacionAVincular una : vinculacion.postulaciones()) {
            exigir(una != null && lleno(una.postulacionRef())
                    && una.postulacionRef().length() <= LARGO_DE_LA_REFERENCIA, "postulacionRef");
            exigir(cabe(una.vacante(), LARGO_DE_LA_VACANTE), "vacante");
        }
        ConsentimientoDeLaVinculacion consentimiento = vinculacion.consentimiento();
        exigir(consentimiento != null, "consentimiento");
        exigir(lleno(consentimiento.texto()), "consentimiento.texto");
        exigir(lleno(consentimiento.version()), "consentimiento.version");
        exigir(consentimiento.aceptadoEn() != null, "consentimiento.aceptadoEn");
        if (sinConversacion.contains(vinculacion.telefono())) {
            throw new FalloDelBot("El bot falso respondió 404 SIN_CONVERSACION: "
                    + vinculacion.telefono() + " nunca le escribió", false, FalloDelBot.SIN_CONVERSACION);
        }
        if (suprimidos.contains(vinculacion.telefono())) {
            if (MOTIVO_NUEVA_POSTULACION.equals(vinculacion.motivo())) {
                throw new FalloDelBot("El bot falso respondió 409 SUPRIMIDO: " + vinculacion.telefono()
                        + " está dado de baja", false, FalloDelBot.SUPRIMIDO);
            }
            // ACTIVACION: la persona lo pidió desde el portal y el bot levanta la baja.
            suprimidos.remove(vinculacion.telefono());
        }
        boolean confirma = confirmar(vinculacion.telefono(), vinculacion.motivo());
        apuntar(VINCULACION, vinculacion.comoCuerpo());
        return new VinculacionAceptada(
                vinculacion.postulaciones().stream().map(PostulacionAVincular::postulacionRef).toList(), confirma);
    }

    /** El tope del bot: una {@code avisos_activados} cada 24 h por número; la apunta si toca. */
    private boolean confirmar(String telefono, String motivo) {
        if (confirmadoEn.size() >= MAXIMO) {
            confirmadoEn.clear();
        }
        Instant ahora = Instant.now();
        AtomicBoolean confirma = new AtomicBoolean();
        confirmadoEn.compute(telefono, (numero, ultima) -> {
            boolean toca = MOTIVO_ACTIVACION.equals(motivo)
                    ? ultima == null || !ultima.isAfter(ahora.minus(VENTANA_DE_LA_CONFIRMACION))
                    : ultima == null;
            confirma.set(toca);
            return toca ? ahora : ultima;
        });
        return confirma.get();
    }

    /**
     * {@code /v1/ex/recordatorios} como el CRM (V97): primero el cuerpo, después la idempotencia.
     * Repetido con el mismo contenido, otro 202; con otro contenido, {@code 409
     * RECORDATORIO_DISTINTO}.
     */
    @Override
    public void recordar(Recordatorio recordatorio) {
        caidoSiToca();
        exigir(recordatorio.recordatorioId() != null, "recordatorioId");
        exigir(recordatorio.telefono() != null && E164.matcher(recordatorio.telefono()).matches(), "telefono");
        exigir(lleno(recordatorio.nombre()) && cabe(recordatorio.nombre(), LARGO_DEL_NOMBRE), "nombre");
        exigir(lleno(recordatorio.vacante()) && cabe(recordatorio.vacante(), LARGO_DE_LA_VACANTE), "vacante");
        exigir(recordatorio.vacanteId() != null && recordatorio.vacanteId() > 0, "vacanteId");
        exigir(lleno(recordatorio.plataforma()) && cabe(recordatorio.plataforma(), LARGO_DE_LA_PLATAFORMA),
                "plataforma");
        Map<String, Object> cuerpo = recordatorio.comoCuerpo();
        if (recordatoriosAceptados.size() >= MAXIMO) {
            recordatoriosAceptados.clear();
        }
        Map<String, Object> anterior = recordatoriosAceptados.putIfAbsent(
                recordatorio.recordatorioId().toString(), cuerpo);
        if (anterior != null && !anterior.equals(cuerpo)) {
            throw new FalloDelBot("El bot falso respondió 409 RECORDATORIO_DISTINTO: el recordatorio "
                    + recordatorio.recordatorioId() + " ya llegó con otro contenido", false,
                    RECORDATORIO_DISTINTO);
        }
        // Como con los avisos, se apunta cada llamada aceptada, también la repetida: así una prueba
        // ve si EX llamó dos veces. El CRM de verdad no envía dos veces el mismo recordatorioId.
        apuntar(RECORDATORIO, cuerpo);
    }

    /** Los recordatorios recibidos (V97), los más viejos primero. */
    public List<Llamada> recordatorios() {
        return registro.stream().filter(l -> RECORDATORIO.equals(l.tipo())).toList();
    }

    @Override
    public boolean estaEncendido() {
        return true;
    }

    /**
     * Para las pruebas y el QA: que el bot no conozca este número (responde {@code 404
     * SIN_CONVERSACION} a sus vinculaciones) o que vuelva a conocerlo.
     */
    public void sinConversacion(String telefono, boolean nuncaEscribio) {
        if (nuncaEscribio) {
            sinConversacion.add(telefono);
        } else {
            sinConversacion.remove(telefono);
        }
    }

    /**
     * Para las pruebas y el QA: que el bot tenga ese número dado de baja (una vinculación
     * {@code NUEVA_POSTULACION} responde {@code 409 SUPRIMIDO}) o que no.
     */
    public void suprimido(String telefono, boolean dadoDeBaja) {
        if (dadoDeBaja) {
            suprimidos.add(telefono);
        } else {
            suprimidos.remove(telefono);
        }
    }

    /**
     * Para las pruebas y el QA: que la última {@code avisos_activados} a ese número sea de hace
     * más de 24 h, como si hubieran pasado. La próxima {@code ACTIVACION} vuelve a confirmar; una
     * {@code NUEVA_POSTULACION}, no, porque el número ya tuvo la suya.
     */
    public void confirmacionVieja(String telefono) {
        confirmadoEn.put(telefono, Instant.now().minus(VENTANA_DE_LA_CONFIRMACION).minusSeconds(1));
    }

    /** Si ahora mismo contesta como un bot caído. */
    public boolean estaCaido() {
        return caido;
    }

    /** Para las pruebas: contestar como un bot en la versión 1 (404 en los eventos) o en la 2. */
    public void responderComoVersion(int versionDelContrato) {
        this.version = versionDelContrato;
    }

    /** Las llamadas recibidas, las más viejas primero. */
    public List<Llamada> registro() {
        return new ArrayList<>(registro);
    }

    /** Las de un número: en un E2E cada prueba mira solo lo suyo. */
    public List<Llamada> registroDe(String telefono) {
        return registro.stream()
                .filter(l -> telefono.equals(l.cuerpo().get("telefono")))
                .toList();
    }

    /** Para las pruebas: que conteste como si estuviera caído (reintentable) o que vuelva. */
    public void fallar(boolean estaCaido) {
        this.caido = estaCaido;
    }

    public void olvidar() {
        registro.clear();
        avisosAceptados.clear();
        eventosAceptados.clear();
        recordatoriosAceptados.clear();
        sinConversacion.clear();
        suprimidos.clear();
        confirmadoEn.clear();
    }

    // ============ como el bot de verdad ============

    private void caidoSiToca() {
        if (caido) {
            throw new FalloDelBot("El bot falso está caído", true);
        }
    }

    private static void comun(String telefono, String postulacionRef) {
        exigir(telefono != null && E164.matcher(telefono).matches(), "telefono");
        exigir(lleno(postulacionRef) && postulacionRef.length() <= LARGO_DE_LA_REFERENCIA,
                "postulacionRef");
    }

    /** Lo que el bot contesta a un cuerpo que no cumple el contrato: 400 validacion, definitivo. */
    private static void exigir(boolean cumple, String campo) {
        if (!cumple) {
            throw new FalloDelBot("El bot falso respondió 400 validacion: " + campo
                    + " no cumple el contrato", false, "validacion");
        }
    }

    private static boolean lleno(String texto) {
        return texto != null && !texto.isBlank();
    }

    private static boolean cabe(String texto, int largo) {
        return texto != null && texto.length() <= largo;
    }

    private void apuntar(String tipo, Map<String, Object> cuerpo) {
        if (registro.size() >= MAXIMO) {
            registro.remove(0);
        }
        registro.add(new Llamada(tipo, Instant.now(), Collections.unmodifiableMap(new LinkedHashMap<>(cuerpo))));
        Object referencia = cuerpo.containsKey("postulacionRef") ? cuerpo.get("postulacionRef")
                : cuerpo.get("recordatorioId");
        log.info("Bot falso de WhatsApp: {} {}", tipo, referencia);
    }
}
