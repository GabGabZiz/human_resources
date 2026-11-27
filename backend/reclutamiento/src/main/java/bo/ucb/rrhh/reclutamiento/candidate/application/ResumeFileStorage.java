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
public class ResumeFileStorage {

    private static final byte[] PDF_SIGNATURE = {'%', 'P', 'D', 'F', '-'};
    private static final String PDF_CONTENT_TYPE = "application/pdf";

    private final Path root;
    private final long maxSize;

    public ResumeFileStorage(
            @Value("${app.resume-storage.location:./data/resumes}") String location,
            @Value("${app.resume-storage.max-size:10485760}") long maxSize
    ) {
        this.root = Path.of(location).toAbsolutePath().normalize();
        this.maxSize = maxSize;
        try {
            Files.createDirectories(root);
        } catch (IOException exception) {
            throw new ResumeFileStorageException(
                    "No fue posible preparar el directorio de hojas de vida", exception
            );
        }
    }

    public StoredResumeFile store(MultipartFile file) {
        validateBasicMetadata(file);
        try {
            byte[] content = file.getBytes();
            String fileName = safeFileName(file.getOriginalFilename());
            return storePdf(content, fileName);
        } catch (InvalidResumeFileException exception) {
            throw exception;
        } catch (IOException exception) {
            throw new ResumeFileStorageException(
                    "No fue posible almacenar el archivo PDF", exception
            );
        }
    }

    public StoredResumeFile storeGeneratedPdf(byte[] content, String fileName) {
        if (content == null || content.length == 0) {
            throw new InvalidResumeFileException("El PDF generado desde las imágenes está vacío");
        }
        if (content.length > maxSize * 4) {
            throw new InvalidResumeFileException("El PDF generado desde las imágenes supera 40 MB");
        }
        return storePdf(content, safeFileName(fileName));
    }

    private StoredResumeFile storePdf(byte[] content, String fileName) {
        validateSignature(content);
        try {
            String storageKey = UUID.randomUUID() + ".pdf";
            Path destination = resolve(storageKey);
            Files.write(destination, content, StandardOpenOption.CREATE_NEW);
            return new StoredResumeFile(
                    fileName,
                    storageKey,
                    PDF_CONTENT_TYPE,
                    content.length,
                    sha256(content)
            );
        } catch (IOException exception) {
            throw new ResumeFileStorageException(
                    "No fue posible almacenar el archivo PDF", exception
            );
        }
    }

    public Resource load(String storageKey) {
        Path path = resolve(storageKey);
        if (!Files.isRegularFile(path)) {
            throw new ResumeFileStorageException(
                    "El archivo físico de la hoja de vida no está disponible",
                    new IOException("Archivo inexistente: " + storageKey)
            );
        }
        return new FileSystemResource(path);
    }

    public void delete(String storageKey) {
        if (storageKey == null || storageKey.isBlank()) {
            return;
        }
        try {
            Files.deleteIfExists(resolve(storageKey));
        } catch (IOException exception) {
            throw new ResumeFileStorageException(
                    "No fue posible eliminar el archivo PDF", exception
            );
        }
    }

    private void validateBasicMetadata(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidResumeFileException("Selecciona un archivo PDF no vacío");
        }
        if (file.getSize() > maxSize) {
            throw new InvalidResumeFileException(
                    "El archivo PDF supera el tamaño máximo permitido de " + (maxSize / 1024 / 1024) + " MB"
            );
        }
        String originalName = file.getOriginalFilename();
        if (originalName == null || !originalName.toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            throw new InvalidResumeFileException("La hoja de vida debe tener extensión .pdf");
        }
        String contentType = file.getContentType();
        if (contentType != null && !contentType.isBlank()
                && !PDF_CONTENT_TYPE.equalsIgnoreCase(contentType)) {
            throw new InvalidResumeFileException("El tipo de contenido del archivo debe ser application/pdf");
        }
    }

    private void validateSignature(byte[] content) {
        if (content.length < PDF_SIGNATURE.length) {
            throw new InvalidResumeFileException("El archivo no contiene un PDF válido");
        }
        for (int index = 0; index < PDF_SIGNATURE.length; index++) {
            if (content[index] != PDF_SIGNATURE[index]) {
                throw new InvalidResumeFileException(
                        "El contenido del archivo no corresponde a un PDF válido"
                );
            }
        }
    }

    private String safeFileName(String originalName) {
        String name = Path.of(originalName).getFileName().toString().trim();
        if (name.length() <= 255) {
            return name;
        }
        return name.substring(0, 251) + ".pdf";
    }

    private Path resolve(String storageKey) {
        Path resolved = root.resolve(storageKey).normalize();
        if (!resolved.startsWith(root)) {
            throw new InvalidResumeFileException("La ruta del archivo PDF no es válida");
        }
        return resolved;
    }

    private String sha256(byte[] content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
        } catch (NoSuchAlgorithmException exception) {
            throw new ResumeFileStorageException("SHA-256 no está disponible", exception);
        }
    }
}
