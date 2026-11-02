package bo.ucb.rrhh.reclutamiento.recruitment.api;

import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.CallReportResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.DashboardReportResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.application.RecruitmentReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class RecruitmentReportController {

    private final RecruitmentReportService reportService;

    @GetMapping("/dashboard")
    public DashboardReportResponse dashboard() {
        return reportService.dashboard();
    }

    @GetMapping("/calls/{callId}")
    public CallReportResponse callReport(@PathVariable Long callId) {
        return reportService.callReport(callId);
    }
}
