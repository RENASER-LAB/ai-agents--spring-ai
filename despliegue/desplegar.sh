#!/bin/bash
# Publica una version nueva. Se corre DENTRO del servidor, en /opt/renaser.
#
#   ./desplegar.sh
#
# Baja la imagen nueva, reinicia y comprueba que contesta. Si no contesta, vuelve solo a lo que
# habia antes, y termina con error igualmente: lo nuevo no quedo publicado y el CI tiene que
# verse en rojo.
#
# La BASE no vuelve atras: las migraciones que la version nueva alcanzo a aplicar se quedan.
# Cuando importa, en docs/CI-CD.md, «Si la version nueva no arranca».
#
# Se prueba con probar-desplegar.sh, sin servidor.
set -euo pipefail

# us-east-1 porque es donde estan el registro de imagenes y el broker. Si esto no coincide
# con la region real, el login «funciona» —ECR da un token para cualquier region— y el
# fallo aparece dos lineas mas abajo como «no basic auth credentials», que no menciona
# la region por ningun lado.
REGION="${REGION:-us-east-1}"
CUENTA="$(aws sts get-caller-identity --query Account --output text)"

# Lo que se espera a cada version, en segundos. Tiene que caber dos veces —la nueva y la
# vuelta— en los diez minutos que aguanta el CI. Una migracion que vaya a tardar mas se
# despliega a mano: ESPERA=1200 ./desplegar.sh
ESPERA="${ESPERA:-150}"

# A donde se vuelve si la nueva no contesta. Son dos cosas, porque un despliegue cambia las
# dos: la imagen y el .env. La imagen se apunta por su id y no por su nombre: las dos se llaman
# «latest», y al bajar la nueva el nombre pasa a ser suyo.
anterior="$(docker container inspect --format '{{.Image}}' renaser-backend 2>/dev/null || true)"
rm -f .env.anterior
if [ -n "$anterior" ] && [ -f .env ]; then cp -p .env .env.anterior; fi

devolver_env() {
  if [ -f .env.anterior ]; then mv .env.anterior .env; fi
}

# El .env tiene que ser siempre el de lo que corre. Hasta que se reinicie sigue corriendo la de
# antes, asi que si algo falla —no se puede bajar la imagen, por ejemplo— se devuelve el suyo.
trap devolver_env EXIT

imagen_del_env() { sed -n 's/^IMAGEN=//p' .env; }

# El commit con el que se construyo, que es tambien su etiqueta en ECR, y el id.
version() {
  docker image inspect --format \
    '{{with index .Config.Labels "org.opencontainers.image.revision"}}commit {{.}}, {{end}}{{.Id}}' "$1"
}

arrancar() {
  docker compose --env-file .env up -d "$@"
}

contesta() {
  echo "==> Esperando a que conteste"
  local hasta=$((SECONDS + ESPERA))
  until curl -fs --max-time 5 -o /dev/null http://localhost:8080/api/v1/portal/vacantes; do
    if [ "$SECONDS" -ge "$hasta" ]; then return 1; fi
    sleep 5
  done
}

# Las ultimas lineas de un registro, sin los «Detail:» de Postgres: llevan los datos de la fila
# que choco, y la salida de este guion acaba en el CI, que es publico. Se tapa hasta la siguiente
# linea que es del registro y no del dato, porque un dato puede traer saltos de linea.
final_del_registro() {
  local sigue='^(\tat |Location |20[0-9-]{8}T)'
  sed -E "/Detail: /,/$sigue/ {
    s/(Detail: ).*/\1(oculto: puede llevar datos de personas)/
    t
    /$sigue/!d
  }" | tail -n 60
}

# La configuracion se baja de Parameter Store en cada despliegue: es donde se edita ahora,
# desde la consola de AWS. Si el script no esta —una maquina recien creada, por ejemplo— se
# sigue con el .env que ya haya, que es como funcionaba antes y arranca igual.
if [ -f traer-env.sh ]; then
  echo "==> Trayendo la configuracion de Parameter Store"
  bash traer-env.sh
fi

echo "==> Entrando al registro"
aws ecr get-login-password --region "$REGION" \
  | docker login --username AWS --password-stdin "$CUENTA.dkr.ecr.$REGION.amazonaws.com"

echo "==> Bajando la imagen"
docker compose --env-file .env pull --quiet aplicacion
nueva="$(docker image inspect --format '{{.Id}}' "$(imagen_del_env)")"

echo "==> Reiniciando"
trap 'rm -f .env.anterior' EXIT
if arrancar && contesta; then
  echo "    arriba: $(version "$nueva")"
  docker image prune -f >/dev/null 2>&1 || true
  exit 0
fi

# De aqui para abajo se termina SIEMPRE con error. Y todo sale por la salida normal, no por la
# de error: el CI enseña las dos por separado y SSM corta la de error a los 8.000 caracteres.
echo "!! La version nueva no contesta: $(version "$nueva")"

# El registro se guarda antes de volver, porque al recrear el contenedor se borra. Si no se
# puede —el disco lleno, por ejemplo—, se vuelve igual: de ahi los «|| true».
rm -f ultimo-fallo.log || true
(umask 077; docker logs renaser-backend > ultimo-fallo.log 2>&1) || true
echo "   El final de su registro (entero, en $PWD/ultimo-fallo.log):"
final_del_registro < ultimo-fallo.log || true

if [ -z "$anterior" ]; then
  motivo="no habia ninguna version antes"
elif [ "$anterior" = "$nueva" ] && [ "$(cat .env.anterior)" = "$(cat .env)" ]; then
  motivo="es la misma imagen y la misma configuracion que ya habia, volver no cambiaria nada"
else
  echo "==> Volviendo a la de antes"
  devolver_env
  # El nombre se le devuelve a la de antes: si no, el proximo «up» a mano levantaria la rota. Y
  # --pull never porque en ECR ese nombre sigue siendo de la que acaba de fallar.
  if docker tag "$anterior" "$(imagen_del_env)" && arrancar --pull never && contesta; then
    echo "!! NO SE PUBLICO la version nueva. Sirve la de antes: $(version "$anterior")"
    exit 1
  fi
  docker logs renaser-backend 2>&1 | final_del_registro || true
  motivo="la de antes tampoco contesta"
fi

echo "!! NO SE PUBLICO la version nueva y HAY QUE ENTRAR A LA MAQUINA: $motivo."
exit 1
