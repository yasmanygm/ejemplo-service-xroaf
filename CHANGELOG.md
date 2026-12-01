# Historial de cambios

La versión vive en `build.gradle` (`version`); el JAR se nombra con ella
(`inscripciones-cliente-<version>.jar`) y la versión en ejecución se ve en la
consola web, en `GET /api/config`, en el log de arranque y en el manifiesto
del JAR. Cada cambio funcional sube la versión menor y cada corrección la de
parche.

## 1.2.0 — 2026-12-01

- **Modo X-Road**: con `--inscripciones.api.x-road.enabled=true` las llamadas
  salen hacia el Security Server consumidor (la `base-url` pasa a ser la URL
  `/r1/.../serviceCode` del SS) con las cabeceras del protocolo REST:
  `X-Road-Client` (`--inscripciones.api.x-road.client`, obligatorio y
  validado al arrancar), `X-Road-Id` (UUID nuevo por petición) y
  `X-Road-UserId` (el de la petición manda; si no viene,
  `--inscripciones.api.x-road.user-id`). Las respuestas llevan el
  `X-Road-Id` usado y las cabeceras del SS proveedor (`X-Road-Service`,
  `X-Road-Request-Hash`, `X-Road-Request-Id`, `X-Road-Error`), también en
  los errores, y la consola las muestra junto a un campo editable para el
  `X-Road-UserId` del operador.
- **TLS configurable** (HttpClient del JDK): `--inscripciones.api.tls.auto-accept-certificates=true`
  acepta el certificado del servidor sin validar (como `curl -k`, solo
  laboratorio; aviso en el log y en la consola), alternativa al
  `trust-store`/`trust-store-password`/`trust-store-type`; y
  `key-store`/`key-store-password`/`key-store-type` para el certificado
  cliente mTLS. Las contraseñas nunca se muestran en la consola ni en
  `GET /api/config`, que ahora expone también `xRoad` y `tls` efectivos.
- El modo directo queda igual que en la 1.1.0 (`x-road.enabled=false` por
  defecto).

## 1.1.0 — 2026-12-01

- **Versionado del JAR**: nombre con versión, `META-INF/build-info.properties`
  generado desde `build.gradle`, versión visible en la consola web (panel de
  configuración efectiva y encabezado), en `GET /api/config`, en el log de
  arranque y en el manifiesto (`Implementation-Version`).
- La consola web muestra las **URL reales de la API según los parámetros**:
  panel de configuración efectiva, URL por operación (se actualiza al cambiar
  la URL base o el ID) y URL llamada en el visor de respuesta. Nuevo endpoint
  `GET /api/config` y cabecera `X-Upstream-Url` en cada respuesta.
- **Configuración por parámetros del comando java**, con `application.yml`
  como definición de valores por defecto (sustituye a las variables de
  entorno): `--server.port`, `--server.address`,
  `--inscripciones.api.base-url` y `--inscripciones.api.endpoints.*`.
- **Dirección de escucha configurable** (`--server.address`, defecto
  `0.0.0.0`): acceso por IP además de localhost.
- **Endpoints de la API configurables** sin recompilar (registrar, obtener,
  stats y health; obtener sin `{id}` lo añade).
- **Puerto configurable** (`--server.port`, defecto 8080).

## 1.0.0 — 2026-12-01

- Primera versión: servicio cliente de la API de inscripciones (registrar,
  obtener, stats y health) con consola web de pruebas; URL destino por
  cabecera `X-Target-Api`, errores de la API propagados tal cual, 502 si la
  API no responde y 400 si la URL destino no es válida.
