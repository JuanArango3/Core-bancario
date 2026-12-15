# Core Bancario
[GitHub](https://github.com/JuanArango3/Core-bancario) \
API Gateway y microservicios desplegados en https://corebancario.jmarango.lat \
`GET https://corebancario.jmarango.lat/api/clientes/e3c87d35-fcc3-4354-be61-eae6289b7e15` por ejemplo

## Features


| Funcionalidad | Estado |
|---|---|
| F1: CRUD de Cliente, CRU de Cuenta y Movimiento | Cliente: CRUD completo (la eliminación es lógica). Cuenta: abrir, consultar y cambiar estado. Movimiento: registrar y consultar; [no se actualiza, por decisión de diseño](#Decisiones) |
| F2: Registro de movimientos y actualización de saldo | `POST /api/movimientos`: valores positivos (depósito) y negativos (retiro) |
| F3: "Saldo no disponible" | Respuesta `422` con ese mensaje en `detail` |
| F4: Reporte de estado de cuenta (`/reportes`) | `GET /api/reportes`: cuentas del cliente con sus saldos y el detalle de movimientos del período, en JSON |
| F5: Prueba unitaria de la entidad Cliente | `ClienteTest` |
| F6: Prueba de integración | `ClienteApiIT`, `CuentaApiIT`, `MovimientoApiIT`, `ReporteApiIT` y tests de persistencia con Testcontainers |
| F7: Despliegue en contenedores | Todo el stack en `docker compose`|
| Comunicación asíncrona entre microservicios | ms-clientes publica los eventos de cliente en Kafka y ms-cuentas los consume para mantener una réplica local de los clientes |

## Entregables

-  `BaseDatos.sql`: docker-compose ejecuta el script inicial; flyway aplica las migraciones de cada servicio.
- Colección de Postman: [core-bancario](postman/core-bancario.postman_collection.json), con clientes, cuentas,
  movimientos y reportes a través del gateway. Guarda sola los identificadores que va creando, así que se puede ejecutar
  entera con el Collection Runner o petición a petición.

### Stack

Java 21 · Spring Boot 4.2 · Spring Cloud Gateway · PostgreSQL 18 · Flyway ·
Kafka · JUnit · Mockito · AssertJ · Testcontainers · ArchUnit · Lombok

## Cómo ejecutarlo

```bash
docker compose up --build -d
```

### Variables de entorno

| Variable | Por defecto | Uso |
|---|---|---|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Postgres local | Conexión a la base de datos de cada servicio |
| `KAFKA_BOOTSTRAP_SERVERS` | `localhost:9092` | Broker de Kafka |
| `ZONA_HORARIA` | `America/Bogota` | Zona horaria del negocio (define qué día es "hoy") |
| `CLIENTES_URL`, `CUENTAS_URL` | `http://localhost:8081` / `8082` | Destino de las rutas del gateway. ms-cuentas también usa `CLIENTES_URL` para consultar a ms-clientes |
| `CLIENTES_TIMEOUT_CONEXION`, `CLIENTES_TIMEOUT_LECTURA` | `1s` / `2s` | Timeouts de la consulta de ms-cuentas a ms-clientes |
| `GATEWAY_TRUSTED_PROXIES` | `127.0.0.1` y `::1` | Proxies de confianza para los headers `X-Forwarded-*` |

## Endpoints

| Método | Ruta | Descripción |
|---|---|---|
| `POST` | `/api/clientes` | Crea un cliente |
| `GET` | `/api/clientes/{clienteId}` | Consulta un cliente |
| `PUT` | `/api/clientes/{clienteId}` | Actualiza los datos personales de un cliente |
| `DELETE` | `/api/clientes/{clienteId}` | Elimina un cliente (eliminación lógica, ver [Decisiones de diseño](#decisiones)) |
| `PATCH` | `/api/clientes/{clienteId}/estado?nuevoEstado=` | Cambia el estado de un cliente (`ACTIVO`, `INACTIVO`, `ELIMINADO`) |
| `POST` | `/api/cuentas` | Abre una cuenta |
| `GET` | `/api/cuentas/{numeroCuenta}` | Consulta una cuenta |
| `PATCH` | `/api/cuentas/{numeroCuenta}/estado?nuevoEstado=` | Cambia el estado de una cuenta (`ACTIVA`, `INACTIVA`, `CONGELADA`; una cuenta `CONGELADA` no puede cambiar) |
| `POST` | `/api/movimientos` | Registra un movimiento y actualiza el saldo de la cuenta |
| `GET` | `/api/movimientos/{movimientoId}` | Consulta un movimiento |
| `GET` | `/api/reportes?clienteId=&fecha=<desde>,<hasta>` | Estado de cuenta de un cliente en un rango de fechas |

Ejemplo: retirar 575 de una cuenta con saldo 2000. El `monto` lleva signo: positivo es un depósito, negativo un retiro.

```
POST /api/movimientos
{ "numeroCuenta": "CTA-0001", "monto": -575 }

201 Created
{
  "movimientoId": "3f0c8a52-6d0e-4c7b-9a3e-2b1f5d7c9e10",
  "numeroCuenta": "CTA-0001",
  "fecha": "2026-01-15T15:30:00Z",
  "tipo": "RETIRO",
  "movimiento": -575.00,
  "saldoInicial": 2000.00,
  "saldoDisponible": 1425.00
}
```

En un movimiento, `saldoInicial` es el saldo de la cuenta justo antes de aplicarlo.

Ejemplo: estado de cuenta de un cliente entre el 10 de enero y el 10 de febrero, ambos días incluidos.

```
GET /api/reportes?clienteId=9b2f6c1e-4d3a-4f5b-8c7d-1e2f3a4b5c6d&fecha=2026-01-10,2026-02-10

200 OK
{
  "nombreCliente": "Nombre Prueba",
  "desde": "2026-01-10",
  "hasta": "2026-02-10",
  "cuentas": [
    {
      "numeroCuenta": "CTA-0001",
      "tipo": "AHORROS",
      "estado": "ACTIVA",
      "saldoInicial": 2000.00,
      "saldo": 1425.00,
      "movimientos": [
        {
          "movimientoId": "3f0c8a52-6d0e-4c7b-9a3e-2b1f5d7c9e10",
          "fecha": "2026-01-15T15:30:00Z",
          "tipo": "RETIRO",
          "monto": -575.00,
          "saldoInicial": 2000.00,
          "saldoDisponible": 1425.00
        }
      ]
    }
  ]
}
```

- `fecha` lleva las dos fechas en formato ISO (`AAAA-MM-DD`), separadas por coma. El rango máximo es de un año.
- Se incluyen todas las cuentas del cliente, aunque no tengan movimientos en el período. Los movimientos van del más
  reciente al más antiguo.
- En la cuenta, `saldo` es el disponible **al momento de la consulta**, no el que había al final del período, y
  `saldoInicial` es el saldo con el que se abrió.

Los errores siguen el formato **ProblemDetail (RFC 9457)**:

| Código | Cuándo |
|---|---|
| `400` | Datos de entrada inválidos (formato, campos obligatorios) |
| `404` | El recurso no existe |
| `409` | Recurso duplicado, conflicto de integridad o modificación concurrente |
| `422` | La operación incumple una regla de negocio (p. ej. `Saldo no disponible`) |
| `503` | Una dependencia no está disponible (p. ej. ms-cuentas no puede consultar a ms-clientes). Es temporal: se puede reintentar |

## Tests

```bash
cd services/<servicio>
./mvnw test     # unitarios, de slice web y de arquitectura (no necesitan Docker)
./mvnw verify   # además, los de integración (*IT) con Testcontainers (necesitan Docker)
```

## Decisiones

- **Persona guarda `fechaNacimiento` en lugar de `edad`.** La edad cambia con el tiempo: guardarla obligaría a
  recalcularla o la dejaría desactualizada. Se guarda la fecha de nacimiento y la edad se deriva cuando se necesita
  (`Persona.edadEn(fecha)`).
- **`estado` es un enum (`ACTIVO`, `INACTIVO`, `ELIMINADO`), no un booleano.** Un campo llamado `estado` admite más de dos valores. 
  Un booleano tendría sentido si el campo se llamara `activo`.
- **Eliminar un cliente es un *soft delete*.**
  - En un core bancario no se pueden romper las relaciones existentes: las cuentas y los movimientos de un cliente
    siguen existiendo, y los reportes y la auditoría tienen que poder decir de quién eran.
  - `DELETE /api/clientes/{clienteId}` cambia el estado del cliente a `ELIMINADO` y registra cuándo se eliminó
    (`eliminado_en`). Los datos se conservan.
  - El cliente eliminado **se sigue pudiendo consultar** con `GET`, y la respuesta indica `"estado": "ELIMINADO"`.
    Así ms-cuentas (u otro servicio) puede obtener los datos de un cliente eliminado sabiendo que lo está.
  - Un cliente eliminado no se puede modificar.
  - **Una persona es un solo cliente.** Un cliente eliminado no se puede volver a crear con la misma identificación
    (`409`), para que no haya dos `clienteId` para la misma persona. Hoy `ELIMINADO` es un estado final.
- **Los movimientos no se actualizan ni se eliminan.** El enunciado pide crear, leer y actualizar para
  Movimiento; aquí solo se pueden registrar y consultar.
  - Un movimiento es un registro contable: deja constancia de algo que ya ocurrió. Cambiarlo reescribiría el historial
    y se perdería la trazabilidad que exige una auditoría.
  - Cada movimiento guarda el saldo anterior y el resultante. Modificar el valor de uno descuadraría el saldo de la
    cuenta y el de todos los movimientos posteriores.
- **Se diseñó como un servicio de uso interno**, consumido por otros microservicios. Por eso no hay
  autenticación ni autorización, y un cliente eliminado sigue visible. Si se expusiera a consumidores externos, haría
  falta autenticación y autorización ([Seguridad](#seguridad)).

- **El tipo de movimiento (`DEPOSITO` o `RETIRO`) se deriva del signo del valor**, no se pide ni se guarda. Así no puede
  haber un movimiento cuyo tipo contradiga su valor.
- **Formato del reporte.** Los movimientos van agrupados por cuenta.
  - El cliente se indica con `clienteId`, el mismo identificador público que usa el resto de la API.
  - Las fechas solo se aceptan en formato ISO.
  - Los días empiezan y terminan según la zona horaria del negocio (`ZONA_HORARIA`). La `fecha` de cada movimiento se
    devuelve en UTC.

### Reglas de negocio

- El cliente debe ser **mayor de edad (18 años)**. Se valida al crearlo y al actualizar sus datos personales.
- Solo se pueden actualizar los datos de un cliente **activo**.
- La **contraseña** es obligatoria al crear y al actualizar (`PUT`), y debe tener **exactamente 4 dígitos (0-9)**.
  Se guarda hasheada con BCrypt y **nunca se devuelve** en las respuestas.
- **Eliminar es idempotente:** eliminar un cliente que ya está eliminado no cambia nada (conserva la fecha de la
  primera eliminación) y responde `204` igual que la primera vez. Así, si un servicio reintenta un `DELETE` porque no
  recibió la respuesta, no recibe un error.
- Solo se abren cuentas a clientes **activos**. Si el cliente no existe o está `INACTIVO` o `ELIMINADO`, la respuesta
  es `422`.
- Solo se registran movimientos en cuentas **activas**, y el monto no puede ser cero.
- El rango de un reporte **no puede superar un año**.
- Un cliente **eliminado sigue teniendo reporte**: sus cuentas y movimientos se conservan.
- Una cuenta **nunca queda en negativo**: un retiro mayor que el saldo se rechaza con `422` y el mensaje
  "Saldo no disponible". No se registra el movimiento ni cambia el saldo.
- "Hoy" se calcula en la **zona horaria del negocio** (`ZONA_HORARIA`), no en la del servidor o contenedor. Se inyecta
  un `java.time.Clock`, y eso también permite probar en los tests fechas límite (como cumpleaños el 29 de febrero).
- El dinero se maneja con `BigDecimal` y 2 decimales.

## Concurrencia, escalabilidad y resiliencia

### Concurrencia

- **Bloqueo optimista con `@Version`.** Si dos peticiones modifican el mismo registro al mismo tiempo, la segunda
  falla con `409` en lugar de pisar en silencio el cambio de la primera.
- (P) **Actualizaciones perdidas entre peticiones (*lost update*).** `@Version` solo protege mientras dura cada
  petición. Si un usuario consulta un cliente, otro lo modifica y el primero guarda con datos viejos, el segundo cambio
  se pierde. La solución estándar en HTTP es exponer la versión en el header **`ETag`** y exigir
  **`If-Match`** en el `PUT`: si la versión ya no coincide, se responde `412 Precondition Failed`.
- **Bloqueo pesimista en los movimientos de una misma cuenta.** Registrar un movimiento bloquea la fila de la cuenta
  (`SELECT ... FOR UPDATE`) hasta que termina la transacción, que actualiza el saldo y guarda el movimiento a la vez.
  - Los movimientos simultáneos sobre una cuenta se aplican uno tras otro, cada uno sobre el saldo que dejó el anterior.
    Los de cuentas distintas no se esperan entre sí.
  - `MovimientoApiIT` lo comprueba con depósitos y retiros en paralelo.
- **Reportes coherentes sin bloquear.** El reporte lee cuentas y movimientos en una transacción de solo lectura con
  aislamiento `REPEATABLE READ`: si se registra un movimiento mientras se genera, los saldos y el detalle siguen siendo
  de la misma foto de la base de datos.
- (P) **Idempotencia al registrar movimientos.** Si un cliente HTTP no recibe la respuesta y reintenta el `POST`, el
  movimiento se registra dos veces. La solución habitual es exigir un header `Idempotency-Key` y descartar los repetidos.

### Escalabilidad

- Los servicios **no guardan estado** entre peticiones, así que se pueden ejecutar varias réplicas detrás del gateway.
- Cada base de datos escala y evoluciona su esquema de forma independiente.
- Las **migraciones de Flyway** son seguras con varias réplicas arrancando a la vez (Flyway toma un lock en Postgres).
- **Kafka:** las réplicas de un mismo servicio comparten `group-id` (el nombre de la aplicación), así que Kafka
  reparte las particiones entre ellas (3 por topic en el compose). Los eventos de cliente usan el **`clienteId` como
  clave**, así que los de un mismo cliente van a la misma partición y se procesan en orden.
- (P) Los eventos de movimientos usarán el **número de cuenta como clave**, para conservar el orden de cada cuenta.

### Resiliencia

- **Comunicación asíncrona** con Kafka: ms-clientes publica en el topic `clientes.eventos` los eventos
  `ClienteCreado`, `ClienteCambioDeNombre`, `ClienteCambioDeEstado` y `ClienteEliminado`. Si un servicio cae, el otro
  sigue funcionando y los mensajes esperan en el broker.
- **Réplica local de clientes en ms-cuentas** (`cliente_referencia`): con esos eventos, ms-cuentas guarda su propia
  copia del nombre y el estado de cada cliente, sin depender de que ms-clientes esté disponible. La eliminación es
  lógica también en la réplica: el cliente queda `ELIMINADO` y conserva su nombre. Es para lecturas que toleran
  datos con algo de retraso, como los reportes: `GET /api/reportes` funciona aunque ms-clientes esté caído. A cambio, un
  cliente recién creado puede dar `404` en el reporte hasta que ms-cuentas procese su evento.
- **Consulta síncrona a la fuente de verdad para abrir cuentas.** Abrir una cuenta no admite datos desactualizados
  (un cliente recién desactivado no debe poder abrir cuentas), así que ms-cuentas consulta el estado del cliente
  directamente a ms-clientes por HTTP, no a la réplica.
  - Timeouts cortos: si ms-clientes no responde, está caído o devuelve un
    error, la petición se rechaza con `503` y quien llama decide si reintentar.
  - La consulta se hace fuera de la transacción de base de datos, para no retener una conexión mientras se espera
    la respuesta.
- **Transactional outbox:** ms-clientes guarda el evento en la misma transacción que el cambio de negocio y un
  proceso aparte lo publica después. Así no se pierde un evento si Kafka no está disponible, ni se publica uno cuya
  transacción se revirtió.
- **Health checks:** Actuator expone `/actuator/health` en cada servicio, y el compose tiene health checks
  para todos los contenedores.

### Seguridad

- (P) **Autenticación y autorización.** Los microservicios están pensados para uso interno (llamados por otros
  servicios dentro de la red de la plataforma). Para exponerlos a consumidores externos,
  el gateway (junto con un ms-auth) validaría un token (por ejemplo JWT) y cada operación exigiría un permiso. Por ejemplo, eliminar
  un cliente o consultar clientes eliminados quedaría reservado a ciertos roles.
