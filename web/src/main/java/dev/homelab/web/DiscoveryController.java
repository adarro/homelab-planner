package dev.homelab.web;

import dev.homelab.application.DiscoveryApplyDecision;
import dev.homelab.application.DiscoveryApplyResult;
import dev.homelab.application.DiscoveryInterfaceInfo;
import dev.homelab.application.DiscoveryMethodInfo;
import dev.homelab.application.DiscoveryRunRequest;
import dev.homelab.application.DiscoveryRunResponse;
import dev.homelab.application.DiscoveryService;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

import java.util.List;

@Path("/api/discovery")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class DiscoveryController {
    private final DiscoveryService service;

    @Inject
    public DiscoveryController(DiscoveryService service) {
        this.service = service;
    }

    @GET
    @Path("/methods")
    public List<DiscoveryMethodInfo> methods() {
        return service.methods();
    }

    @GET
    @Path("/interfaces")
    public List<DiscoveryInterfaceInfo> interfaces() {
        return service.interfaces();
    }

    @POST
    @Path("/runs")
    public DiscoveryRunResponse discover(DiscoveryRunRequest request) {
        return service.discover(request);
    }

    @POST
    @Path("/apply")
    @Transactional
    public DiscoveryApplyResult apply(List<DiscoveryApplyDecision> decisions) {
        return service.apply(decisions);
    }
}
