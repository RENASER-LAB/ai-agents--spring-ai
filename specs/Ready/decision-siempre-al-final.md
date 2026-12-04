# La Decisión, si está, va siempre al final
Estado: lista para implementar

Escrita el 04/12/2026 contra `origin/main` (backend con migraciones hasta la V97). Ajusta una regla
de [Cada vacante con sus etapas](../Done/etapas-por-vacante/spec.md) (V95), ya en producción.

## Objetivo

Hoy la Decisión es opcional **y se puede mover** a cualquier lugar del recorrido. Moverla al medio
no tiene sentido: la Decisión junta todas las notas para sugerir contratar o descartar. En medio
del recorrido decide con notas a medias, y si se contrata desde ahí las etapas siguientes nunca se
hacen.

Con esta spec la Decisión **sigue siendo opcional**, pero si una vacante la tiene, **va siempre
la última**: igual que el Perfil Integral va siempre primero.

Es para el equipo de Talento, que arma el recorrido en la tuerca de la vacante.

## Cómo funciona hoy

- La única regla de orden es que el Perfil Integral vaya primero: `RecorridoDeLaVacante.queFalla`
  (backend) y la marca `etapa.fija_primera` del catálogo (V95).
- En «Etapas de esta vacante» (`EtapasDeLaVacante.tsx`) la Decisión tiene activas las flechas
  Subir y Bajar, como cualquier otra.
- En producción, las 42 vacantes ya existentes tienen la Decisión al final, y las nuevas nacen con
  Perfil Integral → Prueba del puesto → Decisión. Nadie la tiene en medio.

## Qué cambia

1. **El catálogo marca la etapa que va siempre última.** Migración **V98**: columna
   `etapa.fija_ultima boolean NOT NULL DEFAULT false`, en `true` solo para `DECISION`. Igual que
   `fija_primera`, para que una etapa futura pueda marcarse sin tocar código. Como máximo una etapa
   del catálogo puede llevar la marca.
2. **El backend lo exige al guardar.** Si el recorrido pedido incluye una etapa `fija_ultima`,
   tiene que ser la última. Si no, responde 400 con «El recorrido tiene que terminar en Decisión:
   va siempre última.». Una vacante sin Decisión sigue siendo válida.
3. **El catálogo y el recorrido lo cuentan al panel**: `fijaUltima` en la etapa del catálogo, junto
   a `fijaPrimera`.
4. **El panel la fija abajo.** En «Etapas de esta vacante»:
   - la Decisión no tiene flechas y muestra «Siempre última», como el Perfil muestra «Siempre
     primera»;
   - su casilla sigue activa: se puede quitar y volver a poner;
   - al encenderla, o al encender cualquier otra etapa, la Decisión queda abajo del todo;
   - la flecha Bajar de la etapa justo encima de la Decisión queda desactivada.
5. **La ⓘ y los textos** no cambian. El rótulo «En decisión · llegaron a la última etapa» de la
   lista de vacantes vuelve a ser verdad, así que el PR #117 del frontend se cierra sin fusionar.

## Fuera de alcance

- Hacer obligatoria la Decisión.
- Tocar recorridos guardados: ninguno la tiene en medio.
- Cambiar el avance, el semáforo o «Contratar».

## Criterios de aceptación

- AC-01: un `PUT /api/v1/panel/vacantes/{id}/etapas` con la Decisión en medio responde 400 con el
  mensaje de arriba y no cambia nada.
- AC-02: el mismo PUT con la Decisión al final, o sin Decisión, se guarda como hoy.
- AC-03: tras la V98, `DECISION` es la única etapa con `fija_ultima = true`, y los recorridos
  guardados no cambian.
- AC-04: en el panel, la Decisión muestra «Siempre última», sin flechas; se puede apagar y
  encender, y al encenderla queda la última.
- AC-05: al encender o reordenar otras etapas, la Decisión sigue la última, y la etapa de encima
  no se puede bajar por debajo de ella.
- AC-06: con la vacante fija desde el primer postulante, todo sigue desactivado como hoy.

## Pruebas

- Backend: unitarias de `RecorridoDeLaVacante.queFalla` (en medio, al final, sin ella) y una de
  integración del PUT. `MigracionesSinChoqueTest` acepta la V98 (la V96 sigue reservada por el
  video de la empresa).
- Frontend: unitarias de `etapasDeLaVacante.ts` y `EtapasDeLaVacante.test.tsx`; E2E: ampliar
  `73-etapas-por-vacante.spec.ts` con AC-04 y AC-05.

## Documentación

`docs/03-ESTADOS-POSTULACION.md` («Cada vacante con sus etapas»), `docs/09-APIS.md` (el PUT y el
catálogo), `docs/05` y `docs/07` (columna nueva) en backend; `docs/PANEL.md` («Etapas de esta
vacante») en frontend, y quitar de `PENDIENTES.md` la nota del rótulo «En decisión».
