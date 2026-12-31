package com.renaser.ai.ai_engine.ai.service.impl;

import com.renaser.ai.ai_engine.ai.dto.RespuestaModelo;
import com.renaser.ai.ai_engine.ai.model.Agente;
import com.renaser.ai.ai_engine.ai.model.EjecucionIa;
import com.renaser.ai.ai_engine.ai.model.InstruccionIa;
import com.renaser.ai.ai_engine.ai.model.TrabajoIa;
import com.renaser.ai.ai_engine.ai.repository.AgenteRepository;
import com.renaser.ai.ai_engine.ai.repository.EjecucionIaRepository;
import com.renaser.ai.ai_engine.ai.repository.InstruccionIaRepository;
import com.renaser.ai.ai_engine.ai.service.ClienteModelo;
import com.renaser.ai.ai_engine.ai.service.EjecutorAgenteIa;

import lombok.RequiredArgsConstructor;

import java.math.BigInteger;
import java.security.SecureRandom;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.Optional;

/** Ver {@link EjecutorAgenteIa}. */
@Service
@RequiredArgsConstructor
@Slf4j
public class EjecutorAgenteIaImpl implements EjecutorAgenteIa {

    /** Sortea la marca de los rótulos de la bitácora. Ver dónde se usa. */
    private static final SecureRandom AZAR = new SecureRandom();

    private final AgenteRepository agentes;
    private final InstruccionIaRepository instrucciones;
    private final EjecucionIaRepository ejecuciones;
    private final ClienteModelo modelo;
    private final CalculadoraCostoIa costos;
    private final JsonMapper json;
    /**
     * La fecha de hoy, en Lima, y la regla de los datos personales (D-4): van en cada llamada
     * aunque la instrucción no las nombre.
     */
    private final FechaDeHoyParaLaIa fecha;

    @Override
    public <T> Ejecutado<T> ejecutar(TrabajoIa trabajo, String objetivo, String formato,
                                     Object insumo, Class<T> tipo) {
        return ejecutar(trabajo, objetivo, formato, insumo, tipo, true);
    }

    @Override
    public <T> Ejecutado<T> ejecutar(TrabajoIa trabajo, String objetivo, String formato,
                                     Object insumo, Class<T> tipo, boolean razona) {
        Agente agente = agentes.findById(trabajo.getAgenteCodigo())
                .orElseThrow(() -> new IllegalStateException(
                        "No existe el agente " + trabajo.getAgenteCodigo()));
        // La instrucción la administra Dirección desde el panel. Si nadie publicó ninguna no
        // se improvisa un prompt: sin instrucción no hay calificación.
        InstruccionIa instruccion = instrucciones
                .findFirstByAgenteCodigoAndEsActivaTrue(trabajo.getAgenteCodigo())
                .orElseThrow(() -> new IllegalStateException(
                        "El agente %s no tiene ninguna instrucción activa: nadie ha publicado una"
                                .formatted(trabajo.getAgenteCodigo())));

        /*
         * La fecha va ENTRE la instrucción y el formato, y fuera de `instruccion_ia`: una
         * edición de Dirección no puede quitarla, y queda en el `envio` de la bitácora para
         * saber meses después con qué fecha se calificó. Lo editable sigue yendo delante: es
         * el prefijo que la caché de DeepSeek reaprovecha entre candidatos del mismo día.
         * El bloque lleva también la regla de los datos personales (D-4), por el mismo motivo.
         */
        String sistema = instruccion.getTexto() + "\n\n" + fecha.bloque() + "\n\n" + formato;
        String contenido = json.writeValueAsString(insumo);
        /*
         * ⚠️ Los rótulos llevan una marca sorteada, y no es adorno.
         *
         * Esta cadena es la bitácora: es lo que se abre meses después para saber con qué se
         * calificó a alguien. Con rótulos fijos, cualquier texto de usuario que llegue al
         * `sistema` o a los datos —la guía de calificación de una prueba, una respuesta del
         * candidato— puede escribir «=== INSTRUCCIÓN ===» dentro y dejar el registro con
         * secciones que nadie puso, sin forma de saber cuál es la de verdad. Con la marca,
         * las de verdad son las tres que la llevan, y lo demás es contenido.
         *
         * No protege al modelo —estos rótulos nunca se le mandan: van en `envio`, no en
         * `sistema` ni en `contenido`—; protege a quien lee el registro.
         */
        String marca = new BigInteger(40, AZAR).toString(36);
        String envio = "=== INSTRUCCIÓN · " + marca + " ===\n" + sistema
                + "\n\n=== DATOS · " + marca + " ===\n" + contenido;

        long empezo = System.nanoTime();
        RespuestaModelo respuesta = null;
        try {
            respuesta = modelo.preguntar(trabajo.getAgenteCodigo(), sistema, contenido, razona);
            T leido = leer(respuesta.texto(), tipo);
            EjecucionIa fila = guardar(trabajo, agente, instruccion, objetivo, envio, respuesta,
                    empezo, true, null);
            return new Ejecutado<>(fila.getId(), leido);
        } catch (RuntimeException e) {
            // La bitácora se escribe igual. Un fallo sin rastro es lo que impide después
            // saber si la IA está rota o si es que el candidato no dio para más.
            guardar(trabajo, agente, instruccion, objetivo, envio, respuesta, empezo, false,
                    mensaje(e));
            log.error("El agente {} falló en el trabajo {}: {}", trabajo.getAgenteCodigo(),
                    trabajo.getId(), mensaje(e));
            throw e;
        }
    }

    @Override
    public <T> Optional<Ejecutado<T>> yaRespondido(TrabajoIa trabajo, String objetivo, Class<T> tipo) {
        return ejecuciones.findFirstByTrabajoIaIdAndEsExitosaTrueOrderByIdDesc(trabajo.getId())
                .filter(e -> objetivo.equals(e.getObjetivo()))
                .map(e -> new Ejecutado<>(e.getId(), leer(e.getRespuesta(), tipo)));
    }

    /**
     * Lee el JSON de la respuesta.
     *
     * <p>Se le quita antes el vallado de markdown: aunque se pide modo JSON, un modelo puede
     * devolver el objeto envuelto en ```json y eso rompe el lector por un motivo que no tiene
     * nada que ver con el contenido.
     */
    private <T> T leer(String texto, Class<T> tipo) {
        if (texto == null || texto.isBlank()) {
            throw new IllegalStateException("El modelo devolvió una respuesta vacía");
        }
        String limpio = texto.trim();
        if (limpio.startsWith("```")) {
            int primera = limpio.indexOf('\n');
            int ultima = limpio.lastIndexOf("```");
            if (primera > 0 && ultima > primera) {
                limpio = limpio.substring(primera + 1, ultima).trim();
            }
        }
        try {
            return json.readValue(limpio, tipo);
        } catch (RuntimeException e) {
            throw new IllegalStateException(
                    "El modelo no devolvió el formato pedido: " + mensaje(e), e);
        }
    }

    private EjecucionIa guardar(TrabajoIa trabajo, Agente agente, InstruccionIa instruccion,
                                String objetivo, String envio, RespuestaModelo respuesta,
                                long empezo, boolean exitosa, String error) {
        return ejecuciones.save(EjecucionIa.builder()
                .trabajoIaId(trabajo.getId())
                .organizacionId(trabajo.getOrganizacionId())
                .agenteCodigo(trabajo.getAgenteCodigo())
                .versionAgente(agente.getVersion())
                .objetivo(objetivo)
                .modelo(respuesta == null ? "desconocido" : respuesta.modelo())
                .proveedor(respuesta == null ? "desconocido" : respuesta.proveedor())
                .versionModelo(respuesta == null ? null : respuesta.versionModelo())
                .instruccionIaId(instruccion.getId())
                .envio(envio)
                .respuesta(respuesta == null ? null : respuesta.texto())
                .tokensEntrada(respuesta == null ? null : respuesta.tokensEntrada())
                .tokensSalida(respuesta == null ? null : respuesta.tokensSalida())
                // El costo se pone AL CERRAR, con la tarifa vigente en ese momento: es lo
                // que hace que un cambio de precios no reescriba el pasado (pieza E). Si
                // el proveedor ni contestó no hay tokens que cobrar, y sin tarifa queda
                // vacío con su aviso — la contabilidad jamás rompe una calificación.
                .costo(respuesta == null ? null : costos.costoDe(respuesta.proveedor(),
                        respuesta.modelo(), respuesta.tokensEntrada(), respuesta.tokensSalida(),
                        Instant.now()))
                .duracionMs((int) ((System.nanoTime() - empezo) / 1_000_000L))
                .esExitosa(exitosa)
                .error(error)
                .creadoEn(Instant.now())
                .build());
    }

    private String mensaje(Throwable e) {
        String texto = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
        return texto.length() <= 2000 ? texto : texto.substring(0, 2000);
    }
}
