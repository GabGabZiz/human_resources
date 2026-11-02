package bo.ucb.rrhh.reclutamiento.candidate.application;

import bo.ucb.rrhh.reclutamiento.candidate.api.dto.PublicationRequest;
import bo.ucb.rrhh.reclutamiento.candidate.api.dto.PublicationResponse;
import bo.ucb.rrhh.reclutamiento.candidate.domain.Publication;
import bo.ucb.rrhh.reclutamiento.candidate.domain.PublicationType;
import bo.ucb.rrhh.reclutamiento.candidate.domain.Resume;
import bo.ucb.rrhh.reclutamiento.candidate.repository.PublicationRepository;
import bo.ucb.rrhh.reclutamiento.candidate.repository.PublicationTypeRepository;
import bo.ucb.rrhh.reclutamiento.candidate.repository.ResumeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PublicationService {

    private final PublicationRepository publicationRepository;
    private final PublicationTypeRepository publicationTypeRepository;
    private final ResumeRepository resumeRepository;

    @Transactional
    public PublicationResponse create(Long resumeId, PublicationRequest request) {
        Resume resume = requireResume(resumeId);
        Publication publication = new Publication();
        publication.setResume(resume);
        applyFields(publication, request);
        return toResponse(publicationRepository.saveAndFlush(publication));
    }

    public PublicationResponse findById(Long id) {
        return publicationRepository.findDetailsById(id)
                .map(this::toResponse)
                .orElseThrow(() -> new PublicationNotFoundException(id));
    }

    public List<PublicationResponse> findAllByResume(Long resumeId) {
        requireResume(resumeId);
        return publicationRepository.findByResumeIdOrderByPublicationDateDesc(resumeId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public PublicationResponse update(Long id, PublicationRequest request) {
        Publication publication = publicationRepository.findDetailsById(id)
                .orElseThrow(() -> new PublicationNotFoundException(id));
        applyFields(publication, request);
        return toResponse(publicationRepository.saveAndFlush(publication));
    }

    @Transactional
    public void delete(Long id) {
        Publication publication = publicationRepository.findDetailsById(id)
                .orElseThrow(() -> new PublicationNotFoundException(id));
        publicationRepository.delete(publication);
        publicationRepository.flush();
    }

    private Resume requireResume(Long resumeId) {
        return resumeRepository.findById(resumeId)
                .orElseThrow(() -> new ResumeNotFoundException(resumeId));
    }

    private void applyFields(Publication publication, PublicationRequest request) {
        PublicationType type = publicationTypeRepository.findById(request.publicationTypeId())
                .orElseThrow(() -> new CatalogNotFoundException(
                        CatalogKind.PUBLICATION_TYPE.displayName(), request.publicationTypeId()
                ));
        publication.setType(type);
        publication.setTitle(request.title().trim());
        publication.setPublicationPlace(trimToNull(request.publicationPlace()));
        publication.setPublicationDate(request.publicationDate());
    }

    private PublicationResponse toResponse(Publication publication) {
        return new PublicationResponse(
                publication.getId(),
                publication.getResume().getId(),
                publication.getType().getId(),
                publication.getType().getTitle(),
                publication.getTitle(),
                publication.getPublicationPlace(),
                publication.getPublicationDate()
        );
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
