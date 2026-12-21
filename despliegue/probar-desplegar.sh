#!/usr/bin/env bash
#
# Prueba desplegar.sh sin servidor, sin Docker y sin AWS. Tarda un segundo; el CI la corre en
# «análisis estático».
#
#   bash despliegue/probar-desplegar.sh                # el desplegar.sh de esta carpeta
#   bash despliegue/probar-desplegar.sh otro/guion.sh  # otro, para comparar
#
# docker, curl y aws son de mentira. El docker recuerda que imagen tiene cada nombre y cual
# corre en el contenedor, y el curl contesta segun la que corra: lo que se comprueba es COMO
# QUEDA el servicio, no que se hayan escrito unas ordenes concretas.
set -uo pipefail

AQUI="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
GUION="$(realpath "${1:-$AQUI/desplegar.sh}")"
NOMBRE="registro.example/ai-engine:latest"

export MUNDO
MUNDO="$(mktemp -d)"
trap 'rm -rf "$MUNDO"' EXIT
mkdir "$MUNDO/bin"

cat > "$MUNDO/bin/docker" <<'DOCKER'
#!/usr/bin/env bash
set -euo pipefail
cd "$MUNDO"

imagen_de() { awk -v n="$1" '$1 == n { print $2 }' nombres; }
nombrar() { awk -v n="$1" '$1 != n' nombres > n.tmp; echo "$1 $2" >> n.tmp; mv n.tmp nombres; }
del_env() { sed -n 's/^IMAGEN=//p' renaser/.env; }

case "$*" in
  login*)
    cat > /dev/null ;;
  "compose --env-file .env pull"*)
    [ "$(del_env)" = "$(cut -d' ' -f1 ecr)" ] || { echo "manifest unknown" >&2; exit 1; }
    nombrar $(cat ecr)
    cut -d' ' -f2 ecr >> disco ;;
  "compose --env-file .env up -d"*)
    id="$(imagen_de "$(del_env)")"
    echo "$id" > contenedor
    cp renaser/.env configuracion
    ! grep -qx "$id" no-suben ;;
  *logs*renaser-backend | *logs*aplicacion)
    seq -f 'linea %g' 1 100
    printf '  Detail: Failing row contains (Ana Prueba, vive en\nLima, 999888777).\n\tat org.postgresql\n'
    echo "ultima linea de $(cat contenedor)" ;;
  "container inspect"*)
    cat contenedor 2>/dev/null || { echo "No such container" >&2; exit 1; } ;;
  "image inspect"*)
    id="$(imagen_de "${*: -1}")"
    grep -m1 -x "${id:-${*: -1}}" disco ;;
  "tag "*)
    grep -qx "$2" disco || { echo "No such image: $2" >&2; exit 1; }
    nombrar "$3" "$2" ;;
  "image prune -f")
    { cut -d' ' -f2 nombres; cat contenedor; } > en-uso
    grep -xFf en-uso disco > d.tmp || true
    mv d.tmp disco ;;
  *)
    echo "docker de mentira: no se que es «$*»" >&2; exit 99 ;;
esac
DOCKER

cat > "$MUNDO/bin/curl" <<'CURL'
#!/usr/bin/env bash
cd "$MUNDO"
id="$(cat contenedor 2>/dev/null)" || exit 7
falta="$(cat tarda)"
if [ "$falta" -gt 0 ]; then echo $((falta - 1)) > tarda; exit 56; fi
grep -qx "$id" sanas && ! grep -qx "$id" no-suben && ! grep -qx "WHATSAPP_MODO=roto" configuracion
CURL

cat > "$MUNDO/bin/aws" <<'AWS'
#!/usr/bin/env bash
echo "de-mentira"
AWS

printf '#!/bin/sh\n' > "$MUNDO/bin/sleep"
chmod +x "$MUNDO"/bin/*

# De donde parte cada caso: sirve «vieja», en ECR espera «nueva» y las dos arrancan bien.
caso() {
  echo "· $1"
  ( cd "$MUNDO" && rm -rf renaser && mkdir renaser
    printf 'IMAGEN=%s\nWHATSAPP_MODO=apagado\n' "$NOMBRE" > parametros
    cp parametros renaser/.env
    echo 'cp ../parametros .env' > renaser/traer-env.sh
    cp renaser/.env configuracion
    echo "$NOMBRE nueva" > ecr
    echo "$NOMBRE vieja" > nombres
    echo vieja > contenedor
    echo vieja > disco
    printf 'vieja\nnueva\n' > sanas
    : > no-suben
    echo 0 > tarda )
}

desplegar() {
  ( cd "$MUNDO/renaser" && PATH="$MUNDO/bin:$PATH" ESPERA="${1:-0}" bash "$GUION" ) \
    > "$MUNDO/salida" 2>&1
  codigo=$?
}

fallos=0
es() {
  [ "$2" = "$3" ] && return
  echo "    MAL · $1: se esperaba «$2» y hay «$3»"
  fallos=$((fallos + 1))
}
dice() { es "la salida dice «$1»" si "$(grep -qF -- "$1" "$MUNDO/salida" && echo si || echo no)"; }
calla() { es "la salida dice «$1»" no "$(grep -qF -- "$1" "$MUNDO/salida" && echo si || echo no)"; }

# Como queda al terminar: que imagen corre y si hay servicio. Y siempre, que el .env la nombre a
# ella y sea el suyo: si no, el siguiente «docker compose up» a mano levantaria otra cosa.
queda() {
  local del_env
  del_env="$(sed -n 's/^IMAGEN=//p' "$MUNDO/renaser/.env")"
  es "corre" "$1" "$(cat "$MUNDO/contenedor")"
  es "el servicio esta" "$2" "$("$MUNDO/bin/curl" && echo arriba || echo caido)"
  es "la imagen que nombra el .env" "$1" \
    "$(awk -v n="$del_env" '$1 == n { print $2 }' "$MUNDO/nombres")"
  es "el .env es el de lo que corre" si \
    "$(cmp -s "$MUNDO/renaser/.env" "$MUNDO/configuracion" && echo si || echo no)"
  es "copias del .env, que lleva claves, olvidadas" 0 \
    "$(find "$MUNDO/renaser" -name '.env?*' | wc -l)"
}

caso "La nueva contesta: se queda, y la vieja se limpia"
desplegar
es "termina con" 0 "$codigo"
queda nueva arriba
es "imagenes en disco" nueva "$(cat "$MUNDO/disco")"

caso "La nueva tarda en contestar: se la espera, no se vuelve"
echo 5 > "$MUNDO/tarda"
desplegar 150
es "termina con" 0 "$codigo"
queda nueva arriba

caso "La nueva no contesta: vuelve la de antes, y aun asi termina con error"
echo vieja > "$MUNDO/sanas"
desplegar
es "termina con" 1 "$codigo"
queda vieja arriba
dice "NO SE PUBLICO la version nueva"
dice "Sirve la de antes: vieja"
dice "ultima linea de nueva"
dice "at org.postgresql"
calla "Ana Prueba"
calla "999888777"
es "el registro entero, guardado" 104 "$(cat "$MUNDO/renaser/ultimo-fallo.log" 2>/dev/null | wc -l)"

caso "El registro de la que fallo no se puede guardar: se vuelve igual"
echo vieja > "$MUNDO/sanas"
mkdir "$MUNDO/renaser/ultimo-fallo.log"
desplegar
es "termina con" 1 "$codigo"
queda vieja arriba
dice "Sirve la de antes: vieja"

caso "La nueva ni llega a levantarse: tambien se vuelve"
echo nueva > "$MUNDO/no-suben"
desplegar
es "termina con" 1 "$codigo"
queda vieja arriba
dice "Sirve la de antes: vieja"

caso "Lo que rompe es la configuracion, con la misma imagen: vuelve la configuracion de antes"
echo "$NOMBRE vieja" > "$MUNDO/ecr"
sed -i 's/apagado/roto/' "$MUNDO/parametros"
desplegar
es "termina con" 1 "$codigo"
queda vieja arriba
dice "Sirve la de antes: vieja"

caso "Misma imagen y misma configuracion: no hay a que volver, y lo dice"
echo "$NOMBRE vieja" > "$MUNDO/ecr"
: > "$MUNDO/sanas"
desplegar
es "termina con" 1 "$codigo"
queda vieja caido
dice "HAY QUE ENTRAR A LA MAQUINA"
dice "volver no cambiaria nada"

caso "Maquina recien creada, sin version anterior: no hay a que volver, y lo dice"
rm "$MUNDO/contenedor"
: > "$MUNDO/nombres"; : > "$MUNDO/disco"; : > "$MUNDO/sanas"
echo "IMAGEN=la-que-puso-alguien-a-mano" > "$MUNDO/renaser/.env"
desplegar
es "termina con" 1 "$codigo"
queda nueva caido
dice "HAY QUE ENTRAR A LA MAQUINA"
dice "no habia ninguna version antes"

caso "La de antes tampoco contesta: se queda puesta y pide a una persona"
: > "$MUNDO/sanas"
desplegar
es "termina con" 1 "$codigo"
queda vieja caido
dice "HAY QUE ENTRAR A LA MAQUINA"
dice "la de antes tampoco contesta"
calla "Sirve la de antes"

caso "No se puede bajar la imagen: lo que sirve no se toca"
sed -i 's/latest/no-existe/' "$MUNDO/parametros"
desplegar
es "termina con error" si "$([ "$codigo" -ne 0 ] && echo si || echo no)"
queda vieja arriba

echo
if [ "$fallos" -gt 0 ]; then
  echo "$fallos comprobaciones en rojo."
  exit 1
fi
echo "Todo en verde."
