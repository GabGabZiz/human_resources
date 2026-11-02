package bo.ucb.rrhh.reclutamiento.candidate.api;

import bo.ucb.rrhh.reclutamiento.candidate.api.dto.CourseTaughtRequest;
import bo.ucb.rrhh.reclutamiento.candidate.api.dto.CourseTaughtResponse;
import bo.ucb.rrhh.reclutamiento.candidate.application.CourseTaughtService;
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
public class CourseTaughtController {

    private final CourseTaughtService courseTaughtService;

    @PostMapping("/resumes/{resumeId}/courses-taught")
    public ResponseEntity<CourseTaughtResponse> create(
            @PathVariable Long resumeId,
            @Valid @RequestBody CourseTaughtRequest request
    ) {
        CourseTaughtResponse course = courseTaughtService.create(resumeId, request);
        return ResponseEntity
                .created(URI.create("/api/courses-taught/" + course.id()))
                .body(course);
    }

    @GetMapping("/resumes/{resumeId}/courses-taught")
    public List<CourseTaughtResponse> findAllByResume(@PathVariable Long resumeId) {
        return courseTaughtService.findAllByResume(resumeId);
    }

    @GetMapping("/courses-taught/{id}")
    public CourseTaughtResponse findById(@PathVariable Long id) {
        return courseTaughtService.findById(id);
    }

    @PutMapping("/courses-taught/{id}")
    public CourseTaughtResponse update(
            @PathVariable Long id,
            @Valid @RequestBody CourseTaughtRequest request
    ) {
        return courseTaughtService.update(id, request);
    }

    @DeleteMapping("/courses-taught/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        courseTaughtService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
