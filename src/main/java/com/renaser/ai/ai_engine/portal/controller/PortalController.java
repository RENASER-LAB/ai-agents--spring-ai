package com.renaser.ai.ai_engine.portal.controller;

import com.renaser.ai.ai_engine.portal.service.ServicioCuentaPortal;
import com.renaser.ai.ai_engine.portal.service.ServicioPostulacionPortal;
import com.renaser.ai.ai_engine.portal.service.ServicioTablonPortal;
import com.renaser.ai.ai_engine.postulacion.service.ServicioEnlaceAcceso;

import com.renaser.ai.ai_engine.portal.dto.DtosPortal.*;
import com.renaser.ai.ai_engine.seguridad.service.Permisos;
import com.renaser.ai.ai_engine.seguridad.service.ServicioRecuperacionClave;
import com.renaser.ai.ai_engine.seguridad.service.ServicioRecuperacionClave.Publico;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;
import java.util.UUID;

// La puerta del candidato. Lo público es mirar vacantes, leer los consentimientos,
// crear cuenta y entrar; todo lo demás exige su token.
@RestController
@RequestMapping("/api/v1/portal")
@RequiredArgsConstructor
@Tag(name = "Portal del candidato", description = "Lo que ve y hace quien postula")
public class PortalController {

    // Un servicio por tema, la misma puerta: el tablón público, la cuenta del candidato
    // y su postulación. Las rutas no saben del corte.
    private final ServicioCuentaPortal cuentas;
    private final ServicioTablonPortal tablon;
    private final ServicioPostulacionPortal postulaciones;
    private final ServicioEnlaceAcceso enlaces;
    private final ServicioRecuperacionClave recuperacion;
    private final Permisos permisos;
    // El botón de WhatsApp de cada proceso (V73).
    private final com.renaser.ai.ai_engine.whatsapp.service.ServicioWhatsappPortal whatsapp;
    // Los ajustes de avisos (V92; la tuerca de la campana): WhatsApp, correo y campana para toda la cuenta.
    private final com.renaser.ai.ai_engine.portal.service.ServicioNotificacionesPortal notificaciones;

    // ---------- público ----------

    @GetMapping("/vacantes")
    @Operation(summary = "Las vacantes publicadas")
    public List<VacantePublica> vacantes() {
        return tablon.vacantesPublicadas();
    }

    @GetMapping("/vacantes/{id}")
    @Operation(summary = "El detalle público de una vacante, con sus requisitos indispensables")
    public VacantePublica vacante(@PathVariable Long id) {
        return tablon.vacante(id);
    }

    @GetMapping("/consentimientos/textos")
    @Operation(summary = "Los tres textos vigentes de la plataforma: el de la cuenta, el de postular (con el nombre de la empresa dicho en palabras) y el opcional")
    public List<TextoConsentimientoPublico> textos() {
        return cuentas.textosDeConsentimiento();
    }

    // Público como el tablón (misma regla de ConfiguracionSeguridad: GET /vacantes/**):
    // el candidato tiene que poder leer qué va a aceptar ANTES de decidir postular.
    @GetMapping("/vacantes/{id}/consentimiento")
    @Operation(summary = "El texto de tratamiento de datos de la empresa de esta vacante, "
            + "el que se acepta al postular")
    public ConsentimientoDeVacante consentimientoDeVacante(@PathVariable Long id) {
        return tablon.consentimientoDeVacante(id);
    }

    @PostMapping("/cuentas")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Crear la cuenta: persona, acceso y consentimientos")
    public void crearCuenta(@Valid @RequestBody CrearCuenta datos, HttpServletRequest request) {
        cuentas.crearCuenta(datos, request.getRemoteAddr(), request.getHeader("User-Agent"));
    }

    @PostMapping("/auth/login")
    @Operation(summary = "Entrar con correo y contraseña; devuelve el token")
    public Sesion login(@Valid @RequestBody Login datos) {
        return cuentas.entrar(datos);
    }

    /**
     * La otra puerta: la de quien nunca eligió una contraseña.
     *
     * <p>Un candidato que llegó por una carga masiva de currículums tiene cuenta, pero con un
     * correo inventado y una clave que nadie le dijo. Este endpoint canjea el token que le
     * llegó por correo y le abre la misma sesión que el login normal.
     *
     * <p>Es público a la fuerza: el token <b>es</b> la credencial. Por eso vale poco tiempo,
     * se guarda solo su hash, y un token inválido, vencido o revocado devuelven los tres el
     * mismo 401 sin decir cuál de los tres fue.
     */
    @PostMapping("/auth/acceso")
    @Operation(summary = "Entrar con el enlace que llegó por correo, sin contraseña")
    public Sesion accesoPorEnlace(@Valid @RequestBody AccesoPorEnlace datos) {
        var sesion = enlaces.canjear(datos.token());
        // El portal tiene su propio record: así el contrato público no queda atado a un DTO
        // del paquete de seguridad, que es interno. Y aquí se le añade el nombre, que es
        // justo lo que esta puerta no tenía: quien entra por el enlace del correo nunca se
        // registró, así que el portal no lo sabía por ningún otro sitio.
        return cuentas.sesionDe(sesion.token(), sesion.usuarioId());
    }

    /**
     * «Me olvidé mi contraseña»: pide el enlace para elegir una nueva.
     *
     * <p>202 siempre y sin cuerpo, exista o no la cuenta, sea de carga masiva, esté
     * desactivada o sea de equipo: si la respuesta cambiara, esta ruta serviría para
     * averiguar qué correos están registrados. El trabajo se hace después de responder,
     * así que tampoco cambia lo que tarda.
     */
    @PostMapping("/auth/recuperacion")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(summary = "Pedir el enlace para elegir una contraseña nueva. Responde 202 "
            + "siempre, exista o no la cuenta")
    public void pedirRecuperacion(@RequestBody PedirRecuperacion datos, HttpServletRequest request) {
        recuperacion.solicitar(Publico.CANDIDATO, datos.correo(), request.getRemoteAddr());
    }

    /**
     * Elegir la contraseña nueva con el token del enlace. No abre sesión: quien la cambia
     * vuelve a entrar con ella.
     *
     * <p>Público a la fuerza, como {@code /auth/acceso}: el token es la credencial. Un token
     * inexistente, vencido, usado o reemplazado por uno más nuevo devuelven el mismo 401.
     */
    @PostMapping("/auth/restablecer")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Elegir la contraseña nueva con el enlace del correo. 204 si cambió; "
            + "el mismo 401 para cualquier enlace que no sirva")
    public void restablecerClave(@Valid @RequestBody RestablecerClave datos) {
        recuperacion.restablecer(Publico.CANDIDATO, datos.token(), datos.contrasena());
    }

    // ---------- con token de candidato ----------

    @GetMapping("/auth/sesion")
    @Operation(summary = "Como se llama quien tiene este token")
    public com.renaser.ai.ai_engine.portal.dto.DtosPortal.QuienSoy quienSoy() {
        return cuentas.quienSoy(permisos.actual());
    }

    @PostMapping(value = "/postulaciones", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("@permisos.tiene('postular_vacante')")
    @Operation(summary = "Postular: CV (PDF o Word, máx. 10 MB), enlaces, el resultado del que "
            + "te sientes orgulloso, la confirmación de los requisitos indispensables y la "
            + "aceptación del tratamiento de datos de la empresa (obligatoria). Sin adjuntar "
            + "CV se usa el del perfil; adjuntando uno vale solo para esta vacante y el "
            + "perfil no cambia. Sin ninguno de los dos, 400. Si la vacante publica su "
            + "remuneración, pretensionMonto y pretensionMoneda son obligatorios; si no, se "
            + "ignoran")
    public ResponseEntity<Map<String, String>> postular(
            @RequestParam Long vacanteId,
            // Opcional desde que el currículum puede vivir en el perfil. Quien no adjunte
            // nada usa el suyo; quien adjunte uno lo usa SOLO para esta vacante. Lo decide
            // el servicio, que es quien puede contestar un 400 explicando qué falta.
            @RequestParam(value = "cv", required = false) MultipartFile cv,
            @RequestParam String resultadoOrgulloso,
            @RequestParam(required = false) String portafolio,
            @RequestParam(required = false) String linkedin,
            @RequestParam(required = false) String github,
            @RequestParam(required = false) List<Long> requisitosConfirmados,
            // No obligatorio para Spring a propósito: si faltara aquí, el error saldría
            // del manejador genérico como un 500 opaco. Lo exige el servicio, con un 400
            // que dice qué falta. El IP y el navegador van al registro firmado, como en
            // crearCuenta.
            @RequestParam(required = false) Boolean aceptaTratamiento,
            // Obligatorios cuando la vacante publica lo que paga, ignorados cuando no (V55).
            // No los exige Spring por lo mismo que `aceptaTratamiento`: quien decide si hacen
            // falta es la vacante, y solo el servicio puede mirarla y contestar un 400 que
            // explique por qué se piden.
            @RequestParam(required = false) java.math.BigDecimal pretensionMonto,
            @RequestParam(required = false) String pretensionMoneda,
            HttpServletRequest request) {
        UUID uuid = postulaciones.postular(permisos.actual(), vacanteId, cv, resultadoOrgulloso,
                portafolio, linkedin, github, requisitosConfirmados, aceptaTratamiento,
                pretensionMonto, pretensionMoneda,
                request.getRemoteAddr(), request.getHeader("User-Agent"));
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("codigo", uuid.toString()));
    }

    @GetMapping("/postulaciones")
    @Operation(summary = "Mis postulaciones, con su estado y días sin cambio")
    public List<MiPostulacion> misPostulaciones() {
        return postulaciones.misPostulaciones(permisos.actual());
    }

    @GetMapping("/postulaciones/{uuid}")
    @Operation(summary = "El detalle de una postulación mía, con su historial")
    public MiPostulacionDetalle miPostulacion(@PathVariable UUID uuid) {
        return postulaciones.miPostulacion(permisos.actual(), uuid);
    }

    @PostMapping("/postulaciones/{uuid}/retiro")
    @PreAuthorize("@permisos.tiene('retirar_postulacion')")
    @Operation(summary = "Retirar mi postulación. No borra mis datos: eso se pide aparte")
    public void retirar(@PathVariable UUID uuid) {
        postulaciones.retirar(permisos.actual(), uuid);
    }

    /**
     * La campana: lo que pasó mientras no estaba (V56).
     *
     * <p>No pide permiso propio. Todo candidato con sesión tiene campana, y son SUS avisos: el
     * servicio filtra por el usuario del token y no hay forma de pedir los de otro.
     */
    @GetMapping("/avisos")
    @Operation(summary = "Mis avisos, los nuevos arriba, y cuántos me quedan sin ver")
    public MisAvisos misAvisos() {
        return postulaciones.misAvisos(permisos.actual());
    }

    /**
     * Apaga el punto de todos de una vez.
     *
     * <p>⚠️ <b>Lo dispara el botón de la cabecera, no el hecho de abrir la campana.</b> Se
     * probó al abrirla y apagaba con ellos el punto de cada fila de «mis postulaciones», sin
     * que nadie hubiera leído nada. Quien quiere apagarlos todos lo pide; quien solo mira,
     * los deja como estaban.
     *
     * <p>Los avisos siguen ahí para releerlos: lo único que cambia es que dejan de contar.
     */
    @PostMapping("/avisos/lectura")
    @Operation(summary = "Marcar leídos todos mis avisos")
    public Map<String, Integer> marcarAvisosLeidos() {
        return Map.of("marcados", postulaciones.marcarAvisosLeidos(permisos.actual()));
    }

    @PostMapping("/avisos/{id}/lectura")
    @Operation(summary = "Marcar leído un aviso mío")
    public void marcarAvisoLeido(@PathVariable Long id) {
        postulaciones.marcarAvisoLeido(permisos.actual(), id);
    }

    // ---------- WhatsApp (V73) ----------

    /**
     * Cambiar el celular de la cuenta desde «Mi cuenta». Lo vinculado a WhatsApp con el anterior
     * se cierra y se le cuenta al bot.
     */
    @PutMapping("/cuenta/telefono")
    @Operation(summary = "Cambiar el celular de mi cuenta. 9 cifras que empiezan por 9 (Perú) o "
            + "el número completo con su prefijo; se guarda en E.164. Cierra lo vinculado a "
            + "WhatsApp con el número anterior")
    public MiCelular cambiarTelefono(@Valid @RequestBody CambiarTelefono datos) {
        return cuentas.cambiarTelefono(permisos.actual(), datos.telefono());
    }

    /**
     * «Escribir por WhatsApp»: guarda el consentimiento, anuncia el celular de la cuenta al bot
     * para esta postulación y devuelve el enlace {@code wa.me} con el mensaje ya escrito.
     *
     * <p>Solo el dueño de la postulación (404 si no lo es). 409 con {@code codigo}: la vacante no
     * es de RENASER o la beta está apagada ({@code NO_DISPONIBLE}), el proceso terminó, la cuenta
     * no tiene celular ({@code SIN_CELULAR}) o el número se dio de baja ({@code SUPRIMIDO}).
     */
    @PostMapping("/postulaciones/{uuid}/whatsapp")
    @Operation(summary = "Escribir por WhatsApp: guarda mi consentimiento, anuncia mi celular al "
            + "bot para esta postulación y devuelve el enlace wa.me con el mensaje ya escrito")
    public com.renaser.ai.ai_engine.whatsapp.dto.DtosWhatsapp.EnlaceWhatsapp escribirPorWhatsapp(
            @PathVariable UUID uuid, HttpServletRequest request) {
        return whatsapp.escribir(permisos.actual(), uuid, request.getRemoteAddr(),
                request.getHeader("User-Agent"));
    }

    @DeleteMapping("/postulaciones/{uuid}/whatsapp")
    @Operation(summary = "Dejar de recibir por WhatsApp las novedades de esta postulación")
    public com.renaser.ai.ai_engine.whatsapp.dto.DtosWhatsapp.WhatsappDelProceso dejarDeRecibirPorWhatsapp(
            @PathVariable UUID uuid) {
        return whatsapp.dejarDeRecibir(permisos.actual(), uuid);
    }

    // ---------- Notificaciones (V92) ----------

    /**
     * Los tres canales de la cuenta —WhatsApp, correo y la campana—, en qué está WhatsApp y si
     * sale el mensaje flotante que invita a activarlo.
     */
    @GetMapping("/notificaciones")
    @Operation(summary = "Mis notificaciones: WhatsApp (con su estado), correo, la campana y si sale "
            + "el mensaje que invita a activar WhatsApp")
    public com.renaser.ai.ai_engine.notificacion.dto.DtosNotificaciones.Notificaciones misNotificaciones() {
        return notificaciones.notificaciones(permisos.actual());
    }

    @PatchMapping("/notificaciones")
    @Operation(summary = "Encender o apagar los correos y los avisos de la campana de mis procesos. "
            + "Lo que no se manda se queda como estaba. Los correos de la cuenta salen siempre")
    public com.renaser.ai.ai_engine.notificacion.dto.DtosNotificaciones.Notificaciones cambiarNotificaciones(
            @RequestBody(required = false)
            com.renaser.ai.ai_engine.notificacion.dto.DtosNotificaciones.CambiarNotificaciones datos) {
        return notificaciones.cambiar(permisos.actual(), datos);
    }

    /**
     * Encender WhatsApp para todos mis procesos, siempre con un clic ({@code ACTIVADO}), haya
     * escrito o no alguna vez al bot. {@code confirmacionEnviada}: el bot dice que le mandó un
     * WhatsApp para confirmarlo (como mucho uno cada 24 h por número). No devuelve ningún chat que
     * abrir.
     *
     * <p>409 con {@code codigo} sin celular ({@code SIN_CELULAR}) o con la beta apagada
     * ({@code NO_DISPONIBLE}); 503 ({@code NO_SE_PUDO_ACTIVAR}) si el bot falla, no contesta o no
     * conoce el número, sin cambiar nada.
     */
    @PostMapping("/notificaciones/whatsapp")
    @Operation(summary = "Encender WhatsApp para todos mis procesos: firma el consentimiento y lo "
            + "activa con un clic; confirmacionEnviada dice si el bot le mandó un WhatsApp para confirmarlo")
    public com.renaser.ai.ai_engine.notificacion.dto.DtosNotificaciones.ActivacionWhatsapp activarWhatsapp(
            HttpServletRequest request) {
        return notificaciones.activarWhatsapp(permisos.actual(), request.getRemoteAddr(),
                request.getHeader("User-Agent"));
    }

    @DeleteMapping("/notificaciones/whatsapp")
    @Operation(summary = "Apagar WhatsApp: deja de recibir por WhatsApp los avisos de todos mis procesos")
    public com.renaser.ai.ai_engine.notificacion.dto.DtosNotificaciones.Notificaciones apagarWhatsapp() {
        return notificaciones.apagarWhatsapp(permisos.actual());
    }

    @PostMapping("/notificaciones/mensaje-visto")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "El mensaje que invita a activar WhatsApp se mostró: cuenta una vez más "
            + "(sale como mucho dos veces)")
    public void mensajeVisto() {
        notificaciones.mensajeVisto(permisos.actual());
    }

    /**
     * La guía de los avisos (la primera vez en «Mis procesos») se dio por vista: saltarla, «Ahora
     * no», «Activar WhatsApp», «Entendido» o Esc. Idempotente: repetirla no cambia la fecha.
     */
    @PostMapping("/notificaciones/guia-vista")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "La guía de los avisos se dio por vista: no vuelve a salir en esta cuenta, "
            + "en ningún dispositivo")
    public void guiaVista() {
        notificaciones.guiaVista(permisos.actual());
    }

    @PostMapping("/consentimientos/futuros/retiro")
    @PreAuthorize("@permisos.tiene('retirar_consentimiento_futuros')")
    @Operation(summary = "Retirar el consentimiento de futuros contactos")
    public void retirarFuturos() {
        cuentas.retirarConsentimientoFuturos(permisos.actual());
    }

    @PostMapping("/solicitudes-borrado")
    @PreAuthorize("@permisos.tiene('pedir_borrado_datos')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Pedir el borrado de mis datos. Lo ejecuta Dirección o Administración")
    public void pedirBorrado(@RequestBody(required = false) PedirBorrado datos) {
        cuentas.pedirBorrado(permisos.actual(), datos == null ? null : datos.motivo());
    }
}
