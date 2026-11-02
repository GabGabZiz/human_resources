package bo.ucb.rrhh.reclutamiento.candidate.application;

import bo.ucb.rrhh.reclutamiento.candidate.api.dto.DistinctionRequest;
import bo.ucb.rrhh.reclutamiento.candidate.api.dto.DistinctionResponse;
import bo.ucb.rrhh.reclutamiento.candidate.domain.Distinction;
import bo.ucb.rrhh.reclutamiento.candidate.domain.DistinctionClass;
import bo.ucb.rrhh.reclutamiento.candidate.domain.DistinctionType;
import bo.ucb.rrhh.reclutamiento.candidate.domain.Resume;
import bo.ucb.rrhh.reclutamiento.candidate.repository.DistinctionClassRepository;
import bo.ucb.rrhh.reclutamiento.candidate.repository.DistinctionRepository;
import bo.ucb.rrhh.reclutamiento.candidate.repository.DistinctionTypeRepository;
import bo.ucb.rrhh.reclutamiento.candidate.repository.ResumeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DistinctionService {

    private final DistinctionRepository distinctionRepository;
    private final DistinctionClassRepository distinctionClassRepository;
    private final DistinctionTypeRepository distinctionTypeRepository;
    private final ResumeRepository resumeRepository;

    @Transactional
    public DistinctionResponse create(Long resumeId, DistinctionRequest request) {
        Resume resume = requireResume(resumeId);
        Distinction distinction = new Distinction();
        distinction.setResume(resume);
        applyFields(distinction, request);
        return toResponse(distinctionRepository.saveAndFlush(distinction));
    }

    public DistinctionResponse findById(Long id) {
        return distinctionRepository.findDetailsById(id)
                .map(this::toResponse)
                .orElseThrow(() -> new DistinctionNotFoundException(id));
    }

    public List<DistinctionResponse> findAllByResume(Long resumeId) {
        requireResume(resumeId);
        return distinctionRepository.findByResumeIdOrderByDistinctionDateDesc(resumeId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public DistinctionResponse update(Long id, DistinctionRequest request) {
        Distinction distinction = distinctionRepository.findDetailsById(id)
                .orElseThrow(() -> new DistinctionNotFoundException(id));
        applyFields(distinction, request);
        return toResponse(distinctionRepository.saveAndFlush(distinction));
    }

    @Transactional
    public void delete(Long id) {
        Distinction distinction = distinctionRepository.findDetailsById(id)
                .orElseThrow(() -> new DistinctionNotFoundException(id));
        distinctionRepository.delete(distinction);
        distinctionRepository.flush();
    }

    private Resume requireResume(Long resumeId) {
        return resumeRepository.findById(resumeId)
                .orElseThrow(() -> new ResumeNotFoundException(resumeId));
    }

    private void applyFields(Distinction distinction, DistinctionRequest request) {
        DistinctionClass distinctionClass = distinctionClassRepository
                .findById(request.distinctionClassId())
                .orElseThrow(() -> new CatalogNotFoundException(
                        CatalogKind.DISTINCTION_CLASS.displayName(), request.distinctionClassId()
                ));
        DistinctionType distinctionType = distinctionTypeRepository
                .findById(request.distinctionTypeId())
                .orElseThrow(() -> new CatalogNotFoundException(
                        CatalogKind.DISTINCTION_TYPE.displayName(), request.distinctionTypeId()
                ));
        distinction.setDistinctionClass(distinctionClass);
        distinction.setDistinctionType(distinctionType);
        distinction.setOrganization(request.organization().trim());
        distinction.setPlace(trimToNull(request.place()));
        distinction.setDistinctionDate(request.distinctionDate());
    }

    private DistinctionResponse toResponse(Distinction distinction) {
        return new DistinctionResponse(
                distinction.getId(),
                distinction.getResume().getId(),
                distinction.getDistinctionClass().getId(),
                distinction.getDistinctionClass().getTitle(),
                distinction.getDistinctionType().getId(),
                distinction.getDistinctionType().getTitle(),
                distinction.getOrganization(),
                distinction.getPlace(),
                distinction.getDistinctionDate()
        );
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
