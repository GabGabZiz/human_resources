# Escenarios de casos de uso y diseño de interfaces

## 1. Propósito y alcance

Este documento especifica los escenarios de uso y la respuesta visible del Sistema de Reclutamiento de la Universidad Católica Boliviana (UCB). La propuesta se basa en:

- Los requerimientos funcionales y no funcionales, las 17 historias de usuario, los diagramas UML y los maquetados del documento académico.
- La estructura y el comportamiento observable del repositorio `human_resources`, cuyo frontend está construido con Next.js y datos simulados.

La interfaz se entiende como la respuesta del sistema a cada interacción del usuario. Por eso, además de describir qué hace el usuario, se detallan los estados de carga, validación, éxito, error, vacío, autorización y confirmación.

## 2. Actores

| Actor | Responsabilidad principal | Acceso esperado |
|---|---|---|
| Analista de RR. HH. | Registrar, importar, revisar, buscar y mover postulaciones | Convocatorias, candidatos, hojas de vida y postulaciones |
| Coordinador de RR. HH. | Supervisar el embudo, revisar cumplimiento y consolidar ternas | Dashboard, ranking, ternas y reportes |
| Comité evaluador | Comparar candidatos y revisar la explicación del ranking | Resultados, ternas y evidencias permitidas |
| Administrador del sistema | Gestionar usuarios, roles, permisos y parámetros | Control de acceso y configuración |
| Auditor interno | Consultar accesos, cambios, exportaciones y eliminaciones | Logs de auditoría en modo lectura |
| Responsable de cumplimiento | Ejecutar y verificar políticas de retención | Retención, disposición y evidencia de eliminación |

## 3. Reglas transversales de interacción

1. Toda operación asíncrona debe mostrar un estado de carga y deshabilitar la acción que la inició para evitar duplicados.
2. Los errores deben indicar qué ocurrió y cómo corregirlo; no deben borrar los datos ya ingresados.
3. Las acciones destructivas o irreversibles requieren confirmación y una explicación de su efecto.
4. Las operaciones relevantes deben registrar usuario, fecha, acción, módulo, entidad afectada y resultado.
5. La visibilidad de datos y acciones depende del rol. Una acción no autorizada no se muestra; si se intenta por URL o API, el sistema responde “No tienes permiso para realizar esta acción”.
6. Las tablas deben contemplar estados de carga, datos, sin resultados, error y paginación.
7. Cada ranking debe mostrar los criterios, ponderaciones y evidencias que explican la posición; la decisión final continúa siendo humana.
8. Los formularios deben validar campos obligatorios, formato y coherencia antes de guardar.
9. La sesión inactiva debe advertir antes de expirar y cerrarse como máximo a los 30 minutos, según el requerimiento del proyecto.
10. La interfaz debe ser operable por teclado, cumplir contraste AA y mantener mensajes comprensibles sin depender únicamente del color.

## 4. Catálogo de casos de uso

| ID | Caso de uso | Actor principal | Interfaz principal | Situación actual en el repositorio |
|---|---|---|---|---|
| CU-00 | Autenticarse y gestionar sesión | Todos | Inicio de sesión | Parcial: formulario, validación básica y sesión en `localStorage`; API simulada |
| CU-01 | Gestionar convocatorias | Analista | Convocatorias | Parcial: listado, búsqueda y carga simulada; CRUD no implementado |
| CU-A1 | Importar postulaciones desde plantilla | Analista | Asistente de importación | No implementado |
| CU-A2 | Registrar postulación manual | Analista | Formulario de postulación | Maquetado en el PDF; no implementado en el repositorio |
| CU-A3 | Revisar campos extraídos del CV | Analista | Revisión OCR | No implementado |
| CU-A4 | Adjuntar respaldos | Analista | Documentos de la postulación | Parcial: carga genérica simulada |
| CU-A5 | Validar formato y coherencia | Analista | Formularios y revisión | Implementado: validación cliente/servidor, resumen y foco de errores, mensajes en español y confirmación de advertencias de coherencia |
| CU-A6 | Detectar y resolver duplicados | Analista | Comparación de candidatos | Implementado: detección automática por identidad/contacto, porcentaje y razones; resolución auditable como fusión, vínculo o personas distintas |
| CU-B1 | Buscar y filtrar candidatos | Analista | Candidatos/Postulaciones | Parcial: búsqueda local; botón de filtros sin comportamiento |
| CU-B2 | Ordenar resultados por reglas | Comité/Coordinador | Ranking explicable | No implementado |
| CU-B3 | Etiquetar postulaciones | Analista | Postulaciones | No implementado |
| CU-C1 | Cambiar etapa de la postulación | Analista | Detalle de postulación | Parcial: estados visibles; acción simulada con `alert` |
| CU-C2 | Generar y exportar terna | Analista/Coordinador | Creación de terna | Implementado: creación ponderada de tres integrantes, revisión del comité y exportación PDF descargable |
| CU-D1 | Administrar permisos por rol | Administrador | Control de acceso | Parcial: listado; acciones simuladas con `alert` |
| CU-D2 | Consultar auditoría | Auditor | Logs | Parcial: listado y búsqueda; detalle simulado |
| CU-D3 | Aplicar retención y eliminación | Responsable | Retención documental | No implementado |
| CU-E1 | Visualizar embudo por convocatoria | Coordinador | Dashboard | Parcial: gráficos estáticos sin convocatoria ni datos reales |
| CU-E2 | Consultar resumen de terna | Coordinador/Comité | Detalle de terna | Parcial: listado de integrantes; no hay fortalezas/debilidades |
| CU-E3 | Ver cumplimiento de requisitos mínimos | Comité/Coordinador | Cumplimiento | No implementado |

## 5. Escenarios de casos de uso

### CU-00. Autenticarse y gestionar sesión

**Actor principal:** usuario autorizado.  
**Precondiciones:** la cuenta existe y está activa.  
**Disparador:** el usuario abre el sistema o una ruta protegida.

**Flujo principal**

1. El sistema presenta correo y contraseña.
2. El usuario completa ambos campos y selecciona **Ingresar**.
3. El sistema valida campos obligatorios y formato del correo.
4. El sistema muestra **Verificando credenciales...** y bloquea temporalmente el botón.
5. Al validar la identidad, crea la sesión, registra el acceso y dirige al módulo permitido por el rol.
6. La barra superior muestra nombre, rol y acceso a cerrar sesión.

**Alternativas y excepciones**

- Credenciales incorrectas: mensaje general “Correo o contraseña incorrectos”; no se revela cuál dato falló.
- Quinto intento fallido: la cuenta se bloquea temporalmente y el sistema informa el canal de recuperación.
- Cuenta inactiva: se deniega el acceso y se indica contactar al administrador.
- Sesión próxima a vencer: diálogo con contador y acciones **Continuar sesión** / **Cerrar sesión**.
- Ruta no autorizada: pantalla 403 con acceso para volver al módulo permitido.

**Postcondición:** sesión activa o intento rechazado y auditado.

### CU-01. Gestionar convocatorias

**Actor principal:** analista de RR. HH.  
**Precondiciones:** sesión activa y permiso de gestión de convocatorias.  
**Disparador:** el usuario abre **Convocatorias**.

**Flujo principal**

1. El sistema carga el listado con título, descripción, requisitos, fecha límite y estado.
2. El usuario puede buscar, filtrar por estado o fecha y abrir una convocatoria.
3. Al seleccionar **Nueva convocatoria**, el sistema presenta un formulario con requisitos obligatorios y criterios de evaluación.
4. El usuario guarda.
5. El sistema valida, persiste, registra la acción y muestra “Convocatoria creada correctamente”.
6. La nueva convocatoria aparece en el listado sin recargar toda la página.

**Alternativas y excepciones**

- Campos incompletos o fecha límite pasada: errores junto al campo y resumen al inicio del formulario.
- Edición concurrente: el sistema advierte que la convocatoria cambió y permite recargar o comparar.
- Eliminación con postulaciones: se bloquea la eliminación y se ofrece **Cerrar convocatoria**.

**Postcondición:** convocatoria creada, actualizada, cerrada o eliminada según reglas.

### CU-A1. Importar postulaciones desde plantilla

**Actor principal:** analista de RR. HH.  
**Precondiciones:** convocatoria activa y archivo CSV/XLSX disponible.  
**Disparador:** el usuario selecciona **Importar plantilla**.

**Flujo principal**

1. El sistema abre un asistente con las etapas **Archivo**, **Mapeo**, **Validación** y **Resultado**.
2. El usuario selecciona o arrastra un archivo.
3. El sistema valida extensión, tamaño y encabezados; luego muestra una vista previa.
4. El usuario confirma o corrige el mapeo de columnas.
5. El sistema analiza formatos, campos obligatorios, coherencia y posibles duplicados.
6. El sistema muestra el resumen: filas válidas, observadas, duplicadas y rechazadas.
7. El usuario confirma la importación de las filas válidas.
8. El sistema procesa, muestra progreso y entrega un reporte descargable de errores y resultados.

**Alternativas y excepciones**

- Archivo incompatible: no se procesa y se ofrece descargar la plantilla correcta.
- Encabezado desconocido: se solicita mapeo manual.
- Fila observada: puede corregirse en línea o excluirse.
- Interrupción: el sistema conserva el lote con estado **Incompleto** para reintento.

**Postcondición:** lote importado con trazabilidad, o lote rechazado sin crear registros parciales no identificados.

### CU-A2. Registrar una postulación manual

**Actor principal:** analista de RR. HH.  
**Precondiciones:** convocatoria disponible.  
**Disparador:** el usuario selecciona **Nueva postulación manual**.

**Flujo principal**

1. El sistema muestra un formulario por secciones: candidato, convocatoria, formación, experiencia, disponibilidad y documentos.
2. El usuario ingresa los datos mínimos y adjunta el CV.
3. El sistema valida progresivamente sin interrumpir la escritura.
4. Al guardar, busca coincidencias por documento, correo y nombre.
5. Si no hay duplicados, crea o vincula al candidato, crea la postulación en **Recepción**, registra responsable y fecha.
6. El sistema muestra el número de postulación y acciones **Ver detalle** / **Registrar otra**.

**Alternativas y excepciones**

- Candidato existente: se propone vincular la postulación al perfil encontrado.
- Formulario incompleto: se mantiene el borrador y se indican los campos pendientes.
- Convocatoria cerrada: se bloquea el registro, salvo permiso excepcional documentado.

**Postcondición:** postulación creada o borrador guardado.

### CU-A3. Revisar y confirmar campos extraídos del CV

**Actor principal:** analista de RR. HH.  
**Precondiciones:** CV PDF/imagen cargado y OCR finalizado.  
**Disparador:** el sistema solicita revisar la extracción.

**Flujo principal**

1. El sistema presenta el documento a la izquierda y los campos extraídos a la derecha.
2. Cada campo muestra valor, nivel de confianza y referencia visual al fragmento de origen.
3. El usuario confirma, corrige o marca un campo como no disponible.
4. El sistema vuelve a validar formatos y coherencia.
5. El usuario selecciona **Confirmar información**.
6. El sistema guarda el dato normalizado y conserva el texto original y la autoría de la corrección.

**Alternativas y excepciones**

- OCR ilegible: se ofrece captura manual sin inventar valores.
- Confianza baja: el campo queda destacado y no puede confirmarse sin revisión explícita.
- Inconsistencia de fechas: el sistema explica la regla incumplida.

**Postcondición:** extracción confirmada, corregida y auditada.

### CU-A4. Adjuntar respaldos a una postulación

**Actor principal:** analista de RR. HH.  
**Precondiciones:** postulación existente.  
**Disparador:** el usuario selecciona **Adjuntar documento**.

**Flujo principal**

1. El sistema solicita tipo documental, archivo y descripción opcional.
2. El usuario selecciona uno o varios PDF/imágenes.
3. El sistema valida formato, tamaño, malware y duplicidad de archivo.
4. Durante la carga muestra nombre, tamaño, progreso y acción de cancelar.
5. Al finalizar, añade el documento al expediente y muestra “Documento adjuntado correctamente”.

**Alternativas y excepciones**

- Archivo no admitido o excedido: se rechaza solo ese archivo con la causa.
- Falla de red: se ofrece reintento sin perder la selección.
- Documento repetido: se consulta si debe conservarse como nueva versión.

**Postcondición:** respaldo vinculado y auditable.

### CU-A5. Validar formato, completitud y coherencia

**Actor principal:** analista; actor secundario: servicio de validación.  
**Precondiciones:** formulario o lote con datos.  
**Disparador:** cambio de campo, avance de etapa o intento de guardar.

**Flujo principal**

1. El sistema valida obligatorios, correo, documento, fechas y catálogos normalizados.
2. Los errores aparecen junto al dato, con texto específico.
3. Al intentar guardar, el sistema lleva el foco al primer error y muestra el total de pendientes.
4. Cuando todos los errores bloqueantes se corrigen, habilita **Guardar/Continuar**.
5. Las advertencias no bloqueantes requieren confirmación del usuario.

**Alternativas y excepciones:** si el servicio de catálogos no está disponible, el sistema permite guardar un borrador, pero no finalizar el registro.

**Postcondición:** datos válidos o borrador identificado como incompleto.

### CU-A6. Detectar y resolver candidatos duplicados

**Actor principal:** analista de RR. HH.  
**Precondiciones:** existe una coincidencia probable.  
**Disparador:** registro manual, OCR o importación.

**Flujo principal**

1. El sistema muestra candidatos similares con porcentaje y razones de coincidencia.
2. El usuario compara documento, correo, teléfono, formación y postulaciones previas.
3. Selecciona **Vincular con existente**, **Fusionar** o **Crear como persona distinta**.
4. Para fusionar, el sistema solicita elegir el valor que prevalece en cada conflicto.
5. El sistema muestra un resumen de cambios y solicita confirmación.
6. Tras confirmar, conserva el historial de identificadores y registra la fusión.

**Alternativas y excepciones:** sin permiso de fusión, el usuario puede marcar el caso para revisión del administrador.

**Postcondición:** unicidad preservada o caso pendiente de resolución.

**Implementación actual:** al crear o actualizar un candidato se comparan nombre, documento, correo,
teléfono, fecha de nacimiento y dirección. Las coincidencias probables quedan persistidas para su
revisión. El analista puede fusionar (seleccionando el perfil principal), vincular o marcar como
personas distintas; la resolución, fecha y responsable quedan registradas. La fusión transfiere las
hojas de vida al perfil principal, mantiene el perfil secundario como antecedente inactivo y bloquea
la operación si ambos perfiles participan en una misma convocatoria.

### CU-B1. Buscar y filtrar candidatos

**Actor principal:** analista de RR. HH.  
**Precondiciones:** existen candidatos visibles para el rol.  
**Disparador:** el usuario escribe una búsqueda o abre filtros.

**Flujo principal**

1. El sistema busca por nombre, documento, correo y términos normalizados.
2. El usuario filtra por convocatoria, formación, años de experiencia, disponibilidad, estado y etiquetas.
3. El sistema muestra filtros activos, número total, tiempo de respuesta y resultados paginados.
4. El usuario puede limpiar un filtro individual o todos.
5. La exportación conserva exactamente los filtros aplicados.

**Alternativas y excepciones**

- Sin resultados: el sistema conserva los filtros y propone cuáles ampliar; no muestra una tabla vacía sin explicación.
- Error de consulta: muestra **Reintentar** y mantiene los criterios ingresados.

**Postcondición:** conjunto filtrado listo para revisión o ranking.

### CU-B2. Ordenar resultados mediante reglas explicables

**Actor principal:** coordinador o comité.  
**Precondiciones:** convocatoria y conjunto de candidatos seleccionados.  
**Disparador:** el usuario selecciona **Aplicar ranking**.

**Flujo principal**

1. El sistema muestra reglas disponibles y sus ponderaciones.
2. El usuario selecciona o ajusta una configuración autorizada.
3. El sistema calcula el puntaje y ordena a los candidatos.
4. Cada fila muestra puntaje total, requisitos cumplidos y acción **Ver explicación**.
5. Al abrir la explicación, el sistema detalla regla, peso, evidencia y aporte al puntaje.
6. El sistema registra la versión de reglas utilizada.

**Alternativas y excepciones**

- Dato faltante: se muestra como “Sin evidencia”, nunca como cumplimiento.
- Regla inválida: se identifica la regla y no se publica el ranking parcial como definitivo.
- Cambio de ponderación: el sistema advierte que recalculará todos los resultados.

**Postcondición:** ranking reproducible y explicable.

### CU-B3. Etiquetar postulaciones

**Actor principal:** analista de RR. HH.  
**Precondiciones:** una o más postulaciones seleccionadas.  
**Disparador:** el usuario selecciona **Agregar etiqueta**.

**Flujo principal**

1. El sistema ofrece etiquetas permitidas, por ejemplo: **Completo**, **Observado**, **Urgente**.
2. El usuario selecciona una etiqueta y, si corresponde, agrega una nota.
3. El sistema actualiza las filas, confirma cuántos registros cambiaron y registra la acción.
4. La etiqueta queda disponible como filtro.

**Alternativas y excepciones:** si alguna postulación no puede modificarse, el sistema informa éxito parcial con el detalle de los registros omitidos.

**Postcondición:** etiquetas actualizadas y filtrables.

### CU-C1. Cambiar la etapa de una postulación

**Actor principal:** analista de RR. HH.  
**Precondiciones:** postulación existente y transición permitida.  
**Disparador:** el usuario selecciona **Cambiar estado**.

**Flujo principal**

1. El sistema muestra etapa actual, transiciones válidas y línea de tiempo.
2. El usuario elige la nueva etapa: Recepción, Revisión, Evaluación, Terna o Decisión.
3. El sistema solicita responsable, fecha efectiva y comentario cuando la regla lo exige.
4. El sistema valida la transición y los requisitos de entrada.
5. Tras confirmar, actualiza el estado, agrega el evento a la línea de tiempo y notifica “Postulación movida a [etapa]”.

**Alternativas y excepciones**

- Transición no permitida: se explica la secuencia válida.
- Requisitos pendientes: se listan los documentos o campos que impiden avanzar.
- Cambio excepcional: requiere permiso elevado y justificación obligatoria.

**Postcondición:** nueva etapa con responsable y timestamp, o estado original sin cambios.

### CU-C2. Generar y exportar una terna

**Actor principal:** analista o coordinador.  
**Precondiciones:** convocatoria activa y al menos tres candidatos elegibles.  
**Disparador:** el usuario selecciona **Crear terna**.

**Flujo principal**

1. El sistema muestra candidatos ordenados, cumplimiento y explicación del ranking.
2. El usuario selecciona tres candidatos.
3. El sistema valida cantidad, elegibilidad y duplicados.
4. El sistema genera una comparación de formación, experiencia, fortalezas, debilidades y cumplimiento.
5. El usuario guarda la terna y selecciona **Exportar PDF** o **Exportar CSV**.
6. El sistema genera el archivo con convocatoria, fecha, versión de reglas y filtros aplicados.

**Alternativas y excepciones**

- Menos de tres elegibles: se bloquea la terna definitiva y se permite guardar un borrador.
- Exportación fallida: el sistema conserva la terna y ofrece reintento.
- Sustitución posterior: se crea una nueva versión, sin sobrescribir la anterior.

**Postcondición:** terna versionada, auditable y exportable.

**Implementación actual:** la terna puede descargarse en PDF desde el listado o desde su pantalla de
revisión. El documento incluye convocatoria, estado, fecha, versión, responsable, ponderaciones,
integrantes, puntajes, justificación individual, resultados por criterio, observaciones del comité y
numeración de páginas. Los errores de generación o descarga se muestran al usuario sin modificar la
terna persistida.

### CU-D1. Administrar permisos por rol

**Actor principal:** administrador del sistema.  
**Precondiciones:** sesión administrativa.  
**Disparador:** el usuario abre **Control de acceso**.

**Flujo principal**

1. El sistema lista nombre, correo, rol, estado y último acceso.
2. El administrador abre un usuario y selecciona un rol.
3. El sistema muestra una matriz previa de permisos ganados y perdidos.
4. El administrador confirma el cambio.
5. El sistema aplica los permisos, registra la acción y muestra “Rol actualizado”.

**Alternativas y excepciones**

- Último administrador activo: no puede desactivarse ni perder privilegios administrativos.
- Usuario con sesión abierta: el sistema informa si el cambio tendrá efecto inmediato.
- Acción no autorizada: respuesta 403 auditada.

**Postcondición:** acceso actualizado sin dejar al sistema sin administración.

### CU-D2. Consultar la auditoría

**Actor principal:** auditor interno.  
**Precondiciones:** permiso de lectura de auditoría.  
**Disparador:** el usuario abre **Logs**.

**Flujo principal**

1. El sistema muestra fecha/hora, usuario, acción, módulo, entidad y resultado.
2. El auditor filtra por rango de fechas, usuario, acción, módulo y estado.
3. El sistema actualiza el listado y el total.
4. El auditor abre un evento para ver valores anteriores/nuevos, IP o contexto permitido y correlación de solicitud.
5. Si exporta, el sistema genera un archivo con filtros y fecha de corte y registra la exportación.

**Alternativas y excepciones:** los datos sensibles no necesarios se enmascaran; los logs no se eliminan desde esta interfaz.

**Postcondición:** evidencia consultada o exportada sin alterar el registro.

### CU-D3. Aplicar políticas de retención y eliminación

**Actor principal:** responsable de cumplimiento.  
**Precondiciones:** políticas vigentes y permiso especial.  
**Disparador:** vence el plazo de conservación o se ejecuta una revisión programada.

**Flujo principal**

1. El sistema lista expedientes candidatos a disposición, agrupados por política.
2. El usuario revisa tipo documental, fecha base, plazo, acción y bloqueos legales.
3. Selecciona expedientes y solicita **Ejecutar disposición**.
4. El sistema muestra un resumen irreversible y exige confirmación reforzada.
5. El sistema elimina o anonimiza según política, conserva la evidencia mínima autorizada y genera acta.

**Alternativas y excepciones**

- Bloqueo legal o proceso activo: el expediente se excluye con motivo.
- Error parcial: se informa cada expediente afectado; no se declara éxito total.
- Modo simulación: genera el reporte sin modificar datos.

**Postcondición:** disposición ejecutada y auditada, o expediente retenido con justificación.

### CU-E1. Visualizar el embudo por convocatoria

**Actor principal:** coordinador de RR. HH.  
**Precondiciones:** existen postulaciones y permiso de indicadores.  
**Disparador:** el usuario abre **Resumen** y elige una convocatoria.

**Flujo principal**

1. El sistema muestra fecha de actualización y filtros activos.
2. Presenta cantidades y conversión por Recepción, Revisión, Evaluación, Terna y Decisión.
3. El usuario selecciona una etapa.
4. El sistema desglosa candidatos, tiempo promedio, vencidos y responsables.
5. El usuario puede navegar al listado ya filtrado.

**Alternativas y excepciones:** sin datos suficientes, el sistema muestra qué falta; no reemplaza valores con ceros ambiguos.

**Postcondición:** cuello de botella identificado y trazable a postulaciones.

### CU-E2. Consultar el resumen de una terna

**Actor principal:** coordinador o comité.  
**Precondiciones:** terna guardada.  
**Disparador:** el usuario abre una terna.

**Flujo principal**

1. El sistema muestra convocatoria, versión, estado y tres integrantes.
2. Presenta comparación homogénea de requisitos, formación, experiencia y disponibilidad.
3. Cada fortaleza o debilidad incluye evidencia y origen.
4. El usuario abre el perfil o documento permitido sin perder la comparación.
5. El sistema permite registrar observaciones del comité separadas del puntaje automático.

**Alternativas y excepciones:** si cambió un dato desde la generación, el sistema advierte que el resumen está desactualizado y ofrece crear una nueva versión.

**Postcondición:** terna revisada con separación clara entre evidencia, cálculo y decisión humana.

### CU-E3. Ver el cumplimiento de requisitos mínimos

**Actor principal:** coordinador o comité.  
**Precondiciones:** convocatoria con requisitos configurados.  
**Disparador:** el usuario abre **Cumplimiento**.

**Flujo principal**

1. El sistema calcula y muestra el porcentaje de candidatos que cumplen todos los requisitos mínimos.
2. Presenta una matriz candidato-requisito con estados **Cumple**, **No cumple** y **Sin evidencia**.
3. El usuario selecciona una celda.
4. El sistema muestra la evidencia, la regla y el origen del dato.
5. Los filtros permiten comparar convocatorias y exportar el resultado.

**Alternativas y excepciones:** una regla modificada obliga a recalcular y muestra la versión anterior como histórica.

**Postcondición:** cumplimiento explicable y reproducible.

## 6. Diseño de interfaces

### 6.1. Arquitectura de navegación propuesta

```mermaid
flowchart LR
    A[Inicio de sesión] --> B[Convocatorias]
    B --> C[Candidatos]
    B --> D[Postulaciones]
    C --> E[Perfil de candidato]
    D --> F[Detalle y línea de tiempo]
    D --> G[Ranking y selección]
    G --> H[Crear terna]
    H --> I[Resumen y exportación]
    B --> J[Dashboard por convocatoria]
    K[Control de acceso] --> L[Usuarios y roles]
    K --> M[Auditoría]
    K --> N[Retención]
```

### 6.2. Estructura global

- **Barra lateral:** Convocatorias, Candidatos, Postulaciones, Hojas de vida, Resumen, Creación de ternas, Ternas, Control de acceso, Logs y Retención.
- **Barra superior:** contexto actual, notificaciones, nombre, rol y menú de sesión.
- **Área principal:** título, acción principal, búsqueda/filtros, contenido y mensajes del sistema.
- **Panel lateral de detalle:** para ver o editar sin perder la posición del listado.
- **Notificaciones breves:** confirmaciones no críticas; los errores que requieren acción permanecen visibles.

### 6.3. Pantallas y respuesta del sistema

#### Pantalla 1. Inicio de sesión

**Componentes:** correo, contraseña, mostrar/ocultar contraseña, **Ingresar**, enlace de recuperación.  
**Respuestas:** validación junto al campo; indicador de verificación; error general de credenciales; aviso de bloqueo; redirección según rol.

#### Pantalla 2. Convocatorias

**Componentes:** buscador, filtros de estado/fecha/unidad, tabla, **Nueva convocatoria**, acciones por fila.  
**Respuestas:** conteo de resultados, etiquetas de estado, confirmación de guardado, bloqueo razonado de eliminación y estado vacío accionable.

#### Pantalla 3. Asistente de ingreso de postulaciones

**Componentes:** selector **Manual / Plantilla / OCR**, barra de pasos, zona de carga, mapeo, validación, duplicados y resumen.  
**Respuestas:** progreso por archivo y lote; errores por fila/campo; nivel de confianza OCR; comparación de duplicados; reporte final.

#### Pantalla 4. Candidatos

**Componentes:** búsqueda, filtros avanzados, total, tabla paginada, etiquetas, selección múltiple y exportación.  
**Respuestas:** filtros activos, carga parcial, “sin resultados” contextual, error con reintento y confirmación de exportación.

#### Pantalla 5. Perfil del candidato

**Componentes:** identidad, formación, experiencia, habilidades, postulaciones, documentos y actividad.  
**Respuestas:** indicador de completitud, campos observados, historial de cambios y permisos aplicados al contenido sensible.

#### Pantalla 6. Postulaciones

**Componentes:** tabla o tablero por etapa, filtros, etiquetas, responsable, vencimiento y menú de acciones.  
**Respuestas:** estado visible con texto e icono; transición confirmada; requisitos pendientes; actualización de la línea de tiempo.

#### Pantalla 7. Ranking y creación de terna

**Componentes:** reglas y versión, tabla ordenada, puntaje, explicación, selector de tres candidatos y comparación.  
**Respuestas:** recálculo visible, desglose de puntaje, advertencia por datos faltantes, validación “3 de 3 seleccionados” y confirmación versionada.

#### Pantalla 8. Resumen de terna

**Componentes:** tres columnas comparables, requisitos, fortalezas, debilidades, evidencia, observaciones y exportación.  
**Respuestas:** aviso de desactualización, generación de archivo, error de exportación con reintento y registro de versión.

#### Pantalla 9. Dashboard

**Componentes:** selector de convocatoria, rango de fechas, embudo, tiempo por etapa, cumplimiento y documentación incompleta.  
**Respuestas:** fecha de actualización, estado sin datos, navegación desde cada indicador al listado filtrado y detalle de fórmula/definición.

#### Pantalla 10. Control de acceso, auditoría y retención

**Componentes:** usuarios/roles, matriz de permisos, logs filtrables, detalle de evento, políticas y lotes de disposición.  
**Respuestas:** comparación de permisos, confirmación reforzada, enmascaramiento de datos, reporte de disposición y resultado parcial explícito.

## 7. Matriz interacción-respuesta

| Interacción del usuario | Respuesta inmediata del sistema | Respuesta final | Si ocurre un error |
|---|---|---|---|
| Escribir en búsqueda | Actualiza o demora brevemente la consulta | Total y listado filtrado | Mantiene el texto y ofrece reintento |
| Aplicar filtros | Muestra filtros activos | Resultados y conteo | Conserva filtros y explica la falla |
| Subir archivo | Muestra nombre, tipo, tamaño y progreso | Archivo vinculado y confirmación | Señala el archivo fallido y permite reintentar |
| Guardar formulario | Deshabilita el botón y muestra progreso | ID creado, confirmación y siguiente acción | Enfoca el primer error y conserva datos |
| Cambiar estado | Presenta solo transiciones válidas | Actualiza estado y línea de tiempo | Explica regla o requisito pendiente |
| Aplicar ranking | Muestra versión y cálculo en curso | Orden, puntaje y explicación | Identifica regla inválida; no publica resultado parcial |
| Crear terna | Indica “n de 3 seleccionados” | Terna versionada | Mantiene selección y lista impedimentos |
| Exportar | Muestra generación en curso | Descarga y registra exportación | Permite reintentar sin reconstruir filtros |
| Cambiar rol | Compara permisos antes/después | Rol actualizado | Revierte y explica la restricción |
| Eliminar/retener | Solicita confirmación reforzada | Resultado y evidencia auditada | Reporta éxito parcial por entidad |

## 8. Estados mínimos que debe diseñar cada pantalla

1. **Inicial:** controles listos y contexto visible.
2. **Carga:** esqueleto o mensaje específico; no una pantalla en blanco.
3. **Con datos:** contenido, total, filtros y acciones permitidas.
4. **Vacío:** explicación y acción razonable para continuar.
5. **Sin resultados:** diferencia clara respecto de “no existen datos”.
6. **Validación:** campo, causa y corrección esperada.
7. **Éxito:** qué se completó y qué puede hacerse después.
8. **Error recuperable:** causa comprensible, datos conservados y reintento.
9. **Sin permiso:** motivo general y retorno seguro.
10. **Confirmación crítica:** objeto afectado, alcance, reversibilidad y acción explícita.

## 9. Criterios de aceptación de la interfaz

- Una búsqueda típica puede completarse en pocas interacciones y responder en hasta 1,5 segundos para 25 resultados.
- La interfaz no permite finalizar registros con errores bloqueantes.
- Los estados y resultados se entienden sin depender solo del color.
- El foco del teclado sigue un orden lógico y los diálogos devuelven el foco a su origen.
- Toda acción relevante genera una entrada de auditoría consultable.
- La exportación incluye filtros, convocatoria, fecha de corte y versión de reglas.
- El ranking explica el aporte de cada criterio y diferencia dato faltante de incumplimiento.
- Las acciones disponibles coinciden con el rol del usuario.
- La importación de 2.000 registros muestra progreso y entrega reporte de errores.
- La sesión informa su vencimiento y se cierra de forma segura por inactividad.

## 10. Decisiones recomendadas para alinear el repositorio

1. Sustituir las acciones basadas en `alert` por paneles o diálogos con respuesta verificable.
2. Implementar el botón de filtros y hacer visibles los filtros activos.
3. Crear la ruta de **Creación de ternas**, actualmente enlazada desde el menú pero ausente.
4. Separar la carga de documentos genérica en flujos de CV, respaldos, plantilla y OCR.
5. Conectar el dashboard a datos de convocatoria y reemplazar valores estáticos por métricas definidas.
6. Implementar autorización real en servidor; `localStorage` no es suficiente para proteger rutas ni datos.
7. Añadir tratamiento de respuestas HTTP no exitosas antes de asumir que una operación funcionó.
8. Incorporar confirmación, auditoría y control de permisos para editar, exportar y eliminar.
9. Añadir estados de error a las consultas; actualmente varios listados solo finalizan el indicador de carga.
10. Corregir la navegación a rutas inexistentes de creación de ternas y ayuda, o retirar temporalmente esos enlaces.
