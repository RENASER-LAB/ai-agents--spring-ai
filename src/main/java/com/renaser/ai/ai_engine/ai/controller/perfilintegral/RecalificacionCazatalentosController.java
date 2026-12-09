package com.renaser.ai.ai_engine.ai.controller.perfilintegral;

import com.renaser.ai.ai_engine.ai.dto.DtosRecalificacionCazatalentos.ListaCazatalentos;
import com.renaser.ai.ai_engine.ai.dto.DtosRecalificacionCazatalentos.ResultadoRecalificacion;
import com.renaser.ai.ai_engine.ai.service.ServicioRecalificacionCazatalentos;
import com.renaser.ai.ai_engine.seguridad.service.Permisos;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;

// La recalificación de los bancos CAZATALENTOS con el formato de C1 sin fecha ni lugar
// (08/12/2026). No es un botón del panel: la lanza scripts/recalificar-cazatalentos.py, primero
// la lista, después la simulación y al final de verdad. Doble llave, como la recalificación por
// la fecha: el permiso y ser de la organización plataforma (lo comprueba el servicio).
//
// Vive aquí, en ai.controller.perfilintegral, porque llama al modelo: así no cruza la frontera
// con el motor de agentes, y ManejadorErrores y el candado de Swagger ya cubren este paquete.
@RestController
@RequestMapping("/api/v1/panel/plataforma/recalificacion-cazatalentos")
@RequiredArgsConstructor
@Tag(name = "Panel · Plataforma · Recalificación CAZATALENTOS", description = "Volver a calificar los bancos CAZATALENTOS con el formato vigente, sin mover a nadie de etapa")
public class RecalificacionCazatalentosController {

    private final ServicioRecalificacionCazatalentos servicio;
    private final Permisos permisos;

    @GetMapping
    @PreAuthorize("@permisos.tiene('administrar_plataforma')")
    @Operation(summary = "Modo de prueba sin IA: las postulaciones en curso de vacantes abiertas con "
            + "el banco de su nivel (CRITERIOS) que se pueden recalificar, si ya están al día y "
            + "cuántas llamadas costaría. Con «vacantes» (ids separados por comas), solo en esas")
    public ListaCazatalentos candidatas(@RequestParam(required = false) Set<Long> vacantes) {
        return servicio.candidatas(permisos.actual(), vacantes);
    }

    @PostMapping("/{postulacionId}/simulacion")
    @PreAuthorize("@permisos.tiene('administrar_plataforma')")
    @Operation(summary = "Simula la recalificación de una persona: llama a la IA (una llamada, "
            + "cuenta para el tope) y devuelve sus notas antes y después sin guardar nada. Nadie "
            + "cambia de etapa")
    public ResultadoRecalificacion simular(@PathVariable Long postulacionId) {
        return servicio.recalificar(permisos.actual(), postulacionId, true);
    }

    @PostMapping("/{postulacionId}")
    @PreAuthorize("@permisos.tiene('administrar_plataforma')")
    @Operation(summary = "Recalifica de verdad a una persona: guarda sus notas nuevas, su nota del "
            + "Perfil Integral y su grupo, sin moverla de etapa ni avisar al pase automático. Lo "
            + "ajustado a mano no se pisa; si ya está al día no se vuelve a pagar")
    public ResultadoRecalificacion recalificar(@PathVariable Long postulacionId) {
        return servicio.recalificar(permisos.actual(), postulacionId, false);
    }
}
