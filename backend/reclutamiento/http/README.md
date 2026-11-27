# Pruebas HTTP con REST Client

Estos archivos permiten probar el API desde Visual Studio Code con la extensión
**REST Client**.

## Preparación

Desde la raíz del proyecto, iniciar PostgreSQL:

```powershell
docker compose up -d database
```

En otra terminal, iniciar el backend:

```powershell
cd backend\reclutamiento
.\mvnw.cmd spring-boot:run
```

## Ejecución

1. Abrir `candidates.http`.
2. Ejecutar primero **Crear candidato** mediante la opción `Send Request`.
3. Ejecutar las consultas siguientes en orden. REST Client reutilizará
   automáticamente el `id` de la respuesta de creación.
4. Abrir `candidate-errors.http` para comprobar las respuestas `400`, `404` y
   `409`.
5. En la prueba de duplicados, ejecutar primero **Preparar candidato**, después
   **Repetir el documento** y finalmente **Limpiar**.
6. Abrir `resumes.http` para probar el versionado y CRUD de currículums en el
   orden presentado.
7. Abrir `resume-errors.http` para comprobar sus validaciones y respuestas
   `404`.
8. Abrir `resume-sections.http` para probar formación académica, idiomas y
   empleo actual.
9. Abrir `resume-section-errors.http` para comprobar datos inválidos y la regla
   de un solo empleo actual por currículum.
10. Abrir `experience-sections.http` para probar experiencia profesional,
    experiencia docente y cursos impartidos.
11. Abrir `experience-section-errors.http` para comprobar fechas incoherentes,
    campos obligatorios y currículums inexistentes.
12. Abrir `recognition-sections.http` para probar catálogos, publicaciones,
    auditorías/consultorías y distinciones.
13. Abrir `recognition-section-errors.http` para probar catálogos duplicados o
    en uso, fechas futuras y referencias inexistentes.
14. Abrir `personal-sections.http` para probar afiliaciones, referencias
    laborales y declaraciones de familiares.
15. Abrir `personal-section-errors.http` para comprobar fechas, correos, años y
    currículums inexistentes.
16. Abrir `recruitment.http` y ejecutar en orden el flujo completo de una
    convocatoria, su postulación y los cambios de estado.
17. Abrir `recruitment-errors.http` para comprobar fechas y estados inválidos,
    convocatorias no abiertas, duplicados y eliminaciones protegidas.
18. Abrir `postulation-metadata.http` para probar tipos documentales,
    documentos adjuntos y asignación de etiquetas.
19. Abrir `postulation-metadata-errors.http` para probar hashes y catálogos
    duplicados, colores inválidos y tipos documentales en uso.
20. Abrir `trios.http` para crear una terna, incorporar una postulación,
    actualizar su puntaje y retirarla.
21. Abrir `trio-errors.http` para comprobar convocatorias en borrador,
    postulaciones no elegibles, puntajes inválidos y duplicados.
22. Para probar seguridad, iniciar la aplicación con `SECURITY_ENABLED=true` y
    ejecutar `security.http`. La configuración del administrador solo funciona
    una vez.
23. Abrir `security-errors.http` para comprobar accesos sin credenciales,
    contraseñas inválidas, duplicados y tipos de usuario en uso.
24. Abrir `search-reports.http` para probar búsquedas paginadas y reportes.
25. Abrir `search-report-errors.http` para comprobar estados, fechas y rangos
    de puntaje inválidos, además de reportes inexistentes.
26. Abrir `integration-config.http` para comprobar OpenAPI, Swagger UI y la
    política CORS del frontend.

La variable `{{$timestamp}}` genera un número de documento diferente en cada
ejecución, evitando conflictos con pruebas anteriores.
