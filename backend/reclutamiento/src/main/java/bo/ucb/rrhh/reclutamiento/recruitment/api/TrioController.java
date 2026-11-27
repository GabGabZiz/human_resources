package bo.ucb.rrhh.reclutamiento.recruitment.api;

import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.TrioItemRequest;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.TrioItemResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.TrioCandidatePreviewResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.TrioPreviewRequest;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.TrioObservationRequest;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.TrioObservationResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.TrioRequest;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.TrioResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.TrioSummaryResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.UpdateTrioItemRequest;
import bo.ucb.rrhh.reclutamiento.recruitment.application.TrioService;
import bo.ucb.rrhh.reclutamiento.recruitment.application.TrioPdfGenerator;
import bo.ucb.rrhh.reclutamiento.recruitment.application.TrioSummaryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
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
public class TrioController {

    private final TrioService trioService;
    private final TrioPdfGenerator trioPdfGenerator;
    private final TrioSummaryService trioSummaryService;

    @PostMapping("/calls/{callId}/trios")
    public ResponseEntity<TrioResponse> create(
            @PathVariable Long callId,
            @Valid @RequestBody TrioRequest request
    ) {
        TrioResponse trio = trioService.create(callId, request);
        return ResponseEntity.created(URI.create("/api/trios/" + trio.id())).body(trio);
    }

    @GetMapping("/calls/{callId}/trios")
    public List<TrioResponse> findAllByCall(@PathVariable Long callId) {
        return trioService.findAllByCall(callId);
    }

    @GetMapping("/trios")
    public List<TrioResponse> findAll() {
        return trioService.findAll();
    }

    @PostMapping("/calls/{callId}/trios/preview")
    public List<TrioCandidatePreviewResponse> preview(
            @PathVariable Long callId,
            @Valid @RequestBody TrioPreviewRequest request
    ) {
        return trioService.preview(callId, request);
    }

    @PostMapping("/trios/{trioId}/observations")
    public ResponseEntity<TrioObservationResponse> addObservation(
            @PathVariable Long trioId,
            @Valid @RequestBody TrioObservationRequest request
    ) {
        TrioObservationResponse observation = trioService.addObservation(trioId, request);
        return ResponseEntity.created(
                URI.create("/api/trios/" + trioId + "/observations/" + observation.id())
        ).body(observation);
    }

    @GetMapping("/trios/{id}")
    public TrioResponse findById(@PathVariable Long id) {
        return trioService.findById(id);
    }

    @GetMapping("/trios/{id}/summary")
    public TrioSummaryResponse summary(@PathVariable Long id) {
        return trioSummaryService.summarize(id);
    }

    @GetMapping(value = "/trios/{id}/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> exportPdf(@PathVariable Long id) {
        TrioResponse trio = trioService.findById(id);
        byte[] document = trioPdfGenerator.generate(trio, trioSummaryService.summarize(trio));
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename("terna-" + id + ".pdf")
                .build();
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .contentLength(document.length)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(document);
    }

    @PutMapping("/trios/{id}")
    public TrioResponse update(@PathVariable Long id, @Valid @RequestBody TrioRequest request) {
        return trioService.update(id, request);
    }

    @DeleteMapping("/trios/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        trioService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/trios/{trioId}/items")
    public ResponseEntity<TrioItemResponse> addItem(
            @PathVariable Long trioId,
            @Valid @RequestBody TrioItemRequest request
    ) {
        TrioItemResponse item = trioService.addItem(trioId, request);
        return ResponseEntity.created(URI.create("/api/trio-items/" + item.id())).body(item);
    }

    @GetMapping("/trio-items/{id}")
    public TrioItemResponse findItemById(@PathVariable Long id) {
        return trioService.findItemById(id);
    }

    @PutMapping("/trio-items/{id}")
    public TrioItemResponse updateItem(
            @PathVariable Long id,
            @Valid @RequestBody UpdateTrioItemRequest request
    ) {
        return trioService.updateItem(id, request);
    }

    @DeleteMapping("/trio-items/{id}")
    public ResponseEntity<Void> removeItem(@PathVariable Long id) {
        trioService.removeItem(id);
        return ResponseEntity.noContent().build();
    }
}
