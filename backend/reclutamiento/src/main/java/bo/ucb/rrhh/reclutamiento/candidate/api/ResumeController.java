package bo.ucb.rrhh.reclutamiento.candidate.api;

import bo.ucb.rrhh.reclutamiento.candidate.api.dto.ResumeRequest;
import bo.ucb.rrhh.reclutamiento.candidate.api.dto.ResumeResponse;
import bo.ucb.rrhh.reclutamiento.candidate.application.ResumeService;
import bo.ucb.rrhh.reclutamiento.candidate.application.ResumeFileDownload;
import bo.ucb.rrhh.reclutamiento.candidate.application.UcbResumeData;
import bo.ucb.rrhh.reclutamiento.candidate.application.OcrResumePreview;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Validated
public class ResumeController {

    private final ResumeService resumeService;

    @PostMapping("/candidates/{candidateId}/resumes")
    public ResponseEntity<ResumeResponse> create(
            @PathVariable Long candidateId,
            @Valid @RequestBody ResumeRequest request
    ) {
        ResumeResponse resume = resumeService.create(candidateId, request);
        return ResponseEntity
                .created(URI.create("/api/resumes/" + resume.id()))
                .body(resume);
    }

    @PostMapping(
            value = "/candidates/{candidateId}/resumes/pdf",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<ResumeResponse> createWithPdf(
            @PathVariable Long candidateId,
            @RequestParam("file") MultipartFile file,
            @RequestParam @NotNull @PastOrPresent
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) String place,
            @RequestParam(required = false) String comment
    ) {
        ResumeResponse resume = resumeService.createWithPdf(
                candidateId,
                new ResumeRequest(date, place, comment),
                file
        );
        return ResponseEntity
                .created(URI.create("/api/resumes/" + resume.id()))
                .body(resume);
    }

    @PostMapping(
            value = "/candidates/{candidateId}/resumes/import",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<ResumeResponse> importUcbPdf(
            @PathVariable Long candidateId,
            @RequestParam("file") MultipartFile file,
            @RequestParam @NotNull @PastOrPresent
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) String place,
            @RequestParam(required = false) String comment
    ) {
        ResumeResponse resume = resumeService.importUcbPdf(
                candidateId,
                new ResumeRequest(date, place, comment),
                file
        );
        return ResponseEntity
                .created(URI.create("/api/resumes/" + resume.id()))
                .body(resume);
    }

    @PostMapping(
            value = "/resumes/import",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<ResumeResponse> importUcbPdfCreatingCandidate(
            @RequestParam("file") MultipartFile file,
            @RequestParam @NotNull @PastOrPresent
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) String place,
            @RequestParam(required = false) String comment
    ) {
        ResumeResponse resume = resumeService.importUcbPdfCreatingCandidate(
                new ResumeRequest(date, place, comment),
                file
        );
        return ResponseEntity
                .created(URI.create("/api/resumes/" + resume.id()))
                .body(resume);
    }

    @PostMapping(
            value = "/resumes/import/preview",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public UcbResumeData previewUcbPdf(@RequestParam("file") MultipartFile file) {
        return resumeService.previewUcbPdf(file);
    }

    @PostMapping(
            value = "/resumes/ocr/preview",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public OcrResumePreview previewOcrImages(
            @RequestParam("files") List<MultipartFile> files,
            @RequestParam(required = false) String sections
    ) {
        return resumeService.previewOcrImages(
                files,
                sections == null || sections.isBlank()
                        ? List.of()
                        : List.of(sections.split(","))
        );
    }

    @PostMapping(
            value = "/candidates/{candidateId}/resumes/import/confirmed",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<ResumeResponse> importReviewedUcbPdf(
            @PathVariable Long candidateId,
            @RequestParam("file") MultipartFile file,
            @RequestParam @NotNull @PastOrPresent
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) String place,
            @RequestParam(required = false) String comment,
            @RequestPart("data") UcbResumeData reviewedData
    ) {
        ResumeResponse resume = resumeService.importReviewedUcbPdf(
                candidateId,
                new ResumeRequest(date, place, comment),
                file,
                reviewedData
        );
        return ResponseEntity
                .created(URI.create("/api/resumes/" + resume.id()))
                .body(resume);
    }

    @PostMapping(
            value = "/resumes/import/confirmed",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<ResumeResponse> importReviewedUcbPdfCreatingCandidate(
            @RequestParam("file") MultipartFile file,
            @RequestParam @NotNull @PastOrPresent
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) String place,
            @RequestParam(required = false) String comment,
            @RequestPart("data") UcbResumeData reviewedData
    ) {
        ResumeResponse resume = resumeService.importReviewedUcbPdfCreatingCandidate(
                new ResumeRequest(date, place, comment),
                file,
                reviewedData
        );
        return ResponseEntity
                .created(URI.create("/api/resumes/" + resume.id()))
                .body(resume);
    }

    @PostMapping(
            value = "/candidates/{candidateId}/resumes/ocr/confirmed",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<ResumeResponse> importReviewedOcrImages(
            @PathVariable Long candidateId,
            @RequestParam("files") List<MultipartFile> files,
            @RequestParam @NotNull @PastOrPresent
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) String place,
            @RequestParam(required = false) String comment,
            @RequestPart("data") UcbResumeData reviewedData
    ) {
        ResumeResponse resume = resumeService.importReviewedOcrImages(
                candidateId,
                new ResumeRequest(date, place, comment),
                files,
                reviewedData
        );
        return ResponseEntity
                .created(URI.create("/api/resumes/" + resume.id()))
                .body(resume);
    }

    @PostMapping(
            value = "/resumes/ocr/confirmed",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<ResumeResponse> importReviewedOcrImagesCreatingCandidate(
            @RequestParam("files") List<MultipartFile> files,
            @RequestParam @NotNull @PastOrPresent
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) String place,
            @RequestParam(required = false) String comment,
            @RequestPart("data") UcbResumeData reviewedData
    ) {
        ResumeResponse resume = resumeService.importReviewedOcrImagesCreatingCandidate(
                new ResumeRequest(date, place, comment),
                files,
                reviewedData
        );
        return ResponseEntity
                .created(URI.create("/api/resumes/" + resume.id()))
                .body(resume);
    }

    @PostMapping(
            value = "/candidates/{candidateId}/resumes/manual",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<ResumeResponse> createReviewedManualResume(
            @PathVariable Long candidateId,
            @RequestParam @NotNull @PastOrPresent
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) String place,
            @RequestParam(required = false) String comment,
            @RequestPart("data") UcbResumeData reviewedData
    ) {
        ResumeResponse resume = resumeService.createReviewedManualResume(
                candidateId,
                new ResumeRequest(date, place, comment),
                reviewedData
        );
        return ResponseEntity
                .created(URI.create("/api/resumes/" + resume.id()))
                .body(resume);
    }

    @PostMapping(
            value = "/resumes/manual",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<ResumeResponse> createReviewedManualResumeCreatingCandidate(
            @RequestParam @NotNull @PastOrPresent
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) String place,
            @RequestParam(required = false) String comment,
            @RequestPart("data") UcbResumeData reviewedData
    ) {
        ResumeResponse resume = resumeService.createReviewedManualResumeCreatingCandidate(
                new ResumeRequest(date, place, comment),
                reviewedData
        );
        return ResponseEntity
                .created(URI.create("/api/resumes/" + resume.id()))
                .body(resume);
    }

    @GetMapping("/candidates/{candidateId}/resumes")
    public List<ResumeResponse> findAllByCandidate(@PathVariable Long candidateId) {
        return resumeService.findAllByCandidate(candidateId);
    }

    @GetMapping("/resumes/search")
    public Page<ResumeResponse> search(
            @RequestParam(required = false) String q,
            @PageableDefault(size = 20, sort = "txDate", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return resumeService.search(q, pageable);
    }

    @GetMapping("/resumes/{id}")
    public ResumeResponse findById(@PathVariable Long id) {
        return resumeService.findById(id);
    }

    @GetMapping(value = "/resumes/{id}/file", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<Resource> findFile(
            @PathVariable Long id,
            @RequestParam(defaultValue = "false") boolean download
    ) {
        ResumeFileDownload file = resumeService.findFile(id);
        ContentDisposition disposition = (download
                ? ContentDisposition.attachment()
                : ContentDisposition.inline())
                .filename(file.fileName(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .contentLength(file.fileSize())
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(file.resource());
    }

    @PutMapping("/resumes/{id}")
    public ResumeResponse update(
            @PathVariable Long id,
            @Valid @RequestBody ResumeRequest request
    ) {
        return resumeService.update(id, request);
    }

    @DeleteMapping("/resumes/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        resumeService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
