package dev.homelab.web;

import dev.homelab.application.DiscoveryApplyDecision;
import dev.homelab.application.DiscoveryApplyResult;
import dev.homelab.application.DiscoveryInterfaceInfo;
import dev.homelab.application.DiscoveryMethodInfo;
import dev.homelab.application.DiscoveryRunRequest;
import dev.homelab.application.DiscoveryRunResponse;
import dev.homelab.application.DiscoveryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@RestController
@RequestMapping("/api/discovery")
public class DiscoveryController {
    private final DiscoveryService service;

    public DiscoveryController(DiscoveryService service) {
        this.service = service;
    }

    @GetMapping("/methods")
    public List<DiscoveryMethodInfo> methods() {
        return service.methods();
    }

    @GetMapping("/interfaces")
    public List<DiscoveryInterfaceInfo> interfaces() {
        return service.interfaces();
    }

    @PostMapping("/runs")
    public DiscoveryRunResponse discover(@RequestBody DiscoveryRunRequest request) {
        return service.discover(request);
    }

    @PostMapping("/apply")
    @Transactional
    public DiscoveryApplyResult apply(@RequestBody List<DiscoveryApplyDecision> decisions) {
        return service.apply(decisions);
    }
}
