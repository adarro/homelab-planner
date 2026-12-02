package io.truthencode.homelab.web;

import io.truthencode.homelab.application.MigrationPlanNotFoundException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

@Provider
public class MigrationPlanNotFoundExceptionMapper implements ExceptionMapper<MigrationPlanNotFoundException> {
    @Override
    public Response toResponse(MigrationPlanNotFoundException exception) {
        return Response.status(Response.Status.NOT_FOUND)
            .type(MediaType.APPLICATION_JSON_TYPE)
            .entity(new ApiError(exception.getMessage()))
            .build();
    }
}
