package br.com.organomeno;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.core.Response;

/**
 * Endpoint de health-check / smoke test.
 */
@Path("/hello")
public class HelloRest {

    @GET
    public Response hello() {
        return Response.ok("Hello from Quarkus REST").build();
    }
}