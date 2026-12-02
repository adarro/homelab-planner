package io.truthencode.homelab.web;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.security.TestSecurity;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@QuarkusTest
public class ShutdownControllerTest {
    @Inject
    ShutdownIdentityProvider identityProvider;

    @Test
    public void shutdownRequiresAuthentication() {
        given()
            .when().post("/actuator/shutdown")
            .then()
            .statusCode(401);
    }

    @Test
    @TestSecurity(user = "regular-user", roles = "user")
    public void shutdownRejectsAuthenticatedNonAdministrator() {
        given()
            .when().post("/actuator/shutdown")
            .then()
            .statusCode(403);
    }

    @Test
    public void basicCredentialsAreReadFromRuntimeConfiguration() {
        String testAdminPassword = System.getProperty("shutdown.test.admin-password");
        org.junit.jupiter.api.Assertions.assertNotNull(testAdminPassword);
        assertTrue(identityProvider.authenticates("admin", testAdminPassword.toCharArray()));
        assertFalse(identityProvider.authenticates("other", testAdminPassword.toCharArray()));
        assertFalse(identityProvider.authenticates("admin", "wrong-password".toCharArray()));
        assertFalse(identityProvider.authenticates("admin", new char[0]));
    }
}
