package com.renaser.ai.ai_engine.informe.service.general;

import java.util.List;
import java.util.stream.Stream;

/** Textos bien escritos, como los que se esperan de la IA: ninguna comprobación los puede descartar. */
final class TextosDePrueba {

    private TextosDePrueba() {
    }

    /** El ejemplo de las indicaciones, los textos de la maqueta aprobada y otros con palabras que engañan. */
    static Stream<String> legitimos() {
        return Stream.of(DE_LA_MAQUETA, OTROS, COMO_LOS_DE_LA_IA).flatMap(List::stream);
    }

    private static final List<String> DE_LA_MAQUETA = List.of(
            "Postulante A eligió qué dos tiendas cubrir primero y explicó cómo atendería a las demás. "
                    + "Postulante B dejó esa decisión a gerencia.",
            "Postulante A mantuvo el nivel en todas las etapas: hizo la mejor prueba y, en los días de validación, "
                    + "ya llevaba vacantes por su cuenta. Postulante B tiene más trayectoria y entrevista mejor, pero "
                    + "le cuesta moverse sin consultar. Nadie más terminó todas las etapas, y la diferencia entre "
                    + "ambos es corta.",
            "Constante en todas las etapas. Le falta explicar los costos.",
            "Tiene más experiencia y entrevista mejor que nadie. Consulta demasiado antes de decidir.",
            "Muy buen manejo de números. Ha entrevistado poco.",
            "Conoce el rubro y sus temporadas altas. Su plan no dice cómo medir si funciona.",
            "La mejor evaluación del grupo: decide bien y lo explica con ejemplos propios.",
            "Postulante A resolvió sin ayuda lo que se movió en la simulación y lo repitió en la validación. "
                    + "Postulante B llegó a buenas respuestas, pero más tarde.",
            "Postulante B entrevista mejor y se ganó rápido a los jefes de tienda. Si el puesto va a tener equipo a "
                    + "cargo, eso pesa.",
            "Que Postulante B muestre en la entrevista una decisión difícil que tomó sin consultar.",
            "Postulante B ya terminó la validación y Postulante C todavía no. Además entrevista mejor, que es el "
                    + "centro del puesto.",
            "Postulante C escribió el informe de cierre más ordenado y armó mejor el presupuesto.",
            "La validación de Postulante C.",
            "Postulante C ya pasó por la simulación y Postulante D no. En la prueba, Postulante C dijo qué mediría y "
                    + "Postulante D no.",
            "Postulante D conoce las tiendas y sus campañas; arrancaría con menos explicación.",
            "Postulante D ya rindió la prueba y Postulante E no. Por eso va antes, aunque su evaluación sea más baja.",
            "Postulante E tiene la evaluación más alta de los cinco, con mejores ejemplos propios.",
            "que arranque sin acompañamiento", "que dirija a otras personas", "orden en los costos",
            "Su plan ya trae el primer mes resuelto, tienda por tienda.",
            "Tiene la mejor comunicación y ha dirigido procesos completos.",
            "Nadie más escribió los supuestos detrás de cada monto.",
            "Cuéntame de una contratación que salió mal. ¿Qué cambiaste después?",
            "Si aprende de sus errores o los explica por causas ajenas.",
            "Un caso real, su parte de responsabilidad y un cambio que mantuvo.",
            "Un jefe de tienda quiere contratar a alguien que no cumple el perfil. ¿Qué haces?",
            "Cómo sostiene una decisión ante alguien con más cargo.",
            "Escucha el motivo, muestra el riesgo y propone otra salida.",
            "¿Cómo llegaste al monto de tu presupuesto?", "Reconstruye las partidas y dice qué supuso.",
            "Dices que bajaste el tiempo de contratación. ¿De cuántos días a cuántos?",
            "Las dos cifras, el periodo y qué parte hizo Postulante A.",
            "Si solo pudieras hacer la mitad de tu plan, ¿qué quitarías?", "Duda en qué dejar para después.",
            "Elige rápido y explica el costo de lo que deja fuera.",
            "¿Qué dos tiendas cubrirías primero? Elige ahora.", "¿Qué hacías tú y qué hacía tu equipo?",
            "Separa su aporte sin restarle mérito al equipo.",
            "Entrevístame durante cinco minutos para este puesto.",
            "¿En qué fecha terminó tu último empleo y qué hiciste después?",
            "Una fecha clara que se pueda confirmar con un documento.",
            "¿Cuándo puedes rendir la prueba del puesto?", "Sin esa nota la comparación queda incompleta.");

    private static final List<String> OTROS = List.of(
            "Postulante B calcula mejor los costos que Postulante A.",
            "Postulante B supera a Postulante A en el CV.", "Postulante B la supera en el CV.",
            "En costos, Postulante B saca mejor nota que Postulante A.",
            "Postulante B tiene mejor nota en «Costo por contratación»: 96 frente a 88.",
            "Postulante B está por encima de Postulante A en la evaluación.",
            "El CV de Postulante B es mejor que el de Postulante A.",
            "Postulante A arma el plan más completo del grupo.",
            "Postulante A va antes por su prueba. Es la más alta del grupo.",
            "Postulante B va después de Postulante A, a 2 puntos.",
            "En su primer puesto llevó la planilla de 120 personas.",
            "En la primera semana ordena los pasos y luego publica el aviso.",
            "Entrega el informe antes de la fecha límite.", "Supera la meta de 30 días que puso la empresa.",
            "Tiene experiencia en seleccionar, contratar y capacitar personal de tienda.",
            "Explica a quién debe contratar primero la tienda.",
            "Define el indicador de rotación antes de medir.", "¿Cómo defines el perfil ideal de un cajero?",
            "Postulante A recomendó cambiar de proveedor y midió el ahorro.",
            "Hay que contratar a 12 personas en 30 días y lo ordena por tienda.",
            "Debe seguir practicando el cierre de planilla.",
            "Tiene 4 años de experiencia en selección y 20 años en ventas.",
            "Trabajó en una empresa peruana de venta a domicilio.", "Está familiarizada con la legislación peruana.",
            "Estudió enfermería y seguridad y salud en el trabajo.", "Vendió S/ 30 000 al mes en la campaña.",
            "Redujo el presupuesto de avisos a S/ 5 000 mensuales.", "Cierra la planilla de sueldos cada mes.");


    private static final List<String> COMO_LOS_DE_LA_IA = """
            Postulante B explica mejor los resultados que Postulante A.
            Postulante B entrevista mejor que Postulante A.
            Postulante B tiene más años de experiencia que Postulante A.
            Postulante B sacó 24 de 25 en costos; Postulante A, 22.
            Postulante B conoce más el rubro que Postulante A.
            No hay un criterio en el que Postulante B tenga mejor nota.
            Postulante B es más rápida para decidir que Postulante A.
            Postulante B tiene mejor nota en la evaluación que Postulante A.
            Postulante B le lleva ventaja en indicadores.
            Van casi empatadas: Postulante A sacó 2 puntos más.
            Postulante B saca la nota más alta en costos.
            Postulante B prioriza primero lo urgente.
            En la prueba, Postulante B respondió primero lo que pedía el caso.
            Postulante B lidera equipos de tienda.
            Su lugar puede cambiar cuando rinda la simulación.
            Falta su simulación, así que su lugar puede cambiar.
            Postulante B aporta más experiencia que Postulante A.
            Postulante B es mejor en costos que Postulante A.
            Lo que saque Postulante B en lo que todavía le falta.
            Que Postulante B aclare lo que tiene por verificar.
            Postulante B ganó más clientes que Postulante A.
            Postulante B tiene la mejor nota del grupo en Orientación a resultados.
            Postulante B ordena mejor sus ideas que Postulante A.
            Postulante B da ejemplos más claros que Postulante A.
            Postulante B explica con más detalle los costos.
            Postulante A tiene la nota más alta en la simulación, y Postulante B en el perfil.
            Postulante B tiene mejor CV que Postulante A.
            Postulante B tiene más nota que Postulante A en costos.
            Postulante A sacó 23 de 25 y Postulante B, 19 de 25.
            Postulante B maneja mejor el conflicto y lo demuestra con un caso.
            Postulante A atiende primero a la tienda con más faltas.
            Postulante B dejó para el final lo que Postulante A resolvió primero.
            Postulante B tiene la mejor prueba.
            Con solo 2 puntos de diferencia, casi empatan.
            Postulante B supera a Postulante A en experiencia, y Postulante A en orden.
            La diferencia más grande está en el plan de reclutamiento.
            Postulante B respondió mejor que Postulante A la pregunta del cliente.
            A Postulante B le falta la prueba; su lugar puede cambiar.
            Postulante A va antes porque su prueba es más alta.
            Postulante A va por delante gracias a la prueba.
            Postulante A respondió con pasos y plazos; Postulante B respondió en general.
            Postulante B conoce el rubro y Postulante A no.
            Postulante B ha dirigido equipos más grandes que los de Postulante A.
            Postulante B explica mejor por qué eligió cada tienda.
            En la simulación, Postulante B mantuvo la calma y Postulante A dudó.
            Ambos van casi empatados: 86,1 y 84.
            Postulante A sacó más que Postulante B en el plan y menos en costos.
            Postulante B mostró más criterio al decidir que Postulante A.
            Postulante C todavía no rinde la simulación, así que su lugar puede cambiar.
            Postulante B tiene un CV más completo que el de Postulante A.
            Postulante A propuso primero un piloto y después el resto de tiendas.
            Postulante B sabe negociar y Postulante A ordena mejor.
            Postulante B sacó mejor puntaje en la evaluación que Postulante A.
            Que en la entrevista Postulante B explique cómo decide sin consultar.
            Una respuesta con cifras propias en la próxima etapa.
            Contrató a 30 cajeros en un mes.
            ¿Cómo eliges a quién entrevistar primero?
            Selecciona por criterios y lo deja escrito.
            Explica por qué descartó a dos candidatos.
            Da una oportunidad a quien falla.
            Propone medir la rotación cada mes.
            Decide con datos y consulta solo lo necesario.
            Debe explicar cómo llegó al monto.
            Nombra a la persona que lo puede confirmar.
            Pide referencias y contrasta las fechas.
            Prepara a su equipo para la temporada alta.
            Atiende al público joven de la tienda.
            Lleva 12 años en recursos humanos.
            Cubre 12 vacantes con un presupuesto de S/ 5000.
            Trabajó en un hospital y en una clínica.
            Usó inteligencia artificial para filtrar currículums.
            Redactó la política de salud ocupacional.
            Explica con calma un problema difícil.
            Pasó de analista a coordinadora en dos años.
            Quién avanza lo decide con una rúbrica.
            Su plan sigue el orden del puesto.
            Contrata y capacita a personal de tienda.
            ¿Qué harías si un jefe te pide descartar a alguien sin motivo?
            Elige dos tiendas y explica el motivo.
            Avisa a los candidatos que no siguen.
            Un caso real en el que descartó a alguien y por qué.
            Muestra cómo decide a quién contratar.
            Sostiene su decisión con datos.
            Prioriza las tiendas con más vacantes.
            Responde primero lo urgente.
            Trabajó tres años en una tienda de Lima.
            Tiene 3 años de experiencia y dos certificados.
            Cuida el trato con las personas.
            Conoce la ley de inclusión.
            Publicó avisos en Bogotá y en Lima.
            Dirigió a 25 personas durante 2 años.
            Hizo un cuadro con el orden de las tareas.
            Entrega primero el informe y luego el anexo.
            Le da más peso al costo que al tiempo.
            Una situación en la que tuvo que decir que no.
            Explica qué haría en la primera semana.
            Entiende el puesto y lo que necesita la tienda.
            Que arranque rápido con poco apoyo.
            Publicó en tres bolsas y midió cuál trajo más candidatos.
            Bajó la rotación de 12 a 7 por ciento.
            Su CV dice que lideró un equipo de ocho personas.
            ¿Qué hiciste cuando la tienda no llegó a la meta?
            Un ejemplo con fecha, cifra y lo que aprendió.
            Le falta mostrar resultados con cifras.
            Sabe a quién consultar antes de decidir.
            Propone entrevistar a 5 candidatos por vacante.
            Cumple los plazos y avisa si se atrasa.
            Tiene la prueba más completa y clara.
            No explica cómo elegiría a los candidatos.
            Armó un plan para contratar 40 personas en un mes.
            Dice cómo recuperaría a un cliente molesto.""".lines().toList();
}
