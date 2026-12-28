/**
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package org.gridsuite.studyconfig.server;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.powsybl.ws.commons.security.AllowAllAuthTestConfiguration;
import org.gridsuite.studyconfig.server.dto.workspace.NADPanelInfos;
import org.gridsuite.studyconfig.server.dto.workspace.SLDPanelInfos;
import org.gridsuite.studyconfig.server.dto.workspace.WorkspaceInfos;
import org.gridsuite.studyconfig.server.service.SingleLineDiagramService;
import org.gridsuite.studyconfig.server.service.WorkspaceService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Import(AllowAllAuthTestConfiguration.class)
@AutoConfigureMockMvc
class WorkspaceControllerTest extends AbstractWorkspaceTestBase {

    private static final String DUPLICATE_FROM_PARAM = "duplicateFrom";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private WorkspaceService workspaceService;

    @MockitoBean
    private SingleLineDiagramService singleLineDiagramService;

    private String getWorkspacesBasePath() {
        return "/" + StudyConfigApi.API_VERSION + "/workspaces";
    }

    @Test
    void testGetWorkspace() throws Exception {
        MvcResult result = mockMvc.perform(get(getWorkspacesBasePath() + "/{workspaceId}", workspaceWithPanelsId))
            .andExpect(status().isOk())
            .andReturn();

        WorkspaceInfos workspace = objectMapper.readValue(result.getResponse().getContentAsString(), WorkspaceInfos.class);
        assertThat(workspace.name()).isEqualTo(WORKSPACE_WITH_PANELS);
        assertThat(workspace.panels()).hasSize(2);
    }

    @Test
    void testGetWorkspaceNotFound() throws Exception {
        UUID nonExistentId = UUID.randomUUID();

        mockMvc.perform(get(getWorkspacesBasePath() + "/{workspaceId}", nonExistentId))
            .andExpect(status().isNotFound());
    }

    @Test
    void testExportThenImportWorkspaceWithNadConfig() throws Exception {
        NADPanelInfos sourceNad = (NADPanelInfos) workspaceService.getWorkspace(workspaceWithNadId).panels().get(0);
        UUID sourceNadConfigId = sourceNad.getCurrentNadConfigUuid();
        String filterId = UUID.randomUUID().toString();
        when(singleLineDiagramService.getNadConfig(sourceNadConfigId))
            .thenReturn(Map.of("id", sourceNadConfigId.toString(), "voltageLevelIds", List.of("vl1"), "filterUuid", filterId));

        String exported = mockMvc.perform(get(getWorkspacesBasePath() + "/{workspaceId}", workspaceWithNadId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.panels[0].nadConfig.voltageLevelIds[0]").value("vl1"))
            .andExpect(jsonPath("$.panels[0].nadConfig.filterUuid").value(filterId))
            .andExpect(jsonPath("$.panels[1].nadConfig").doesNotExist())
            .andReturn().getResponse().getContentAsString();

        UUID newNadConfigId = UUID.randomUUID();
        when(singleLineDiagramService.createNadConfig(any())).thenReturn(newNadConfigId);

        // The source workspace still exists: nothing of it can be reused nor modified
        String result = mockMvc.perform(post(getWorkspacesBasePath()).contentType(MediaType.APPLICATION_JSON).content(exported))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();

        verify(singleLineDiagramService).createNadConfig(Map.of("voltageLevelIds", List.of("vl1"), "filterUuid", filterId));

        UUID newWorkspaceId = objectMapper.readValue(result, UUID.class);
        assertThat(newWorkspaceId).isNotEqualTo(workspaceWithNadId);
        WorkspaceInfos newWorkspace = workspaceService.getWorkspace(newWorkspaceId);
        assertThat(newWorkspace.name()).isEqualTo(WORKSPACE_WITH_NAD);
        NADPanelInfos newNad = (NADPanelInfos) newWorkspace.panels().get(0);
        SLDPanelInfos newSld = (SLDPanelInfos) newWorkspace.panels().get(1);
        assertThat(newNad.getId()).isNotEqualTo(sourceNad.getId());
        assertThat(newNad.getCurrentNadConfigUuid()).isEqualTo(newNadConfigId);
        assertThat(newNad.getPosition()).isEqualTo(sourceNad.getPosition());
        assertThat(newNad.getSize()).isEqualTo(sourceNad.getSize());
        assertThat(newSld.getParentNadPanelId()).isEqualTo(newNad.getId());

        NADPanelInfos unchangedNad = (NADPanelInfos) workspaceService.getWorkspace(workspaceWithNadId).panels().get(0);
        assertThat(unchangedNad.getId()).isEqualTo(sourceNad.getId());
        assertThat(unchangedNad.getCurrentNadConfigUuid()).isEqualTo(sourceNadConfigId);
    }

    @Test
    void testExportThenImportWorkspaceWithoutNad() throws Exception {
        String exported = mockMvc.perform(get(getWorkspacesBasePath() + "/{workspaceId}", workspaceWithPanelsId))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        String result = mockMvc.perform(post(getWorkspacesBasePath()).contentType(MediaType.APPLICATION_JSON).content(exported))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();

        assertThat(workspaceService.getWorkspace(objectMapper.readValue(result, UUID.class)).panels()).hasSize(2);
        verifyNoInteractions(singleLineDiagramService);
    }

    @Test
    void testImportWorkspaceWithoutNadConfigContent() throws Exception {
        String workspace = objectMapper.writeValueAsString(new WorkspaceInfos(null, "ws", List.of(createNadPanel("NAD", UUID.randomUUID()))));

        mockMvc.perform(post(getWorkspacesBasePath()).contentType(MediaType.APPLICATION_JSON).content(workspace))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(singleLineDiagramService);
    }

    @Test
    void testDuplicateWorkspace() throws Exception {
        MvcResult result = mockMvc.perform(
                post(getWorkspacesBasePath() + "/{workspaceId}/duplicate", workspaceWithPanelsId)
            )
            .andExpect(status().isCreated())
            .andReturn();

        UUID newWorkspaceId = objectMapper.readValue(result.getResponse().getContentAsString(), UUID.class);
        assertThat(newWorkspaceId).isNotNull().isNotEqualTo(workspaceWithPanelsId);

        WorkspaceInfos newWorkspace = workspaceService.getWorkspace(newWorkspaceId);
        assertThat(newWorkspace.name()).isEqualTo(WORKSPACE_WITH_PANELS);
        assertThat(newWorkspace.panels()).hasSize(2);
    }

    @Test
    void testDuplicateWorkspaceWithNadConfig() throws Exception {
        WorkspaceInfos sourceWorkspace = workspaceService.getWorkspace(workspaceWithNadId);
        UUID originalNadConfigId = ((org.gridsuite.studyconfig.server.dto.workspace.NADPanelInfos)
            sourceWorkspace.panels().get(0)).getCurrentNadConfigUuid();

        UUID duplicatedNadConfigId = UUID.randomUUID();
        when(singleLineDiagramService.duplicateNadConfig(originalNadConfigId)).thenReturn(duplicatedNadConfigId);

        MvcResult result = mockMvc.perform(
                post(getWorkspacesBasePath() + "/{workspaceId}/duplicate", workspaceWithNadId)
            )
            .andExpect(status().isCreated())
            .andReturn();

        UUID newWorkspaceId = objectMapper.readValue(result.getResponse().getContentAsString(), UUID.class);
        verify(singleLineDiagramService, times(1)).duplicateNadConfig(originalNadConfigId);

        WorkspaceInfos newWorkspace = workspaceService.getWorkspace(newWorkspaceId);
        assertThat(newWorkspace.panels()).hasSize(2);
        assertThat(((org.gridsuite.studyconfig.server.dto.workspace.NADPanelInfos) newWorkspace.panels().get(0))
            .getCurrentNadConfigUuid()).isEqualTo(duplicatedNadConfigId);
    }

    @Test
    void testDuplicateWorkspaceNotFound() throws Exception {
        UUID nonExistentId = UUID.randomUUID();

        mockMvc.perform(
                post(getWorkspacesBasePath() + "/{workspaceId}/duplicate", nonExistentId)
            )
            .andExpect(status().isNotFound());
    }

    @Test
    void testReplaceWorkspace() throws Exception {
        mockMvc.perform(
                put(getWorkspacesBasePath() + "/{workspaceId}/replace", emptyWorkspaceId)
                    .param(DUPLICATE_FROM_PARAM, workspaceWithPanelsId.toString())
            )
            .andExpect(status().isNoContent());

        WorkspaceInfos replacedWorkspace = workspaceService.getWorkspace(emptyWorkspaceId);
        assertThat(replacedWorkspace.name()).isEqualTo(WORKSPACE_WITH_PANELS);
        assertThat(replacedWorkspace.panels()).hasSize(2);
    }

    @Test
    void testReplaceWorkspaceWithNadConfig() throws Exception {
        UUID newNadConfigId = UUID.randomUUID();

        when(singleLineDiagramService.duplicateNadConfig(any())).thenReturn(newNadConfigId);

        mockMvc.perform(
                put(getWorkspacesBasePath() + "/{workspaceId}/replace", emptyWorkspaceId)
                    .param(DUPLICATE_FROM_PARAM, workspaceWithNadId.toString())
            )
            .andExpect(status().isNoContent());

        verify(singleLineDiagramService, never()).deleteNadConfigs(any()); // Empty workspace has no NAD to delete
        verify(singleLineDiagramService, atLeastOnce()).duplicateNadConfig(any());

        WorkspaceInfos replacedWorkspace = workspaceService.getWorkspace(emptyWorkspaceId);
        assertThat(replacedWorkspace.panels()).hasSize(2);
    }

    @Test
    void testReplaceWorkspaceNotFound() throws Exception {
        UUID nonExistentId = UUID.randomUUID();

        mockMvc.perform(
                put(getWorkspacesBasePath() + "/{workspaceId}/replace", nonExistentId)
                    .param(DUPLICATE_FROM_PARAM, workspaceWithPanelsId.toString())
            )
            .andExpect(status().isNotFound());
    }

    @Test
    void testReplaceWorkspaceSourceNotFound() throws Exception {
        UUID nonExistentId = UUID.randomUUID();

        mockMvc.perform(
                put(getWorkspacesBasePath() + "/{workspaceId}/replace", emptyWorkspaceId)
                    .param(DUPLICATE_FROM_PARAM, nonExistentId.toString())
            )
            .andExpect(status().isNotFound());
    }

    @Test
    void testDeleteWorkspace() throws Exception {
        mockMvc.perform(delete(getWorkspacesBasePath() + "/{workspaceId}", workspaceWithPanelsId))
            .andExpect(status().isNoContent());

        assertTrue(workspaceRepository.findById(workspaceWithPanelsId).isEmpty());
    }

    @Test
    void testDeleteWorkspaceWithNadConfig() throws Exception {
        mockMvc.perform(delete(getWorkspacesBasePath() + "/{workspaceId}", workspaceWithNadId))
            .andExpect(status().isNoContent());

        verify(singleLineDiagramService, atLeastOnce()).deleteNadConfigs(any());
        assertTrue(workspaceRepository.findById(workspaceWithNadId).isEmpty());
    }

    @Test
    void testDeleteWorkspaceNotFound() throws Exception {
        UUID nonExistentId = UUID.randomUUID();

        mockMvc.perform(delete(getWorkspacesBasePath() + "/{workspaceId}", nonExistentId))
            .andExpect(status().isNotFound());
    }

}
