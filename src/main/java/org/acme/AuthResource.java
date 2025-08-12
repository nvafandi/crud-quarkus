package org.acme;

import io.quarkus.elytron.security.common.BcryptUtil;
import io.smallrye.jwt.build.Jwt;
import io.smallrye.mutiny.Uni;
import jakarta.inject.Inject;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.core.Response;
import org.acme.dto.request.AuthRequest;
import org.acme.dto.response.AuthResponse;

import java.util.Set;

@Path("auth")
public class AuthResource {

    private final UserRepository userRepository;

    @Inject
    public AuthResource(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @POST
    public Uni<Response> authenticate(AuthRequest authRequest) {
        return userRepository.find("email", authRequest.getEmail()).firstResult()
                .onItem()
                .ifNotNull()
                .transform(user -> {
                    if (!BcryptUtil.matches(authRequest.getPassword(), user.getPassword())) {
                        return Response.status(Response.Status.UNAUTHORIZED).build();
                    }

                    String token = Jwt.upn(user.getId())
                            .groups(Set.of("Admin"))
                            .sign();

                    AuthResponse authResponse = new AuthResponse();
                    authResponse.setAccess_token(token);

                    return Response.status(Response.Status.OK).entity(authResponse).build();
                });
    }

}
