package org.acme;

import io.quarkus.elytron.security.common.BcryptUtil;
import io.quarkus.hibernate.reactive.panache.Panache;
import io.quarkus.security.Authenticated;
import io.smallrye.mutiny.Uni;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.acme.dto.request.UserRequest;
import org.acme.dto.response.UserResponse;
import org.acme.entity.User;

import java.util.List;

@Path("user")
public class UserResource {


    private final UserRepository userRepository;

    @Inject
    public UserResource(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @GET
    @Produces(MediaType.APPLICATION_JSON)
    @Consumes(MediaType.APPLICATION_JSON)
    @Authenticated
    public Uni<List<UserResponse>> getUsers() {

        return userRepository.listAll()
                .map(users -> users.stream()
                        .map(user -> new UserResponse(user.getId(), user.getEmail()))
                        .toList()
                );
    }

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Uni<Response> storeUser(UserRequest request) {

        return userRepository.find("email", request.getEmail()).firstResult()
                .flatMap(existing -> {
                    if (existing != null) {
                        return Uni.createFrom().item(
                                Response.status(Response.Status.CONFLICT)
                                        .entity("Email already exists")
                                        .build()
                        );
                    }

                    User user = new User();
                    user.setEmail(request.getEmail());
                    user.setPassword(BcryptUtil.bcryptHash(request.getPassword()));

                    return Panache.withTransaction(() -> userRepository.persist(user))
                            .map(v -> Response.status(Response.Status.CREATED)
                                    .entity(new UserResponse(user.getId(), user.getEmail()))
                                    .build()
                            );
                })
                .onFailure().invoke(th -> {
                    th.printStackTrace();
                })
                .onFailure().recoverWithItem(th ->
                        Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                                .entity("Internal server error")
                                .build()
                );
    }

    @PUT
    @Path("{id}")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    @Authenticated
    public Uni<Response> editUser(@PathParam("id") String id, UserRequest request) {

        return userRepository.find("id", id).firstResult()
                .flatMap(existing -> {
                    if (existing == null) {
                        return Uni.createFrom().item(
                                Response.status(Response.Status.NOT_FOUND)
                                        .entity("User not found")
                                        .build()
                        );
                    }

                    existing.setEmail(request.getEmail());
                    existing.setPassword(BcryptUtil.bcryptHash(request.getPassword()));

                    return Panache.withTransaction(() -> userRepository.persist(existing))
                            .map(v -> Response.status(Response.Status.OK)
                                    .entity("User updated")
                                    .build()
                            );
                })
                .onFailure().invoke(th -> {
                    th.printStackTrace();
                })
                .onFailure().recoverWithItem(th ->
                        Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                                .entity("Internal server error")
                                .build()
                );

    }

    @DELETE
    @Path("{id}")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    @RolesAllowed({"Admin"})
    public Uni<Response> deleteUser(@PathParam("id") String id) {

        return userRepository.find("id", id).firstResult()
                .flatMap(existing -> {
                    if (existing == null) {
                        return Uni.createFrom().item(
                                Response.status(Response.Status.NOT_FOUND)
                                        .entity("User not found")
                                        .build()
                        );
                    }

                    return Panache.withTransaction(() -> userRepository.delete(existing))
                            .map(v -> Response.status(Response.Status.OK)
                                    .entity("User deleted")
                                    .build()
                            );
                })
                .onFailure().invoke(th -> {
                    th.printStackTrace();
                })
                .onFailure().recoverWithItem(th ->
                        Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                                .entity("Internal server error")
                                .build()
                );
    }

}