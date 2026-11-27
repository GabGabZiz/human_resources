package bo.ucb.rrhh.reclutamiento.recruitment.api;

import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.PostulationTagResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.TagRequest;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.TagResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.application.TagService;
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
public class TagController {

    private final TagService tagService;

    @PostMapping("/tags")
    public ResponseEntity<TagResponse> create(@Valid @RequestBody TagRequest request) {
        TagResponse tag = tagService.create(request);
        return ResponseEntity.created(URI.create("/api/tags/" + tag.id())).body(tag);
    }

    @GetMapping("/tags")
    public List<TagResponse> findAll() {
        return tagService.findAll();
    }

    @GetMapping("/tags/{id}")
    public TagResponse findById(@PathVariable Long id) {
        return tagService.findById(id);
    }

    @PutMapping("/tags/{id}")
    public TagResponse update(@PathVariable Long id, @Valid @RequestBody TagRequest request) {
        return tagService.update(id, request);
    }

    @DeleteMapping("/tags/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        tagService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/postulations/{postulationId}/tags/{tagId}")
    public ResponseEntity<PostulationTagResponse> assign(
            @PathVariable Long postulationId,
            @PathVariable Long tagId
    ) {
        PostulationTagResponse assignment = tagService.assign(postulationId, tagId);
        return ResponseEntity
                .created(URI.create("/api/postulations/" + postulationId + "/tags/" + tagId))
                .body(assignment);
    }

    @GetMapping("/postulations/{postulationId}/tags")
    public List<PostulationTagResponse> findAllByPostulation(@PathVariable Long postulationId) {
        return tagService.findAllByPostulation(postulationId);
    }

    @DeleteMapping("/postulations/{postulationId}/tags/{tagId}")
    public ResponseEntity<Void> unassign(
            @PathVariable Long postulationId,
            @PathVariable Long tagId
    ) {
        tagService.unassign(postulationId, tagId);
        return ResponseEntity.noContent().build();
    }
}
