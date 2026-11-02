package bo.ucb.rrhh.reclutamiento.recruitment.api;

import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.CreatePostulationRequest;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.PostulationResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.StateTransitionRequest;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.StateTransitionResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.UpdatePostulationRequest;
import bo.ucb.rrhh.reclutamiento.recruitment.application.PostulationService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;

import java.math.BigDecimal;
import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class PostulationController {

    private final PostulationService postulationService;

    @PostMapping("/calls/{callId}/postulations")
    public ResponseEntity<PostulationResponse> create(
            @PathVariable Long callId,
            @Valid @RequestBody CreatePostulationRequest request
    ) {
        PostulationResponse postulation = postulationService.create(callId, request);
        return ResponseEntity
                .created(URI.create("/api/postulations/" + postulation.id()))
                .body(postulation);
    }

    @GetMapping("/calls/{callId}/postulations")
    public List<PostulationResponse> findAllByCall(@PathVariable Long callId) {
        return postulationService.findAllByCall(callId);
    }

    @GetMapping("/postulations/search")
    public Page<PostulationResponse> search(
            @RequestParam(required = false) Long callId,
            @RequestParam(required = false) String state,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) BigDecimal minimumScore,
            @RequestParam(required = false) BigDecimal maximumScore,
            @PageableDefault(size = 20, sort = "registerDate") Pageable pageable
    ) {
        return postulationService.search(
                callId, state, q, minimumScore, maximumScore, pageable
        );
    }

    @GetMapping("/postulations/{id}")
    public PostulationResponse findById(@PathVariable Long id) {
        return postulationService.findById(id);
    }

    @PutMapping("/postulations/{id}")
    public PostulationResponse update(
            @PathVariable Long id,
            @Valid @RequestBody UpdatePostulationRequest request
    ) {
        return postulationService.update(id, request);
    }

    @DeleteMapping("/postulations/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        postulationService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/postulations/{id}/transitions")
    public ResponseEntity<StateTransitionResponse> transition(
            @PathVariable Long id,
            @Valid @RequestBody StateTransitionRequest request
    ) {
        StateTransitionResponse transition = postulationService.transition(id, request);
        return ResponseEntity
                .created(URI.create("/api/postulations/" + id + "/transitions/" + transition.id()))
                .body(transition);
    }

    @GetMapping("/postulations/{id}/transitions")
    public List<StateTransitionResponse> findTransitions(@PathVariable Long id) {
        return postulationService.findTransitions(id);
    }
}
