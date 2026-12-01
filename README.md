# Inscripciones — servicio cliente + consola de pruebas

Servicio **Spring Boot** que consume la API de inscripciones y sirve una
**consola web de pruebas** para visualizar que la integración funciona.

La consola recibe la **URL del servicio (API) como parámetro**: tiene un campo
con la URL destino que se puede cambiar en la propia web para probar otro
ambiente sin reiniciar nada.

## Qué hace

El servicio expone los mismos endpoints de la API y actúa como cliente HTTP
de la API real:

| Método | Ruta | Qué hace |
|---|---|---|
| POST | `/api/inscripciones/registrar` | Registra una inscripción (responde 201) |
| GET | `/api/inscripciones/{id}` | Obtiene una inscripción por su ID |
| GET | `/api/inscripciones/stats` | Estadísticas de la API |
| GET | `/api/health` | Estado de la API |
| GET | `/api/config` | Configuración efectiva (URL base y rutas según los parámetros) |

Cada respuesta de las operaciones lleva la cabecera `X-Upstream-Url` con la
URL real de la API que se llamó (URL base + ruta configurada), también en
los errores propagados y en el 502. En modo X-Road lleva además el
`X-Road-Id` usado y las cabeceras que devolvió el Security Server proveedor
(`X-Road-Service`, `X-Road-Request-Hash`, `X-Road-Request-Id`,
`X-Road-Error`).

La consola web está en la raíz (`/`) e incluye:

- Campo con la **URL de la API** (parámetro) y botón **Probar conexión**.
- Panel de **configuración efectiva**: la URL base por defecto y la URL
  completa de cada operación según los parámetros con que arrancó el
  servicio (`--inscripciones.api.endpoints.*`). Cada operación muestra la
  URL real que se llamará (no la ruta interna `/api/...` de este servicio),
  y se actualiza al cambiar la URL base o el ID de la consulta.
- En modo X-Road: el panel muestra el modo, el `X-Road-Client` y el TLS
  efectivo (con aviso si se autoaceptan certificados), hay un campo editable
  para el `X-Road-UserId` del operador, y el visor muestra el `X-Road-Id`
  usado y las cabeceras que devolvió el Security Server.
- Formulario de registro con los datos del **padre**, la **madre** y el
  **nacido**, botón de datos de ejemplo y vista previa del JSON que se enviará.
- Consulta por ID y estadísticas.
- Visor de la respuesta: URL real llamada (cabecera `X-Upstream-Url`),
  estado HTTP, tiempo y JSON con formato.

## A qué API se conecta

La URL destino se resuelve así, en este orden:

1. Cabecera `X-Target-Api` de la petición (la que manda la consola web).
2. Parámetro `target` en la URL (útil con curl).
3. La configurada en `inscripciones.api.base-url`, que por defecto es
   `http://172.24.36.4:8082` y se puede cambiar con el parámetro
   `--inscripciones.api.base-url=...` del comando java.

Los errores de la API (4xx/5xx) se devuelven tal cual, con su estado y su
cuerpo, para ver la respuesta real de la integración. Si la API no responde,
el servicio devuelve `502` con la URL destino y el detalle.

## Configuración por parámetros del comando java

Toda la configuración se pasa como parámetros del comando `java`, sin
recompilar y sin variables de entorno (las antiguas variables
`INSCRIPCIONES_*` ya no tienen efecto). El comando completo, con todos los
parámetros y sus valores por defecto, es:

```bash
java -jar inscripciones-cliente-1.2.0.jar \
  --server.port=8080 \
  --server.address=0.0.0.0 \
  --inscripciones.api.base-url=http://172.24.36.4:8082 \
  --inscripciones.api.endpoints.registrar=/api/inscripciones/registrar \
  --inscripciones.api.endpoints.obtener="/api/inscripciones/{id}" \
  --inscripciones.api.endpoints.stats=/api/inscripciones/stats \
  --inscripciones.api.endpoints.health=/api/health
```

Solo hay que escribir los parámetros que se quieran cambiar; el resto toma
su valor por defecto. En Windows el comando es el mismo (PowerShell y cmd
aceptan la misma forma; basta escribirlo en una sola línea).

| Parámetro | Valor por defecto | Qué controla |
|---|---|---|
| `--server.port` | `8080` | Puerto del servicio y de la consola web |
| `--server.address` | `0.0.0.0` | Dirección de escucha (`127.0.0.1` = solo localhost) |
| `--inscripciones.api.base-url` | `http://172.24.36.4:8082` | URL de la API a consumir |
| `--inscripciones.api.endpoints.registrar` | `/api/inscripciones/registrar` | Ruta de registrar (POST) |
| `--inscripciones.api.endpoints.obtener` | `/api/inscripciones/{id}` | Ruta de obtener por id (GET) |
| `--inscripciones.api.endpoints.stats` | `/api/inscripciones/stats` | Ruta de estadísticas (GET) |
| `--inscripciones.api.endpoints.health` | `/api/health` | Ruta de estado (GET) |
| `--inscripciones.api.connect-timeout` | `5s` | Tiempo de espera de conexión |
| `--inscripciones.api.read-timeout` | `15s` | Tiempo de espera de lectura |
| `--inscripciones.api.x-road.enabled` | `false` | Activa el modo X-Road (cabeceras X-Road) |
| `--inscripciones.api.x-road.client` | *(vacío)* | `X-Road-Client`: instancia/clase/código[/subsistema] |
| `--inscripciones.api.x-road.user-id` | *(vacío)* | `X-Road-UserId` por defecto (operador) |
| `--inscripciones.api.tls.auto-accept-certificates` | `false` | Acepta el certificado del servidor sin validar (laboratorio) |
| `--inscripciones.api.tls.trust-store` | *(vacío)* | Truststore que valida al servidor |
| `--inscripciones.api.tls.trust-store-password` | *(vacío)* | Contraseña del truststore (nunca se muestra) |
| `--inscripciones.api.tls.trust-store-type` | `PKCS12` | Tipo del truststore |
| `--inscripciones.api.tls.key-store` | *(vacío)* | Keystore con el certificado cliente (mTLS) |
| `--inscripciones.api.tls.key-store-password` | *(vacío)* | Contraseña del keystore (nunca se muestra) |
| `--inscripciones.api.tls.key-store-type` | `PKCS12` | Tipo del keystore |

En la ruta de obtener, si el valor no trae el marcador `{id}`, el servicio
le añade `/{id}` al final (por ejemplo, `/api/inscripciones` se convierte en
`/api/inscripciones/{id}`).

Ejemplo: otra API, otras rutas y otro puerto:

```bash
java -jar inscripciones-cliente-1.2.0.jar --server.port=9090 --inscripciones.api.base-url=http://10.0.0.5:9000 --inscripciones.api.endpoints.registrar=/api/v2/altas --inscripciones.api.endpoints.obtener=/api/v2/altas/{id} --inscripciones.api.endpoints.stats=/api/v2/estadisticas --inscripciones.api.endpoints.health=/api/v2/estado
```

Al arrancar, el servicio registra en el log las rutas que quedó usando.

Las rutas propias de este servicio (`/api/inscripciones/...`, `/api/health`)
no cambian: son las que llama la consola web. Lo configurable es a qué rutas
de la API real se traduce cada operación.

## Modo X-Road

Con `--inscripciones.api.x-road.enabled=true` el servicio consume la API a
través de X-Road: la `base-url` pasa a ser la URL del Security Server
consumidor (`https://<SS>/r1/<instancia>/<clase>/<código>/<subsistema>/<serviceCode>`)
y cada llamada lleva las cabeceras del protocolo REST:

- `X-Road-Client`: el subsistema consumidor
  (`--inscripciones.api.x-road.client=instancia/clase/código[/subsistema]`);
  obligatorio y validado al arrancar.
- `X-Road-Id`: UUID nuevo por petición; la respuesta lo devuelve junto a
  `X-Road-Service`, `X-Road-Request-Hash`, `X-Road-Request-Id` y
  `X-Road-Error` si el SS los manda.
- `X-Road-UserId`: el usuario que inicia la acción (el operador de GD, p.
  ej. `CU85031234567`); sale de la sesión de GD — la petición puede traerlo
  en la cabecera `X-Road-UserId` y manda ese; si no, se usa
  `--inscripciones.api.x-road.user-id`; si tampoco está, no se envía. No es
  el CI del padre/madre del JSON, salvo en un portal ciudadano autenticado.

Comando completo en producción (todas las variables, anteriores y nuevas):

```bash
java -jar inscripciones-cliente-1.2.0.jar \
  --server.port=8080 \
  --server.address=0.0.0.0 \
  --inscripciones.api.base-url=https://ss-gd:8443/r1/INSTANCIA/COM/1234/Identidad/inscripciones \
  --inscripciones.api.connect-timeout=5s \
  --inscripciones.api.read-timeout=15s \
  --inscripciones.api.endpoints.registrar=/api/inscripciones/registrar \
  --inscripciones.api.endpoints.obtener="/api/inscripciones/{id}" \
  --inscripciones.api.endpoints.stats=/api/inscripciones/stats \
  --inscripciones.api.endpoints.health=/api/health \
  --inscripciones.api.x-road.enabled=true \
  --inscripciones.api.x-road.client=INSTANCIA/COM/4321/GD \
  --inscripciones.api.x-road.user-id=CU00000000000 \
  --inscripciones.api.tls.auto-accept-certificates=false \
  --inscripciones.api.tls.trust-store=/ruta/truststore.p12 \
  --inscripciones.api.tls.trust-store-password=CAMBIAR \
  --inscripciones.api.tls.trust-store-type=PKCS12 \
  --inscripciones.api.tls.key-store=/ruta/cliente-gd.p12 \
  --inscripciones.api.tls.key-store-password=CAMBIAR \
  --inscripciones.api.tls.key-store-type=PKCS12
```

En laboratorio se puede autoaceptar el certificado del SS (como
`curl -k`): `--inscripciones.api.tls.auto-accept-certificates=true` y sin
líneas `trust-store` (son alternativas; el servicio no arranca con las
dos). Autoaceptar cubre el certificado del servidor, no la identidad del
cliente: si el SS exige certificado cliente (mTLS, el modo por defecto),
deja también las líneas `key-store` con el certificado del subsistema
subido al SS. Con autoaceptar, el log y la consola avisan de que el TLS
está en modo inseguro.

## Ejecutar

Requisitos: **JDK 17** o superior.

```bash
# Con el JAR ya compilado (incluido en el paquete):
java -jar inscripciones-cliente-1.2.0.jar

# O compilando desde el código:
./gradlew bootRun
```

Luego abre <http://localhost:8080> en el navegador.

Para apuntar a otra API por defecto al arrancar:

```bash
java -jar inscripciones-cliente-1.2.0.jar --inscripciones.api.base-url=http://172.24.36.4:8082
```

## Acceso desde otra máquina (no solo localhost)

Por defecto el servicio escucha en **todas las interfaces** (`0.0.0.0`), así
que se puede abrir tanto con `http://localhost:8080` como con
`http://IP_DE_LA_MAQUINA:8080` desde otro equipo de la red (el teléfono, por
ejemplo, si está en la misma Wi-Fi). La dirección de escucha se cambia con
el parámetro `--server.address=...`; con `127.0.0.1` el acceso
queda limitado a la propia máquina:

```bash
# Solo localhost
java -jar inscripciones-cliente-1.2.0.jar --server.address=127.0.0.1
```

Si con la IP no entra pero con localhost sí, casi siempre es el cortafuegos
de la máquina donde corre el servicio. Hay que abrir el puerto:

```powershell
# Windows, PowerShell como administrador:
netsh advfirewall firewall add rule name="Inscripciones 8080" dir=in action=allow protocol=TCP localport=8080
```

```bash
# Linux con ufw:
sudo ufw allow 8080/tcp

# Linux con firewalld:
sudo firewall-cmd --add-port=8080/tcp --permanent && sudo firewall-cmd --reload
```

La IP de la máquina se ve con `ipconfig` en Windows o `hostname -I` en
Linux.

## Versionado

La versión del servicio vive en `build.gradle` (`version`) y el JAR se
nombra con ella: `inscripciones-cliente-<version>.jar`. La versión en
ejecución se ve en la consola web (encabezado y panel de configuración
efectiva), en `GET /api/config`, en el log de arranque (`Versión del
servicio: …`) y en el manifiesto del JAR (`Implementation-Version`). Cada
cambio funcional sube la versión menor (1.1.0, 1.2.0…) y cada corrección la
de parche (1.1.1…); el detalle de cada versión está en
[CHANGELOG.md](CHANGELOG.md).

## Probar con curl

```bash
# Health contra la API configurada por defecto
curl http://localhost:8080/api/health

# Health contra otra API (parámetro target)
curl "http://localhost:8080/api/health?target=http://172.24.36.4:8082"

# Registrar (cabecera X-Target-Api)
curl -X POST http://localhost:8080/api/inscripciones/registrar \
  -H "Content-Type: application/json" \
  -H "X-Target-Api: http://172.24.36.4:8082" \
  -d @ejemplo.json
```

## Estructura

```
src/main/java/cu/datys/inscripciones/cliente/
├── InscripcionesClienteApplication.java   # arranque
├── config/                                # URL destino y RestClient
├── client/InscripcionApiClient.java       # cliente HTTP de la API
├── controller/InscripcionController.java  # endpoints espejo de la API
├── dto/                                   # PersonaDto, NacidoRequest, ...
└── error/                                 # paso de errores de la API
src/main/resources/
├── application.yml                        # configuración
└── static/index.html                      # consola web de pruebas
```

## Compilar

```bash
./gradlew build        # compila, pasa las pruebas y genera el JAR
# JAR resultante: build/libs/inscripciones-cliente-1.2.0.jar
```
