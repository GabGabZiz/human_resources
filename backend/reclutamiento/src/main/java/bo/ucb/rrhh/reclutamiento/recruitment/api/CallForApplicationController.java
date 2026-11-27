package bo.ucb.rrhh.reclutamiento.recruitment.api;

import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.CallRequest;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.CallResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.application.CallForApplicationService;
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
import org.springframework.format.annotation.DateTimeFormat;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/calls")
@RequiredArgsConstructor
public class CallForApplicationController {

    private final CallForApplicationService callService;

    @PostMapping
    public ResponseEntity<CallResponse> create(@Valid @RequestBody CallRequest request) {
        CallResponse call = callService.create(request);
        return ResponseEntity.created(URI.create("/api/calls/" + call.id())).body(call);
    }

    @GetMapping
    public List<CallResponse> findAll() {
        return callService.findAll();
    }

    @GetMapping("/search")
    public Page<CallResponse> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String state,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate publicationFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate deadlineTo,
            @PageableDefault(size = 20, sort = "publicationDate") Pageable pageable
    ) {
        return callService.search(q, state, publicationFrom, deadlineTo, pageable);
    }

    @GetMapping("/{id}")
    public CallResponse findById(@PathVariable Long id) {
        return callService.findById(id);
    }

    @PutMapping("/{id}")
    public CallResponse update(@PathVariable Long id, @Valid @RequestBody CallRequest request) {
        return callService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        callService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
