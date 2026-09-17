package com.nilesh.cspm_scanner;

import com.nilesh.cspm_scanner.controller.ApiExceptionHandler;
import com.nilesh.cspm_scanner.controller.PreDeploymentPreviewController;
import com.nilesh.cspm_scanner.service.PreDeploymentPreviewService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

class PreDeploymentPreviewControllerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new PreDeploymentPreviewController(new PreDeploymentPreviewService()))
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
    }

    @Test
    void preview_blankManifestReturnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/pre-deployment/preview")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"manifest\":\"  \"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error").value("PRE_DEPLOYMENT_PREVIEW_INVALID"))
        .andExpect(jsonPath("$.message").value("manifest must not be blank"));
    }

    @Test
    void preview_acceptsJsonObjectWithManifest() throws Exception {
        mockMvc.perform(post("/api/pre-deployment/preview")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"manifest\":\"apiVersion: v1\\nkind: Pod\\nmetadata:\\n  name: demo\\nspec:\\n  containers: []\\n\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.plannedSecurityScore").value(100))
                .andExpect(jsonPath("$.totalFindings").value(0));
    }

    @Test
    void preview_invalidYamlReturnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/pre-deployment/preview")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"manifest\":\"kind: [not valid\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error").value("PRE_DEPLOYMENT_PREVIEW_INVALID"))
        .andExpect(jsonPath("$.message").value("manifest is not valid Kubernetes YAML"));
    }
}