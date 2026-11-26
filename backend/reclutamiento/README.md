# Backend de reclutamiento

## Base de datos local con Docker

La base de datos se ejecuta con PostgreSQL 16 mediante el archivo `compose.yaml`
ubicado en la raíz del repositorio.

### 1. Configurar las variables locales

Desde la raíz del repositorio:

```powershell
Copy-Item .env.example .env
```

El archivo `.env` no se versiona. Los valores incluidos son exclusivamente para
desarrollo local. Al iniciar Maven desde `backend\reclutamiento`, Spring Boot
carga automáticamente el archivo `.env` ubicado en la raíz del repositorio.

### 2. Iniciar PostgreSQL

```powershell
docker compose up -d database
docker compose ps
```

La base queda disponible en `localhost:5432` con estos valores predeterminados:

- Base de datos: `reclutamiento`
- Usuario: `reclutamiento_app`
- Contraseña: `reclutamiento_dev`

### 3. Comprobar la conexión

```powershell
docker compose exec database psql -U reclutamiento_app -d reclutamiento
```

Dentro de `psql`, se puede ejecutar `\conninfo` para ver la conexión y `\q` para
salir.

### 4. Ejecutar el backend

```powershell
cd backend\reclutamiento
.\mvnw.cmd spring-boot:run
```

Spring Boot admite sobrescribir la conexión con `DB_URL`, `DB_USERNAME` y
`DB_PASSWORD`.

## Migraciones

Flyway administra el esquema. Las migraciones SQL deben guardarse en:

```text
src/main/resources/db/migration/
```

La primera migración del modelo debe llamarse, por ejemplo:

```text
V1__crear_modelo_inicial.sql
```

No se utiliza `ddl-auto=create`; así la estructura de la base es explícita,
versionada y reproducible.

## API de candidatos

El primer flujo JPA disponible permite registrar y consultar candidatos:

```text
POST /api/candidates
GET  /api/candidates/{id}
GET  /api/candidates?page=0&size=20&sort=id,asc
PUT  /api/candidates/{id}
DELETE /api/candidates/{id}
```

`PUT /api/candidates/{id}` realiza una actualización completa: la solicitud
debe incluir nuevamente `firstLastName`, `names`, `documentType`,
`documentNumber` y `birthdate`, además de los campos opcionales que se deseen
conservar.

Ejemplo de registro desde PowerShell, con el backend ejecutándose en el puerto
`8080`:

```powershell
$candidate = @{
    firstLastName = "Pérez"
    secondLastName = "López"
    names = "Ana María"
    documentType = "CI"
    documentNumber = "1234567"
    birthdate = "1995-04-12"
    email = "ana@example.com"
} | ConvertTo-Json

Invoke-RestMethod `
    -Method Post `
    -Uri "http://localhost:8080/api/candidates" `
    -ContentType "application/json" `
    -Body $candidate
```

Los datos inválidos devuelven `400`, un documento repetido devuelve `409` y
la consulta o eliminación de un identificador inexistente devuelve `404`.
Una eliminación correcta devuelve `204` sin cuerpo. Si el candidato tiene
postulaciones asociadas, la integridad referencial impide borrarlo y el API
devuelve `409`.

También hay solicitudes preparadas para la extensión REST Client de VS Code en
el directorio [`http`](http/README.md).

## API de currículums

Cada candidato puede tener múltiples versiones de su currículum. La versión es
asignada automáticamente y las consultas las devuelven desde la más reciente.

```text
POST   /api/candidates/{candidateId}/resumes
GET    /api/candidates/{candidateId}/resumes
GET    /api/resumes/{id}
PUT    /api/resumes/{id}
DELETE /api/resumes/{id}
```

La actualización conserva el candidato y número de versión. La eliminación
devuelve `409` si el currículum ya está asociado a una postulación.

### Secciones del currículum

Formación académica:

```text
POST   /api/resumes/{resumeId}/academic-grades
GET    /api/resumes/{resumeId}/academic-grades
GET    /api/academic-grades/{id}
PUT    /api/academic-grades/{id}
DELETE /api/academic-grades/{id}
```

Idiomas:

```text
POST   /api/resumes/{resumeId}/language-skills
GET    /api/resumes/{resumeId}/language-skills
GET    /api/language-skills/{id}
PUT    /api/language-skills/{id}
DELETE /api/language-skills/{id}
```

Empleo actual, limitado a uno por versión de currículum:

```text
POST   /api/resumes/{resumeId}/current-job
GET    /api/resumes/{resumeId}/current-job
PUT    /api/resumes/{resumeId}/current-job
DELETE /api/resumes/{resumeId}/current-job
```

Experiencia profesional:

```text
POST   /api/resumes/{resumeId}/professional-experiences
GET    /api/resumes/{resumeId}/professional-experiences
GET    /api/professional-experiences/{id}
PUT    /api/professional-experiences/{id}
DELETE /api/professional-experiences/{id}
```

Experiencia docente:

```text
POST   /api/resumes/{resumeId}/teaching-experiences
GET    /api/resumes/{resumeId}/teaching-experiences
GET    /api/teaching-experiences/{id}
PUT    /api/teaching-experiences/{id}
DELETE /api/teaching-experiences/{id}
```

Cursos impartidos:

```text
POST   /api/resumes/{resumeId}/courses-taught
GET    /api/resumes/{resumeId}/courses-taught
GET    /api/courses-taught/{id}
PUT    /api/courses-taught/{id}
DELETE /api/courses-taught/{id}
```

En las experiencias, `endDate` puede ser `null` para un trabajo vigente. Si se
informa, no puede ser anterior a `startDate`.

### Publicaciones, actividades y distinciones

Los catálogos se administran con el mismo patrón:

```text
POST   /api/catalogs/{catalog}
GET    /api/catalogs/{catalog}
PUT    /api/catalogs/{catalog}/{id}
DELETE /api/catalogs/{catalog}/{id}
```

Los valores permitidos para `{catalog}` son `publication-types`, `audit-types`,
`distinction-classes` y `distinction-types`. No se puede eliminar una entrada
que esté siendo utilizada.

```text
POST/GET /api/resumes/{resumeId}/publications
GET/PUT/DELETE /api/publications/{id}

POST/GET /api/resumes/{resumeId}/audit-activities
GET/PUT/DELETE /api/audit-activities/{id}

POST/GET /api/resumes/{resumeId}/distinctions
GET/PUT/DELETE /api/distinctions/{id}
```

### Afiliaciones y referencias

```text
POST/GET /api/resumes/{resumeId}/affiliations
GET/PUT/DELETE /api/affiliations/{id}

POST/GET /api/resumes/{resumeId}/work-references
GET/PUT/DELETE /api/work-references/{id}

POST/GET /api/resumes/{resumeId}/relative-declarations
GET/PUT/DELETE /api/relative-declarations/{id}
```

Los correos de referencias se normalizan a minúsculas. El año de ingreso de un
familiar, cuando se informa, debe estar entre `1900` y `2200`.

## API de convocatorias y postulaciones

Las convocatorias usan el ciclo `draft -> open -> closed`. Solo una convocatoria
`open` acepta postulaciones.

```text
POST   /api/calls
GET    /api/calls
GET    /api/calls/{id}
PUT    /api/calls/{id}
DELETE /api/calls/{id}

POST   /api/calls/{callId}/postulations
GET    /api/calls/{callId}/postulations
GET    /api/postulations/{id}
PUT    /api/postulations/{id}
DELETE /api/postulations/{id}

POST   /api/postulations/{id}/transitions
GET    /api/postulations/{id}/transitions
```

Una postulación comienza en `received`. Los demás estados disponibles son
`in_review`, `observed`, `preselected`, `in_trio`, `approved`, `rejected` y
`closed`. El endpoint de transiciones valida los cambios permitidos y registra
un historial inmutable; `PUT /api/postulations/{id}` solo modifica la fuente,
el puntaje y las observaciones.

No se admite dos veces el mismo currículum en una convocatoria. Tampoco se
puede eliminar una convocatoria con postulaciones o ternas asociadas, ni una
postulación que ya pertenezca a una terna.

### Documentos y etiquetas de postulaciones

Los documentos son referencias a archivos almacenados externamente. El API
guarda su nombre, URL y hash de contenido; no carga el archivo binario.

```text
POST/GET       /api/document-types
GET/PUT/DELETE /api/document-types/{id}

POST/GET       /api/postulations/{postulationId}/documents
GET/PUT/DELETE /api/documents/{id}

POST/GET       /api/tags
GET/PUT/DELETE /api/tags/{id}

POST   /api/postulations/{postulationId}/tags/{tagId}
GET    /api/postulations/{postulationId}/tags
DELETE /api/postulations/{postulationId}/tags/{tagId}
```

El hash de un documento es único en todo el sistema. Un tipo documental en uso
no puede eliminarse. Los colores de etiquetas utilizan el formato hexadecimal
`#RRGGBB`; al eliminar una etiqueta también se eliminan sus asignaciones.

### Ternas

```text
POST/GET       /api/calls/{callId}/trios
GET/PUT/DELETE /api/trios/{id}

POST   /api/trios/{trioId}/items
GET    /api/trio-items/{id}
PUT    /api/trio-items/{id}
DELETE /api/trio-items/{id}
```

Cada terna admite hasta tres integrantes. Solo se pueden incorporar
postulaciones de la misma convocatoria que estén en `preselected` o `in_trio`.
La primera incorporación cambia automáticamente el estado a `in_trio`. Al
retirar la última pertenencia a una terna, la postulación vuelve a
`preselected`; ambos cambios quedan registrados en el historial.

Los integrantes se devuelven ordenados por puntaje descendente. La respuesta
de la terna incluye `memberCount` y `complete`, que es verdadero al alcanzar
los tres integrantes.

## Seguridad y usuarios

La autenticación HTTP Basic puede activarse al iniciar la aplicación:

```powershell
$env:SECURITY_ENABLED="true"
.\mvnw.cmd spring-boot:run
```

Con seguridad activada, primero se debe crear la única cuenta administradora
inicial mediante `POST /api/setup/admin`. Este endpoint deja de aceptar
solicitudes cuando ya existe una cuenta. No hay contraseñas predeterminadas.

```text
POST             /api/setup/admin
GET              /api/auth/me
POST/GET         /api/user-types
GET/PUT/DELETE   /api/user-types/{id}
POST/GET         /api/users
GET/PUT/DELETE   /api/users/{id}
```

Los roles iniciales son `ADMIN`, `RECRUITER` y `VIEWER`. `ADMIN` administra
usuarios; `RECRUITER` consulta y modifica el proceso; `VIEWER` solo consulta.
Las cuentas y tipos inactivos no pueden autenticarse. Cinco intentos fallidos
deshabilitan la cuenta, que puede ser reactivada por un administrador.

Las contraseñas se almacenan con BCrypt y nunca se incluyen en las respuestas.
HTTP Basic debe utilizarse únicamente sobre HTTPS fuera del entorno local. Con
`SECURITY_ENABLED=false`, que es el valor predeterminado de desarrollo, los
archivos HTTP anteriores continúan funcionando sin credenciales.

## Búsqueda, paginación y reportes

Los endpoints de búsqueda son adicionales y no modifican los listados
existentes:

```text
GET /api/candidates/search?q=&documentType=&page=0&size=20
GET /api/calls/search?q=&state=&publicationFrom=&deadlineTo=&page=0&size=20
GET /api/postulations/search?callId=&state=&q=&minimumScore=&maximumScore=&page=0&size=20

GET /api/reports/dashboard
GET /api/reports/calls/{callId}
```

Las búsquedas devuelven contenido paginado y aceptan los parámetros estándar
`page`, `size` y `sort`. El tamaño máximo es 100. El reporte general incluye
totales y distribuciones por estado; el reporte de convocatoria incluye
puntaje promedio, documentos, ternas y ternas completas.

## Integración frontend y documentación OpenAPI

En desarrollo, la documentación interactiva está disponible en:

```text
http://localhost:8080/swagger-ui.html
http://localhost:8080/v3/api-docs
```

Los orígenes permitidos para CORS se configuran como una lista separada por
comas. Los valores predeterminados permiten Vite y aplicaciones React locales:

```powershell
$env:CORS_ALLOWED_ORIGINS="http://localhost:5173,http://localhost:3000"
```

La política permite `GET`, `POST`, `PUT`, `DELETE` y `OPTIONS`, admite la
cabecera `Authorization` y expone `Location` al frontend. No se debe utilizar
el origen comodín `*` cuando se permiten credenciales.

### Perfiles de ejecución

Desarrollo:

```powershell
.\mvnw.cmd spring-boot:run '-Dspring-boot.run.profiles=dev'
```

El perfil `dev` mantiene Swagger UI habilitado y permite decidir si se activa
la seguridad mediante `SECURITY_ENABLED`.

Producción:

```powershell
$env:DB_URL="jdbc:postgresql://servidor:5432/reclutamiento"
$env:DB_USERNAME="usuario_aplicacion"
$env:DB_PASSWORD="contraseña_segura"
$env:CORS_ALLOWED_ORIGINS="https://rrhh.example.com"
$env:SECURITY_ENABLED="true"
$env:OPENAPI_ENABLED="false"
.\mvnw.cmd spring-boot:run '-Dspring-boot.run.profiles=prod'
```

El perfil `prod` activa seguridad por defecto, oculta detalles internos de
errores y mantiene OpenAPI/Swagger deshabilitado salvo habilitación explícita.

## Entidades JPA y generación del esquema

El proyecto incluye entidades JPA para las 29 tablas del modelo. En el perfil
predeterminado se mantiene esta configuración segura:

```properties
spring.flyway.enabled=true
spring.jpa.hibernate.ddl-auto=validate
```

Flyway crea o actualiza el esquema y Hibernate comprueba que las entidades
coincidan con él.

Para construir las tablas directamente con JPA/Hibernate en una base vacía de
desarrollo existe el perfil `jpa-generate`. PostgreSQL debe tener creada la base;
JPA crea las tablas, claves y relaciones dentro de ella.

Ejemplo para crear otra base de desarrollo:

```powershell
docker compose exec database createdb -U reclutamiento_app reclutamiento_jpa

cd backend\reclutamiento
$env:DB_URL="jdbc:postgresql://localhost:5432/reclutamiento_jpa"
.\mvnw.cmd spring-boot:run '-Dspring-boot.run.profiles=jpa-generate'
```

El perfil `jpa-generate` configura:

```properties
spring.flyway.enabled=false
spring.jpa.hibernate.ddl-auto=update
```

Este perfil es solo para desarrollo. En producción se deben aplicar migraciones
Flyway y conservar `ddl-auto=validate`.

## Comandos útiles

Detener los contenedores conservando la información:

```powershell
docker compose down
```

Eliminar también el volumen y todos los datos locales:

```powershell
docker compose down --volumes
```

El último comando elimina la base de datos local y debe usarse con cuidado.
