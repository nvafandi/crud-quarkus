package org.acme;

import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import org.acme.dto.request.UserRequest;
import org.acme.entity.User;

@Path("/hello")
public class GreetingResource {

    @Inject
    public GreetingResource(UserRepository userRepository) {
    }

    @GET
    @Produces(MediaType.TEXT_PLAIN)
    @RolesAllowed({"Admin"})
    public String hello(@Context SecurityContext sc) {
        return "Hello from Quarkus REST " + sc.getUserPrincipal().getName();
    }

}
