package com.workbench.rbac;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RbacIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void publicHealthIsAccessibleWithoutToken() throws Exception {
        mockMvc.perform(get("/api/public/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void protectedEndpointReturns401WithoutToken() throws Exception {
        mockMvc.perform(get("/api/documents"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void viewerSeesOnlyPublishedDocumentsAndCannotWriteOrAccessAdmin() throws Exception {
        String viewerToken = login("viewer", "Viewer123!");

        mockMvc.perform(get("/api/documents")
                        .header(HttpHeaders.AUTHORIZATION, bearer(viewerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].published", not(hasItem(false))));

        mockMvc.perform(post("/api/documents")
                        .header(HttpHeaders.AUTHORIZATION, bearer(viewerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Blocked","content":"Viewer cannot write","published":true}
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/admin/users")
                        .header(HttpHeaders.AUTHORIZATION, bearer(viewerToken)))
                .andExpect(status().isForbidden());
    }

    @Test
    void editorCanCreateAndEditOwnDocumentButCannotEditOthersOrDelete() throws Exception {
        String editorToken = login("editor", "Editor123!");
        String adminToken = login("admin", "Admin123!");

        // Create document as editor
        MvcResult createResult = mockMvc.perform(post("/api/documents")
                        .header(HttpHeaders.AUTHORIZATION, bearer(editorToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Editor Draft","content":"Initial draft","published":false}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ownerUsername").value("editor"))
                .andReturn();

        long editorDocId = objectMapper.readTree(createResult.getResponse().getContentAsString()).get("id").asLong();

        // Editor can update their own document
        mockMvc.perform(put("/api/documents/{id}", editorDocId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(editorToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Editor Draft Updated","content":"Updated","published":true}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Editor Draft Updated"));

        // Editor CANNOT delete even their own document (missing DOCUMENT_DELETE)
        mockMvc.perform(delete("/api/documents/{id}", editorDocId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(editorToken)))
                .andExpect(status().isForbidden());

        // Create document as admin
        MvcResult adminDocResult = mockMvc.perform(post("/api/documents")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Admin Doc","content":"Owned by admin","published":true}
                                """))
                .andExpect(status().isCreated())
                .andReturn();

        long adminDocId = objectMapper.readTree(adminDocResult.getResponse().getContentAsString()).get("id").asLong();

        // Editor CANNOT edit admin's document (ownership check fails)
        mockMvc.perform(put("/api/documents/{id}", adminDocId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(editorToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Hijack","content":"Nope","published":true}
                                """))
                .andExpect(status().isForbidden());

        // Admin CAN delete both documents
        mockMvc.perform(delete("/api/documents/{id}", editorDocId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete("/api/documents/{id}", adminDocId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
                .andExpect(status().isNoContent());
    }

    @Test
    void selfRegistrationIgnoresInjectedRolesAndAdminCanPromoteUser() throws Exception {
        // Attempt privilege escalation by sending roles=["ADMIN"]
        MvcResult registerResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "newlearner",
                                  "email": "newlearner@example.com",
                                  "password": "Password123!",
                                  "roles": ["ADMIN"]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.roles", contains("VIEWER")))
                .andReturn();

        JsonNode registerJson = objectMapper.readTree(registerResult.getResponse().getContentAsString());
        long userId = registerJson.get("user").get("id").asLong();
        String userToken = registerJson.get("accessToken").asText();

        // Newly registered user still cannot write documents
        mockMvc.perform(post("/api/documents")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Nope","content":"Still viewer","published":true}
                                """))
                .andExpect(status().isForbidden());

        // Admin promotes newlearner to EDITOR
        String adminToken = login("admin", "Admin123!");
        mockMvc.perform(put("/api/admin/users/{id}/roles", userId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"roles": ["EDITOR"]}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roles", contains("EDITOR")))
                .andExpect(jsonPath("$.permissions", hasItem("DOCUMENT_WRITE")));

        // Existing JWT works immediately with the newly assigned DB role!
        mockMvc.perform(post("/api/documents")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Promoted!","content":"Now an editor","published":true}
                                """))
                .andExpect(status().isCreated());
    }

    private String login(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"%s","password":"%s"}
                                """.formatted(username, password)))
                .andExpect(status().isOk())
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString())
                .get("accessToken")
                .asText();
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
