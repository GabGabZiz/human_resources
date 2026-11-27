package bo.ucb.rrhh.reclutamiento.recruitment.api;

import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.CallReportResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.DashboardReportResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.DashboardAnalyticsResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.application.RecruitmentReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class RecruitmentReportController {

    private final RecruitmentReportService reportService;

    @GetMapping("/dashboard")
    public DashboardReportResponse dashboard() {
        return reportService.dashboard();
    }

    @GetMapping("/dashboard/summary")
    public DashboardAnalyticsResponse dashboardSummary(
            @RequestParam(required = false) Long callId,
            @RequestParam(defaultValue = "90") String period
    ) {
        return reportService.dashboardSummary(callId, period);
    }

    @GetMapping("/calls/{callId}")
    public CallReportResponse callReport(@PathVariable Long callId) {
        return reportService.callReport(callId);
    }
}
