package bo.ucb.rrhh.reclutamiento.recruitment.api;

import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.AcademicDepartmentResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.AcademicSubjectResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.AcademicSubjectRequest;
import jakarta.validation.Valid;
import bo.ucb.rrhh.reclutamiento.recruitment.application.CallCatalogService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.net.URI;

@RestController
@RequestMapping("/api/call-catalogs")
@RequiredArgsConstructor
public class CallCatalogController {
    private final CallCatalogService catalogService;

    @GetMapping("/departments")
    public List<AcademicDepartmentResponse> departments() {
        return catalogService.findDepartments();
    }

    @GetMapping("/subjects")
    public List<AcademicSubjectResponse> subjects(@RequestParam Long departmentId) {
        return catalogService.findSubjects(departmentId);
    }

    @PostMapping("/subjects")
    public ResponseEntity<AcademicSubjectResponse> createSubject(
            @Valid @RequestBody AcademicSubjectRequest request
    ) {
        AcademicSubjectResponse created = catalogService.createSubject(request);
        return ResponseEntity.created(URI.create("/api/call-catalogs/subjects/" + created.id()))
                .body(created);
    }

    @PutMapping("/subjects/{id}")
    public AcademicSubjectResponse updateSubject(
            @PathVariable Long id,
            @Valid @RequestBody AcademicSubjectRequest request
    ) {
        return catalogService.updateSubject(id, request);
    }

    @DeleteMapping("/subjects/{id}")
    public ResponseEntity<Void> deleteSubject(@PathVariable Long id) {
        catalogService.deleteSubject(id);
        return ResponseEntity.noContent().build();
    }
}
