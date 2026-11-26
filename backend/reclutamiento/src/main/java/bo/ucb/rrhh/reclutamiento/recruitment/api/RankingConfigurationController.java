package bo.ucb.rrhh.reclutamiento.recruitment.api;

import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.RankingConfigurationRequest;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.RankingConfigurationResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.application.RankingConfigurationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/ranking-configurations")
@RequiredArgsConstructor
public class RankingConfigurationController {
    private final RankingConfigurationService service;

    @GetMapping
    public List<RankingConfigurationResponse> findAll() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public RankingConfigurationResponse findById(@PathVariable Long id) {
        return service.findById(id);
    }

    @PostMapping
    public ResponseEntity<RankingConfigurationResponse> create(
            @Valid @RequestBody RankingConfigurationRequest request
    ) {
        RankingConfigurationResponse created = service.create(request);
        return ResponseEntity.created(URI.create("/api/ranking-configurations/" + created.id())).body(created);
    }
}
