package io.truthencode.homelab.web;

import io.quarkus.security.AuthenticationFailedException;
import io.quarkus.security.identity.IdentityProvider;
import io.quarkus.security.identity.SecurityIdentity;
import io.quarkus.security.identity.AuthenticationRequestContext;
import io.quarkus.security.identity.request.UsernamePasswordAuthenticationRequest;
import io.quarkus.security.runtime.QuarkusSecurityIdentity;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Optional;

@ApplicationScoped
public class ShutdownIdentityProvider implements IdentityProvider<UsernamePasswordAuthenticationRequest> {
    @ConfigProperty(name = "shutdown.admin.username")
    String adminUsername;

    @ConfigProperty(name = "shutdown.admin.password")
    Optional<String> adminPassword;

    @Override
    public Class<UsernamePasswordAuthenticationRequest> getRequestType() {
        return UsernamePasswordAuthenticationRequest.class;
    }

    @Override
    public io.smallrye.mutiny.Uni<SecurityIdentity> authenticate(
        UsernamePasswordAuthenticationRequest request,
        AuthenticationRequestContext context
    ) {
        return context.runBlocking(() -> {
            if (!authenticates(request.getUsername(), request.getPassword().getPassword())) {
                throw new AuthenticationFailedException();
            }
            return QuarkusSecurityIdentity.builder()
                .setPrincipal(() -> adminUsername)
                .addRole("admin")
                .build();
        });
    }

    boolean authenticates(String username, char[] password) {
        if (!adminUsername.equals(username) || password == null) {
            return false;
        }
        return adminPassword.filter(configuredPassword -> !configuredPassword.isEmpty())
            .filter(configuredPassword -> MessageDigest.isEqual(
                configuredPassword.getBytes(StandardCharsets.UTF_8),
                new String(password).getBytes(StandardCharsets.UTF_8)
            ))
            .isPresent();
    }
}
