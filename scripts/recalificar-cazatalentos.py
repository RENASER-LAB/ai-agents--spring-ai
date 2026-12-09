#!/usr/bin/env python3
"""Vuelve a calificar las respuestas abiertas de los bancos CAZATALENTOS (los del nivel, metodo
CRITERIOS: Supervision y Operativo) con el formato de C1 sin fecha ni lugar (08/12/2026).

PARA QUE EXISTE
---------------
El formato anterior pedia, para C1, un caso "con momento y lugar identificables" y ante la duda
lo daba por ausente; sin C1 la respuesta vale 0. Asi salieron ceros a respuestas con un caso real
pero sin fecha, y a las hipoteticas o de metodo, que no piden un caso. El formato nuevo vale para
lo que se califique desde el despliegue; esto rehace lo de antes, pero SOLO de quien sigue en curso
en una vacante abierta que rinde el banco de su nivel y donde no se contrato a nadie (las vacantes
cerradas quedan como historia: sus notas sostienen decisiones ya tomadas).

TRES MODOS
----------
- Sin nada (prueba): lista a quien alcanza, quien ya esta al dia y cuantas llamadas costaria.
  No llama a la IA ni cambia nada.
- --simular: llama a la IA persona a persona y apunta, para cada una, sus notas antes y despues,
  SIN guardar nada (el backend hace la cuenta y la deshace). Cuesta lo mismo que de verdad.
- --confirmar: lo mismo, guardando. Se guardan las notas de las respuestas, la nota del Perfil
  Integral y el grupo. NADIE CAMBIA DE ETAPA: ni transiciones, ni pase automatico, ni correos ni
  WhatsApp (salen de las transiciones). Lo ajustado a mano no se pisa. Queda en la auditoria.

Una llamada por persona (~45 s, hasta ~80; el proxy corta a los 120). Con deepseek-flash, unos
0,006 USD por llamada: ~50 personas son ~0,30 USD por pasada (simular y confirmar, ~0,60).
Cuenta para el tope mensual de IA de cada empresa.

Se puede cortar y repetir: lo apuntado en el informe (--informe, JSONL) no se vuelve a pedir en
el mismo modo, y en el modo real el backend devuelve AL_DIA sin llamar a la IA a quien ya se
recalifico con el formato vigente. Un fallo con uno no frena a los demas.

Lo pide la plataforma (permiso administrar_plataforma y ser de la organizacion plataforma).

    # local con el dev-login (por defecto se apunta al backend local, el 8081)
    python3 scripts/recalificar-cazatalentos.py --usuario UID_DE_PLATAFORMA
    python3 scripts/recalificar-cazatalentos.py --usuario UID --simular --limite 3

    # produccion: hay que decirlo a proposito
    export RENASER_PANEL_CORREO='tu-cuenta@renaser.pe'
    export RENASER_PANEL_CLAVE='...'
    python3 scripts/recalificar-cazatalentos.py --api https://34-196-100-108.nip.io
    python3 scripts/recalificar-cazatalentos.py --api https://34-196-100-108.nip.io --simular
    python3 scripts/recalificar-cazatalentos.py --api https://34-196-100-108.nip.io --confirmar

    # solo algunas vacantes, o solo quien sigue en el Perfil Integral
    ... --vacantes 33,38 --solo-en-perfil
"""

import argparse
import json
import os
import sys
import time
import urllib.error
import urllib.request

RUTA = "/api/v1/panel/plataforma/recalificacion-cazatalentos"
COSTE_POR_LLAMADA = 0.006  # USD, media de las llamadas CRITERIOS del EVALUADOR con deepseek-flash
TERMINADOS = {"simular": {"SIMULADA"}, "confirmar": {"APLICADA", "AL_DIA"}}


def llamar(api, metodo, ruta, token=None, cuerpo=None, espera=60):
    datos = json.dumps(cuerpo).encode() if cuerpo is not None else None
    peticion = urllib.request.Request(api + ruta, data=datos, method=metodo)
    if datos is not None:
        peticion.add_header("Content-Type", "application/json")
    if token:
        peticion.add_header("Authorization", "Bearer " + token)
    try:
        with urllib.request.urlopen(peticion, timeout=espera) as respuesta:
            texto = respuesta.read().decode()
            return respuesta.status, (json.loads(texto) if texto.strip() else None)
    except urllib.error.HTTPError as error:
        return error.code, error.read().decode()[:500]
    except (urllib.error.URLError, TimeoutError) as error:
        return 0, str(getattr(error, "reason", error))


def entrar(args):
    if args.token:
        return args.token
    if not args.usuario:
        correo = os.environ.get("RENASER_PANEL_CORREO")
        clave = os.environ.get("RENASER_PANEL_CLAVE")
        if not (correo and clave):
            sys.exit("El panel pide correo y contrasena (o --usuario para el dev-login local):\n"
                     "    export RENASER_PANEL_CORREO='tu-cuenta@renaser.pe'\n"
                     "    export RENASER_PANEL_CLAVE='...'")
        codigo, sesion = llamar(args.api, "POST", "/api/v1/panel/auth/login", None,
                                {"correo": correo, "contrasena": clave})
        if codigo != 200:
            sys.exit(f"No se pudo entrar como «{correo}»: HTTP {codigo} {sesion}")
        return sesion["token"]
    codigo, sesion = llamar(args.api, "POST", "/api/v1/panel/auth/dev-login", None,
                            {"usuarioRenaserOsId": args.usuario})
    if codigo != 200:
        sys.exit(f"No se pudo entrar como «{args.usuario}»: {sesion}")
    return sesion["token"]


def ya_hechas(informe, modo):
    """Las postulaciones que el informe ya da por terminadas en este modo."""
    hechas = set()
    if not os.path.exists(informe):
        return hechas
    with open(informe, encoding="utf-8") as f:
        for linea in f:
            try:
                fila = json.loads(linea)
            except ValueError:
                continue
            if fila.get("modo") == modo and fila.get("resultado") in TERMINADOS[modo]:
                hechas.add(fila["postulacionId"])
    return hechas


def nota(foto):
    if not foto:
        return "-"
    return f"{foto.get('notaPerfil')} ({foto.get('grupo') or 'sin grupo'})"


def ceros(foto):
    if not foto:
        return "-"
    return sum(1 for r in foto.get("respuestas", []) if r.get("puntaje") is not None
               and float(r["puntaje"]) == 0)


def main():
    opciones = argparse.ArgumentParser(description=__doc__,
                                       formatter_class=argparse.RawDescriptionHelpFormatter)
    opciones.add_argument("--api", default=os.environ.get("RENASER_BACKEND", "http://localhost:8081"),
                          help="el backend (por defecto el local, 8081; el 8080 es Adminer)")
    opciones.add_argument("--usuario", help="usuarioRenaserOsId para el dev-login local")
    opciones.add_argument("--token", default=os.environ.get("RENASER_TOKEN"),
                          help="token Bearer de un usuario de la plataforma")
    opciones.add_argument("--vacantes", help="solo estas vacantes: ids separados por comas")
    opciones.add_argument("--solo-en-perfil", action="store_true",
                          help="solo a quien sigue en el Perfil Integral (no a quien ya avanzo)")
    opciones.add_argument("--limite", type=int, help="como mucho estas personas en esta pasada")
    modo = opciones.add_mutually_exclusive_group()
    modo.add_argument("--simular", action="store_true",
                      help="llamar a la IA y apuntar antes/despues sin guardar nada")
    modo.add_argument("--confirmar", action="store_true", help="recalificar de verdad")
    # Fuera del repositorio a proposito: lleva notas de personas reales y no debe acabar en git.
    opciones.add_argument("--informe",
                          default=os.path.expanduser("~/recalificacion-cazatalentos.jsonl"),
                          help="JSONL con el antes y el despues de cada persona (para retomar)")
    args = opciones.parse_args()

    ruta, ids = RUTA, []
    if args.vacantes:
        ids = [v.strip() for v in args.vacantes.split(",") if v.strip()]
        if not ids or not all(v.isdigit() for v in ids):
            sys.exit(f"--vacantes son ids separados por comas, no «{args.vacantes}»")
        ruta = f"{RUTA}?vacantes={','.join(ids)}"
    token = entrar(args)

    codigo, lista = llamar(args.api, "GET", ruta, token)
    if codigo != 200:
        sys.exit(f"No se pudo leer la lista: HTTP {codigo} {lista}")
    candidatas = lista["candidatas"]
    fuera = {c["vacanteId"] for c in candidatas} - {int(v) for v in ids}
    if ids and fuera:
        sys.exit(f"El backend devolvio vacantes que no pediste ({sorted(fuera)}): no se sigue.")
    if args.solo_en_perfil:
        candidatas = [c for c in candidatas if c["sigueEnElPerfil"]]

    por_hacer = [c for c in candidatas if c["situacion"] == "POR_RECALIFICAR"]
    print(f"Alcanza a {len(candidatas)}: por recalificar {len(por_hacer)} · al dia "
          f"{sum(c['situacion'] == 'AL_DIA' for c in candidatas)} · en marcha "
          f"{sum(c['situacion'] == 'EN_MARCHA' for c in candidatas)}")
    for c in candidatas:
        print(f"  - postulacion {c['postulacionId']} · {c['vacante']} ({c['vacanteId']}) · "
              f"{c['estado']} · nota {c['notaPerfil']} ({c['grupo'] or 'sin grupo'}) · "
              f"{c['abiertas']} abiertas · {c['situacion']}")

    nombre = "simular" if args.simular else "confirmar" if args.confirmar else None
    if nombre is None:
        print(f"\nCoste estimado: {len(por_hacer)} llamadas, ~{len(por_hacer) * COSTE_POR_LLAMADA:.2f} "
              "USD por pasada. Nada pedido: --simular para ver el antes y el despues sin guardar, "
              "--confirmar para guardar.")
        return 0

    hechas = ya_hechas(args.informe, nombre)
    pendientes = [c for c in por_hacer if c["postulacionId"] not in hechas]
    if args.limite is not None:
        pendientes = pendientes[:args.limite]
    print(f"\n{'Simulando' if args.simular else 'Recalificando'} a {len(pendientes)} "
          f"(ya en el informe: {len(hechas)}) · ~{len(pendientes) * COSTE_POR_LLAMADA:.2f} USD")
    os.makedirs(os.path.dirname(args.informe) or ".", exist_ok=True)

    fallos = 0
    with open(args.informe, "a", encoding="utf-8") as informe:
        for i, c in enumerate(pendientes, 1):
            pid = c["postulacionId"]
            sufijo = "/simulacion" if args.simular else ""
            inicio = time.monotonic()
            codigo, r = llamar(args.api, "POST", f"{RUTA}/{pid}{sufijo}", token, espera=180)
            segundos = round(time.monotonic() - inicio)
            if codigo != 200:
                r = {"postulacionId": pid, "resultado": "FALLIDA", "motivo": f"HTTP {codigo} {r}"}
            if r["resultado"] not in TERMINADOS[nombre]:
                fallos += 1
            r.update({"modo": nombre, "vacanteId": c["vacanteId"], "segundos": segundos})
            informe.write(json.dumps(r, ensure_ascii=False) + "\n")
            informe.flush()
            print(f"  [{i}/{len(pendientes)}] postulacion {pid}: {r['resultado']} · "
                  f"nota {nota(r.get('antes'))} -> {nota(r.get('despues'))} · ceros "
                  f"{ceros(r.get('antes'))} -> {ceros(r.get('despues'))} · {segundos}s"
                  + (f" · {r['motivo']}" if r.get("motivo") else ""))

    print(f"\nInforme en {args.informe}. Fallos: {fallos} (vuelven a salir: repite el comando).")
    return 1 if fallos else 0


if __name__ == "__main__":
    raise SystemExit(main())
