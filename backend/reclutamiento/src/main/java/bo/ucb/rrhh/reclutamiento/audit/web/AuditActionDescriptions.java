package bo.ucb.rrhh.reclutamiento.audit.web;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Produces human-readable, non-sensitive descriptions for the audit table.
 * The description is derived only from routing metadata; request bodies are never inspected.
 */
public final class AuditActionDescriptions {

    private static final Pattern LAST_NUMERIC_SEGMENT = Pattern.compile("(?:^|/)(\\d+)(?:/|$)");
    private static final Pattern CANDIDATE_RESUMES = Pattern.compile("^/api/candidates/(\\d+)/resumes(?:/.*)?$");
    private static final Pattern RESUME_SECTION = Pattern.compile("^/api/resumes/(\\d+)/[^/]+$");
    private static final Pattern CALL_CHILDREN = Pattern.compile("^/api/calls/(\\d+)/(postulations|trios)(?:/preview)?$");
    private static final Pattern POSTULATION_CHILDREN = Pattern.compile("^/api/postulations/(\\d+)/(documents|tags|transitions)(?:/\\d+)?$");

    private AuditActionDescriptions() {
    }

    public static String describe(
            String method,
            String path,
            String entity,
            String entityId,
            int httpStatus
    ) {
        String verb = method == null ? "GET" : method.toUpperCase(Locale.ROOT);
        String safePath = path == null ? "" : path;
        boolean failed = httpStatus >= 400;

        String authentication = authenticationAction(verb, safePath, failed);
        if (authentication != null) return authentication;

        if (safePath.endsWith("/export")) {
            return outcome(failed, "Exportó los eventos de auditoría", "Intentó exportar los eventos de auditoría");
        }
        if (safePath.equals("/api/resumes/ocr/preview")) {
            return outcome(failed, "Analizó imágenes de una hoja de vida con OCR", "Intentó analizar imágenes con OCR");
        }
        if (safePath.matches("^/api/(?:candidates/\\d+/)?resumes/ocr/confirmed$")) {
            return outcome(failed,
                    "Importó una hoja de vida mediante OCR" + idSuffix(entityId),
                    "Intentó importar una hoja de vida mediante OCR");
        }
        if (safePath.equals("/api/resumes/import/preview")) {
            return outcome(failed, "Previsualizó la importación de una hoja de vida en PDF", "Intentó previsualizar una hoja de vida en PDF");
        }
        if (safePath.matches("^/api/(?:candidates/\\d+/)?resumes/import(?:/confirmed)?$")) {
            return outcome(failed,
                    "Importó una hoja de vida desde PDF" + idSuffix(entityId),
                    "Intentó importar una hoja de vida desde PDF");
        }
        if (safePath.matches("^/api/(?:candidates/\\d+/)?resumes/manual$")) {
            return outcome(failed,
                    "Registró manualmente una hoja de vida" + idSuffix(entityId),
                    "Intentó registrar manualmente una hoja de vida");
        }
        if (safePath.matches("^/api/candidates/\\d+/resumes/pdf$") && "POST".equals(verb)) {
            return outcome(failed,
                    "Creó una hoja de vida desde PDF" + idSuffix(entityId),
                    "Intentó crear una hoja de vida desde PDF");
        }
        if (safePath.matches("^/api/resumes/\\d+/file$") && "GET".equals(verb)) {
            return outcome(failed,
                    "Descargó el PDF de la hoja de vida" + idSuffix(pathId(safePath)),
                    "Intentó descargar el PDF de una hoja de vida");
        }
        if (safePath.matches("^/api/candidates/\\d+/documents$") && "POST".equals(verb)) {
            return outcome(failed,
                    "Adjuntó documentos de respaldo al candidato" + idSuffix(pathId(safePath)),
                    "Intentó adjuntar documentos de respaldo a un candidato");
        }
        if (safePath.matches("^/api/candidate-documents/\\d+/file$") && "GET".equals(verb)) {
            return outcome(failed,
                    "Consultó un documento de respaldo" + idSuffix(pathId(safePath)),
                    "Intentó consultar un documento de respaldo");
        }
        if (safePath.matches("^/api/candidate-documents/\\d+$") && "DELETE".equals(verb)) {
            return outcome(failed,
                    "Eliminó un documento de respaldo" + idSuffix(pathId(safePath)),
                    "Intentó eliminar un documento de respaldo");
        }
        if (safePath.matches("^/api/trios/\\d+/pdf$") && "GET".equals(verb)) {
            return outcome(failed,
                    "Descargó el PDF de la terna" + idSuffix(pathId(safePath)),
                    "Intentó descargar el PDF de una terna");
        }

        String recruitment = recruitmentAction(verb, safePath, entityId, failed);
        if (recruitment != null) return recruitment;

        String nested = nestedAction(verb, safePath, entity, entityId, failed);
        if (nested != null) return nested;

        String singular = lower(entity == null || entity.isBlank() ? "recurso" : entity);
        String plural = plural(entity);
        if ("GET".equals(verb)) {
            if (safePath.endsWith("/search")) {
                return outcome(failed, "Consultó el listado filtrado de " + plural, "Intentó consultar el listado filtrado de " + plural);
            }
            if (endsWithNumericId(safePath)) {
                return outcome(failed, "Consultó " + singular + idSuffix(entityId), "Intentó consultar " + singular + idSuffix(entityId));
            }
            return outcome(failed, "Consultó el listado de " + plural, "Intentó consultar el listado de " + plural);
        }
        return switch (verb) {
            case "POST" -> outcome(failed, "Creó " + singular + idSuffix(entityId), "Intentó crear " + singular);
            case "PUT", "PATCH" -> outcome(failed, "Actualizó " + singular + idSuffix(entityId), "Intentó actualizar " + singular + idSuffix(entityId));
            case "DELETE" -> outcome(failed, "Eliminó " + singular + idSuffix(entityId), "Intentó eliminar " + singular + idSuffix(entityId));
            default -> outcome(failed, "Ejecutó una acción sobre " + singular + idSuffix(entityId), "Intentó ejecutar una acción sobre " + singular + idSuffix(entityId));
        };
    }

    private static String authenticationAction(String method, String path, boolean failed) {
        if ("POST".equals(method) && path.equals("/api/auth/login")) {
            return outcome(failed, "Inició sesión", "Intentó iniciar sesión sin éxito");
        }
        if ("POST".equals(method) && path.equals("/api/auth/logout")) {
            return outcome(failed, "Cerró sesión", "Intentó cerrar sesión");
        }
        if ("GET".equals(method) && path.equals("/api/auth/me")) {
            return outcome(failed, "Validó la sesión activa", "Intentó validar la sesión activa");
        }
        if ("POST".equals(method) && path.equals("/api/auth/password-reset/request")) {
            return outcome(failed, "Solicitó el restablecimiento de contraseña", "Intentó solicitar el restablecimiento de contraseña");
        }
        if ("POST".equals(method) && path.equals("/api/auth/password-reset/confirm")) {
            return outcome(failed, "Restableció su contraseña", "Intentó restablecer su contraseña");
        }
        if ("POST".equals(method) && path.equals("/api/setup/admin")) {
            return outcome(failed, "Configuró la cuenta administradora inicial", "Intentó configurar la cuenta administradora inicial");
        }
        return null;
    }

    private static String recruitmentAction(String method, String path, String entityId, boolean failed) {
        if (path.matches("^/api/postulations/\\d+/transitions$")) {
            String id = pathId(path);
            if ("GET".equals(method)) {
                return outcome(failed, "Consultó el historial de estados de la postulación" + idSuffix(id), "Intentó consultar el historial de una postulación" + idSuffix(id));
            }
            return outcome(failed, "Cambió el estado de la postulación" + idSuffix(id), "Intentó cambiar el estado de la postulación" + idSuffix(id));
        }
        if (path.matches("^/api/candidates/duplicates/\\d+/resolve$") && "POST".equals(method)) {
            return outcome(failed, "Resolvió el posible duplicado de candidato" + idSuffix(pathId(path)), "Intentó resolver un posible duplicado de candidato" + idSuffix(pathId(path)));
        }
        if (path.equals("/api/candidates/duplicates") && "GET".equals(method)) {
            return outcome(failed, "Consultó el listado de posibles candidatos duplicados", "Intentó consultar posibles candidatos duplicados");
        }
        if (path.matches("^/api/evaluations/\\d+$") && "PUT".equals(method)) {
            return outcome(failed, "Evaluó la postulación" + idSuffix(pathId(path)), "Intentó evaluar la postulación" + idSuffix(pathId(path)));
        }
        if (path.equals("/api/evaluations") && "GET".equals(method)) {
            return outcome(failed, "Consultó el ranking de evaluaciones", "Intentó consultar el ranking de evaluaciones");
        }
        if (path.equals("/api/ranking-configurations") && "POST".equals(method)) {
            return outcome(failed, "Creó una configuración de ponderación" + idSuffix(entityId), "Intentó crear una configuración de ponderación");
        }
        if (path.matches("^/api/trios/\\d+/observations$")) {
            if ("POST".equals(method)) {
                return outcome(failed, "Agregó una observación a la terna" + idSuffix(pathId(path)), "Intentó agregar una observación a la terna" + idSuffix(pathId(path)));
            }
            if ("GET".equals(method)) {
                return outcome(failed, "Consultó las observaciones de la terna" + idSuffix(pathId(path)), "Intentó consultar las observaciones de la terna" + idSuffix(pathId(path)));
            }
        }
        if (path.matches("^/api/trios/\\d+/items$") && "POST".equals(method)) {
            String trioId = pathId(path);
            return outcome(failed,
                    "Agregó integrante" + idSuffix(entityId) + " a la terna con ID " + trioId,
                    "Intentó agregar un integrante a la terna con ID " + trioId);
        }
        if (path.matches("^/api/postulations/\\d+/tags/\\d+$")) {
            Matcher matcher = Pattern.compile("^/api/postulations/(\\d+)/tags/(\\d+)$").matcher(path);
            matcher.matches();
            String postulationId = matcher.group(1);
            String tagId = matcher.group(2);
            if ("DELETE".equals(method)) {
                return outcome(failed,
                        "Quitó la etiqueta con ID " + tagId + " de la postulación con ID " + postulationId,
                        "Intentó quitar la etiqueta con ID " + tagId + " de la postulación con ID " + postulationId);
            }
            return outcome(failed,
                    "Asignó la etiqueta con ID " + tagId + " a la postulación con ID " + postulationId,
                    "Intentó asignar la etiqueta con ID " + tagId + " a la postulación con ID " + postulationId);
        }
        if (path.startsWith("/api/reports/dashboard")) {
            return outcome(failed, "Consultó el dashboard de reclutamiento", "Intentó consultar el dashboard de reclutamiento");
        }
        if (path.matches("^/api/reports/calls/\\d+$")) {
            return outcome(failed, "Consultó los indicadores de la convocatoria" + idSuffix(pathId(path)), "Intentó consultar los indicadores de la convocatoria" + idSuffix(pathId(path)));
        }
        if (path.equals("/api/call-catalogs/departments") && "GET".equals(method)) {
            return outcome(failed, "Consultó el listado de carreras", "Intentó consultar el listado de carreras");
        }
        if (path.equals("/api/call-catalogs/subjects") && "GET".equals(method)) {
            return outcome(failed, "Consultó el listado de asignaturas", "Intentó consultar el listado de asignaturas");
        }
        if (path.equals("/api/trios") && "GET".equals(method)) {
            return outcome(failed, "Consultó el listado de ternas", "Intentó consultar el listado de ternas");
        }
        if (path.matches("^/api/trios/\\d+/summary$") && "GET".equals(method)) {
            return outcome(failed, "Consultó el resumen de la terna" + idSuffix(pathId(path)), "Intentó consultar el resumen de la terna" + idSuffix(pathId(path)));
        }
        if (path.matches("^/api/trios/\\d+$") && "GET".equals(method)) {
            return outcome(failed, "Consultó el detalle de la terna" + idSuffix(pathId(path)), "Intentó consultar el detalle de la terna" + idSuffix(pathId(path)));
        }
        if (path.matches("^/api/calls/\\d+/trios/preview$") && "POST".equals(method)) {
            return outcome(failed, "Calculó la vista previa de la terna para la convocatoria" + idSuffix(firstPathId(path)), "Intentó calcular la vista previa de una terna");
        }
        return null;
    }

    private static String nestedAction(String method, String path, String entity, String entityId, boolean failed) {
        Matcher candidate = CANDIDATE_RESUMES.matcher(path);
        if (candidate.matches() && !path.contains("/import") && !path.contains("/ocr") && !path.contains("/manual") && !path.endsWith("/pdf")) {
            String candidateId = candidate.group(1);
            if ("GET".equals(method)) {
                return outcome(failed, "Consultó las hojas de vida del candidato con ID " + candidateId, "Intentó consultar las hojas de vida del candidato con ID " + candidateId);
            }
            if ("POST".equals(method)) {
                return outcome(failed, "Creó una hoja de vida" + idSuffix(entityId) + " para el candidato con ID " + candidateId, "Intentó crear una hoja de vida para el candidato con ID " + candidateId);
            }
        }

        Matcher resume = RESUME_SECTION.matcher(path);
        if (resume.matches()) {
            String resumeId = resume.group(1);
            String singular = lower(entity);
            if ("GET".equals(method)) {
                return outcome(failed, "Consultó el listado de " + plural(entity) + " de la hoja de vida con ID " + resumeId, "Intentó consultar " + plural(entity) + " de la hoja de vida con ID " + resumeId);
            }
            if ("POST".equals(method)) {
                return outcome(failed, "Creó " + singular + idSuffix(entityId) + " en la hoja de vida con ID " + resumeId, "Intentó crear " + singular + " en la hoja de vida con ID " + resumeId);
            }
            if ("PUT".equals(method) || "PATCH".equals(method)) {
                return outcome(failed, "Actualizó " + singular + " de la hoja de vida con ID " + resumeId, "Intentó actualizar " + singular + " de la hoja de vida con ID " + resumeId);
            }
            if ("DELETE".equals(method)) {
                return outcome(failed, "Eliminó " + singular + " de la hoja de vida con ID " + resumeId, "Intentó eliminar " + singular + " de la hoja de vida con ID " + resumeId);
            }
        }

        Matcher call = CALL_CHILDREN.matcher(path);
        if (call.matches()) {
            String callId = call.group(1);
            String child = "postulations".equals(call.group(2)) ? "postulaciones" : "ternas";
            String singular = "postulations".equals(call.group(2)) ? "postulación" : "terna";
            if ("GET".equals(method)) {
                return outcome(failed, "Consultó las " + child + " de la convocatoria con ID " + callId, "Intentó consultar las " + child + " de la convocatoria con ID " + callId);
            }
            if ("POST".equals(method)) {
                return outcome(failed, "Creó " + singular + idSuffix(entityId) + " para la convocatoria con ID " + callId, "Intentó crear " + singular + " para la convocatoria con ID " + callId);
            }
        }

        Matcher postulation = POSTULATION_CHILDREN.matcher(path);
        if (postulation.matches()) {
            String postulationId = postulation.group(1);
            String child = postulation.group(2);
            if ("documents".equals(child)) {
                if ("GET".equals(method)) return outcome(failed, "Consultó los documentos de la postulación con ID " + postulationId, "Intentó consultar los documentos de la postulación con ID " + postulationId);
                if ("POST".equals(method)) return outcome(failed, "Adjuntó un documento" + idSuffix(entityId) + " a la postulación con ID " + postulationId, "Intentó adjuntar un documento a la postulación con ID " + postulationId);
            }
            if ("tags".equals(child) && "GET".equals(method)) {
                return outcome(failed, "Consultó las etiquetas de la postulación con ID " + postulationId, "Intentó consultar las etiquetas de la postulación con ID " + postulationId);
            }
        }
        return null;
    }

    private static String plural(String entity) {
        if (entity == null) return "recursos";
        return switch (entity) {
            case "Candidato" -> "candidatos";
            case "Candidato duplicado" -> "posibles candidatos duplicados";
            case "Convocatoria" -> "convocatorias";
            case "Postulación" -> "postulaciones";
            case "Terna" -> "ternas";
            case "Integrante de terna" -> "integrantes de terna";
            case "Hoja de vida" -> "hojas de vida";
            case "Formación académica" -> "registros de formación académica";
            case "Idioma" -> "idiomas";
            case "Experiencia profesional" -> "experiencias profesionales";
            case "Experiencia docente" -> "experiencias docentes";
            case "Curso dictado" -> "cursos dictados";
            case "Publicación" -> "publicaciones";
            case "Distinción" -> "distinciones";
            case "Afiliación" -> "afiliaciones";
            case "Referencia laboral" -> "referencias laborales";
            case "Declaración familiar" -> "declaraciones familiares";
            case "Actividad de auditoría" -> "actividades de auditoría";
            case "Empleo actual" -> "empleos actuales";
            case "Evaluación" -> "evaluaciones";
            case "Configuración de ponderación" -> "configuraciones de ponderación";
            case "Etiqueta" -> "etiquetas";
            case "Documento adjunto" -> "documentos adjuntos";
            case "Usuario" -> "usuarios";
            case "Rol de usuario" -> "roles de usuario";
            case "Evento de auditoría" -> "eventos de auditoría";
            case "Asignatura" -> "asignaturas";
            case "Carrera" -> "carreras";
            case "Tipo de documento" -> "tipos de documento";
            case "Reporte de reclutamiento" -> "reportes de reclutamiento";
            case "Catálogo de hoja de vida" -> "catálogos de hoja de vida";
            default -> lower(entity) + "s";
        };
    }

    private static boolean endsWithNumericId(String path) {
        return path.matches(".*/\\d+$");
    }

    private static String pathId(String path) {
        Matcher matcher = LAST_NUMERIC_SEGMENT.matcher(path);
        String id = null;
        while (matcher.find()) id = matcher.group(1);
        return id;
    }

    private static String firstPathId(String path) {
        Matcher matcher = LAST_NUMERIC_SEGMENT.matcher(path);
        return matcher.find() ? matcher.group(1) : null;
    }

    private static String idSuffix(String id) {
        return id == null || id.isBlank() ? "" : " con ID " + id;
    }

    private static String lower(String value) {
        return value == null || value.isBlank() ? "recurso" : value.toLowerCase(Locale.ROOT);
    }

    private static String outcome(boolean failed, String success, String failure) {
        return failed ? failure : success;
    }
}
