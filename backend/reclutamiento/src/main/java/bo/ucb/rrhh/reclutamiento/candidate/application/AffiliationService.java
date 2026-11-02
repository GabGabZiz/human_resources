package bo.ucb.rrhh.reclutamiento.candidate.application;

import bo.ucb.rrhh.reclutamiento.candidate.api.dto.AffiliationRequest;
import bo.ucb.rrhh.reclutamiento.candidate.api.dto.AffiliationResponse;
import bo.ucb.rrhh.reclutamiento.candidate.domain.Affiliation;
import bo.ucb.rrhh.reclutamiento.candidate.domain.Resume;
import bo.ucb.rrhh.reclutamiento.candidate.repository.AffiliationRepository;
import bo.ucb.rrhh.reclutamiento.candidate.repository.ResumeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AffiliationService {

    private final AffiliationRepository affiliationRepository;
    private final ResumeRepository resumeRepository;

    @Transactional
    public AffiliationResponse create(Long resumeId, AffiliationRequest request) {
        Resume resume = requireResume(resumeId);
        Affiliation affiliation = new Affiliation();
        affiliation.setResume(resume);
        applyFields(affiliation, request);
        return toResponse(affiliationRepository.saveAndFlush(affiliation));
    }

    public AffiliationResponse findById(Long id) {
        return affiliationRepository.findDetailsById(id)
                .map(this::toResponse)
                .orElseThrow(() -> new AffiliationNotFoundException(id));
    }

    public List<AffiliationResponse> findAllByResume(Long resumeId) {
        requireResume(resumeId);
        return affiliationRepository.findByResumeIdOrderByDateDesc(resumeId)
                .stream().map(this::toResponse).toList();
    }

    @Transactional
    public AffiliationResponse update(Long id, AffiliationRequest request) {
        Affiliation affiliation = affiliationRepository.findDetailsById(id)
                .orElseThrow(() -> new AffiliationNotFoundException(id));
        applyFields(affiliation, request);
        return toResponse(affiliationRepository.saveAndFlush(affiliation));
    }

    @Transactional
    public void delete(Long id) {
        Affiliation affiliation = affiliationRepository.findDetailsById(id)
                .orElseThrow(() -> new AffiliationNotFoundException(id));
        affiliationRepository.delete(affiliation);
        affiliationRepository.flush();
    }

    private Resume requireResume(Long resumeId) {
        return resumeRepository.findById(resumeId)
                .orElseThrow(() -> new ResumeNotFoundException(resumeId));
    }

    private void applyFields(Affiliation affiliation, AffiliationRequest request) {
        affiliation.setInstitution(request.institution().trim());
        affiliation.setCondition(request.condition().trim());
        affiliation.setDate(request.date());
    }

    private AffiliationResponse toResponse(Affiliation affiliation) {
        return new AffiliationResponse(
                affiliation.getId(),
                affiliation.getResume().getId(),
                affiliation.getInstitution(),
                affiliation.getCondition(),
                affiliation.getDate()
        );
    }
}
