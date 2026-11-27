package bo.ucb.rrhh.reclutamiento.candidate.application;

import bo.ucb.rrhh.reclutamiento.candidate.api.dto.CandidateDuplicateResponse;
import bo.ucb.rrhh.reclutamiento.candidate.api.dto.CandidateResponse;
import bo.ucb.rrhh.reclutamiento.candidate.api.dto.ResolveCandidateDuplicateRequest;
import bo.ucb.rrhh.reclutamiento.candidate.domain.Candidate;
import bo.ucb.rrhh.reclutamiento.candidate.domain.CandidateDuplicateCase;
import bo.ucb.rrhh.reclutamiento.candidate.domain.CandidateDuplicateResolution;
import bo.ucb.rrhh.reclutamiento.candidate.domain.CandidateDuplicateStatus;
import bo.ucb.rrhh.reclutamiento.candidate.domain.Resume;
import bo.ucb.rrhh.reclutamiento.candidate.repository.CandidateDuplicateCaseRepository;
import bo.ucb.rrhh.reclutamiento.candidate.repository.CandidateRepository;
import bo.ucb.rrhh.reclutamiento.candidate.repository.ResumeRepository;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.PostulationRepository;
import bo.ucb.rrhh.reclutamiento.shared.persistence.AuditMetadataProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CandidateDuplicateService {

    private static final int MINIMUM_MATCH_SCORE = 55;
    private static final Pattern DIACRITICS = Pattern.compile("\\p{M}+");
    private static final Pattern NON_ALPHANUMERIC = Pattern.compile("[^a-z0-9]+");

    private final CandidateRepository candidateRepository;
    private final CandidateDuplicateCaseRepository duplicateRepository;
    private final ResumeRepository resumeRepository;
    private final PostulationRepository postulationRepository;
    private final AuditMetadataProvider auditMetadataProvider;

    @Transactional
    public void detectFor(Candidate candidate) {
        if (!candidate.isActive()) return;
        candidateRepository.findAllByActiveTrueOrderByIdAsc().stream()
                .filter(other -> !other.getId().equals(candidate.getId()))
                .forEach(other -> registerIfMatched(candidate, other));
    }

    @Transactional
    public List<CandidateDuplicateResponse> findAll(Long candidateId) {
        if (candidateId == null) {
            scanAll();
            return duplicateRepository.findAllByOrderByStatusAscMatchScoreDescIdDesc().stream()
                    .map(this::toResponse)
                    .toList();
        }
        Candidate candidate = candidateRepository.findById(candidateId)
                .orElseThrow(() -> new CandidateNotFoundException(candidateId));
        detectFor(candidate);
        return duplicateRepository.findAllByCandidateId(candidateId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public CandidateDuplicateResponse resolve(Long id, ResolveCandidateDuplicateRequest request) {
        CandidateDuplicateCase duplicate = duplicateRepository.findDetailedByIdForUpdate(id)
                .orElseThrow(() -> new CandidateDuplicateNotFoundException(id));
        if (duplicate.getStatus() == CandidateDuplicateStatus.RESOLVED) {
            throw new CandidateDuplicateResolutionException("El caso de duplicidad ya fue resuelto");
        }

        String resolvedBy = hasText(request.resolvedBy())
                ? request.resolvedBy().trim()
                : auditMetadataProvider.currentUsername();
        Candidate primary = null;
        if (request.resolution() == CandidateDuplicateResolution.MERGED) {
            primary = mergeCandidates(duplicate, request.primaryCandidateId(), resolvedBy);
        }
        OffsetDateTime resolvedAt = OffsetDateTime.now();
        markResolved(duplicate, request.resolution(), primary, resolvedAt, resolvedBy);
        duplicateRepository.saveAndFlush(duplicate);
        if (primary != null) detectFor(primary);
        return toResponse(duplicate);
    }

    private void scanAll() {
        List<Candidate> candidates = candidateRepository.findAllByActiveTrueOrderByIdAsc();
        for (int left = 0; left < candidates.size(); left++) {
            for (int right = left + 1; right < candidates.size(); right++) {
                registerIfMatched(candidates.get(left), candidates.get(right));
            }
        }
    }

    private void registerIfMatched(Candidate first, Candidate second) {
        Candidate candidateA = first.getId() < second.getId() ? first : second;
        Candidate candidateB = first.getId() < second.getId() ? second : first;
        MatchResult match = calculateMatch(candidateA, candidateB);
        if (match.score() < MINIMUM_MATCH_SCORE) return;

        CandidateDuplicateCase duplicate = duplicateRepository
                .findByCandidateAIdAndCandidateBId(candidateA.getId(), candidateB.getId())
                .orElse(null);
        if (duplicate != null && duplicate.getStatus() == CandidateDuplicateStatus.RESOLVED) return;
        if (duplicate == null) {
            duplicate = new CandidateDuplicateCase();
            duplicate.setCandidateA(candidateA);
            duplicate.setCandidateB(candidateB);
            auditMetadataProvider.applyTo(duplicate);
        }
        duplicate.setMatchScore(match.score());
        duplicate.setReasons(String.join("\n", match.reasons()));
        duplicateRepository.save(duplicate);
    }

    private Candidate mergeCandidates(
            CandidateDuplicateCase duplicate,
            Long requestedPrimaryId,
            String resolvedBy
    ) {
        if (requestedPrimaryId == null || (!requestedPrimaryId.equals(duplicate.getCandidateA().getId())
                && !requestedPrimaryId.equals(duplicate.getCandidateB().getId()))) {
            throw new CandidateDuplicateResolutionException(
                    "Selecciona cuál de los dos perfiles se conservará antes de fusionar"
            );
        }
        List<Candidate> locked = candidateRepository.findAllByIdForUpdate(List.of(
                duplicate.getCandidateA().getId(), duplicate.getCandidateB().getId()
        ));
        if (locked.size() != 2) {
            throw new CandidateDuplicateResolutionException("Uno de los candidatos ya no está disponible");
        }
        Candidate primary = locked.stream().filter(candidate -> candidate.getId().equals(requestedPrimaryId))
                .findFirst().orElseThrow();
        Candidate secondary = locked.stream().filter(candidate -> !candidate.getId().equals(requestedPrimaryId))
                .findFirst().orElseThrow();
        if (!primary.isActive() || !secondary.isActive()) {
            throw new CandidateDuplicateResolutionException("Uno de los candidatos ya fue fusionado anteriormente");
        }
        if (postulationRepository.countOverlappingCalls(primary.getId(), secondary.getId()) > 0) {
            throw new CandidateDuplicateResolutionException(
                    "No se puede fusionar porque ambos candidatos tienen una postulación en la misma convocatoria. "
                            + "Elimina o resuelve primero la postulación duplicada."
            );
        }

        mergeMissingFields(primary, secondary);
        transferResumes(primary, secondary);
        secondary.setActive(false);
        secondary.setMergedInto(primary);
        candidateRepository.save(primary);
        candidateRepository.saveAndFlush(secondary);

        OffsetDateTime resolvedAt = OffsetDateTime.now();
        duplicateRepository.findByStatusAndCandidateId(CandidateDuplicateStatus.PENDING, secondary.getId())
                .stream()
                .filter(other -> !other.getId().equals(duplicate.getId()))
                .forEach(other -> markResolved(
                        other, CandidateDuplicateResolution.MERGED, primary, resolvedAt, resolvedBy
                ));
        return primary;
    }

    private void transferResumes(Candidate primary, Candidate secondary) {
        int version = resumeRepository.findMaxVersionByCandidateId(primary.getId());
        List<Resume> resumes = resumeRepository.findByCandidateIdOrderByVersionDesc(secondary.getId()).stream()
                .sorted(Comparator.comparing(Resume::getVersion))
                .toList();
        for (Resume resume : resumes) {
            resume.setCandidate(primary);
            resume.setVersion(++version);
        }
        resumeRepository.saveAll(resumes);
        resumeRepository.flush();
    }

    private void mergeMissingFields(Candidate primary, Candidate secondary) {
        copyMissing(primary::getSecondLastName, primary::setSecondLastName, secondary.getSecondLastName());
        copyMissing(primary::getMarriedLastName, primary::setMarriedLastName, secondary.getMarriedLastName());
        copyMissing(primary::getDocumentIssuedIn, primary::setDocumentIssuedIn, secondary.getDocumentIssuedIn());
        copyMissing(primary::getGender, primary::setGender, secondary.getGender());
        copyMissing(primary::getMaritalStatus, primary::setMaritalStatus, secondary.getMaritalStatus());
        copyMissing(primary::getBirthPlace, primary::setBirthPlace, secondary.getBirthPlace());
        copyMissing(primary::getNationality, primary::setNationality, secondary.getNationality());
        copyMissing(primary::getAddress, primary::setAddress, secondary.getAddress());
        copyMissing(primary::getZone, primary::setZone, secondary.getZone());
        copyMissing(primary::getPensionFund, primary::setPensionFund, secondary.getPensionFund());
        copyMissing(primary::getHomeTelephone, primary::setHomeTelephone, secondary.getHomeTelephone());
        copyMissing(primary::getCellphone, primary::setCellphone, secondary.getCellphone());
        copyMissing(primary::getEmail, primary::setEmail, secondary.getEmail());
    }

    private void copyMissing(Supplier<String> getter, Consumer<String> setter, String secondaryValue) {
        if (!hasText(getter.get()) && hasText(secondaryValue)) setter.accept(secondaryValue);
    }

    private void markResolved(
            CandidateDuplicateCase duplicate,
            CandidateDuplicateResolution resolution,
            Candidate primary,
            OffsetDateTime resolvedAt,
            String resolvedBy
    ) {
        duplicate.setStatus(CandidateDuplicateStatus.RESOLVED);
        duplicate.setResolution(resolution);
        duplicate.setPrimaryCandidate(primary);
        duplicate.setResolvedAt(resolvedAt);
        duplicate.setResolvedBy(resolvedBy);
    }

    private MatchResult calculateMatch(Candidate first, Candidate second) {
        int score = 0;
        List<String> reasons = new ArrayList<>();

        String firstDocument = normalize(first.getDocumentNumber());
        String secondDocument = normalize(second.getDocumentNumber());
        if (hasText(firstDocument) && firstDocument.equals(secondDocument)) {
            score += 60;
            reasons.add("Número de documento coincidente");
        }
        if (equalNormalized(first.getEmail(), second.getEmail())) {
            score += 30;
            reasons.add("Correo electrónico coincidente");
        }
        if (samePhone(first, second)) {
            score += 20;
            reasons.add("Teléfono coincidente");
        }

        int nameSimilarity = (int) Math.round(similarity(normalizedName(first), normalizedName(second)) * 100);
        if (nameSimilarity >= 95) score += 35;
        else if (nameSimilarity >= 85) score += 30;
        else if (nameSimilarity >= 72) score += 20;
        if (nameSimilarity >= 72) reasons.add("Nombre " + nameSimilarity + "% similar");

        if (Objects.equals(first.getBirthdate(), second.getBirthdate())) {
            score += 20;
            reasons.add("Fecha de nacimiento coincidente");
        }
        if (equalNormalized(first.getAddress(), second.getAddress())) {
            score += 5;
            reasons.add("Dirección coincidente");
        }
        return new MatchResult(Math.min(score, 100), reasons);
    }

    private boolean samePhone(Candidate first, Candidate second) {
        List<String> firstPhones = List.of(nullToEmpty(first.getCellphone()), nullToEmpty(first.getHomeTelephone()))
                .stream().map(this::digits).filter(value -> value.length() >= 7).toList();
        List<String> secondPhones = List.of(nullToEmpty(second.getCellphone()), nullToEmpty(second.getHomeTelephone()))
                .stream().map(this::digits).filter(value -> value.length() >= 7).toList();
        return firstPhones.stream().anyMatch(firstPhone -> secondPhones.stream().anyMatch(secondPhone ->
                firstPhone.equals(secondPhone) || firstPhone.endsWith(secondPhone) || secondPhone.endsWith(firstPhone)
        ));
    }

    private String normalizedName(Candidate candidate) {
        return normalize(String.join(" ",
                nullToEmpty(candidate.getNames()),
                nullToEmpty(candidate.getFirstLastName()),
                nullToEmpty(candidate.getSecondLastName())
        ));
    }

    private double similarity(String first, String second) {
        if (first.isEmpty() || second.isEmpty()) return 0;
        int distance = levenshtein(first, second);
        return 1.0 - (double) distance / Math.max(first.length(), second.length());
    }

    private int levenshtein(String first, String second) {
        int[] previous = new int[second.length() + 1];
        for (int index = 0; index <= second.length(); index++) previous[index] = index;
        for (int left = 1; left <= first.length(); left++) {
            int[] current = new int[second.length() + 1];
            current[0] = left;
            for (int right = 1; right <= second.length(); right++) {
                int substitution = previous[right - 1]
                        + (first.charAt(left - 1) == second.charAt(right - 1) ? 0 : 1);
                current[right] = Math.min(Math.min(current[right - 1] + 1, previous[right] + 1), substitution);
            }
            previous = current;
        }
        return previous[second.length()];
    }

    private boolean equalNormalized(String first, String second) {
        String normalizedFirst = normalize(first);
        return hasText(normalizedFirst) && normalizedFirst.equals(normalize(second));
    }

    private String normalize(String value) {
        if (value == null) return "";
        String normalized = Normalizer.normalize(value, Normalizer.Form.NFD).toLowerCase(Locale.ROOT);
        return NON_ALPHANUMERIC.matcher(DIACRITICS.matcher(normalized).replaceAll("")).replaceAll("");
    }

    private String digits(String value) {
        return value.replaceAll("\\D", "");
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private CandidateDuplicateResponse toResponse(CandidateDuplicateCase duplicate) {
        return new CandidateDuplicateResponse(
                duplicate.getId(),
                toCandidateResponse(duplicate.getCandidateA()),
                toCandidateResponse(duplicate.getCandidateB()),
                duplicate.getMatchScore(),
                duplicate.getReasons().lines().filter(this::hasText).toList(),
                duplicate.getStatus().name().toLowerCase(Locale.ROOT),
                duplicate.getResolution() == null ? null : duplicate.getResolution().apiValue(),
                duplicate.getPrimaryCandidate() == null ? null : duplicate.getPrimaryCandidate().getId(),
                duplicate.getTxDate(),
                duplicate.getResolvedAt(),
                duplicate.getResolvedBy()
        );
    }

    private CandidateResponse toCandidateResponse(Candidate candidate) {
        return new CandidateResponse(
                candidate.getId(), candidate.getFirstLastName(), candidate.getSecondLastName(),
                candidate.getNames(), candidate.getMarriedLastName(), candidate.getDocumentType(),
                candidate.getDocumentNumber(), candidate.getDocumentIssuedIn(), candidate.getGender(),
                candidate.getMaritalStatus(), candidate.getBirthdate(), candidate.getBirthPlace(),
                candidate.getNationality(), candidate.getAddress(), candidate.getZone(),
                candidate.getPensionFund(), candidate.getHomeTelephone(), candidate.getCellphone(),
                candidate.getEmail(), candidate.getAvailability(), candidate.getAvailableFrom(),
                candidate.getTxDate(), candidate.isActive(),
                candidate.getMergedInto() == null ? null : candidate.getMergedInto().getId()
        );
    }

    private record MatchResult(int score, List<String> reasons) {
    }
}
