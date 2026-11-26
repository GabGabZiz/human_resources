package bo.ucb.rrhh.reclutamiento.candidate.api;

import bo.ucb.rrhh.reclutamiento.candidate.api.dto.CandidateDocumentResponse;
import bo.ucb.rrhh.reclutamiento.candidate.application.CandidateDocumentDownload;
import bo.ucb.rrhh.reclutamiento.candidate.application.CandidateDocumentService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CandidateDocumentController {
    private final CandidateDocumentService documentService;

    @PostMapping(
            value = "/candidates/{candidateId}/documents",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<List<CandidateDocumentResponse>> createBatch(
            @PathVariable Long candidateId,
            @RequestParam("files") List<MultipartFile> files,
            @RequestParam("types") List<String> types
    ) {
        return ResponseEntity.status(201).body(documentService.createBatch(candidateId, files, types));
    }

    @GetMapping("/candidates/{candidateId}/documents")
    public List<CandidateDocumentResponse> findAll(@PathVariable Long candidateId) {
        return documentService.findAllByCandidate(candidateId);
    }

    @GetMapping("/candidate-documents/{id}/file")
    public ResponseEntity<Resource> download(
            @PathVariable Long id,
            @RequestParam(defaultValue = "false") boolean download
    ) {
        CandidateDocumentDownload file = documentService.download(id);
        ContentDisposition disposition = (download
                ? ContentDisposition.attachment()
                : ContentDisposition.inline())
                .filename(file.fileName(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.contentType()))
                .contentLength(file.fileSize())
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(file.resource());
    }

    @DeleteMapping("/candidate-documents/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        documentService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
