package bo.ucb.rrhh.reclutamiento.candidate.application;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import java.util.UUID;

@Service
public class CandidateDocumentFileStorage {
    private static final byte[] PDF = {'%', 'P', 'D', 'F', '-'};

    private final Path root;
    private final long maxSize;

    public CandidateDocumentFileStorage(
            @Value("${app.candidate-document-storage.location:./data/candidate-documents}") String location,
            @Value("${app.candidate-document-storage.max-size:10485760}") long maxSize
    ) {
        root = Path.of(location).toAbsolutePath().normalize();
        this.maxSize = maxSize;
        try {
            Files.createDirectories(root);
        } catch (IOException exception) {
            throw new CandidateDocumentStorageException("No fue posible preparar el directorio de documentos", exception);
        }
    }

    public StoredCandidateDocument store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidCandidateDocumentException("Selecciona un documento no vacío");
        }
        if (file.getSize() > maxSize) {
            throw new InvalidCandidateDocumentException("Cada documento puede ocupar como máximo 10 MB");
        }
        try {
            byte[] content = file.getBytes();
            FileKind kind = detectKind(content, file.getContentType(), file.getOriginalFilename());
            String storageKey = UUID.randomUUID() + kind.extension;
            Files.write(resolve(storageKey), content, StandardOpenOption.CREATE_NEW);
            return new StoredCandidateDocument(
                    safeFileName(file.getOriginalFilename(), kind.extension),
                    storageKey,
                    kind.contentType,
                    content.length,
                    sha256(content)
            );
        } catch (InvalidCandidateDocumentException exception) {
            throw exception;
        } catch (IOException exception) {
            throw new CandidateDocumentStorageException("No fue posible guardar el documento", exception);
        }
    }

    public Resource load(String storageKey) {
        Path path = resolve(storageKey);
        if (!Files.isRegularFile(path)) {
            throw new CandidateDocumentStorageException("El archivo físico no está disponible", new IOException(storageKey));
        }
        return new FileSystemResource(path);
    }

    public void delete(String storageKey) {
        try {
            Files.deleteIfExists(resolve(storageKey));
        } catch (IOException exception) {
            throw new CandidateDocumentStorageException("No fue posible eliminar el documento", exception);
        }
    }

    public void deleteQuietly(String storageKey) {
        try {
            Files.deleteIfExists(resolve(storageKey));
        } catch (RuntimeException | IOException ignored) {
            // Best-effort cleanup after a failed database transaction.
        }
    }

    private FileKind detectKind(byte[] content, String declaredType, String originalName) {
        if (!startsWith(content, PDF)) {
            throw new InvalidCandidateDocumentException("Los documentos de respaldo deben contener un PDF válido");
        }
        FileKind detected = new FileKind("application/pdf", ".pdf");
        String normalizedType = declaredType == null ? "" : declaredType.toLowerCase(Locale.ROOT);
        if (!normalizedType.isBlank() && !normalizedType.equals(detected.contentType)
                && !(detected.contentType.equals("image/jpeg") && normalizedType.equals("image/jpg"))) {
            throw new InvalidCandidateDocumentException("El tipo declarado del archivo no coincide con su contenido");
        }
        if (originalName == null || originalName.isBlank()) {
            throw new InvalidCandidateDocumentException("El documento debe tener un nombre de archivo");
        }
        String lowerName = originalName.toLowerCase(Locale.ROOT);
        if (!lowerName.endsWith(detected.extension)) {
            throw new InvalidCandidateDocumentException("La extensión del archivo no coincide con su contenido");
        }
        return detected;
    }

    private boolean startsWith(byte[] content, byte[] signature) {
        if (content.length < signature.length) return false;
        for (int index = 0; index < signature.length; index++) {
            if (content[index] != signature[index]) return false;
        }
        return true;
    }

    private String safeFileName(String originalName, String extension) {
        String name = Path.of(originalName).getFileName().toString().trim();
        if (name.length() <= 255) return name;
        return name.substring(0, 255 - extension.length()) + extension;
    }

    private Path resolve(String storageKey) {
        Path resolved = root.resolve(storageKey).normalize();
        if (!resolved.startsWith(root)) {
            throw new InvalidCandidateDocumentException("La ruta del documento no es válida");
        }
        return resolved;
    }

    private String sha256(byte[] content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
        } catch (NoSuchAlgorithmException exception) {
            throw new CandidateDocumentStorageException("SHA-256 no está disponible", exception);
        }
    }

    private record FileKind(String contentType, String extension) {
    }
}
