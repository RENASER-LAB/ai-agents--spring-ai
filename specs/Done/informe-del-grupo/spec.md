# El informe general de la vacante: los 5 primeros, comparados
Estado: TERMINADO

Reescrita el 30/12/2026. Reemplaza al borrador «El informe del grupo», de noviembre.

## Objetivo
Que quien decide pueda responder en pocos minutos **a quién entrevistar o contratar primero, por
qué, y qué preguntarle**, sin abrir ficha por ficha. Es el pedido de la clienta del 13/11/2026: «¿por
qué contratar a María primero? […] y qué puntos a considerar».

Es un solo informe por vacante con los **5 primeros**. Las primeras hojas son solo para comparar; lo
demás —el perfil de cada uno, sus notas y sus respuestas— va detrás, en el mismo PDF, para no tener
que buscarlo en otro sitio. La IA explica las diferencias. **La decisión es de una persona.**

## Contexto
- Comportamiento actual:
  - Cada postulante tiene hasta tres informes: CV, evaluación y prueba del puesto. Se leen en el
    visor de Informes y se bajan en PDF. **Ninguno compara a una persona con otra.**
  - Informes ya ordena por la nota ponderada: arriba quienes tienen las tres notas (CV, evaluación
    y prueba); debajo, los demás. Si la vacante no tiene prueba, ordena por la nota del Perfil
    Integral y, a igual nota, por la del CV.
  - Esa nota ponderada solo mezcla Perfil Integral y prueba. No cuenta la Simulación ni la
    Validación, aunque la vacante las tenga y estén calificadas.
  - Cada vacante elige sus etapas. Lo habitual es Perfil Integral → Prueba → Decisión, pero puede
    haber solo Perfil Integral, y dentro de él, solo el CV.
  - Lo que quedó por verificar ya se sigue de una etapa a la siguiente.
- Pantallas o procesos afectados: el ranking de la vacante, el visor de Informes y una página nueva
  del panel con el informe general.
- Referencias existentes:
  - [Los informes por etapa](../informe-pdf-por-etapa/spec.md): el PDF, el visor y el
    redactor de textos.
  - [El seguimiento de pendientes](../seguimiento-de-pendientes-entre-etapas/spec.md) y
    [las etapas de cada vacante](../etapas-por-vacante/spec.md).
  - [La calificación con IA](../../../docs/CALIFICACION-CON-IA.md) y
    [las APIs](../../../docs/09-APIS.md), «Los informes por etapa».
  - Backend: `ServicioInformesImpl` (el orden), `ArmadoDelInforme`, `PdfDelInforme`,
    `AgenteRedactorInforme` y `PesosDelRecorrido` (cuánto pesa cada etapa en una vacante).
  - Frontend-EX: `src/panel/vacantes/informes/`, `src/panel/vacantes/Vacante.tsx` y
    `src/panel/api/informes.ts`.

## Alcance
- Incluye:
  - Una página «Informe general» en cada vacante, a la que se entra desde el ranking y desde Informes.
  - La comparación con datos, que aparece al instante y no usa IA.
  - La comparación escrita por IA, que se genera con un botón y se guarda.
  - El PDF, completo o solo con la comparación.
  - Un solo orden, por nota ponderada, igual aquí y en Informes.
- Queda fuera:
  - Comparar a más de 5 personas y el botón «Todos los que superan X».
  - Que la IA ponga notas, cambie el orden, descarte o recomiende contratar.
  - Avanzar, descartar o contratar desde esta página.
  - Un historial para consultar informes generales anteriores.
  - Cambiar el orden y la nota combinada de la tabla del ranking o de su Excel.
  - Que la IA lea el contenido de los archivos entregados. Usa la calificación que ya tienen.

## Comportamiento esperado

### Entrar y elegir
1. **Dónde está.** El botón «Informe general» sale en dos sitios y abre la misma página:
   - en el **ranking**, junto a «Ver informes», en todas las pestañas;
   - en **Informes**, en la cabecera, junto a «Descargar los de toda la vacante».

   Con menos de dos personas con nota sale desactivado: «Hacen falta al menos dos postulantes
   calificados».
2. **Quiénes entran.** Los 5 primeros por nota ponderada. Si hay menos, los que haya, desde 2. No
   entra quien ya terminó con «No continúa» o tiene la postulación cerrada. Los filtros que haya en
   el ranking no cuentan.
3. **Cambiar a alguien.** Se puede quitar a una persona y poner a otra de la lista, siempre entre 2 y
   5. «Volver a los 5 primeros» deshace los cambios. Cada persona conserva su puesto real en la
   vacante: si entra la séptima, dice «7.º». **Elegir o cambiar personas no usa IA**, ni antes ni
   después de generar: la tabla y los criterios se actualizan al instante. Solo gasta IA pulsar
   «Generar informe» o «Volver a generar».
4. **El orden.**
   - La nota ponderada cuenta **todas las etapas con nota a las que llegó la persona**: Perfil
     Integral, prueba, Simulación y Validación. El peso de las que le faltan se reparte entre las que
     tiene, y junto a su nota dice cuántas lleva: «3 de 4 etapas».
   - Primero va quien tiene más etapas calificadas; a igual número, quien tiene la ponderada más
     alta. Así no se compara como igual a quien ya rindió la prueba y a quien no.
   - A igual ponderada, decide la nota de la etapa más avanzada; después, la anterior.
   - Si la vacante solo tiene Perfil Integral, se ordena por esa nota y luego por la del CV.
   - Una vacante sin pesos configurados sigue el orden del ranking, como hoy en Informes.
   - **Informes usa esta misma regla**, para que el primero sea siempre el mismo. En las vacantes
     de Perfil Integral y prueba el orden no cambia.
5. **Se compara lo que la vacante tiene.** Una etapa que no existe no se nombra ni deja huecos:

   | La vacante tiene | Qué se compara |
   |---|---|
   | Solo CV | Los criterios del CV, la experiencia y lo que falta demostrar |
   | CV y evaluación | Lo anterior y las respuestas de la evaluación |
   | También prueba | Lo anterior, los criterios de la prueba, sus respuestas y sus entregables |
   | También Simulación o Validación | Lo anterior y sus notas por criterio, con su explicación |

   Si la etapa existe pero a alguien le falta, su casilla dice «Aún sin nota», nunca 0, y la primera
   hoja lo avisa: «A Luis le falta la prueba; su lugar puede cambiar».

### Parte 1: comparar (las primeras hojas, apaisadas)
6. **Hoja «Para decidir».** Se entiende sola, sin leer el resto:
   - los 5 en columnas y en orden, con su nota ponderada, una barra por etapa y una línea que resume a
     cada uno. La etapa que falta sale rayada en la página y «Aún sin nota» en el PDF;
   - **«Por qué va primero»**: de 2 a 4 frases;
   - **qué tan clara es la ventaja**: con 3 puntos o menos entre dos personas seguidas dice «Casi
     empatados»; con más, cuántos puntos hay;
   - los avisos que cambian la lectura: riesgos críticos, un requisito que no cumple o etapas sin
     nota.
7. **Tabla lado a lado.** Una columna por persona y una fila por dato: nota de cada etapa y cuánto
   pesa, años de experiencia, último puesto, formación, fortaleza principal, riesgo principal y
   cuántas cosas quedan por verificar. El mejor valor de cada nota va marcado.
8. **Criterio por criterio.** Los criterios de cada etapa en filas y las personas en columnas, con su
   nota y una barra. Arriba van los criterios **donde más se diferencian**. Solo se ponen juntas las
   notas del mismo criterio y la misma versión; si dos personas rindieron versiones distintas, se
   separan y se dice.
9. **Uno frente al siguiente.** Por cada par seguido (1.º y 2.º, 2.º y 3.º…): por qué va antes, en
   qué es mejor el otro y **qué podría cambiar el orden**.
10. **«Según lo que más te importe».** De 2 a 4 prioridades del puesto y quién encaja mejor en cada
    una, con su motivo. Por ejemplo: «Si necesitas que arranque sin acompañamiento: Ana». Puede
    destacar a alguien que no va primero.
11. **La misma pregunta, distintas respuestas.** Hasta 3 preguntas que respondieron todos los que
    llegaron a esa etapa, elegidas entre los criterios donde más se diferencian. Van las respuestas
    completas, una junto a otra, con lo que demostró cada una. Si no hay preguntas en común, la
    sección no sale.
12. **Guía de entrevista.** Dos preguntas iguales para todos, para poder comparar, y hasta 3 por
    persona. Cada una dice **qué duda aclara** y **qué debería tener una buena respuesta**. Salen de lo
    que quedó por verificar y de los riesgos.

### Parte 2: un capítulo por persona
13. **Resumen**, en el mismo orden: su puesto, sus notas, experiencia, puntos fuertes, puntos a
    fortalecer, riesgos críticos, lo que falta verificar, y los enlaces a su CV y sus redes. Si no cabe,
    sigue en otra hoja.
14. **Detalle de sus etapas**, justo detrás de su resumen: los informes completos que ya existen, con
    sus **preguntas, respuestas, explicación de cada nota y entregables**. De la Simulación y la
    Validación, que no tienen informe propio, van sus notas por criterio con su explicación. Así todo lo
    de una persona queda junto.

### Moverse por el PDF
15. El PDF será largo; desde cualquier hoja se llega a otra en uno o dos toques:
    - **La primera hoja es también el índice.** Arriba, las secciones de la comparación; debajo de cada
      persona, su resumen y cada etapa, con su nota y su número de página. Todo se puede pulsar.
    - **Una barra arriba en todas las demás hojas.** «Inicio» vuelve a la primera hoja; al lado están las
      secciones de la comparación y las 5 personas. En las hojas de una persona hay una segunda fila con
      su resumen y sus etapas. Lo que se está leyendo va marcado.
    - **Las notas también llevan a su detalle:** pulsar la nota de la prueba de Ana en la tabla abre ese
      informe; pulsar su nombre abre su resumen.
    - **Índice lateral del lector de PDF** (marcadores), con las secciones, las personas y sus etapas.
    - En los informes que ya existen, la barra se pone sin tapar nada; si no hay margen, la hoja se
      reduce un poco. Sus descargas por separado no cambian.
    - «Solo la comparación» lleva la misma barra, sin enlaces a personas que no están en ese archivo.
    - Impreso se entiende igual: los números de página siguen ahí.

### La IA
16. **Antes de generar** ya se ven la tabla y el criterio por criterio, que son solo datos. En el lugar
    de los textos hay un botón «Generar informe» con una línea de qué va a escribir.
17. **Al generar**, la página dice «Escribiendo la comparación…» y se puede salir y volver. El
    resultado se guarda: abrirlo o bajarlo otra vez no vuelve a gastar IA. Si se cambia a alguien,
    los textos quedan sin generar para ese grupo; al volver a un grupo ya generado con los mismos
    datos, sus textos reaparecen sin gastar.
18. **Qué escribe:** la línea de cada persona, «Por qué va primero», «Uno frente al siguiente», «Según
    lo que más te importe» y la guía de entrevista. Todo lo demás son datos, también el titular. El texto
    completo de lo que se le pide está en [las indicaciones para la IA](indicaciones-ia.md).
19. **Qué recibe:** solo lo guardado de esas personas: notas, explicaciones, experiencia, hallazgos,
    pendientes y las respuestas del paso 11. **Va sin nombres**, como «Postulante A», «Postulante B»;
    el sistema pone los nombres después. Lo que escribió el candidato viaja marcado como contenido
    ajeno, nunca como instrucción.
20. **Qué se comprueba antes de guardar.** Se descarta un texto si no señala en qué datos se basa, trae
    una cifra que no está en ellos, menciona a alguien que no está en el informe, contradice el orden,
    sale cortado o habla de edad, sexo, estado civil, hijos o nacionalidad. En su lugar va una frase
    hecha con los datos. Si no hay frase posible, el bloque no sale.
21. **Si algo cambia después** (una nota, las etapas calificadas o quiénes son los 5 primeros), el
    informe guardado **no se modifica solo**. Un aviso dice qué cambió: «Desactualizado: la prueba de
    Ana pasó de 84 a 79», con «Volver a generar». El PDF lleva el mismo aviso en la primera hoja.
22. **Si la IA falla**, está apagada o la empresa no tiene cupo, la página lo dice y ofrece reintentar.
    La comparación con datos sigue visible.

### Descargar
23. «Descargar PDF» ofrece **«Completo»**, la opción de partida, y **«Solo la comparación»** (parte 1).
    Se activa cuando el informe está generado. El archivo se llama «Informe general - <vacante> -
    <AAAA-MM-DD>.pdf».
24. Cada hoja lleva la vacante, la fecha y el número de página. La primera dice: «Este informe compara
    y explica. La decisión la toma una persona».
25. **La pretensión salarial** sale en la tabla de la página solo para quien ya puede verla. **Nunca va
    en el PDF ni a la IA**, igual que en Informes. Tampoco van en el PDF el celular, la foto, la edad,
    el sexo ni el estado civil.

## Referencia visual
- Maqueta HTML: [informe-general.html](maqueta/informe-general.html). Se abre sola en el navegador, con
  datos inventados. La barra punteada de abajo cambia de pantalla, vacante y estado; no es parte del
  diseño. Su código está en [maqueta/codigo](maqueta/codigo), como referencia para Frontend-EX.
- PDF navegables de muestra: [completo](maqueta/pdf/todas-completo.pdf),
  [solo la comparación](maqueta/pdf/todas-comparacion.pdf) y los demás casos en
  [maqueta/pdf](maqueta/pdf). El detalle de cada etapa va ahí resumido en una hoja; el real lleva los
  informes completos.
- Versión aprobada: la del 30/12/2026, aprobada por el usuario ese día.
- Capturas locales aprobadas: [maqueta/capturas](maqueta/capturas), en escritorio y móvil, más cinco
  hojas del PDF.
- Pantallas y estados relevantes:
  - la página sin generar, escribiendo, generada, desactualizada y con error;
  - cambiar a una persona de las 5;
  - una vacante con todas las etapas, otra hasta la prueba y otra solo con CV;
  - casi empatados, alguien con riesgo crítico y alguien con una etapa sin nota;
  - con 2 personas y con textos largos;
  - el PDF: «Para decidir», la tabla, criterio por criterio, la guía de entrevista y una hoja de
    persona;
  - los dos botones de entrada, en el ranking y en Informes.
- Escritorio y móvil: 1440×900 y 390×844. En el teléfono se elige a dos personas y se comparan una
  junto a otra, sin desplazamiento horizontal de la página. El PDF es A4: parte 1 apaisada y el resto
  vertical.
- Diseño existente: `DESIGN.md` de Frontend-EX (Northstar en el panel) y el PDF de los
  [informes por etapa](../informe-pdf-por-etapa/maqueta). El panel todavía no usa shadcn: sus
  componentes toman los colores y la letra del panel.
- Fidelidad requerida: el orden de las secciones, la tabla con las personas en columnas, los estados y
  los avisos. Puede adaptarse: márgenes, anchos y animaciones.

Los textos y reglas de esta spec prevalecen sobre la maqueta. Respetar el diseño existente
salvo los cambios visuales aquí definidos.

## Criterios de aceptación
- AC-01: Dada una vacante con postulantes calificados, cuando alguien con permiso abre el ranking o
  Informes, entonces ve «Informe general» en los dos y ambos abren la misma página.
- AC-02: Dada una vacante con 12 calificados, cuando se abre el informe general, entonces salen los 5
  primeros por nota ponderada, en el mismo orden que en Informes, sin contar a quienes ya no continúan.
- AC-03: Dada una vacante con Perfil Integral y prueba, cuando se compara el orden de Informes antes y
  después de este cambio, entonces es el mismo.
- AC-04: Dada una vacante con Simulación calificada, cuando se abre, entonces esa nota cuenta en la
  ponderada de quienes llegaron a esa etapa, con su peso, e Informes muestra el mismo orden. A quien no
  llegó no le resta: su nota sale de las etapas que tiene y dice «2 de 4 etapas».
- AC-05: Dada una vacante que solo califica el CV, cuando se genera el informe, entonces compara solo
  el CV y no nombra la evaluación ni la prueba.
- AC-06: Dada una persona sin nota en una etapa que la vacante sí tiene, cuando se abre, entonces su
  casilla dice «Aún sin nota», la primera hoja lo avisa y nadie recibe un 0.
- AC-07: Dado un informe sin generar, cuando se abre, entonces se ven la tabla y el criterio por
  criterio sin ninguna llamada a la IA.
- AC-08: Dado que se pulsa «Generar informe», cuando termina, entonces aparecen todos los textos del
  paso 18; al recargar o descargar siguen ahí sin otra llamada de comparación.
- AC-09: Dada la petición que recibe la IA, cuando se revisa, entonces no trae nombres, correos,
  celulares ni pretensión salarial.
- AC-10: Dada una respuesta de la IA con una cifra inventada o que pone al 2.º por delante del 1.º,
  cuando se comprueba, entonces ese texto no se guarda y sale la frase hecha con datos.
- AC-11: Dado un informe generado, cuando cambia la nota de una de sus personas, entonces la página y
  el PDF dicen qué cambió y el texto guardado sigue igual hasta volver a generar.
- AC-12: Dadas dos personas con 82 y 80 de ponderada, cuando se abre, entonces dice «Casi empatados».
- AC-13: Dada una persona cambiada por la séptima, cuando se genera, entonces la séptima aparece con
  «7.º»; no se pueden dejar menos de 2 ni más de 5. Cambiarla no hace ninguna llamada a la IA.
- AC-14: Dado el PDF completo, cuando se abre, entonces la comparación va primero y después un capítulo
  por persona: su resumen y sus informes con preguntas y respuestas completas.
- AC-15: Dado «Solo la comparación», cuando se descarga, entonces trae únicamente la parte 1.
- AC-16: Dado cualquier PDF, cuando se extrae su texto, entonces no contiene la pretensión salarial ni
  el celular, y ningún texto sale cortado con «…».
- AC-17: Dada la IA apagada, sin cupo o con un fallo, cuando se genera, entonces la página explica qué
  pasó, permite reintentar y mantiene la comparación con datos.
- AC-18: Dado un usuario al que le falta un permiso, cuando entra al panel, entonces no ve el botón y la
  petición directa recibe 403; una vacante de otra empresa o fuera de su alcance da 404.
- AC-19: Dado el informe a 1440×900 y a 390×844, cuando se abre en cada estado de la referencia
  visual, entonces cumple las capturas aprobadas y nada se sale de la pantalla.
- AC-20: Dado el PDF, cuando se pulsa cualquier enlace del índice, de la barra o de una nota, entonces
  abre la hoja correcta; todas las hojas menos la primera tienen «Inicio», los números de página del
  índice coinciden y los marcadores muestran secciones, personas y etapas.

## Casos límite y errores
- Datos vacíos o inválidos: menos de dos calificados, botón desactivado con su motivo. Un dato que
  falta dice «Sin dato»; nunca se inventa.
- Usuario sin permisos: hacen falta los permisos que ya piden el ranking y los tres informes:
  `ver_embudo`, `ver_perfil_integral`, `ver_respuestas_evaluacion` y `abrir_ficha_candidato`. El enlace
  al CV y a los entregables pide además `descargar_entregables`.
- Recarga, reintento o doble envío: hay una sola generación a la vez por vacante; un segundo pedido
  muestra la que está en curso. Volver a generar con los mismos datos y personas no gasta IA.
- Otros casos relevantes:
  - **Alguien deja de continuar después de generar:** el informe guardado se conserva y avisa.
  - **Alguien pide borrar sus datos:** se borran los informes generales donde aparece.
  - **No cumple un requisito indispensable:** conserva su puesto, con el requisito en rojo.
  - **Una nota ajustada a mano:** se usa la final, con ✎ y su motivo.
  - **Todos muy parejos:** la primera hoja lo dice en lugar de fingir una ventaja.

## Datos y compatibilidad
- Información que debe guardarse: por cada generación, la vacante, las personas y su orden, los datos
  comparados en ese momento, los textos, quién la pidió, cuándo y su ejecución de IA. Sin nombres: se
  ponen al mostrarla. La página usa la última de las personas elegidas. El PDF no se guarda. Necesita una **migración nueva**;
  hoy la última es la V100, así que sería la V101 si sigue libre al implementar.
- Comportamiento para registros existentes: funciona con vacantes y personas ya calificadas, sin
  recalificar a nadie.
- Restricciones de compatibilidad:
  - los datos guardados cubren la comparación y los resúmenes. El detalle de las etapas se arma al descargar, con su propia fecha,
    igual que hoy, y puede pedir los textos por etapa que falten, como ya hace Informes;
  - la instrucción del nuevo agente se edita desde el panel, como las demás;
  - los informes por etapa y sus descargas no cambian.

## Verificación
- Actor/rol y datos de prueba necesarios: Talento con todos los permisos, uno sin
  `ver_respuestas_evaluacion`, uno que puede ver la pretensión y un responsable de otra área. Vacantes:
  solo CV; Perfil y prueba con más de 5 personas; una con Simulación calificada; una con dos versiones
  de la prueba; y una con un solo calificado. IA simulada.
- Recorridos que deben quedar como E2E repetibles en headless:
  - entrar desde el ranking y desde Informes, generar, recargar y descargar los dos PDF;
  - cambiar a una persona y volver a los 5 primeros;
  - cambiar una nota, ver el aviso y volver a generar;
  - fallo de la IA y reintento; vacante solo con CV; usuario sin permiso.
- Riesgos que QA debe explorar con Chrome visible: textos y respuestas muy largos, doble clic al
  generar, dos personas generando a la vez, el teléfono y el tamaño y tiempo del PDF completo.
- Comparación visual de QA: los estados y tamaños de «Referencia visual» frente a las capturas
  aprobadas.
- Resultado que quiero comprobar personalmente: en una vacante real, leer solo la primera hoja y saber
  a quién entrevistar primero, por qué y con qué dudas.

## Dependencias y dudas
- Requiere: nada pendiente. Los informes por etapa, el seguimiento de pendientes y las etapas por
  vacante ya están terminados.
- Decidido con el usuario el 30/12/2026:
  - tabla con datos y comparación con IA, juntas;
  - solo los 5 primeros, sin botón «Todos los que superan X»;
  - orden por nota ponderada;
  - se comparan las etapas que tenga la vacante;
  - la Simulación y la Validación cuentan en la nota ponderada, solo para quien llegó a ellas. Cambia
    también el orden de Informes en esas vacantes;
  - se entra directo con los 5 primeros, sin una lista previa, porque se pueden cambiar sin generar
    ni gastar IA;
  - «Para decidir» muestra a los cinco en columnas;
  - las indicaciones para la IA quedan aprobadas;
  - se entra desde el ranking y desde Informes;
  - el contenido de las partes 1 y 2, la navegación del PDF y la maqueta quedan aprobados.
- Decisiones pendientes: ninguna.
