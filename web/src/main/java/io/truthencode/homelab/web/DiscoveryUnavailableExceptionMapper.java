package io.truthencode.homelab.web;

import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

@Provider
public class DiscoveryUnavailableExceptionMapper implements ExceptionMapper<DiscoveryUnavailableException> {
    @Override
    public Response toResponse(DiscoveryUnavailableException exception) {
        return Response.status(Response.Status.SERVICE_UNAVAILABLE)
            .type(MediaType.APPLICATION_JSON_TYPE)
            .entity(new ApiError(exception.getMessage()))
            .build();
    }
}
