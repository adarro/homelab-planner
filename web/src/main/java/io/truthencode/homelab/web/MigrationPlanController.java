package io.truthencode.homelab.web;

import io.truthencode.homelab.application.MigrationPlanService;
import io.truthencode.homelab.domain.MigrationPlan;
import io.truthencode.homelab.domain.MigrationPlanCreateInput;
import io.truthencode.homelab.domain.MigrationPlanInput;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.List;

@Path("/api/migration-plans")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class MigrationPlanController {
    private final MigrationPlanService service;

    @Inject
    public MigrationPlanController(MigrationPlanService service) {
        this.service = service;
    }

    @GET
    public List<MigrationPlan> list() {
        return service.list();
    }

    @GET
    @Path("/{id}")
    public MigrationPlan get(@PathParam("id") String id) {
        return service.get(id);
    }

    @POST
    public Response create(MigrationPlanCreateInput input) {
        MigrationPlan plan = service.create(input.getName(), input.getDescription());
        return Response.status(Response.Status.CREATED).entity(plan).build();
    }

    @PUT
    @Path("/{id}")
    public MigrationPlan update(@PathParam("id") String id, MigrationPlanInput input) {
        return service.update(id, input);
    }

    @POST
    @Path("/{id}/refresh-current")
    public MigrationPlan refreshCurrent(@PathParam("id") String id) {
        return service.refreshCurrent(id);
    }

    @DELETE
    @Path("/{id}")
    public Response delete(@PathParam("id") String id) {
        service.delete(id);
        return Response.noContent().build();
    }
}
