# CoWorkHub

Aplicación web para la gestión de una red de coworking: sedes, salas, equipamiento, servicios adicionales, planes de membresía, miembros y reservas.

El sistema evita las reservas duplicadas, controla las horas que consume cada miembro según su plan, aplica una regla uniforme para el cobro de cancelaciones y garantiza que cada usuario acceda solo a las funcionalidades y los datos que le corresponden según su rol.

- **Backend:** API REST con Spring Boot.
- **Frontend:** HTML, CSS y JavaScript que consume la API.
- **Base de datos:** MySQL.

## Integrantes

- Seveck — trabajo individual.

## Tecnologías

| Tecnología | Versión |
|---|---|
| Java | 21 |
| Spring Boot | 4.1.3 (Web MVC, Data JPA, Validation, Security, Actuator) |
| Maven | Wrapper incluido (`./mvnw`) |
| MySQL | 8.4 |
| Hibernate | 7 |
| springdoc-openapi | 3.3.0 (Swagger UI y OpenAPI 3.1) |
| Docker | Opcional, para la base de datos |

## Requisitos previos

- **JDK 21.** Compruébalo con `java -version` y `javac -version`. Si tienes varias versiones, apunta `JAVA_HOME` al JDK 21 antes de ejecutar Maven:
  ```bash
  export JAVA_HOME=/ruta/al/jdk-21
  ```
- **MySQL 8**, instalado o en Docker (ver abajo).
- No hace falta instalar Maven: el proyecto trae el wrapper `./mvnw` (`mvnw.cmd` en Windows).

## Preparar MySQL

La aplicación se conecta a la base `coworkhub` con el usuario `coworkhub` y la contraseña `coworkhub` (solo para desarrollo).

### Opción A: MySQL instalado

Entra a la consola de MySQL como `root` y ejecuta:

```sql
CREATE DATABASE coworkhub CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'coworkhub'@'%' IDENTIFIED BY 'coworkhub';
GRANT ALL PRIVILEGES ON coworkhub.* TO 'coworkhub'@'%';
FLUSH PRIVILEGES;
```

### Opción B: Docker

```bash
docker run -d --name coworkhub-mysql \
  -e MYSQL_DATABASE=coworkhub \
  -e MYSQL_USER=coworkhub \
  -e MYSQL_PASSWORD=coworkhub \
  -e MYSQL_ROOT_PASSWORD=root \
  -p 3306:3306 \
  -v coworkhub-datos:/var/lib/mysql \
  mysql:8.4
```

En Windows (PowerShell o CMD) escríbelo en una sola línea, sin las `\`. La primera vez tarda unos segundos: espera a que `docker logs coworkhub-mysql` muestre `ready for connections`.

| Para... | Comando |
|---|---|
| Ver si está corriendo | `docker ps` |
| Detenerlo y volver a iniciarlo | `docker stop coworkhub-mysql` · `docker start coworkhub-mysql` |
| Abrir la consola de MySQL (contraseña `coworkhub`) | `docker exec -it coworkhub-mysql mysql -u coworkhub -p coworkhub` |
| Borrarlo, con todos sus datos | `docker rm -f coworkhub-mysql` y después `docker volume rm coworkhub-datos` |

Si el puerto `3306` ya está ocupado, usa `-p 3307:3306` y define `DB_URL` con ese puerto (ver variables de entorno).

### Esquema y datos con `migration.sql`

No hace falta para ejecutar la aplicación: al arrancar, Hibernate crea las tablas y carga `import.sql`. Si quieres
crear el esquema y los datos de prueba directamente en MySQL (por ejemplo, para revisarlos sin el backend), usa
`src/main/resources/migration.sql`. Borra y vuelve a crear las 10 tablas, con los mismos datos de `import.sql`:

```bash
# MySQL instalado
mysql -u coworkhub -p < src/main/resources/migration.sql

# Docker
docker exec -i coworkhub-mysql mysql -u coworkhub -pcoworkhub < src/main/resources/migration.sql
```

Las fechas de las reservas se calculan con `NOW()` y `CURDATE()`. Por eso, el script fija la zona horaria de la
sesión en `-05:00` (Colombia): MySQL en Docker usa UTC. Si el backend corre en otra zona, cambia esa línea.

## Instalación

```bash
git clone https://github.com/Seveck/CoWorkHub.git
cd CoWorkHub
./mvnw clean package -DskipTests
```

## Configuración mediante variables de entorno

Todas tienen un valor por defecto en `src/main/resources/application.properties`, así que solo hace falta definirlas si tu entorno es distinto.

| Variable | Valor por defecto | Para qué sirve |
|---|---|---|
| `SERVER_PORT` | `8080` | Puerto del backend |
| `DB_URL` | `jdbc:mysql://localhost:3306/coworkhub?...` | URL de conexión a MySQL |
| `DB_USERNAME` | `coworkhub` | Usuario de MySQL |
| `DB_PASSWORD` | `coworkhub` | Contraseña de MySQL |
| `CORS_ORIGINS` | `http://localhost:5500,http://127.0.0.1:5500` | Orígenes del frontend que pueden llamar a la API |
| `JWT_SECRET` | Un secreto de desarrollo | Clave para firmar los JWT (HS256, al menos 32 caracteres). **Defínela siempre fuera de desarrollo** |

Ejemplo con MySQL en el puerto 3307:

```bash
export DB_URL="jdbc:mysql://localhost:3307/coworkhub?connectionTimeZone=LOCAL&forceConnectionTimeZoneToSession=true"
```

Las reglas de reserva y cancelación (duración mínima y máxima, anticipación, porcentaje de cargo) también se configuran en `application.properties` con las claves `coworkhub.reservas.*` y `coworkhub.cancelacion.*`. La aplicación valida esos valores al arrancar y no inicia si son incoherentes. Tampoco inicia si `JWT_SECRET` tiene menos de 32 bytes.

## Ejecución

### Backend

Con la base de datos corriendo:

```bash
./mvnw spring-boot:run
```

La API queda en `http://localhost:8080`. Para comprobar que está funcionando:

```bash
curl http://localhost:8080/actuator/health
# {"status":"UP"}
```

Cada arranque borra las tablas, las vuelve a crear y carga los datos de prueba de `src/main/resources/import.sql` (`spring.jpa.hibernate.ddl-auto=create`): siempre se empieza con los mismos datos.

### Frontend

El frontend (HTML, CSS y JavaScript sin dependencias) está en la carpeta `frontend/` y consume la API del
backend. Se sirve con cualquier servidor estático; por ejemplo, con Python:

```bash
python3 -m http.server 5500 -d frontend
```

Abre http://localhost:5500 e inicia sesión con un usuario de prueba. También sirve la extensión
*Live Server* de VS Code, que usa el mismo puerto 5500.

* La dirección del backend está en `frontend/js/config.js` (`http://localhost:8080`).
* El backend acepta solicitudes de `http://localhost:5500` y `http://127.0.0.1:5500` (CORS). Si el frontend se
  sirve desde otro origen, define `CORS_ORIGINS` (orígenes separados por coma) antes de arrancar el backend.

Qué se puede hacer según el rol:

| Rol | Pantallas |
|---|---|
| `ADMIN` | Reservas (filtros, confirmar, completar, cancelar, servicios), disponibilidad, miembros, y alta, edición y baja de catálogos |
| `RECEPTIONIST` | Lo mismo que `ADMIN`, pero los catálogos solo se consultan |
| `MEMBER` | Mis reservas (crear, ver detalle, cambiar servicios, cancelar), disponibilidad con botón *Reservar*, mi consumo y catálogos de solo lectura |

El token se guarda en `sessionStorage` y se envía en cada solicitud. Si vence o no es válido, la aplicación
vuelve a la pantalla de inicio de sesión. Los errores de la API se muestran con su mensaje y su código
(por ejemplo, `RN-01`).

## Datos de prueba

`import.sql` carga 2 sedes, 7 salas (una inactiva), 5 equipamientos, 4 servicios adicionales, 4 planes, 5 miembros (uno suspendido), 4 usuarios y 16 reservas en distintos estados. Las fechas de las reservas se calculan a partir del día de arranque, así que las futuras siempre son futuras.

### Usuarios de prueba

| Usuario | Contraseña | Rol | Miembro |
|---|---|---|---|
| `admin` | `admin123` | `ADMIN` | — |
| `recepcion` | `recepcion123` | `RECEPTIONIST` | — |
| `ana` | `ana123` | `MEMBER` | Ana Gómez (plan Básico) |
| `carlos` | `carlos123` | `MEMBER` | Carlos Pérez (plan Profesional) |

Laura Martínez, Jorge Ramírez (suspendido) y Sofía Torres no tienen cuenta: el `ADMIN` o el `RECEPTIONIST` reserva a su nombre.

## Roles

| Rol | Qué puede hacer |
|---|---|
| `ADMIN` | Todo. Es el único que crea, modifica o elimina catálogos (sedes, salas, equipamiento, servicios adicionales y planes). |
| `RECEPTIONIST` | Gestiona los miembros y todas las reservas. |
| `MEMBER` | Consulta catálogos y disponibilidad. Crea, ve, modifica y cancela solo sus reservas, y ve solo su consumo. |

## Seguridad

La API usa **JWT sin sesión** (*stateless*). `POST /auth/login` recibe usuario y contraseña y devuelve un token
firmado con HS256 que vence en **60 minutos**. Todos los demás endpoints protegidos lo exigen en el encabezado
`Authorization: Bearer <token>`. Las contraseñas se guardan cifradas con BCrypt.

```bash
# 1. Iniciar sesión
curl -s -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"usuario":"ana","contrasena":"ana123"}'
# {"token":"eyJhbGciOiJIUzI1NiJ9...","tipo":"Bearer","expiraEn":3600}

# 2. Guardar el token y usarlo
TOKEN=$(curl -s -X POST http://localhost:8080/auth/login -H "Content-Type: application/json" \
  -d '{"usuario":"ana","contrasena":"ana123"}' | python3 -c 'import json,sys; print(json.load(sys.stdin)["token"])')
curl -H "Authorization: Bearer $TOKEN" http://localhost:8080/auth/perfil
# {"usuario":"ana","rol":"MEMBER","miembroId":1}
```

El token lleva el usuario (`sub`), el rol (`rol`) y, si es un miembro, su `miembroId`.

Públicos (sin token): `POST /auth/login`, `GET /actuator/health`, Swagger UI y `/v3/api-docs`.

Los permisos se aplican en cada endpoint con `@PreAuthorize`:

* **Catálogos** (sedes, salas, equipamiento, servicios adicionales, planes): cualquier usuario autenticado los
  consulta; solo `ADMIN` los crea, modifica o elimina.
* **Miembros:** `ADMIN` y `RECEPTIONIST`. Un `MEMBER` solo puede consultar su propio miembro y su consumo.
* **Reservas:** `ADMIN` y `RECEPTIONIST` gestionan todas; solo ellos confirman y completan. Un `MEMBER` reserva
  siempre a su nombre (puede omitir `miembroId`), lista solo con su propio `miembroId` y consulta, cancela o
  cambia los servicios solo de sus reservas.

| Situación | Respuesta |
|---|---|
| Sin token, o con un token alterado o vencido | `401` `NO_AUTENTICADO` |
| Usuario o contraseña incorrectos en `/auth/login` | `401` `NO_AUTENTICADO` |
| El rol no tiene permiso, o un `MEMBER` pide datos de otro miembro | `403` `ACCESO_DENEGADO` |

## Endpoints disponibles

Base: `http://localhost:8080`

| Recurso | Endpoints |
|---|---|
| Salud | `GET /actuator/health` |
| Autenticación | `POST /auth/login` (público), `GET /auth/perfil` |
| Documentación | `GET /doc/swagger-ui.html`, `GET /v3/api-docs` |
| Sedes | `GET/POST /api/sedes`, `GET/PUT/DELETE /api/sedes/{id}` |
| Equipamiento | `GET/POST /api/equipamientos`, `GET/PUT/DELETE /api/equipamientos/{id}` |
| Salas | `GET/POST /api/salas` (`GET` acepta `?sedeId=`), `GET/PUT/DELETE /api/salas/{id}` |
| Servicios adicionales | `GET/POST /api/servicios-adicionales`, `GET/PUT/DELETE /api/servicios-adicionales/{id}` |
| Planes | `GET/POST /api/planes`, `GET/PUT/DELETE /api/planes/{id}` |
| Miembros | `GET /api/miembros?nombre=&estado=`, `POST /api/miembros`, `GET/PUT/DELETE /api/miembros/{id}`, `PATCH /api/miembros/{id}/suspender`, `PATCH /api/miembros/{id}/activar`, `GET /api/miembros/{id}/consumo?mes=yyyy-MM` (sin `mes`, el mes actual) |
| Disponibilidad | `GET /api/disponibilidad?sedeId=&fecha=&horaInicio=&horaFin=` (opcionales: `capacidadMinima`, `equipamientoIds`) |
| Reservas | `POST /api/reservas`, `GET /api/reservas/{id}`, `GET /api/reservas` con un filtro (`?miembroId=` · `?salaId=&fecha=` · `?estado=`), `POST /api/reservas/{id}/servicios`, `DELETE /api/reservas/{id}/servicios/{servicioId}`, `POST /api/reservas/{id}/confirmar`, `POST /api/reservas/{id}/completar`, `POST /api/reservas/{id}/cancelar` |

Ejemplo (con el token de `admin` en `$TOKEN`):

```bash
curl -X POST http://localhost:8080/api/sedes \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"nombre":"CoWorkHub Sur","ciudad":"Cali","direccion":"Calle 5 # 10-20","horaApertura":"08:00","horaCierre":"19:00"}'
```

Ejemplo de disponibilidad (salas de la sede 1 con proyector y videoconferencia, para 4 personas o más):

```bash
curl -H "Authorization: Bearer $TOKEN" "http://localhost:8080/api/disponibilidad?sedeId=1&fecha=2030-06-03&horaInicio=09:00&horaFin=11:00&capacidadMinima=4&equipamientoIds=1,3"
```

### Cancelación (RN-08)

| Anticipación | Resultado |
|---|---|
| 24 h o más | Sin cargo y las horas vuelven al plan |
| Entre 24 h y 2 h | Se cobra el 50 % del costo de la sala |
| Menos de 2 h, o ya empezó | No se puede cancelar (`409`) |

Las reservas 14, 15 y 16 de `import.sql` empiezan unas 1,5 h, 5 h y 30 h después de arrancar la aplicación, para probar los tres casos.

## Respuestas de error

Todo error responde con el mismo cuerpo. `codigo` es la regla de negocio violada o el tipo de error:

```json
{
  "error": "La sala ya está reservada en ese horario",
  "codigo": "RN-01",
  "timestamp": "2030-06-03T13:00:00Z"
}
```

| Código HTTP | Cuándo | `codigo` |
|---|---|---|
| `400` | Datos faltantes o con formato inválido | `VALIDACION`, `SOLICITUD_INVALIDA` |
| `401` | Sin token, token alterado o vencido, o login con credenciales incorrectas | `NO_AUTENTICADO` |
| `403` | El usuario no tiene permiso | `ACCESO_DENEGADO` |
| `404` | El recurso o la ruta no existen | `NO_ENCONTRADO` |
| `409` | Se viola una regla de negocio o hay un duplicado | `RN-01` … `RN-12`, `CONCURRENCIA` |
| `405` / `415` | Método o tipo de contenido no permitidos | `METODO_NO_PERMITIDO`, `TIPO_NO_SOPORTADO` |
| `500` | Error inesperado (nunca por una regla de negocio) | `ERROR_INTERNO` |

## Pruebas automatizadas

```bash
./mvnw test
```

Necesitan MySQL en ejecución: las pruebas de aceptación levantan la aplicación completa en un puerto libre y,
como al arrancar, recrean las tablas y cargan `import.sql`. No las ejecutes mientras usas la aplicación con datos
que quieras conservar.

| Clase | Qué prueba |
|---|---|
| `BookingRulesValidatorTest` | RN-02 a RN-06, RN-08 y RN-09 con un `Clock` fijo (lunes 3 de junio de 2030, 10:00): duración, horario y anticipación, sala, miembro, límite del plan, política de cancelación en sus bordes (24 h, 2 h) y transiciones de estado |
| `BookingCostCalculatorTest` | RN-07: horas incluidas que quedan en el mes, descuento sobre el excedente, servicios y horas devueltas al cancelar |
| `AcceptanceScenariosTest` | Los 14 escenarios de aceptación por HTTP, con JWT y MySQL; el 13 envía 10 solicitudes simultáneas y comprueba que solo una se crea |
| `CoworkhubApplicationTests` | Que el contexto de Spring arranca |

Resultado actual: 41 pruebas, todas correctas.

## Colección de Postman

`docs/postman/CoWorkHub.postman_collection.json` tiene 73 solicitudes con sus pruebas (*tests*), en cinco carpetas:

| Carpeta | Contenido |
|---|---|
| `0 · Autenticación` | Inicia sesión con los cuatro usuarios y guarda sus tokens en variables de la colección |
| `1 · Escenarios de aceptación` | Los 14 escenarios de la especificación, cada uno con el código HTTP y el `codigo` de error esperados |
| `2 · Catálogos` | Listar, consultar, crear, actualizar y eliminar cada catálogo, y el `403` de un `MEMBER` que intenta crear |
| `3 · Miembros` | Registro, actualización, suspensión, reactivación, consumo y eliminación |
| `4 · Disponibilidad y reservas` | Disponibilidad, reserva de un miembro, servicios, confirmación, consultas y cancelación |

Para usarla:

1. Reinicia el backend, para tener los datos de `import.sql` recién cargados.
2. En Postman: *Import* → el archivo de la colección.
3. Ejecuta la carpeta `0 · Autenticación` y después las demás, en orden (*Run collection*).

La variable `baseUrl` vale `http://localhost:8080`. Los escenarios 5, 6 y 7 cancelan las reservas 14, 15 y 16 de
`import.sql`, que empiezan unas 1,5 h, 5 h y 30 h después del arranque. Por eso conviene correrlos poco después de
iniciar el backend.

El escenario 13 (solicitudes simultáneas) se comprueba mejor con `curl`, que envía 10 solicitudes a la vez:

```bash
TOKEN=$(curl -s -X POST http://localhost:8080/auth/login -H "Content-Type: application/json" \
  -d '{"usuario":"recepcion","contrasena":"recepcion123"}' | python3 -c 'import json,sys; print(json.load(sys.stdin)["token"])')
seq 10 | xargs -P 10 -I{} curl -s -o /dev/null -w "%{http_code}\n" -X POST http://localhost:8080/api/reservas \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"salaId":1,"miembroId":3,"inicio":"2030-07-01T10:00:00","fin":"2030-07-01T12:00:00","asistentes":2}' | sort | uniq -c
#       1 201
#       9 409
```

## Documentación de la API (Swagger)

Con el backend en ejecución:

| Recurso | Dirección |
|---|---|
| Swagger UI | http://localhost:8080/doc/swagger-ui.html |
| OpenAPI (JSON, todos los endpoints) | http://localhost:8080/v3/api-docs |
| OpenAPI de un grupo | `http://localhost:8080/v3/api-docs/{grupo}` |

En Swagger UI, el selector de la esquina superior derecha cambia de grupo:

| Grupo | Endpoints |
|---|---|
| `todos` | Todos los endpoints, incluida la autenticación (se abre por defecto) |
| `catalogo` | Sedes, salas, equipamiento, servicios adicionales y planes |
| `miembros` | Miembros y consumo mensual |
| `reservas` | Disponibilidad y reservas |

Cada operación tiene descripción, un ejemplo del cuerpo de la solicitud y sus respuestas de error con
ejemplos del cuerpo `{error, codigo, timestamp}` (por ejemplo, los `409` de crear una reserva muestran
un ejemplo por cada regla de RN-01 a RN-06). Para probar los endpoints protegidos: ejecuta
`POST /auth/login` (sección *Autenticación*), copia el `token` de la respuesta y pégalo en el botón **Authorize**
(sin el prefijo `Bearer`). Sin token, los endpoints responden `401`.

La especificación exportada está en [`docs/openapi.json`](docs/openapi.json); se puede importar en
Postman o Insomnia. Para regenerarla con la aplicación en ejecución:

```bash
curl -s http://localhost:8080/v3/api-docs | python3 -m json.tool --indent 2 --no-ensure-ascii > docs/openapi.json
```

## Estructura del proyecto

```
docs
├── openapi.json    Especificación OpenAPI exportada
├── postman/        Colección de Postman con los 14 escenarios
└── evidencias/     Capturas de Swagger UI y del frontend

src/main/resources
├── application.properties
├── import.sql      Datos de prueba que carga Hibernate al arrancar
└── migration.sql   Esquema completo y los mismos datos, para ejecutar directamente en MySQL

frontend
├── index.html      Pantalla de inicio de sesión y estructura de la aplicación
├── css/            Estilos
└── js/             config.js (URL del backend), api.js (cliente con JWT), ui.js y views/ (una vista por sección)

src/main/java/com/coworkhub
├── config          Beans de configuración (Clock, PasswordEncoder, reglas, OpenAPI, seguridad)
├── presentation    Controladores REST, manejo de errores y referencias de documentación
├── security        Usuario autenticado, carga de cuentas, reglas de dueño del recurso y respuestas 401/403
├── business        Servicios (interfaz + implementación), DTO, mappers y excepciones
└── persistence     Entidades JPA y repositorios
```

## Evidencias de funcionamiento

### Pruebas automatizadas

Resumen de la salida de `./mvnw test`:

```
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0 -- in com.coworkhub.CoworkhubApplicationTests
[INFO] Tests run: 12, Failures: 0, Errors: 0, Skipped: 0 -- in com.coworkhub.acceptance.AcceptanceScenariosTest
[INFO] Tests run: 6, Failures: 0, Errors: 0, Skipped: 0 -- in com.coworkhub.business.rules.BookingCostCalculatorTest
[INFO] Tests run: 22, Failures: 0, Errors: 0, Skipped: 0 -- in com.coworkhub.business.rules.BookingRulesValidatorTest
[INFO] Tests run: 41, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

### Colección de Postman y escenario 13

Con la base recién cargada, las 73 solicitudes de la colección pasan sus pruebas, incluidos los 14 escenarios de
aceptación. Con 10 solicitudes simultáneas para la misma sala y horario, solo una crea la reserva:

```
      1 201
      9 409
```

### Swagger UI

![Swagger UI con los grupos, la descripción de la API y el botón Authorize](docs/evidencias/01-swagger-ui.png)

### Frontend

| | |
|---|---|
| ![Inicio de sesión](docs/evidencias/02-login.png) Inicio de sesión | ![Reservas del miembro](docs/evidencias/03-mis-reservas-miembro.png) Un `MEMBER` ve solo sus reservas |
| ![Disponibilidad](docs/evidencias/04-disponibilidad.png) Salas libres de una sede | ![Nueva reserva](docs/evidencias/05-nueva-reserva.png) Reserva con servicios adicionales |
| ![Reserva creada](docs/evidencias/06-reserva-creada.png) Costo calculado con las horas del plan | ![Consumo](docs/evidencias/07-mi-consumo.png) Consumo mensual del miembro |
| ![Detalle](docs/evidencias/08-detalle-reserva.png) Detalle con servicios (reserva `PENDING`) | ![Reservas de recepción](docs/evidencias/09-reservas-recepcion.png) Recepción: filtros y cambios de estado |
| ![Miembros](docs/evidencias/10-miembros.png) Gestión de miembros | ![Editar sala](docs/evidencias/11-editar-sala-admin.png) El `ADMIN` edita los catálogos |
| ![Error de regla de negocio](docs/evidencias/12-error-regla-negocio.png) Error `RN-12` mostrado con su código | |
