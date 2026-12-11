package cl.duoc.pedidos360.report.api;

import cl.duoc.pedidos360.report.service.ReportService;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Endpoints de solo lectura para el panel de operaciones (rol Admin). */
@RestController
@RequestMapping("/api/report")
@PreAuthorize("hasRole('Admin')")
public class ReportController {
    private final ReportService service;

    public ReportController(ReportService service) {
        this.service = service;
    }

    @GetMapping("/kpis")
    public ReportService.Kpis kpis(@RequestParam(defaultValue = "last24h") String range) {
        return service.kpis(range);
    }

    @GetMapping("/top-products")
    public List<ReportService.TopProduct> topProducts(@RequestParam(defaultValue = "last7d") String range,
                                                      @RequestParam(defaultValue = "10") int limit) {
        return service.topProducts(range, limit);
    }
}
