package io.truthencode.homelab.web;

import io.quarkus.runtime.Quarkus;
import io.vertx.core.Vertx;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.Map;

@Path("/actuator/shutdown")
public class ShutdownController {
    private final Vertx vertx;

    @Inject
    public ShutdownController(Vertx vertx) {
        this.vertx = vertx;
    }

    @POST
    @RolesAllowed("admin")
    public Response shutdown() {
        vertx.setTimer(250, ignored -> Quarkus.asyncExit());
        return Response.ok(Map.of("message", "Shutting down")).type(MediaType.APPLICATION_JSON_TYPE).build();
    }
}
