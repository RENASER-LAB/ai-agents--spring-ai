package com.renaser.ai.ai_engine.vacante.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Min;

import java.math.BigDecimal;
import java.time.Instant;

// Los contratos de vacantes, puestos y requisitos.
public final class DtosVacante {

    private DtosVacante() {}

    public record GuardarVacante(
            @NotNull Long solicitudTalentoId,
            Long puestoId,
            @NotBlank String titulo,
            @NotBlank String descripcion,
            String proposito,
            String responsabilidades,
            String requisitos,
            String modalidad,
            String horario,
            /** La zona o referencia: barrio, distrito o dirección. Texto libre y opcional. */
            String ubicacion,
            /**
             * La ciudad del puesto, por su código del catálogo {@code ubigeo} (V62): una
             * provincia o {@code EXT}. El mismo nombre que usa el registro del candidato.
             *
             * <p>Opcional a propósito: la exigencia de elegirla es del formulario del panel,
             * no de la API. Lo que la API sí hace es rechazar un código que el catálogo no
             * ofrezca —un departamento, un distrito, uno inventado— con «Esa ciudad no está
             * en el catálogo», sin guardar nada.
             */
            String ciudadUbigeo,
            /**
             * Lo que paga, si lo dice (V55).
             *
             * <p>Vacío = {@code OCULTA}, que es como nacen todas las vacantes que no digan lo
             * contrario. No es {@code @NotNull} a propósito: obligar a declarar el sueldo
             * para poder crear un borrador pondría la decisión más delicada del proceso en el
             * primer minuto, cuando todavía no está tomada.
             */
            RemuneracionDeLaVacante remuneracion,
            /**
             * Cómo se cierra: {@code PERMANENTE} (la cierra alguien del equipo) o
             * {@code FECHA} (se cierra sola en {@code cierraEn}). «Por plazas» ya no se admite
             * (V78): la API la rechaza con «Elige cómo se cierra la vacante…».
             */
            @NotBlank String tipoCierre,
            /**
             * Ya no se lee (V78): «Por plazas» desapareció. Se conserva en el contrato para no
             * romper a quien todavía lo mande; lo que haya guardado se queda, salvo que la forma
             * de cierre cambie.
             */
            Integer plazas,
            /**
             * Cuándo abre la convocatoria.
             *
             * <p>⚠️ <b>Solo se lee al CREAR.</b> El formulario de edición no la enseña, así
             * que al editar se conserva la que tenga: tratar su ausencia como un nulo la
             * vaciaba en silencio cada vez que alguien guardaba sin tocar nada.
             */
            Instant abreEn,
            /**
             * El día en que se cierra sola, con la forma {@code FECHA} (V78). Obligatorio con
             * ella y no anterior a hoy en Lima: sin día, «Elige el día en que cierra la
             * vacante.»; pasado, «Esa fecha ya pasó: elige un día a partir de hoy.».
             *
             * <p>Solo cuenta el día, el de Lima: se guarda a las 23:59:59 de Lima de ese día,
             * llegue con la hora que llegue. La medianoche UTC exacta se lee como ese día UTC,
             * que es como lo mandaba el panel antes. Con {@code PERMANENTE} no se lee: lo
             * guardado se conserva, salvo que la forma de cierre acabe de cambiar.
             */
            Instant cierraEn,
            @NotNull Long responsableUsuarioId,
            /**
             * Por qué cambia el sueldo, cuando este guardado lo cambia.
             *
             * <p>Solo se lee al editar, y solo si la remuneración de verdad cambia: crear una
             * vacante declara lo que paga, no lo cambia, y no hay nadie a quien explicárselo.
             * En una vacante publicada es obligatorio —a cada persona en carrera le va a
             * llegar la noticia, y la auditoría tiene que poder contestar por qué—, y queda
             * como motivo de la fila de auditoría, nunca en el aviso del candidato.
             */
            String motivoRemuneracion,
            /**
             * «Qué buscar en el CV» (V80): hasta seis cosas concretas que la IA busca en cada
             * CV. Privadas: no las ve el candidato ni ningún agente que escriba para él.
             *
             * <p>Opcional a propósito: si falta, no cambia nada —un formulario que no las enseña
             * no las borra—; una lista vacía las quita. Las vacías no cuentan, las repetidas
             * cuentan una vez y se guardan las seis primeras. Una línea que pida algo que no
             * sirve para elegir a nadie, o de más de 200 caracteres, es un 400 y no se guarda
             * nada.
             */
            java.util.List<String> queBuscarEnElCv,
            /**
             * Si quien edita ya confirmó volver a buscar en los CV calificados (V80). Cambiar las
             * líneas con CV calificados sin esto es un 409: el panel pregunta antes.
             */
            Boolean confirmarNuevaBusqueda,
            /**
             * El «Video del puesto» (V85): un enlace de YouTube o de Vimeo, con las mismas reglas y
             * errores que el video de la empresa. Ausente (nulo), no se toca —un formulario que no
             * lo enseña no lo borra—; vacío, se quita, y la vacante vuelve a usar el de la
             * empresa. Cambiarlo con la vacante publicada se audita y no se avisa a nadie.
             */
            String videoPresentacion) {

        /** Sin el video del puesto (V85): no se toca. */
        public GuardarVacante(Long solicitudTalentoId, Long puestoId, String titulo,
                              String descripcion, String proposito, String responsabilidades,
                              String requisitos, String modalidad, String horario,
                              String ubicacion, String ciudadUbigeo,
                              RemuneracionDeLaVacante remuneracion, String tipoCierre,
                              Integer plazas, Instant abreEn, Instant cierraEn,
                              Long responsableUsuarioId, String motivoRemuneracion,
                              java.util.List<String> queBuscarEnElCv,
                              Boolean confirmarNuevaBusqueda) {
            this(solicitudTalentoId, puestoId, titulo, descripcion, proposito, responsabilidades,
                    requisitos, modalidad, horario, ubicacion, ciudadUbigeo, remuneracion,
                    tipoCierre, plazas, abreEn, cierraEn, responsableUsuarioId,
                    motivoRemuneracion, queBuscarEnElCv, confirmarNuevaBusqueda, null);
        }

        /** Sin «Qué buscar en el CV» (V80): no se tocan las líneas. */
        public GuardarVacante(Long solicitudTalentoId, Long puestoId, String titulo,
                              String descripcion, String proposito, String responsabilidades,
                              String requisitos, String modalidad, String horario,
                              String ubicacion, String ciudadUbigeo,
                              RemuneracionDeLaVacante remuneracion, String tipoCierre,
                              Integer plazas, Instant abreEn, Instant cierraEn,
                              Long responsableUsuarioId, String motivoRemuneracion) {
            this(solicitudTalentoId, puestoId, titulo, descripcion, proposito, responsabilidades,
                    requisitos, modalidad, horario, ubicacion, ciudadUbigeo, remuneracion,
                    tipoCierre, plazas, abreEn, cierraEn, responsableUsuarioId,
                    motivoRemuneracion, null, null, null);
        }
    }

    // Los últimos campos son la configuración de la vacante: qué evaluación y qué prueba
    // tiene asignadas, qué pesos la rigen, si la evaluación del banco está encendida, y qué
    // se rinde en su etapa técnica. El panel los necesita para enseñar el estado real sin
    // adivinarlo — sin `instrumentoEtapaTecnica` no puede pintar qué eligió esta vacante, y
    // tendría que deducirlo mirando si hay un cuestionario publicado, que no es lo mismo.
    public record VacantePanel(Long id, String titulo, String estado, String tipoCierre,
                               Long puestoId, Long solicitudTalentoId, Long responsableUsuarioId,
                               Instant publicadaEn, Instant cerradaEn, boolean aplicaEvaluacion,
                               Long plantillaEvaluacionId, Long versionPlantillaPruebaId,
                               Long versionPesosId, String instrumentoEtapaTecnica,
                               Integer minutosEtapaTecnica, boolean calificacionAutomatica,
                               // La nota del Perfil Integral que hace falta para pasar sola a la
                               // prueba con el interruptor encendido (V72): entera, de 0 a 100.
                               int notaMinima,
                               // La remuneración viaja entera —con su marca de cuándo se
                               // tocó— para que la pantalla de configuración pinte el estado
                               // real sin pedir nada más.
                               RemuneracionDeLaVacante remuneracion,
                               Instant remuneracionActualizadaEn,
                               // El texto de la convocatoria, entero. Sin él, el lápiz de la
                               // lista abriría un formulario a medio llenar y guardar borraría
                               // lo que no viajó: el cuerpo del PUT es el formulario completo.
                               String descripcion, String proposito, String responsabilidades,
                               String requisitos, String modalidad, String horario,
                               String ubicacion,
                               /**
                                * La ciudad guardada, con su nombre, o vacío (V62). Es lo
                                * que marca el desplegable al editar; el código viaja para
                                * que el formulario lo devuelva tal cual si nadie lo toca.
                                */
                               CiudadDeLaVacante ciudad,
                               Integer plazas, Instant abreEn,
                               Instant cierraEn,
                               /**
                                * Cuánta gente sigue en carrera en esta vacante.
                                *
                                * <p>Es el número que el panel dice en voz alta antes de
                                * guardar —«avisaremos a N postulantes»—. Cuenta las
                                * postulaciones que no terminaron; ver
                                * {@code PostulacionesEnCarrera}.
                                */
                               int postulantesEnCarrera,
                               /**
                                * Cuándo se archivó, o vacío si sigue en la lista habitual.
                                *
                                * <p>Es lo que la vista de Archivadas pinta en cada fila y lo
                                * que el detalle enseña como «Archivada el …». No es un estado:
                                * la vacante sigue {@code CERRADA} (V59).
                                */
                               Instant archivadaEn,
                               /**
                                * Si quien pregunta puede editar ESTA vacante.
                                *
                                * <p>Viaja en la fila y no en un endpoint de permisos aparte: el
                                * alcance se decide por vacante —con {@code SUS_VACANTES} solo
                                * alcanzas las que diriges— y una respuesta general no podría
                                * contestarlo sin repetir aquí la regla del backend.
                                */
                               boolean puedeEditar,
                               /**
                                * Si quien pregunta puede configurar el pase automático de
                                * ESTA vacante: el interruptor «Calificar y avanzar sola» y su
                                * nota mínima (V72).
                                *
                                * <p>Cierto con {@code elegir_plantilla_evaluacion} —el permiso
                                * de esos dos endpoints, no {@code editar_vacante}— y con la
                                * vacante sin archivar ni cerrar, que es lo que ellos aceptan.
                                * Por eso no coincide con {@code puedeEditar}: RESPONSABLE_AREA
                                * no edita la vacante pero sí fija su mínima. Viaja en la fila
                                * como los demás porque el panel no sabe sus permisos.
                                */
                               boolean puedeConfigurarElPase,
                               /**
                                * Si quien pregunta puede archivar ESTA vacante.
                                *
                                * <p>Cierto con {@code cerrar_vacante}, alcance que llegue,
                                * estado {@code CERRADA} y sin archivar todavía. <b>No mira
                                * cuánta gente sigue en carrera</b>, y es deliberado: el icono
                                * tiene que aparecer para que el modal pueda explicar por qué
                                * no se puede confirmar. Esconderlo dejaría la pregunta sin
                                * respuesta y a los postulantes sin decidir.
                                */
                               boolean puedeArchivar,
                               /** Si quien pregunta puede devolverla a la lista habitual. */
                               boolean puedeDesarchivar,
                               /**
                                * Si quien pregunta puede eliminar ESTA vacante (V60).
                                *
                                * <p>Cierto con {@code eliminar_vacante} y alcance que llegue,
                                * <b>sea cual sea su estado</b>: un borrador mal creado, una
                                * publicada, una cerrada y una archivada se eliminan igual.
                                * Por eso no mira ni el estado ni cuánta gente sigue dentro —
                                * eso lo cuenta el modal, que para eso tiene
                                * {@code postulantesEnCarrera}.
                                *
                                * <p>Viaja en la fila como los otros dos y no en un endpoint
                                * de permisos aparte: el alcance se decide por vacante.
                                */
                               boolean puedeEliminar,
                               /**
                                * Cuándo cierra la prueba de esta vacante, para todos.
                                *
                                * <p>Vacío = no hay fecha común y a cada persona se le cuenta
                                * su plazo desde que empieza. Sale también en la lista porque
                                * es un campo de la propia vacante y no cuesta ninguna
                                * consulta.
                                */
                               Instant pruebaCierraEn,
                               /**
                                * La modalidad que de verdad rige hoy en la etapa técnica:
                                * {@code CRONOMETRADA}, {@code PLAZO_ABIERTO} o vacío.
                                *
                                * <p>Es la <b>efectiva</b>, no la de la fila de la plantilla:
                                * con minutos propios de la vacante cualquier prueba se
                                * comporta como cronometrada, y es el mismo criterio que usa
                                * {@code ServicioPruebaImpl} al arrancar el reloj. Vacío en
                                * una vacante con cuestionario técnico o sin prueba elegida.
                                *
                                * <p>⚠️ <b>Solo viaja en el detalle</b> —lo mismo que los
                                * cuatro campos de abajo—: sacarlo en la lista costaría una
                                * consulta por fila en la pantalla que más se abre. En la
                                * lista llega vacío y el panel lo lee como «sin dato».
                                */
                               String modalidadPrueba,
                               /** Los minutos que rigen hoy, o vacío si esta prueba se mide en días. */
                               Integer minutosPruebaVigentes,
                               /** Los días que rigen hoy desde que cada persona empieza, o vacío. */
                               Integer diasPruebaVigentes,
                               /**
                                * Cuántos exámenes abiertos se moverían al cambiar la fecha.
                                *
                                * <p>Es la cifra que el panel dice ANTES de guardar; hasta
                                * ahora solo se conocía después, en la respuesta del POST.
                                */
                               Integer intentosAbiertosSinPlazoPropio,
                               /** Y cuántos se quedarían como están por tener fecha propia. */
                               Integer intentosAbiertosConPlazoPropio,
                               /**
                                * De dónde salen sus preguntas (V66): {@code NIVEL} o
                                * {@code VACANTE}. Con la evaluación apagada sigue diciendo el
                                * último origen; lo que se marca es «Sin evaluación».
                                */
                               String origenPreguntas,
                               /**
                                * Si su empresa tiene un banco PROPIO publicado para el nivel
                                * del puesto: solo entonces se ofrece «El banco de la empresa
                                * para su nivel». Viaja en el detalle y en la lista, que lo
                                * resuelve de una vez para todas las filas.
                                */
                               Boolean bancoDelNivelPropio,
                               /**
                                * Si rinde el banco de RENASER prestado (una vacante de antes
                                * de la V66): se enseña con su nombre real, «El banco de RENASER
                                * para su nivel», y si se cambia de opción ya no vuelve. En el
                                * detalle y en la lista.
                                */
                               Boolean bancoPrestado,
                               /**
                                * En qué punto están sus preguntas propias:
                                * {@code SIN_PREGUNTAS}, {@code BORRADOR} o {@code PUBLICADAS},
                                * con la misma regla que el resumen del editor (una publicada
                                * manda sobre el borrador). Vacío si no rinde preguntas
                                * propias.
                                *
                                * <p>⚠️ <b>Solo viaja en la lista</b>, que lo resuelve de una vez
                                * para todas las filas; el detalle lo lee del editor, que trae
                                * además los puntos.
                                */
                               String estadoPreguntasPropias,
                               /**
                                * La versión del banco de RENASER fijada en esta vacante vieja
                                * (V74), con lo que el panel dice de ella: «Qué evaluación
                                * responderá». El banco de RENASER ya no sale en la lista de
                                * versiones de una empresa cliente, así que el panel no tiene
                                * otro sitio donde leerla. Vacío si no tiene versión fija.
                                *
                                * <p>⚠️ <b>Solo viaja en el detalle.</b>
                                */
                               BancoFijo bancoFijo,
                               /**
                                * La prueba de RENASER que esta vacante vieja ya tenía asignada
                                * (V74): la conserva por su id, pero las pruebas de RENASER ya
                                * no se listan para una empresa cliente, y sin esto el
                                * desplegable no tendría con qué nombrarla. Vacía si la
                                * asignada es de la propia empresa o no hay ninguna.
                                *
                                * <p>⚠️ <b>Solo viaja en el detalle.</b>
                                */
                               PruebaPrestada pruebaPrestada,
                               /**
                                * Las líneas vigentes de «Qué buscar en el CV» (V80), en su
                                * orden; vacía si no busca nada. Viaja en la lista y en el
                                * detalle —la lista lo resuelve de una vez para todas las filas—
                                * porque el lápiz de la lista abre el formulario con lo de la fila.
                                */
                               java.util.List<String> queBuscarEnElCv,
                               /**
                                * El «Video del puesto» guardado (V85), tal como se pegó, o vacío:
                                * entonces el portal usa el de la empresa.
                                */
                               String videoPresentacion,
                               /**
                                * Su recorrido (V95): las etapas en orden, con su nombre, su
                                * explicación (la ⓘ) y si es la fija. Viaja en la lista y en el
                                * detalle; la lista lo resuelve de una vez para todas las filas.
                                */
                               java.util.List<EtapaDeLaVacante> etapas,
                               /**
                                * Si el recorrido todavía se puede cambiar: la vacante no tiene
                                * ninguna postulación, de ningún estado (V95). Falso es «Fijo
                                * desde el primer postulante». No mira el permiso ni si está
                                * cerrada: eso lo dice {@code puedeConfigurarElPase}, que es la
                                * misma puerta que exige el PUT de etapas.
                                */
                               boolean etapasEditables,
                               /**
                                * «Cómo pesa en esta vacante» (V95). ⚠️ <b>Solo viaja en el
                                * detalle</b>; en la lista llega vacío.
                                */
                               java.util.List<PesoEnEstaVacante> pesosEnEstaVacante) {}

    /**
     * Lo que el formulario de edición necesita para decidir si pregunta antes de guardar las
     * líneas de «Qué buscar en el CV» (V80): las vigentes y a cuántas personas habría que volver
     * a buscar, sin contar las de «CV sin texto».
     */
    public record QueBuscarEnElCvActual(java.util.List<String> lineas, int cvsParaVolverABuscar) {}

    /** La versión fija del banco de una vacante vieja (V74). */
    public record BancoFijo(Long id, String etiqueta, Integer minutosObjetivo) {}

    /** La prueba de RENASER que una vacante vieja ya tenía asignada (V74). */
    public record PruebaPrestada(Long versionId, Long plantillaPruebaId, String nombre,
                                 Integer version) {}

    /**
     * Lo que pasaría al cambiar la versión de pesos de una vacante (V74), para la
     * confirmación del panel: a cuántas personas se les recalcula la nota y qué pesos
     * cambian, antes y después.
     *
     * @param personasConNota cuántas tienen alguna nota: sin ninguna, se guarda sin preguntar
     * @param cambia          falso si la versión pedida es la que ya tiene
     * @param etapas          cuánto pesa cada etapa del recorrido en la nota final de la
     *                        vacante, en su orden: los pesos de cada versión repartidos entre
     *                        sus etapas, como «Cómo pesa en esta vacante» (V95)
     * @param perfilIntegral  cómo se reparte el Perfil Integral: currículum y evaluación
     */
    public record CambioDePesosPrevisto(Long versionAnteriorId, String etiquetaAnterior,
                                        Long versionNuevaId, String etiquetaNueva,
                                        int personasConNota, boolean cambia,
                                        java.util.List<PesoAntesYDespues> etapas,
                                        java.util.List<PesoAntesYDespues> perfilIntegral,
                                        /**
                                         * Cuánto pesa «Qué buscar en el CV» dentro de la nota
                                         * del CV, antes y después, en % (V80). Solo si la
                                         * vacante tiene líneas: si no, nulo, y el panel no
                                         * pinta la fila.
                                         */
                                        PesoAntesYDespues queBuscarEnElCv) {

        public CambioDePesosPrevisto(Long versionAnteriorId, String etiquetaAnterior,
                                     Long versionNuevaId, String etiquetaNueva,
                                     int personasConNota, boolean cambia,
                                     java.util.List<PesoAntesYDespues> etapas,
                                     java.util.List<PesoAntesYDespues> perfilIntegral) {
            this(versionAnteriorId, etiquetaAnterior, versionNuevaId, etiquetaNueva,
                    personasConNota, cambia, etapas, perfilIntegral, null);
        }
    }

    /**
     * Una fila de «Cómo pesa en esta vacante» (V95): el peso de la etapa en la versión y el que
     * tiene en esta vacante, repartido entre las etapas de su recorrido. {@code enEstaVacante}
     * vacío: la vacante no tiene esa etapa, y el panel pinta «—».
     */
    public record PesoEnEstaVacante(String codigo, String nombre, BigDecimal enLaVersion,
                                    BigDecimal enEstaVacante) {}

    /**
     * Una etapa del recorrido de la vacante (V95), en su orden: lo que pinta la barra y la fila de
     * «Etapas de esta vacante».
     *
     * @param fija       si va siempre primera y no se quita ni se mueve (el Perfil Integral)
     * @param fijaUltima si va siempre la última: se quita, pero no se mueve (la Decisión, V98)
     */
    public record EtapaDeLaVacante(String codigo, String nombre, String descripcion, boolean fija,
                                   boolean fijaUltima) {}

    /** El recorrido pedido para una vacante, en orden (V95). Ver {@code PUT /vacantes/{id}/etapas}. */
    public record CambiarEtapas(java.util.List<String> etapas) {}

    /** Un peso, antes y después. Vacío donde esa versión no lo trae. */
    public record PesoAntesYDespues(String codigo, String nombre, BigDecimal antes,
                                    BigDecimal despues) {}

    /** Lo que contesta el cambio: la versión que rige ya y a cuántas personas se recalculó. */
    public record CambioDePesosHecho(Long versionPesosId, int personasRecalculadas) {}

    /**
     * Una ciudad del catálogo, como la ve el panel: el código que se guarda y el nombre que
     * se lee (V62). Sale con nombre aunque el catálogo la haya desactivado después: lo que
     * una vacante tiene guardado se sigue viendo.
     */
    public record CiudadDeLaVacante(String codigo, String nombre) {}

    /**
     * Cuántas vacantes archivadas hay, para el botón «Archivadas (N)» de la cabecera.
     *
     * <p>Se cuenta en el servidor y no contando filas en el navegador: el número tiene que
     * poder decirse sin traerse la lista entera, y las dos vistas —la habitual y la de
     * archivadas— se filtran también aquí.
     */
    public record ConteoDeArchivadas(long archivadas) {}

    /**
     * Cómo acabó un guardado de la vacante.
     *
     * <p>Las dos cosas que el panel necesita decir y no puede deducir: si de verdad cambió
     * algo —guardar el formulario sin tocar nada es el camino más normal del mundo, y
     * merece «no había cambios que guardar» y no un «guardado» que no guardó nada— y a
     * cuánta gente le llegó el aviso, que es el mismo contador que ya da el sueldo.
     */
    public record VacanteActualizadaResponse(boolean huboCambios, int postulantesAvisados,
                                             /**
                                              * A cuántas personas se mandó volver a buscar
                                              * porque cambiaron las líneas de «Qué buscar en el
                                              * CV» (V80). 0 si no cambiaron.
                                              */
                                             int cvsABuscar) {

        public VacanteActualizadaResponse(boolean huboCambios, int postulantesAvisados) {
            this(huboCambios, postulantesAvisados, 0);
        }
    }

    /**
     * Lo que la vacante dice sobre el dinero.
     *
     * <p>{@code tipo} es {@code OCULTA}, {@code FIJA} o {@code RANGO}. Con {@code FIJA} el
     * monto va en {@code min} y {@code max} se queda vacío; con {@code OCULTA} los tres
     * campos van vacíos. Las reglas las hace cumplir {@code Remuneracion}, y también la base
     * (V55), porque un formulario no es la única forma de escribir en una tabla.
     *
     * <p>⚠️ <b>Esconder el sueldo no es un detalle de presentación.</b> Decide si quien
     * postula está obligado a declarar cuánto quiere ganar: es el trato de la V55, y las dos
     * mitades se guardan en este mismo campo.
     */
    public record RemuneracionDeLaVacante(@NotBlank String tipo, BigDecimal min,
                                          BigDecimal max, String moneda) {

        public static final RemuneracionDeLaVacante OCULTA =
                new RemuneracionDeLaVacante("OCULTA", null, null, null);
    }

    /**
     * Cambiar el sueldo de una vacante ya creada, con el motivo de por qué.
     *
     * <p>El motivo es obligatorio y no es burocracia: este cambio le deja un aviso en el
     * portal a cada persona que tiene una postulación viva, y la auditoría tiene que poder
     * contestar «¿por qué le dijimos a cuarenta candidatos que el sueldo bajó?» con algo más
     * que una marca de tiempo. Desde la V58 no sale ningún correo.
     */
    public record ActualizarRemuneracion(@NotNull RemuneracionDeLaVacante remuneracion,
                                         @NotBlank(message = "Di por qué cambia el sueldo: "
                                                 + "se les avisa a los candidatos")
                                         String motivo) {}

    /** A cuánta gente le llegó el cambio, para que el panel lo diga en voz alta. */
    public record RemuneracionActualizadaResponse(String antes, String ahora,
                                                  int candidatosAvisados) {}

    /**
     * Retirar una vacante que no debió existir, con el porqué (V60).
     *
     * <p>El motivo es obligatorio y es lo único que se pide. No es burocracia: esta acción
     * cierra las postulaciones de otras personas, les deja un aviso y no se deshace desde el
     * panel. Quien abra la auditoría dentro de un año tiene que poder contestar «¿por qué
     * desapareció esta convocatoria y por qué se cerraron sus catorce procesos?» con algo más
     * que una marca de tiempo.
     *
     * <p>El mensaje del {@code @NotBlank} es el que ve quien manda el formulario vacío: la
     * validación contesta 400 aunque el botón del panel esté apagado, porque el panel es un
     * cliente más del API.
     */
    public record EliminarVacante(
            @NotBlank(message = "Di por qué se elimina la vacante: se cierran las "
                    + "postulaciones en carrera y queda en la auditoría")
            String motivo) {}

    /**
     * Cómo acabó la eliminación, en los dos números que el panel no puede deducir.
     *
     * <p><b>Cerradas y avisadas se cuentan por separado a propósito.</b> Casi siempre son el
     * mismo número, y entonces el panel dice «se cerraron N postulaciones y se les avisó». El
     * día que un aviso falle no son el mismo, y decir que a todos se les avisó sería mentir
     * sobre lo único que el candidato puede comprobar. Un aviso que falla no deshace la
     * eliminación: se anota y se sigue.
     */
    public record VacanteEliminadaResponse(int postulacionesCerradas, int postulantesAvisados) {}

    public record GuardarRequisito(@NotBlank String descripcion, @NotBlank String regla) {}

    public record RequisitoPanel(Long id, String descripcion, String regla, boolean esActivo) {}

    public record GuardarPuesto(String codigo, @NotBlank String nombre,
                                @NotBlank String nivelPuestoCodigo, @NotBlank String familiaCodigo) {}

    // Listar puestos NO puede devolver `GuardarPuesto`: ese es el cuerpo de entrada y no
    // lleva `id`. Sin el id, quien consulte el catálogo no puede crear una vacante, que
    // pide `puestoId`. Es un contrato de salida y por eso es un record aparte.
    public record PuestoResponse(Long id, String codigo, String nombre,
                                 String nivelPuestoCodigo, String familiaCodigo,
                                 /** Desactivado desde Configuración (V64): se conserva, no se elige. */
                                 boolean esActivo) {}

    // El cuerpo de cerrar una vacante: el mismo {"motivo": "..."} de siempre. Tiene su propio
    // record y no comparte el de solicitudes para que cada dominio sea dueño de sus contratos.
    public record CerrarVacante(@NotBlank String motivo) {}

    // Qué evaluación responderá quien postule a esta vacante
    public record AsignarPlantilla(@NotNull Long plantillaEvaluacionId) {}

    // Qué versión de la prueba del puesto rendirá quien llegue a esa etapa
    public record AsignarPlantillaPrueba(@NotNull Long versionPlantillaPruebaId) {}

    /**
     * Qué se rinde en la etapa técnica y en cuánto tiempo.
     *
     * <p>`minutos` vacío = los del instrumento elegido, que es lo que hacían todas las
     * vacantes antes de que esto existiera. El valor exacto lo valida el servicio, que es
     * quien conoce los dos instrumentos.
     *
     * <p>⚠️ <b>El suelo es de cinco minutos, no de uno.</b> Estos minutos convierten
     * cualquier prueba en cronometrada, así que un uno aquí es una prueba que el barrido
     * entrega sola sesenta segundos después de que el candidato la abra. Es el mismo suelo
     * que exige publicar una versión de plantilla.
     */
    public record ElegirInstrumentoTecnico(
            @NotBlank String instrumento,
            @Min(value = 5, message = "la etapa técnica dura al menos 5 minutos")
            Integer minutos) {}

    // Encender o apagar la evaluación del banco para esta vacante. Apagada, quien postula
    // no recibe cuestionario del banco: la prueba del puesto es su única evaluación.
    public record AplicarEvaluacion(@NotNull Boolean aplica) {}

    /** «Qué responderá quien postule» (V66): SIN_EVALUACION, NIVEL o VACANTE. */
    public record ElegirOrigenPreguntas(@NotBlank String origen) {}

    /**
     * Encender o apagar el recorrido automático de esta vacante.
     *
     * <p>Encendido, la postulación viaja sola hasta que termina la prueba del puesto y solo
     * entonces espera a una persona. Apagado, cada paso lo pide alguien, que es como
     * funcionaron todas las vacantes hasta la V53.
     */
    public record ActivarCalificacionAutomatica(@NotNull Boolean activa) {}

    /**
     * La nota mínima del Perfil Integral para pasar sola a la prueba (V72).
     *
     * <p>Llega como número y no como entero a propósito: un entero se tragaría «70,5»
     * redondeándolo en silencio, y la regla es rechazarlo. Lo valida el servicio: entera y de
     * 0 a 100.
     */
    public record FijarNotaMinima(@NotNull java.math.BigDecimal notaMinima) {}

    // Qué versión de pesos rige la decisión de esta vacante. Existe para las vacantes que
    // reparten distinto —una sin banco pone todo en la prueba— sin tocar el reparto general.
    public record AsignarVersionPesos(@NotNull Long versionPesosId) {}

    // Qué texto de correo usa ESTA vacante en lugar del que el sistema mandaría.
    // `avisoCodigo` es el que se sustituye (PRUEBA_DISPONIBLE, POSTULACION_AVANZA...) y
    // `plantillaCodigo` el que sale en su lugar.
    public record AsignarPlantillaCorreo(@NotBlank String avisoCodigo,
                                         @NotBlank String plantillaCodigo) {}

    public record PlantillaCorreoDeVacante(String avisoCodigo, String plantillaCodigo) {}

    // Cuándo cierra la prueba de esta vacante, para todos. `cierraEn` vacío la quita y se
    // vuelve a contar los días de la plantilla desde que cada uno empieza.
    public record DefinirCierrePrueba(Instant cierraEn, @NotBlank String motivo) {}

    // Cuántos intentos abiertos se movieron, y cuántos se dejaron por tener fecha propia.
    public record CierrePruebaResponse(Instant cierraEn, int intentosMovidos,
                                       int intentosConPlazoPropio) {}
}
