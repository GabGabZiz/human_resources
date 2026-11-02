package bo.ucb.rrhh.reclutamiento.candidate.application;

import bo.ucb.rrhh.reclutamiento.candidate.api.dto.RelativeDeclarationRequest;
import bo.ucb.rrhh.reclutamiento.candidate.api.dto.RelativeDeclarationResponse;
import bo.ucb.rrhh.reclutamiento.candidate.domain.RelativeDeclaration;
import bo.ucb.rrhh.reclutamiento.candidate.domain.Resume;
import bo.ucb.rrhh.reclutamiento.candidate.repository.RelativeDeclarationRepository;
import bo.ucb.rrhh.reclutamiento.candidate.repository.ResumeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RelativeDeclarationService {

    private final RelativeDeclarationRepository relativeDeclarationRepository;
    private final ResumeRepository resumeRepository;

    @Transactional
    public RelativeDeclarationResponse create(
            Long resumeId,
            RelativeDeclarationRequest request
    ) {
        Resume resume = requireResume(resumeId);
        RelativeDeclaration declaration = new RelativeDeclaration();
        declaration.setResume(resume);
        applyFields(declaration, request);
        return toResponse(relativeDeclarationRepository.saveAndFlush(declaration));
    }

    public RelativeDeclarationResponse findById(Long id) {
        return relativeDeclarationRepository.findDetailsById(id)
                .map(this::toResponse)
                .orElseThrow(() -> new RelativeDeclarationNotFoundException(id));
    }

    public List<RelativeDeclarationResponse> findAllByResume(Long resumeId) {
        requireResume(resumeId);
        return relativeDeclarationRepository.findByResumeIdOrderByFullNameAsc(resumeId)
                .stream().map(this::toResponse).toList();
    }

    @Transactional
    public RelativeDeclarationResponse update(
            Long id,
            RelativeDeclarationRequest request
    ) {
        RelativeDeclaration declaration = relativeDeclarationRepository.findDetailsById(id)
                .orElseThrow(() -> new RelativeDeclarationNotFoundException(id));
        applyFields(declaration, request);
        return toResponse(relativeDeclarationRepository.saveAndFlush(declaration));
    }

    @Transactional
    public void delete(Long id) {
        RelativeDeclaration declaration = relativeDeclarationRepository.findDetailsById(id)
                .orElseThrow(() -> new RelativeDeclarationNotFoundException(id));
        relativeDeclarationRepository.delete(declaration);
        relativeDeclarationRepository.flush();
    }

    private Resume requireResume(Long resumeId) {
        return resumeRepository.findById(resumeId)
                .orElseThrow(() -> new ResumeNotFoundException(resumeId));
    }

    private void applyFields(
            RelativeDeclaration declaration,
            RelativeDeclarationRequest request
    ) {
        declaration.setFullName(request.fullName().trim());
        declaration.setPositionTitle(trimToNull(request.positionTitle()));
        declaration.setEntryYear(request.entryYear());
    }

    private RelativeDeclarationResponse toResponse(RelativeDeclaration declaration) {
        return new RelativeDeclarationResponse(
                declaration.getId(),
                declaration.getResume().getId(),
                declaration.getFullName(),
                declaration.getPositionTitle(),
                declaration.getEntryYear()
        );
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
