package bo.ucb.rrhh.reclutamiento.candidate.application;

import bo.ucb.rrhh.reclutamiento.candidate.api.dto.CatalogRequest;
import bo.ucb.rrhh.reclutamiento.candidate.api.dto.CatalogResponse;
import bo.ucb.rrhh.reclutamiento.candidate.domain.AuditType;
import bo.ucb.rrhh.reclutamiento.candidate.domain.DistinctionClass;
import bo.ucb.rrhh.reclutamiento.candidate.domain.DistinctionType;
import bo.ucb.rrhh.reclutamiento.candidate.domain.NamedCatalog;
import bo.ucb.rrhh.reclutamiento.candidate.domain.PublicationType;
import bo.ucb.rrhh.reclutamiento.candidate.repository.AuditTypeRepository;
import bo.ucb.rrhh.reclutamiento.candidate.repository.AuditActivityRepository;
import bo.ucb.rrhh.reclutamiento.candidate.repository.DistinctionClassRepository;
import bo.ucb.rrhh.reclutamiento.candidate.repository.DistinctionRepository;
import bo.ucb.rrhh.reclutamiento.candidate.repository.DistinctionTypeRepository;
import bo.ucb.rrhh.reclutamiento.candidate.repository.NamedCatalogRepository;
import bo.ucb.rrhh.reclutamiento.candidate.repository.PublicationTypeRepository;
import bo.ucb.rrhh.reclutamiento.candidate.repository.PublicationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.function.Supplier;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CatalogService {

    private final PublicationTypeRepository publicationTypeRepository;
    private final AuditTypeRepository auditTypeRepository;
    private final DistinctionClassRepository distinctionClassRepository;
    private final DistinctionTypeRepository distinctionTypeRepository;
    private final PublicationRepository publicationRepository;
    private final AuditActivityRepository auditActivityRepository;
    private final DistinctionRepository distinctionRepository;

    @Transactional
    public CatalogResponse create(CatalogKind kind, CatalogRequest request) {
        return switch (kind) {
            case PUBLICATION_TYPE -> create(
                    publicationTypeRepository, PublicationType::new, kind, request
            );
            case AUDIT_TYPE -> create(auditTypeRepository, AuditType::new, kind, request);
            case DISTINCTION_CLASS -> create(
                    distinctionClassRepository, DistinctionClass::new, kind, request
            );
            case DISTINCTION_TYPE -> create(
                    distinctionTypeRepository, DistinctionType::new, kind, request
            );
        };
    }

    public List<CatalogResponse> findAll(CatalogKind kind) {
        return switch (kind) {
            case PUBLICATION_TYPE -> findAll(publicationTypeRepository);
            case AUDIT_TYPE -> findAll(auditTypeRepository);
            case DISTINCTION_CLASS -> findAll(distinctionClassRepository);
            case DISTINCTION_TYPE -> findAll(distinctionTypeRepository);
        };
    }

    @Transactional
    public CatalogResponse update(CatalogKind kind, Long id, CatalogRequest request) {
        return switch (kind) {
            case PUBLICATION_TYPE -> update(publicationTypeRepository, kind, id, request);
            case AUDIT_TYPE -> update(auditTypeRepository, kind, id, request);
            case DISTINCTION_CLASS -> update(distinctionClassRepository, kind, id, request);
            case DISTINCTION_TYPE -> update(distinctionTypeRepository, kind, id, request);
        };
    }

    @Transactional
    public void delete(CatalogKind kind, Long id) {
        if (isInUse(kind, id)) {
            throw new CatalogEntryInUseException(kind.displayName(), id);
        }
        switch (kind) {
            case PUBLICATION_TYPE -> delete(publicationTypeRepository, kind, id);
            case AUDIT_TYPE -> delete(auditTypeRepository, kind, id);
            case DISTINCTION_CLASS -> delete(distinctionClassRepository, kind, id);
            case DISTINCTION_TYPE -> delete(distinctionTypeRepository, kind, id);
        }
    }

    private boolean isInUse(CatalogKind kind, Long id) {
        return switch (kind) {
            case PUBLICATION_TYPE -> publicationRepository.existsByTypeId(id);
            case AUDIT_TYPE -> auditActivityRepository.existsByTypeId(id);
            case DISTINCTION_CLASS -> distinctionRepository.existsByDistinctionClassId(id);
            case DISTINCTION_TYPE -> distinctionRepository.existsByDistinctionTypeId(id);
        };
    }

    private <T extends NamedCatalog> CatalogResponse create(
            NamedCatalogRepository<T> repository,
            Supplier<T> factory,
            CatalogKind kind,
            CatalogRequest request
    ) {
        String title = request.title().trim();
        repository.findByTitleIgnoreCase(title).ifPresent(existing -> {
            throw new DuplicateCatalogEntryException(kind.displayName(), title);
        });

        T entry = factory.get();
        entry.setTitle(title);
        try {
            return toResponse(repository.saveAndFlush(entry));
        } catch (DataIntegrityViolationException exception) {
            throw new DuplicateCatalogEntryException(kind.displayName(), title);
        }
    }

    private <T extends NamedCatalog> List<CatalogResponse> findAll(
            NamedCatalogRepository<T> repository
    ) {
        return repository.findAllByOrderByTitleAsc().stream().map(this::toResponse).toList();
    }

    private <T extends NamedCatalog> CatalogResponse update(
            NamedCatalogRepository<T> repository,
            CatalogKind kind,
            Long id,
            CatalogRequest request
    ) {
        T entry = repository.findById(id)
                .orElseThrow(() -> new CatalogNotFoundException(kind.displayName(), id));
        String title = request.title().trim();
        repository.findByTitleIgnoreCase(title)
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new DuplicateCatalogEntryException(kind.displayName(), title);
                });
        entry.setTitle(title);
        try {
            return toResponse(repository.saveAndFlush(entry));
        } catch (DataIntegrityViolationException exception) {
            throw new DuplicateCatalogEntryException(kind.displayName(), title);
        }
    }

    private <T extends NamedCatalog> void delete(
            NamedCatalogRepository<T> repository,
            CatalogKind kind,
            Long id
    ) {
        T entry = repository.findById(id)
                .orElseThrow(() -> new CatalogNotFoundException(kind.displayName(), id));
        try {
            repository.delete(entry);
            repository.flush();
        } catch (DataIntegrityViolationException exception) {
            throw new CatalogEntryInUseException(kind.displayName(), id);
        }
    }

    private CatalogResponse toResponse(NamedCatalog entry) {
        return new CatalogResponse(entry.getId(), entry.getTitle());
    }
}
