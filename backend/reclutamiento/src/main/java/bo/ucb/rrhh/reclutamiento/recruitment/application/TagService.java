package bo.ucb.rrhh.reclutamiento.recruitment.application;

import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.PostulationTagResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.TagRequest;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.TagResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.Postulation;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.PostulationTag;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.PostulationTagId;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.Tag;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.PostulationRepository;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.PostulationTagRepository;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.TagRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TagService {

    private final TagRepository tagRepository;
    private final PostulationTagRepository assignmentRepository;
    private final PostulationRepository postulationRepository;

    @Transactional
    public TagResponse create(TagRequest request) {
        String name = request.name().trim();
        if (tagRepository.existsByNameIgnoreCase(name)) {
            throw duplicate(name);
        }

        Tag tag = new Tag();
        applyFields(tag, request, name);
        try {
            return toResponse(tagRepository.saveAndFlush(tag));
        } catch (DataIntegrityViolationException exception) {
            throw duplicate(name);
        }
    }

    public List<TagResponse> findAll() {
        return tagRepository.findAllByOrderByNameAsc().stream().map(this::toResponse).toList();
    }

    public TagResponse findById(Long id) {
        return toResponse(findTag(id));
    }

    @Transactional
    public TagResponse update(Long id, TagRequest request) {
        Tag tag = findTag(id);
        String name = request.name().trim();
        if (tagRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw duplicate(name);
        }
        applyFields(tag, request, name);
        try {
            return toResponse(tagRepository.saveAndFlush(tag));
        } catch (DataIntegrityViolationException exception) {
            throw duplicate(name);
        }
    }

    @Transactional
    public void delete(Long id) {
        findTag(id);
        assignmentRepository.deleteAllByTagId(id);
        tagRepository.deleteById(id);
        tagRepository.flush();
    }

    @Transactional
    public PostulationTagResponse assign(Long postulationId, Long tagId) {
        Postulation postulation = postulationRepository.findDetailedById(postulationId)
                .orElseThrow(() -> postulationNotFound(postulationId));
        Tag tag = findTag(tagId);
        if (assignmentRepository.existsByPostulationIdAndTagId(postulationId, tagId)) {
            throw assignmentConflict(postulationId, tagId);
        }

        PostulationTag assignment = new PostulationTag();
        assignment.setId(new PostulationTagId(postulationId, tagId));
        assignment.setPostulation(postulation);
        assignment.setTag(tag);
        try {
            return toAssignmentResponse(assignmentRepository.saveAndFlush(assignment));
        } catch (DataIntegrityViolationException exception) {
            throw assignmentConflict(postulationId, tagId);
        }
    }

    public List<PostulationTagResponse> findAllByPostulation(Long postulationId) {
        if (!postulationRepository.existsById(postulationId)) {
            throw postulationNotFound(postulationId);
        }
        return assignmentRepository.findByPostulationIdOrderByTagNameAsc(postulationId)
                .stream()
                .map(this::toAssignmentResponse)
                .toList();
    }

    @Transactional
    public void unassign(Long postulationId, Long tagId) {
        if (!postulationRepository.existsById(postulationId)) {
            throw postulationNotFound(postulationId);
        }
        if (!tagRepository.existsById(tagId)) {
            throw tagNotFound(tagId);
        }
        if (assignmentRepository.deleteAssignment(postulationId, tagId) == 0) {
            throw new RecruitmentNotFoundException(
                    "La etiqueta " + tagId + " no está asignada a la postulación " + postulationId
            );
        }
    }

    private void applyFields(Tag tag, TagRequest request, String name) {
        tag.setName(name);
        tag.setDescription(trimToNull(request.description()));
        tag.setColorHex(request.colorHex().trim().toUpperCase(Locale.ROOT));
    }

    private Tag findTag(Long id) {
        return tagRepository.findById(id).orElseThrow(() -> tagNotFound(id));
    }

    private TagResponse toResponse(Tag tag) {
        return new TagResponse(tag.getId(), tag.getName(), tag.getDescription(), tag.getColorHex());
    }

    private PostulationTagResponse toAssignmentResponse(PostulationTag assignment) {
        Tag tag = assignment.getTag();
        return new PostulationTagResponse(
                assignment.getPostulation().getId(),
                tag.getId(),
                tag.getName(),
                tag.getDescription(),
                tag.getColorHex(),
                assignment.getAssignedAt()
        );
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private RecruitmentNotFoundException tagNotFound(Long id) {
        return new RecruitmentNotFoundException("No existe la etiqueta con identificador " + id);
    }

    private RecruitmentNotFoundException postulationNotFound(Long id) {
        return new RecruitmentNotFoundException("No existe la postulación con identificador " + id);
    }

    private RecruitmentConflictException duplicate(String name) {
        return new RecruitmentConflictException("Ya existe una etiqueta llamada " + name);
    }

    private RecruitmentConflictException assignmentConflict(Long postulationId, Long tagId) {
        return new RecruitmentConflictException(
                "La etiqueta " + tagId + " ya está asignada a la postulación " + postulationId
        );
    }
}
