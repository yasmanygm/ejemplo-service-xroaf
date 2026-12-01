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

La consola web está en la raíz (`/`) e incluye:

- Campo con la **URL de la API** (parámetro) y botón **Probar conexión**.
- Formulario de registro con los datos del **padre**, la **madre** y el
  **nacido**, botón de datos de ejemplo y vista previa del JSON que se enviará.
- Consulta por ID y estadísticas.
- Visor de la respuesta: estado HTTP, tiempo y JSON con formato.

## A qué API se conecta

La URL destino se resuelve así, en este orden:

1. Cabecera `X-Target-Api` de la petición (la que manda la consola web).
2. Parámetro `target` en la URL (útil con curl).
3. La configurada en `inscripciones.api.base-url`, que por defecto es
   `http://172.24.36.4:8082` y se puede cambiar con la variable de entorno
   `INSCRIPCIONES_API_URL`.

Los errores de la API (4xx/5xx) se devuelven tal cual, con su estado y su
cuerpo, para ver la respuesta real de la integración. Si la API no responde,
el servicio devuelve `502` con la URL destino y el detalle.

## Endpoints configurables

Cada ruta de la API que se integra se puede cambiar con una variable de
entorno, sin recompilar. Por defecto se usan las rutas del OpenAPI:

| Variable | Ruta por defecto | Operación |
|---|---|---|
| `INSCRIPCIONES_ENDPOINT_REGISTRAR` | `/api/inscripciones/registrar` | Registrar (POST) |
| `INSCRIPCIONES_ENDPOINT_OBTENER` | `/api/inscripciones/{id}` | Obtener por id (GET) |
| `INSCRIPCIONES_ENDPOINT_STATS` | `/api/inscripciones/stats` | Estadísticas (GET) |
| `INSCRIPCIONES_ENDPOINT_HEALTH` | `/api/health` | Estado (GET) |

En la ruta de obtener, si el valor no trae el marcador `{id}`, el servicio
le añade `/{id}` al final (por ejemplo, `/api/inscripciones` se convierte en
`/api/inscripciones/{id}`).

Ejemplo: integrar con una API que usa otras rutas:

```bash
INSCRIPCIONES_API_URL=http://172.24.36.4:8082 \
INSCRIPCIONES_ENDPOINT_REGISTRAR=/api/v2/altas \
INSCRIPCIONES_ENDPOINT_OBTENER=/api/v2/altas/{id} \
INSCRIPCIONES_ENDPOINT_STATS=/api/v2/estadisticas \
INSCRIPCIONES_ENDPOINT_HEALTH=/api/v2/estado \
java -jar inscripciones-cliente-1.0.0.jar
```

En Windows (PowerShell):

```powershell
$env:INSCRIPCIONES_ENDPOINT_REGISTRAR="/api/v2/altas"; java -jar inscripciones-cliente-1.0.0.jar
```

También se pueden pasar como argumentos al arrancar
(`--inscripciones.api.endpoints.registrar=/api/v2/altas`) o editarlas en
`application.yml` (`inscripciones.api.endpoints.*`). Al arrancar, el
servicio registra en el log las rutas que quedó usando.

Las rutas propias de este servicio (`/api/inscripciones/...`, `/api/health`)
no cambian: son las que llama la consola web. Lo configurable es a qué rutas
de la API real se traduce cada operación.

## Ejecutar

Requisitos: **JDK 17** o superior.

```bash
# Con el JAR ya compilado (incluido en el paquete):
java -jar inscripciones-cliente-1.0.0.jar

# O compilando desde el código:
./gradlew bootRun
```

Luego abre <http://localhost:8080> en el navegador.

Para apuntar a otra API por defecto al arrancar:

```bash
INSCRIPCIONES_API_URL=http://172.24.36.4:8082 java -jar inscripciones-cliente-1.0.0.jar
```

## Puerto configurable

El servicio escucha en el puerto **8080** por defecto, y la consola web se
sirve en ese mismo puerto. Se puede cambiar de tres formas (en este orden de
prioridad):

```bash
# 1. Argumento al arrancar (manda sobre todo lo demás)
java -jar inscripciones-cliente-1.0.0.jar --server.port=9090

# 2. Variable de entorno SERVER_PORT
SERVER_PORT=9090 java -jar inscripciones-cliente-1.0.0.jar
```

En Windows (PowerShell):

```powershell
$env:SERVER_PORT=9090; java -jar inscripciones-cliente-1.0.0.jar
```

```bat
:: En cmd:
set SERVER_PORT=9090 && java -jar inscripciones-cliente-1.0.0.jar
```

## Acceso desde otra máquina (no solo localhost)

Por defecto el servicio escucha en **todas las interfaces** (`0.0.0.0`), así
que se puede abrir tanto con `http://localhost:8080` como con
`http://IP_DE_LA_MAQUINA:8080` desde otro equipo de la red (el teléfono, por
ejemplo, si está en la misma Wi-Fi). La dirección de escucha se cambia con
`SERVER_ADDRESS` o con `--server.address=...`; con `127.0.0.1` el acceso
queda limitado a la propia máquina:

```bash
# Solo localhost
SERVER_ADDRESS=127.0.0.1 java -jar inscripciones-cliente-1.0.0.jar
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

3. Editando `server.port` en `src/main/resources/application.yml`.

Con el puerto cambiado, la consola se abre en `http://localhost:9090`
(o el puerto elegido).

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
# JAR resultante: build/libs/inscripciones-cliente-1.0.0.jar
```
