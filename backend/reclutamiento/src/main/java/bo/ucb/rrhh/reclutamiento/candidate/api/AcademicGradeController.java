package bo.ucb.rrhh.reclutamiento.candidate.api;

import bo.ucb.rrhh.reclutamiento.candidate.api.dto.AcademicGradeRequest;
import bo.ucb.rrhh.reclutamiento.candidate.api.dto.AcademicGradeResponse;
import bo.ucb.rrhh.reclutamiento.candidate.application.AcademicGradeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AcademicGradeController {

    private final AcademicGradeService academicGradeService;

    @PostMapping("/resumes/{resumeId}/academic-grades")
    public ResponseEntity<AcademicGradeResponse> create(
            @PathVariable Long resumeId,
            @Valid @RequestBody AcademicGradeRequest request
    ) {
        AcademicGradeResponse academicGrade = academicGradeService.create(resumeId, request);
        return ResponseEntity
                .created(URI.create("/api/academic-grades/" + academicGrade.id()))
                .body(academicGrade);
    }

    @GetMapping("/resumes/{resumeId}/academic-grades")
    public List<AcademicGradeResponse> findAllByResume(@PathVariable Long resumeId) {
        return academicGradeService.findAllByResume(resumeId);
    }

    @GetMapping("/academic-grades/{id}")
    public AcademicGradeResponse findById(@PathVariable Long id) {
        return academicGradeService.findById(id);
    }

    @PutMapping("/academic-grades/{id}")
    public AcademicGradeResponse update(
            @PathVariable Long id,
            @Valid @RequestBody AcademicGradeRequest request
    ) {
        return academicGradeService.update(id, request);
    }

    @DeleteMapping("/academic-grades/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        academicGradeService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
