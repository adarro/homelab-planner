package io.truthencode.homelab.web;

import io.truthencode.homelab.application.LabEntityService;
import io.truthencode.homelab.domain.LabEntity;
import io.truthencode.homelab.domain.LabEntityInput;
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

@Path("/api/entities")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class LabEntityController {
    private final LabEntityService service;

    @Inject
    public LabEntityController(LabEntityService service) {
        this.service = service;
    }

    @GET
    public List<LabEntity> list() {
        return service.list();
    }

    @GET
    @Path("/{id}")
    public LabEntity get(@PathParam("id") String id) {
        return service.get(id);
    }

    @POST
    public Response create(LabEntityInput input) {
        return Response.status(Response.Status.CREATED).entity(service.create(input)).build();
    }

    @PUT
    @Path("/{id}")
    public LabEntity update(@PathParam("id") String id, LabEntityInput input) {
        return service.update(id, input);
    }

    @DELETE
    @Path("/{id}")
    public Response delete(@PathParam("id") String id) {
        service.delete(id);
        return Response.noContent().build();
    }
}
