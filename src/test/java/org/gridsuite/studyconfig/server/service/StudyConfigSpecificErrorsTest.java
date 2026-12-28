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
import org.gridsuite.studyconfig.server.error.StudyConfigBusinessErrorCode;
import org.gridsuite.studyconfig.server.error.StudyConfigExceptionHandler;
import org.gridsuite.studyconfig.server.error.StudyConfigServerException;
import org.gridsuite.studyconfig.server.repositories.NetworkVisualizationParamRepository;
import org.gridsuite.studyconfig.server.repositories.SpreadsheetConfigCollectionRepository;
import org.gridsuite.studyconfig.server.repositories.SpreadsheetConfigRepository;
import org.gridsuite.studyconfig.server.repositories.WorkspaceRepository;
import org.gridsuite.studyconfig.server.repositories.WorkspacesConfigRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.gridsuite.studyconfig.server.error.StudyConfigBusinessErrorCode.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class StudyConfigSpecificErrorsTest {

    private final ServerNameProvider serverNameProvider = () -> "study-config-server";
    private final TestStudyConfigExceptionHandler handler = new TestStudyConfigExceptionHandler(serverNameProvider);

    @Test
    void reportsDistinctSpreadsheetResources() {
        SpreadsheetConfigRepository configRepository = mock(SpreadsheetConfigRepository.class);
        SpreadsheetConfigCollectionRepository collectionRepository = mock(SpreadsheetConfigCollectionRepository.class);
        SpreadsheetConfigService service = new SpreadsheetConfigService(configRepository, collectionRepository, new ObjectMapper());

        UUID configId = UUID.randomUUID();
        when(configRepository.findById(configId)).thenReturn(Optional.empty());
        assertBusinessError(() -> service.getSpreadsheetConfig(configId), SPREADSHEET_CONFIG_NOT_FOUND,
                "studyConfig.spreadsheetConfig.notFound", HttpStatus.NOT_FOUND,
                "The spreadsheet configuration with ID " + configId + " was not found.", Map.of("spreadsheetConfigId", configId));

        UUID collectionId = UUID.randomUUID();
        when(collectionRepository.findById(collectionId)).thenReturn(Optional.empty());
        assertBusinessError(() -> service.getSpreadsheetConfigCollection(collectionId), SPREADSHEET_CONFIG_COLLECTION_NOT_FOUND,
                "studyConfig.spreadsheetConfigCollection.notFound", HttpStatus.NOT_FOUND,
                "The spreadsheet configuration collection with ID " + collectionId + " was not found.", Map.of("spreadsheetConfigId", collectionId));

        UUID columnConfigId = UUID.randomUUID();
        UUID columnId = UUID.randomUUID();
        when(configRepository.findById(columnConfigId)).thenReturn(Optional.of(SpreadsheetConfigEntity.builder().columns(new ArrayList<>()).build()));
        assertBusinessError(() -> service.getColumn(columnConfigId, columnId), SPREADSHEET_COLUMN_NOT_FOUND,
                "studyConfig.spreadsheetColumn.notFound", HttpStatus.NOT_FOUND,
                "The spreadsheet column with ID " + columnId + " was not found.", Map.of("columnId", columnId));
    }

    @Test
    void reportsSpreadsheetConfigMissingFromCollectionWithoutValues() {
        SpreadsheetConfigCollectionRepository collectionRepository = mock(SpreadsheetConfigCollectionRepository.class);
        SpreadsheetConfigService service = new SpreadsheetConfigService(mock(SpreadsheetConfigRepository.class), collectionRepository, new ObjectMapper());
        UUID collectionId = UUID.randomUUID();
        UUID configId = UUID.randomUUID();
        when(collectionRepository.findById(collectionId)).thenReturn(Optional.of(
                SpreadsheetConfigCollectionEntity.builder().spreadsheetConfigs(new ArrayList<>()).build()));

        assertBusinessError(() -> service.removeSpreadsheetConfigFromCollection(collectionId, configId), SPREADSHEET_CONFIG_NOT_FOUND_IN_COLLECTION,
                "studyConfig.spreadsheetConfig.notFoundInCollection", HttpStatus.NOT_FOUND,
                "The spreadsheet configuration was not found in the collection.", Map.of());
    }

    @Test
    void reportsReadableMessageForWrongSpreadsheetConfigOrder() {
        SpreadsheetConfigCollectionRepository collectionRepository = mock(SpreadsheetConfigCollectionRepository.class);
        SpreadsheetConfigService service = new SpreadsheetConfigService(mock(SpreadsheetConfigRepository.class), collectionRepository, new ObjectMapper());
        UUID collectionId = UUID.randomUUID();
        UUID existingConfigId = UUID.randomUUID();
        UUID unknownConfigId = UUID.randomUUID();
        SpreadsheetConfigEntity existingConfig = mock(SpreadsheetConfigEntity.class);
        when(existingConfig.getId()).thenReturn(existingConfigId);
        SpreadsheetConfigCollectionEntity collection = mock(SpreadsheetConfigCollectionEntity.class);
        when(collection.getSpreadsheetConfigs()).thenReturn(List.of(existingConfig));
        when(collectionRepository.findById(collectionId)).thenReturn(Optional.of(collection));

        assertBusinessError(() -> service.reorderSpreadsheetConfigs(collectionId, List.of(unknownConfigId)), WRONG_SPREADSHEET_CONFIG_ORDER,
                "studyConfig.wrongSpreadsheetConfigOrder", HttpStatus.INTERNAL_SERVER_ERROR,
                "The new order must contain exactly the same spreadsheet configurations as the collection.", Map.of());
    }

    @Test
    void reportsSpecificWorkspaceAndVisualizationParameterResources() {
        WorkspacesConfigRepository workspacesConfigRepository = mock(WorkspacesConfigRepository.class);
        WorkspacesConfigService workspacesService = new WorkspacesConfigService(
                workspacesConfigRepository, mock(WorkspaceRepository.class), mock(WorkspaceNADConfigService.class), new ObjectMapper());

        UUID missingConfigId = UUID.randomUUID();
        when(workspacesConfigRepository.findById(missingConfigId)).thenReturn(Optional.empty());
        assertBusinessError(() -> workspacesService.getWorkspacesMetadata(missingConfigId), WORKSPACES_CONFIG_NOT_FOUND,
                "studyConfig.workspacesConfig.notFound", HttpStatus.NOT_FOUND,
                "The workspace configuration with ID " + missingConfigId + " was not found.", Map.of("workspacesConfigId", missingConfigId));

        UUID configId = UUID.randomUUID();
        UUID missingWorkspaceId = UUID.randomUUID();
        when(workspacesConfigRepository.findById(configId)).thenReturn(Optional.of(new WorkspacesConfigEntity(configId, new ArrayList<>())));
        assertBusinessError(() -> workspacesService.getWorkspace(configId, missingWorkspaceId), WORKSPACES_NOT_FOUND,
                "studyConfig.workspaces.notFound", HttpStatus.NOT_FOUND,
                "The workspace with ID " + missingWorkspaceId + " was not found.", Map.of("workspacesId", missingWorkspaceId));

        UUID panelConfigId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        UUID panelId = UUID.randomUUID();
        WorkspaceEntity workspace = new WorkspaceEntity();
        workspace.setId(workspaceId);
        workspace.setPanels(new ArrayList<>());
        when(workspacesConfigRepository.findById(panelConfigId)).thenReturn(Optional.of(new WorkspacesConfigEntity(panelConfigId, List.of(workspace))));
        assertBusinessError(() -> workspacesService.saveNadConfig(panelConfigId, workspaceId, panelId, null), PANEL_NOT_FOUND,
                "studyConfig.panel.notFound", HttpStatus.NOT_FOUND,
                "The panel with ID " + panelId + " was not found.", Map.of("panelId", panelId));

        NetworkVisualizationParamRepository parametersRepository = mock(NetworkVisualizationParamRepository.class);
        NetworkVisualizationsParamService parametersService = new NetworkVisualizationsParamService(parametersRepository);
        UUID parametersId = UUID.randomUUID();
        when(parametersRepository.findById(parametersId)).thenReturn(Optional.empty());
        assertBusinessError(() -> parametersService.getParameters(parametersId), NETWORK_VISUALIZATION_PARAM_NOT_FOUND,
                "studyConfig.networkVisualizationParam.notFound", HttpStatus.NOT_FOUND,
                "The network visualization parameter with ID " + parametersId + " was not found.", Map.of("parametersId", parametersId));
    }

    private void assertBusinessError(Executable action, StudyConfigBusinessErrorCode expectedCode, String code, HttpStatus status,
                                     String detail, Map<String, Object> values) {
        Throwable thrown = catchThrowable(action::execute);
        assertThat(thrown).isInstanceOf(StudyConfigServerException.class);
        StudyConfigServerException exception = (StudyConfigServerException) thrown;
        assertThat(exception.getBusinessErrorCode()).isEqualTo(expectedCode);
        assertThat(exception.getBusinessErrorCode().value()).isEqualTo(code);
        assertThat(exception.getBusinessErrorValues()).containsExactlyInAnyOrderEntriesOf(values);
        assertThat(exception.getMessage()).isEqualTo(detail);

        var response = handler.handle(exception, new MockHttpServletRequest("GET", "/test"));
        assertThat(response.getStatusCode()).isEqualTo(status);
        PowsyblWsProblemDetail body = response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.getBusinessErrorCode()).isEqualTo(code);
        assertThat(body.getDetail()).isEqualTo(detail);
        if (values.isEmpty()) {
            assertThat(body.getBusinessErrorValues()).isNullOrEmpty();
        } else {
            assertThat(body.getBusinessErrorValues()).containsExactlyInAnyOrderEntriesOf(values);
        }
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
