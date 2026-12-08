package com.renaser.ai.ai_engine.postulacion.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.Map;

// Los contratos con que el equipo mira y mueve una postulación.
public final class DtosPostulacion {

    private DtosPostulacion() {}

    public record FilaBandeja(Long postulacionId, String uuid, String candidato, String vacante,
                              String estado, String estadoNombre, String esperaA,
                              String grupoPrioridad, long diasSinCambio) {}

    /**
     * La ficha de una postulación, con lo que quien la abre puede hacer con ella.
     *
     * <p>{@code puedeMoverPostulacion} dice si esta petición tiene {@code mover_postulacion}.
     * No es un dato de la postulación: es una facultad de quien pregunta, y viaja aquí por
     * la misma razón que {@code puedeVerPretension} viaja en el ranking —el panel no tiene
     * ninguna otra forma de saber qué permisos trae la sesión, porque el login solo devuelve
     * el token y el id—. Sin él, la única manera de averiguar si se puede descartar a alguien
     * sería intentarlo y leer el 403: enseñar el botón a todo el mundo y que la mitad choque.
     *
     * <p>Es una pista para pintar, NUNCA la defensa: quien decide sigue siendo el
     * {@code @PreAuthorize} de la transición. Un navegador que se invente el {@code true} no
     * gana nada.
     */
    public record FichaPostulacion(Long id, String uuid, String candidato, String correo,
                                   String vacante, String estado, String estadoNombre,
                                   String grupoPrioridad, String motivoCierre,
                                   String resultadoOrgulloso, List<String> enlaces,
                                   Long archivoCvId, Instant creadoEn, Instant movidoEn,
                                   boolean puedeMoverPostulacion,
                                   /**
                                    * Lo que pidió al postular AQUÍ, ya escrito («S/ 3 800»).
                                    *
                                    * <p>⚠️ <b>Solo con el permiso {@code ver_pretension}; sin
                                    * él viaja vacío.</b> El mismo trato que en el ranking y
                                    * que en el perfil: la V36 lo dejó escrito — si apareciera
                                    * junto a la nota para todo el mundo, pesaría en la
                                    * decisión, que es justo lo que se evita.
                                    *
                                    * <p>Está aquí porque esta es la pantalla donde se decide
                                    * sobre UNA persona, y decidir sin saber si su cifra entra
                                    * en el presupuesto es descubrirlo en la llamada.
                                    */
                                   String pretensionDeclarada,
                                   /**
                                    * Por qué no hay pretensión, cuando no la hay.
                                    *
                                    * <p>Tres motivos y solo uno es verdad cada vez: no tienes
                                    * permiso, esta vacante no publicaba su sueldo —y entonces
                                    * a nadie se le exigió—, o de verdad no la declaró. Un
                                    * hueco a secas se lee siempre como el tercero, que es el
                                    * único que acusa al candidato.
                                    */
                                   String porQueSinPretension,
                                   /**
                                    * Si quien mira puede contratar desde aquí (V64): la decisión
                                    * en verde, con decidir_contratacion la primera vez o
                                    * cambiar_decision si ya hubo una, y la postulación sin
                                    * terminar. Una pista para pintar, como los demás.
                                    */
                                   boolean puedeContratar,
                                   /** La ficha de colaborador que salió de aquí, para quien puede verla. */
                                   Long colaboradorId,
                                   /** Contratado, sin ficha todavía, y quien mira puede darla de alta. */
                                   boolean puedeDarDeAlta,
                                   /** Ya tiene ficha y quien mira puede abrirla. */
                                   boolean puedeVerColaborador,
                                   /**
                                    * Por qué espera en «por confirmar» en vez de haber pasado
                                    * sola a la prueba, cuando la razón es su nota (V72): «Nota
                                    * 58,20: no llega a la mínima de la vacante (60)» o «Sin nota
                                    * completa: revisa el Perfil Integral». Vacío en cualquier
                                    * otro caso. Escrito aquí y no en el panel por lo mismo que
                                    * {@code porQueSinPretension}: la regla vive en un solo sitio.
                                    */
                                   String porQueEsperaElPase,
                                   /**
                                    * Si quien mira puede reabrirla: no continúa por un
                                    * requisito indispensable que el candidato no marcó al
                                    * postular, su vacante sigue publicada y quien mira puede
                                    * mover postulaciones de esa vacante. Una pista para pintar
                                    * el botón «Reabrir», como las demás; la defensa es el
                                    * endpoint de la reapertura.
                                    */
                                   boolean puedeReabrir) {}

    public record PasoHistorial(String estadoAnterior, String estadoNuevo, Long usuarioId,
                                boolean fueElSistema, boolean fuePorLote, String motivo,
                                Instant ocurridaEn) {}

    /**
     * Corregir el correo o el telefono que la IA leyo mal del curriculum.
     *
     * <p>Los dos van opcionales y se cambia solo lo que llegue: casi siempre falla uno de los
     * dos, y obligar a reescribir el bueno es una invitacion a estropearlo.
     *
     * <p>El motivo es obligatorio y no es burocracia: esto pisa un dato que vino del
     * curriculum de una persona. Si alguien pregunta despues por que su correo dice otra cosa,
     * la respuesta tiene que estar escrita.
     */
    /** El contacto de una ficha, tal como queda tras corregirlo. */
    public record ContactoDelCandidato(Long postulacionId, String nombre,
                                       String email, String telefono) {}

    public record CorregirContacto(
            @Email(message = "Eso no parece un correo")
            @Size(max = 320, message = "El correo es demasiado largo")
            String email,
            @Size(max = 40, message = "El telefono es demasiado largo")
            String telefono,
            @NotBlank(message = "Corregir un dato del curriculum exige un motivo escrito")
            String motivo) {}

    /**
     * Mover una postulación a mano.
     *
     * <p>{@code avisar} nulo significa avisar: es el comportamiento de siempre y el que tiene
     * que salir cuando quien llama no dijo nada. Solo un {@code false} explícito calla el
     * correo, y entonces queda escrito que no se avisó —en el motivo y en la auditoría—, porque
     * si no, un descarte silencioso y uno normal se leen igual seis meses después.
     */
    public record Transicionar(@NotBlank String estadoDestino,
                               @NotBlank String motivo,
                               String motivoCierre,
                               Boolean avisar) {}

    public record ConfirmarAvance(@NotBlank String motivo) {}

    /**
     * Reabrir una evaluación. Sin días desde la V78: queda abierta hasta que la vacante se
     * cierre, como cualquier evaluación del Perfil Integral.
     */
    public record ReabrirEvaluacion(@NotBlank String motivo) {}

    /**
     * Reabrir una postulación cerrada por un requisito indispensable no marcado. El motivo es
     * obligatorio: queda en el historial de la ficha y en la auditoría.
     */
    public record ReabrirPorRequisito(@NotBlank String motivo) {}

    /** La postulación ya reabierta: el estado en que quedó y su nombre, para pintarlo sin otra vuelta. */
    public record PostulacionReabierta(Long id, String estado, String estadoNombre) {}

    public record ConteoEmbudo(Map<String, Long> porEstado) {}

    /**
     * Por donde bajarse un archivo sin pasar por el backend.
     *
     * @param url      enlace firmado: sirve para este archivo y nada mas
     * @param expiraEn a partir de aqui deja de funcionar. Es corto a proposito: el enlace
     *                 no vuelve a preguntar quien eres, asi que es tan secreto como el
     *                 propio curriculum
     * @param nombre   como llamarlo al guardarlo
     */
    public record EnlaceArchivo(String url, Instant expiraEn, String nombre) {}
}
