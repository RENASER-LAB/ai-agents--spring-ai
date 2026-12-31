package com.renaser.ai.ai_engine.postulacion.controller;

import com.renaser.ai.ai_engine.informe.dto.DtosInforme.ArchivoArmado;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.EntradaAlInforme;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.InformeGeneral;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.PedidoDeInforme;
import com.renaser.ai.ai_engine.informe.service.ServicioInformeGeneral;
import com.renaser.ai.ai_engine.seguridad.service.Permisos;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * El informe general de una vacante: los 5 primeros —o los que se elijan—, comparados.
 *
 * <p>Vive en {@code postulacion.controller} por lo mismo que {@link InformesController}. Pide los
 * cuatro permisos de lo que enseña, el del ranking y los de los tres informes: sin alguno, 403.
 */
@RestController
@RequestMapping("/api/v1/panel/vacantes/{id}/informe-general")
@RequiredArgsConstructor
@Tag(name = "Panel · Informe general", description = "De 2 a 5 postulantes de una vacante, comparados")
public class InformeGeneralController {

    private static final String LOS_CUATRO = "@permisos.tiene('ver_embudo') "
            + "and @permisos.tiene('ver_perfil_integral') "
            + "and @permisos.tiene('ver_respuestas_evaluacion') "
            + "and @permisos.tiene('abrir_ficha_candidato')";
    private static final String COMPLETO = "completo";
    private static final String COMPARACION = "comparacion";

    private final ServicioInformeGeneral informes;
    private final Permisos permisos;

    @GetMapping("/entrada")
    @PreAuthorize("@permisos.tiene('ver_embudo')")
    @Operation(summary = "Lo que decide el botón «Informe general»: si quien pregunta tiene los cuatro "
            + "permisos y cuántos postulantes calificados siguen en el proceso (hacen falta dos)")
    public EntradaAlInforme entrada(@PathVariable Long id) {
        return informes.entrada(permisos.actual(), id);
    }

    @GetMapping
    @PreAuthorize(LOS_CUATRO)
    @Operation(summary = "El informe general de esas personas (de 2 a 5 postulaciones) o, sin personas, "
            + "de las 5 primeras. Trae el guardado con lo que cambió desde entonces o, si no se ha "
            + "generado, la comparación de hoy sin textos. No usa la IA ni escribe nada. 400 si las "
            + "personas no son válidas; 409 si hay menos de dos calificados")
    public InformeGeneral ver(@PathVariable Long id, @RequestParam(required = false) List<Long> personas) {
        return informes.ver(permisos.actual(), id, personas);
    }

    @PostMapping
    @PreAuthorize(LOS_CUATRO)
    @Operation(summary = "Pide a la IA los textos de la comparación. Con los mismos datos y personas "
            + "devuelve los ya escritos sin gastar; si en la vacante ya se está escribiendo uno, "
            + "devuelve ese. 409, con el motivo, si la IA está apagada o la empresa no tiene cupo")
    public InformeGeneral generar(@PathVariable Long id, @RequestBody(required = false) PedidoDeInforme pedido) {
        return informes.generar(permisos.actual(), id, pedido == null ? null : pedido.personas());
    }

    @GetMapping("/pdf")
    @PreAuthorize(LOS_CUATRO)
    @Operation(summary = "El informe general ya generado, en PDF A4 y con enlaces entre sus hojas: "
            + "«completo» (la comparación y un capítulo por persona con sus informes) o "
            + "«comparacion». No se guarda. 409 si todavía no está generado")
    public ResponseEntity<byte[]> pdf(@PathVariable Long id, @RequestParam(required = false) List<Long> personas,
                                      @RequestParam(defaultValue = COMPLETO) String contenido) {
        if (!COMPLETO.equals(contenido) && !COMPARACION.equals(contenido)) {
            throw new IllegalArgumentException("El contenido es «" + COMPLETO + "» o «" + COMPARACION + "».");
        }
        ArchivoArmado archivo = informes.pdf(permisos.actual(), id, personas, COMPLETO.equals(contenido));
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(archivo.nombre(), StandardCharsets.UTF_8).build().toString())
                .contentType(MediaType.parseMediaType(archivo.tipo()))
                .body(archivo.contenido());
    }
}
