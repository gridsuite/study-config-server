/**
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package org.gridsuite.studyconfig.server.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.powsybl.ws.commons.error.PowsyblWsProblemDetail;
import com.powsybl.ws.commons.error.ServerNameProvider;
import org.gridsuite.studyconfig.server.entities.SpreadsheetConfigCollectionEntity;
import org.gridsuite.studyconfig.server.entities.SpreadsheetConfigEntity;
import org.gridsuite.studyconfig.server.entities.workspace.WorkspaceEntity;
import org.gridsuite.studyconfig.server.entities.workspace.WorkspacesConfigEntity;
import org.gridsuite.studyconfig.server.error.StudyConfigExceptionHandler;
import org.gridsuite.studyconfig.server.error.StudyConfigServerException;
import org.gridsuite.studyconfig.server.repositories.NetworkVisualizationParamRepository;
import org.gridsuite.studyconfig.server.repositories.SpreadsheetConfigCollectionRepository;
import org.gridsuite.studyconfig.server.repositories.SpreadsheetConfigRepository;
import org.gridsuite.studyconfig.server.repositories.WorkspaceRepository;
import org.gridsuite.studyconfig.server.repositories.WorkspacesConfigRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class StudyConfigSpecificErrorsTest {

    private final ServerNameProvider serverNameProvider = () -> "study-config-server";
    private final TestStudyConfigExceptionHandler handler = new TestStudyConfigExceptionHandler(serverNameProvider);

    @Test
    void reportsDistinctSpreadsheetResourcesAndUsesElementIdForColumns() {
        SpreadsheetConfigRepository configRepository = mock(SpreadsheetConfigRepository.class);
        SpreadsheetConfigCollectionRepository collectionRepository = mock(SpreadsheetConfigCollectionRepository.class);
        SpreadsheetConfigService service = new SpreadsheetConfigService(configRepository, collectionRepository, new ObjectMapper());

        UUID configId = UUID.randomUUID();
        when(configRepository.findById(configId)).thenReturn(Optional.empty());
        assertBusinessError(() -> service.getSpreadsheetConfig(configId), "studyConfig.spreadsheetConfig.notFound", HttpStatus.NOT_FOUND,
                "SpreadsheetConfig not found with id: " + configId, Map.of("elementId", configId), null);

        UUID collectionId = UUID.randomUUID();
        when(collectionRepository.findById(collectionId)).thenReturn(Optional.empty());
        assertBusinessError(() -> service.getSpreadsheetConfigCollection(collectionId), "studyConfig.spreadsheetConfigCollection.notFound", HttpStatus.NOT_FOUND,
                "SpreadsheetConfigCollection not found with id: " + collectionId, Map.of("elementId", collectionId), null);

        UUID columnConfigId = UUID.randomUUID();
        UUID columnId = UUID.randomUUID();
        when(configRepository.findById(columnConfigId)).thenReturn(Optional.of(SpreadsheetConfigEntity.builder().columns(new ArrayList<>()).build()));
        assertBusinessError(() -> service.getColumn(columnConfigId, columnId), "studyConfig.spreadsheetColumn.notFound", HttpStatus.NOT_FOUND,
                "SpreadsheetColumn not found with id: " + columnId, Map.of("elementId", columnId), null);
    }

    @Test
    void reportsSpreadsheetConfigMissingFromCollectionSeparately() {
        SpreadsheetConfigCollectionRepository collectionRepository = mock(SpreadsheetConfigCollectionRepository.class);
        SpreadsheetConfigService service = new SpreadsheetConfigService(mock(SpreadsheetConfigRepository.class), collectionRepository, new ObjectMapper());
        UUID collectionId = UUID.randomUUID();
        UUID configId = UUID.randomUUID();
        when(collectionRepository.findById(collectionId)).thenReturn(Optional.of(
                SpreadsheetConfigCollectionEntity.builder().spreadsheetConfigs(new ArrayList<>()).build()));

        assertBusinessError(() -> service.removeSpreadsheetConfigFromCollection(collectionId, configId),
                "studyConfig.spreadsheetConfigInCollection.notFound", HttpStatus.NOT_FOUND,
                "Spreadsheet configuration " + configId + " not found in collection " + collectionId,
                Map.of("elementId", configId, "collectionId", collectionId), null);
    }

    @Test
    void reportsSpecificWorkspaceAndVisualizationParameterResources() {
        WorkspacesConfigRepository workspacesConfigRepository = mock(WorkspacesConfigRepository.class);
        WorkspacesConfigService workspacesService = new WorkspacesConfigService(
                workspacesConfigRepository, mock(WorkspaceRepository.class), mock(WorkspaceNADConfigService.class), new ObjectMapper());

        UUID missingConfigId = UUID.randomUUID();
        when(workspacesConfigRepository.findById(missingConfigId)).thenReturn(Optional.empty());
        assertBusinessError(() -> workspacesService.getWorkspacesMetadata(missingConfigId), "studyConfig.workspacesConfig.notFound", HttpStatus.NOT_FOUND,
                "WorkspacesConfig not found with id: " + missingConfigId, Map.of("elementId", missingConfigId), null);

        UUID configId = UUID.randomUUID();
        UUID missingWorkspaceId = UUID.randomUUID();
        when(workspacesConfigRepository.findById(configId)).thenReturn(Optional.of(new WorkspacesConfigEntity(configId, new ArrayList<>())));
        assertBusinessError(() -> workspacesService.getWorkspace(configId, missingWorkspaceId), "studyConfig.workspace.notFound", HttpStatus.NOT_FOUND,
                "Workspace not found with id: " + missingWorkspaceId, Map.of("elementId", missingWorkspaceId), null);

        UUID panelConfigId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        UUID panelId = UUID.randomUUID();
        WorkspaceEntity workspace = new WorkspaceEntity();
        workspace.setId(workspaceId);
        workspace.setPanels(new ArrayList<>());
        when(workspacesConfigRepository.findById(panelConfigId)).thenReturn(Optional.of(new WorkspacesConfigEntity(panelConfigId, List.of(workspace))));
        assertBusinessError(() -> workspacesService.saveNadConfig(panelConfigId, workspaceId, panelId, null), "studyConfig.panel.notFound", HttpStatus.NOT_FOUND,
                "Panel not found with id: " + panelId, Map.of("elementId", panelId), null);

        NetworkVisualizationParamRepository parametersRepository = mock(NetworkVisualizationParamRepository.class);
        NetworkVisualizationsParamService parametersService = new NetworkVisualizationsParamService(parametersRepository);
        UUID parametersId = UUID.randomUUID();
        when(parametersRepository.findById(parametersId)).thenReturn(Optional.empty());
        assertBusinessError(() -> parametersService.getParameters(parametersId), "studyConfig.networkVisualizationParam.notFound", HttpStatus.NOT_FOUND,
                "NetworkVisualizationParam not found with id: " + parametersId, Map.of("elementId", parametersId), null);
    }

    @Test
    void preservesCauseAndProvidesNonNullMessageForIoExceptions() throws IOException {
        IOException spreadsheetIOException = new IOException();
        Resource spreadsheetResource = resourceThrowing(spreadsheetIOException);
        SpreadsheetConfigService spreadsheetService = new SpreadsheetConfigService(
                mock(SpreadsheetConfigRepository.class), mock(SpreadsheetConfigCollectionRepository.class), new ObjectMapper());
        ReflectionTestUtils.setField(spreadsheetService, "defaultSpreadsheetConfigCollectionResource", spreadsheetResource);
        assertBusinessError(spreadsheetService::createDefaultSpreadsheetConfigCollection, "studyConfig.failToReadConfig", HttpStatus.INTERNAL_SERVER_ERROR,
                "Failed to read default spreadsheet config collection with message IOException",
                Map.of("message", "IOException", "type", "spreadsheet"), spreadsheetIOException);

        IOException workspacesIOException = new IOException();
        Resource workspacesResource = resourceThrowing(workspacesIOException);
        WorkspacesConfigService workspacesService = new WorkspacesConfigService(
                mock(WorkspacesConfigRepository.class), mock(WorkspaceRepository.class), mock(WorkspaceNADConfigService.class), new ObjectMapper());
        ReflectionTestUtils.setField(workspacesService, "defaultWorkspacesConfigResource", workspacesResource);
        assertBusinessError(() -> workspacesService.createWorkspacesConfigFromWorkspaces(List.of()), "studyConfig.failToReadConfig", HttpStatus.INTERNAL_SERVER_ERROR,
                "Failed to read default workspaces config with message IOException",
                Map.of("message", "IOException", "type", "workspace"), workspacesIOException);
    }

    private Resource resourceThrowing(IOException exception) throws IOException {
        Resource resource = mock(Resource.class);
        when(resource.getInputStream()).thenThrow(exception);
        return resource;
    }

    private void assertBusinessError(Executable action, String code, HttpStatus status, String detail, Map<String, Object> values, Throwable cause) {
        Throwable thrown = catchThrowable(action::execute);
        assertThat(thrown).isInstanceOf(StudyConfigServerException.class);
        StudyConfigServerException exception = (StudyConfigServerException) thrown;
        assertThat(exception.getBusinessErrorCode().value()).isEqualTo(code);
        assertThat(exception.getBusinessErrorValues()).containsExactlyEntriesOf(values);
        assertThat(exception.getMessage()).isEqualTo(detail);
        assertThat(exception.getCause()).isSameAs(cause);

        var response = handler.handle(exception, new MockHttpServletRequest("GET", "/test"));
        assertThat(response.getStatusCode()).isEqualTo(status);
        PowsyblWsProblemDetail body = response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.getBusinessErrorCode()).isEqualTo(code);
        assertThat(body.getDetail()).isEqualTo(detail);
        assertThat(body.getBusinessErrorValues()).containsExactlyEntriesOf(values);
    }

    private static final class TestStudyConfigExceptionHandler extends StudyConfigExceptionHandler {

        private TestStudyConfigExceptionHandler(ServerNameProvider serverNameProvider) {
            super(serverNameProvider);
        }

        private ResponseEntity<PowsyblWsProblemDetail> handle(StudyConfigServerException exception, MockHttpServletRequest request) {
            return super.handleStudyConfigServerException(exception, request);
        }
    }
}
