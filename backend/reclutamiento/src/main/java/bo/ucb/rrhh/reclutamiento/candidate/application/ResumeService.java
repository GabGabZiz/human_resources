package bo.ucb.rrhh.reclutamiento.candidate.application;

import bo.ucb.rrhh.reclutamiento.candidate.api.dto.ResumeRequest;
import bo.ucb.rrhh.reclutamiento.candidate.api.dto.ResumeResponse;
import bo.ucb.rrhh.reclutamiento.candidate.domain.Candidate;
import bo.ucb.rrhh.reclutamiento.candidate.domain.Resume;
import bo.ucb.rrhh.reclutamiento.candidate.repository.CandidateRepository;
import bo.ucb.rrhh.reclutamiento.candidate.repository.ResumeRepository;
import bo.ucb.rrhh.reclutamiento.shared.persistence.AuditMetadataProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ResumeService {

    private final ResumeRepository resumeRepository;
    private final CandidateRepository candidateRepository;
    private final AuditMetadataProvider auditMetadataProvider;
    private final ResumeFileStorage fileStorage;
    private final UcbResumeImportService ucbResumeImportService;
    private final OcrResumeService ocrResumeService;

    @Transactional
    public ResumeResponse create(Long candidateId, ResumeRequest request) {
        Candidate candidate = candidateRepository.findByIdForUpdate(candidateId)
                .orElseThrow(() -> new CandidateNotFoundException(candidateId));

        Resume resume = new Resume();
        resume.setCandidate(candidate);
        resume.setVersion(resumeRepository.findMaxVersionByCandidateId(candidateId) + 1);
        applyFields(resume, request);
        auditMetadataProvider.applyTo(resume);

        return toResponse(resumeRepository.saveAndFlush(resume));
    }

    @Transactional
    public ResumeResponse createWithPdf(
            Long candidateId,
            ResumeRequest request,
            MultipartFile file
    ) {
        Candidate candidate = candidateRepository.findByIdForUpdate(candidateId)
                .orElseThrow(() -> new CandidateNotFoundException(candidateId));
        return createWithPdf(candidate, request, file, null, false);
    }

    @Transactional
    public ResumeResponse importUcbPdf(
            Long candidateId,
            ResumeRequest request,
            MultipartFile file
    ) {
        Candidate candidate = candidateRepository.findByIdForUpdate(candidateId)
                .orElseThrow(() -> new CandidateNotFoundException(candidateId));
        UcbResumeData data = ucbResumeImportService.parse(fileContent(file));
        return createWithPdf(candidate, request, file, data, false);
    }

    @Transactional
    public ResumeResponse importUcbPdfCreatingCandidate(
            ResumeRequest request,
            MultipartFile file
    ) {
        UcbResumeData data = ucbResumeImportService.parse(fileContent(file));
        Candidate candidate = ucbResumeImportService.createCandidate(data.personal());
        return createWithPdf(candidate, request, file, data, false);
    }

    public UcbResumeData previewUcbPdf(MultipartFile file) {
        return ucbResumeImportService.parse(fileContent(file));
    }

    public OcrResumePreview previewOcrImages(
            List<MultipartFile> files,
            List<String> sections
    ) {
        return ocrResumeService.preview(files, sections);
    }

    @Transactional
    public ResumeResponse importReviewedUcbPdf(
            Long candidateId,
            ResumeRequest request,
            MultipartFile file,
            UcbResumeData reviewedData
    ) {
        reviewedData = UcbResumeDataNormalizer.uppercaseExtractedText(reviewedData);
        Candidate candidate = candidateRepository.findByIdForUpdate(candidateId)
                .orElseThrow(() -> new CandidateNotFoundException(candidateId));
        return createWithPdf(candidate, request, file, reviewedData, true);
    }

    @Transactional
    public ResumeResponse importReviewedUcbPdfCreatingCandidate(
            ResumeRequest request,
            MultipartFile file,
            UcbResumeData reviewedData
    ) {
        reviewedData = UcbResumeDataNormalizer.uppercaseExtractedText(reviewedData);
        Candidate candidate = ucbResumeImportService.createCandidate(reviewedData.personal());
        return createWithPdf(candidate, request, file, reviewedData, true);
    }

    @Transactional
    public ResumeResponse importReviewedOcrImages(
            Long candidateId,
            ResumeRequest request,
            List<MultipartFile> files,
            UcbResumeData reviewedData
    ) {
        reviewedData = UcbResumeDataNormalizer.uppercaseExtractedText(reviewedData);
        Candidate candidate = candidateRepository.findByIdForUpdate(candidateId)
                .orElseThrow(() -> new CandidateNotFoundException(candidateId));
        return createWithGeneratedPdf(candidate, request, files, reviewedData);
    }

    @Transactional
    public ResumeResponse importReviewedOcrImagesCreatingCandidate(
            ResumeRequest request,
            List<MultipartFile> files,
            UcbResumeData reviewedData
    ) {
        reviewedData = UcbResumeDataNormalizer.uppercaseExtractedText(reviewedData);
        Candidate candidate = ucbResumeImportService.createCandidate(reviewedData.personal());
        return createWithGeneratedPdf(candidate, request, files, reviewedData);
    }

    @Transactional
    public ResumeResponse createReviewedManualResume(
            Long candidateId,
            ResumeRequest request,
            UcbResumeData reviewedData
    ) {
        Candidate candidate = candidateRepository.findByIdForUpdate(candidateId)
                .orElseThrow(() -> new CandidateNotFoundException(candidateId));
        return createWithReviewedData(candidate, request, reviewedData);
    }

    @Transactional
    public ResumeResponse createReviewedManualResumeCreatingCandidate(
            ResumeRequest request,
            UcbResumeData reviewedData
    ) {
        Candidate candidate = ucbResumeImportService.createCandidate(reviewedData.personal());
        return createWithReviewedData(candidate, request, reviewedData);
    }

    private ResumeResponse createWithPdf(
            Candidate candidate,
            ResumeRequest request,
            MultipartFile file,
            UcbResumeData extractedData,
            boolean reviewConfirmed
    ) {
        StoredResumeFile storedFile = fileStorage.store(file);
        try {
            Resume resume = new Resume();
            resume.setCandidate(candidate);
            resume.setVersion(resumeRepository.findMaxVersionByCandidateId(candidate.getId()) + 1);
            applyFields(resume, request);
            applyFile(resume, storedFile);
            auditMetadataProvider.applyTo(resume);
            Resume savedResume = resumeRepository.saveAndFlush(resume);
            if (extractedData != null) {
                ResumeExtractionResult result = reviewConfirmed
                        ? ucbResumeImportService.importReviewedInto(savedResume, extractedData)
                        : ucbResumeImportService.importInto(savedResume, extractedData);
                savedResume.setExtractionStatus(reviewConfirmed
                        ? "processed"
                        : result.warnings().isEmpty() ? "processed" : "partial");
                savedResume.setExtractedRecords(result.extractedRecords());
                savedResume.setExtractionWarnings(reviewConfirmed ? null :
                        result.warnings().isEmpty() ? null : String.join("\n", result.warnings())
                );
                savedResume = resumeRepository.saveAndFlush(savedResume);
            }
            return toResponse(savedResume);
        } catch (RuntimeException exception) {
            fileStorage.delete(storedFile.storageKey());
            throw exception;
        }
    }

    private ResumeResponse createWithReviewedData(
            Candidate candidate,
            ResumeRequest request,
            UcbResumeData reviewedData
    ) {
        Resume resume = new Resume();
        resume.setCandidate(candidate);
        resume.setVersion(resumeRepository.findMaxVersionByCandidateId(candidate.getId()) + 1);
        applyFields(resume, request);
        auditMetadataProvider.applyTo(resume);
        Resume savedResume = resumeRepository.saveAndFlush(resume);
        ResumeExtractionResult result = ucbResumeImportService.importReviewedInto(savedResume, reviewedData);
        savedResume.setExtractionStatus("processed");
        savedResume.setExtractedRecords(result.extractedRecords());
        savedResume.setExtractionWarnings(null);
        return toResponse(resumeRepository.saveAndFlush(savedResume));
    }

    private ResumeResponse createWithGeneratedPdf(
            Candidate candidate,
            ResumeRequest request,
            List<MultipartFile> files,
            UcbResumeData reviewedData
    ) {
        byte[] pdf = ocrResumeService.createSourcePdf(files);
        StoredResumeFile storedFile = fileStorage.storeGeneratedPdf(pdf, "hoja-de-vida-ocr.pdf");
        try {
            Resume resume = new Resume();
            resume.setCandidate(candidate);
            resume.setVersion(resumeRepository.findMaxVersionByCandidateId(candidate.getId()) + 1);
            applyFields(resume, request);
            applyFile(resume, storedFile);
            auditMetadataProvider.applyTo(resume);
            Resume savedResume = resumeRepository.saveAndFlush(resume);
            ResumeExtractionResult result = ucbResumeImportService.importReviewedInto(savedResume, reviewedData);
            savedResume.setExtractionStatus("processed");
            savedResume.setExtractedRecords(result.extractedRecords());
            savedResume.setExtractionWarnings(null);
            return toResponse(resumeRepository.saveAndFlush(savedResume));
        } catch (RuntimeException exception) {
            fileStorage.delete(storedFile.storageKey());
            throw exception;
        }
    }

    public ResumeResponse findById(Long id) {
        return resumeRepository.findDetailsById(id)
                .map(this::toResponse)
                .orElseThrow(() -> new ResumeNotFoundException(id));
    }

    public List<ResumeResponse> findAllByCandidate(Long candidateId) {
        if (!candidateRepository.existsById(candidateId)) {
            throw new CandidateNotFoundException(candidateId);
        }

        return resumeRepository.findByCandidateIdOrderByVersionDesc(candidateId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public Page<ResumeResponse> search(String query, Pageable pageable) {
        String normalizedQuery = trimToNull(query);
        return resumeRepository.search(
                normalizedQuery == null ? "" : normalizedQuery,
                pageable
        ).map(this::toResponse);
    }

    public ResumeFileDownload findFile(Long id) {
        Resume resume = resumeRepository.findDetailsById(id)
                .orElseThrow(() -> new ResumeNotFoundException(id));
        if (resume.getStorageKey() == null) {
            throw new ResumeFileNotFoundException(id);
        }
        return new ResumeFileDownload(
                fileStorage.load(resume.getStorageKey()),
                resume.getFileName(),
                resume.getFileSize()
        );
    }

    @Transactional
    public ResumeResponse update(Long id, ResumeRequest request) {
        Resume resume = resumeRepository.findDetailsById(id)
                .orElseThrow(() -> new ResumeNotFoundException(id));
        applyFields(resume, request);
        return toResponse(resumeRepository.saveAndFlush(resume));
    }

    @Transactional
    public void delete(Long id) {
        Resume resume = resumeRepository.findDetailsById(id)
                .orElseThrow(() -> new ResumeNotFoundException(id));

        try {
            resumeRepository.delete(resume);
            resumeRepository.flush();
            fileStorage.delete(resume.getStorageKey());
        } catch (DataIntegrityViolationException exception) {
            throw new ResumeDeletionConflictException(id);
        }
    }

    private void applyFields(Resume resume, ResumeRequest request) {
        resume.setDate(request.date());
        resume.setPlace(trimToNull(request.place()));
        resume.setComment(trimToNull(request.comment()));
    }

    private void applyFile(Resume resume, StoredResumeFile file) {
        resume.setFileName(file.fileName());
        resume.setStorageKey(file.storageKey());
        resume.setContentType(file.contentType());
        resume.setFileSize(file.fileSize());
        resume.setContentHash(file.contentHash());
    }

    private ResumeResponse toResponse(Resume resume) {
        Candidate candidate = resume.getCandidate();
        return new ResumeResponse(
                resume.getId(),
                candidate.getId(),
                fullName(candidate),
                resume.getVersion(),
                resume.getDate(),
                resume.getPlace(),
                resume.getComment(),
                resume.getFileName(),
                resume.getContentType(),
                resume.getFileSize(),
                resume.getContentHash(),
                resume.getStorageKey() != null,
                resume.getExtractionStatus(),
                resume.getExtractedRecords(),
                resume.getExtractionWarnings(),
                resume.getTxDate()
        );
    }

    private byte[] fileContent(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException exception) {
            throw new InvalidUcbResumeFormatException(
                    "No fue posible leer el PDF para extraer sus datos",
                    exception
            );
        }
    }

    private String fullName(Candidate candidate) {
        return Stream.of(
                        candidate.getNames(),
                        candidate.getFirstLastName(),
                        candidate.getSecondLastName()
                )
                .filter(value -> value != null && !value.isBlank())
                .map(String::trim)
                .reduce((left, right) -> left + " " + right)
                .orElse("");
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
