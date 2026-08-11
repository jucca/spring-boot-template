package com.example.app.user;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

/**
 * Verifies that Springdoc auto-generates an OpenAPI 3 document for our annotated
 * controllers. Visit http://localhost:8080/swagger-ui/index.html at runtime for the
 * interactive UI; the raw JSON below comes from /v3/api-docs.
 *
 * <p>Pattern to follow when adding new endpoints: annotate the controller method with
 * {@link io.swagger.v3.oas.annotations.Operation} + {@link io.swagger.v3.oas.annotations.responses.ApiResponses},
 * annotate request/response records with {@link io.swagger.v3.oas.annotations.media.Schema}.
 * The yaml/json updates automatically; no separate build step.
 */
@SpringBootTest
@AutoConfigureMockMvc
class UserOpenApiTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    ObjectMapper objectMapper;

    @Test
    void openapi_document_contains_user_endpoints() throws Exception {
        String json = mockMvc.perform(get("/v3/api-docs"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode doc = objectMapper.readTree(json);

        // Springdoc emits valid OpenAPI 3.x
        assertThat(doc.get("openapi").asString()).startsWith("3.");

        // Our two user endpoints are documented
        JsonNode paths = doc.get("paths");
        assertThat(paths.has("/api/v1/users")).isTrue();
        assertThat(paths.has("/api/v1/users/{id}")).isTrue();

        // The POST has the request body schema, response 201, and is tagged "User"
        JsonNode post = paths.get("/api/v1/users").get("post");
        assertThat(post.get("tags").get(0).asString()).isEqualTo("User");
        assertThat(post.get("responses").has("201")).isTrue();
        assertThat(post.get("requestBody")
                .get("content")
                .get("application/json")
                .get("schema")
                .get("$ref").asString()).endsWith("RegisterRequest");

        // Schemas registered
        JsonNode schemas = doc.get("components").get("schemas");
        assertThat(schemas.has("RegisterRequest")).isTrue();
        assertThat(schemas.has("UserResponse")).isTrue();
    }
}
