/**
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package org.gridsuite.studyconfig.server.error;

import com.powsybl.ws.commons.error.PowsyblWsProblemDetail;
import com.powsybl.ws.commons.error.ServerNameProvider;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.gridsuite.studyconfig.server.error.StudyConfigBusinessErrorCode.*;

class StudyConfigExceptionHandlerTest {

    private final ServerNameProvider serverNameProvider = () -> "study-config-server";
    private final StudyConfigExceptionHandler handler = new StudyConfigExceptionHandler(serverNameProvider);

    private static final Map<StudyConfigBusinessErrorCode, String> EXPECTED_CODES = new EnumMap<>(Map.ofEntries(
            Map.entry(NETWORK_VISUALIZATION_PARAM_NOT_FOUND, "studyConfig.networkVisualizationParam.notFound"),
            Map.entry(PANEL_NOT_FOUND, "studyConfig.panel.notFound"),
            Map.entry(SPREADSHEET_CONFIG_COLLECTION_NOT_FOUND, "studyConfig.spreadsheetConfigCollection.notFound"),
            Map.entry(SPREADSHEET_CONFIG_NOT_FOUND, "studyConfig.spreadsheetConfig.notFound"),
            Map.entry(SPREADSHEET_CONFIG_NOT_FOUND_IN_COLLECTION, "studyConfig.spreadsheetConfig.notFoundInCollection"),
            Map.entry(SPREADSHEET_COLUMN_NOT_FOUND, "studyConfig.spreadsheetColumn.notFound"),
            Map.entry(WORKSPACES_CONFIG_NOT_FOUND, "studyConfig.workspacesConfig.notFound"),
            Map.entry(WORKSPACES_NOT_FOUND, "studyConfig.workspaces.notFound"),
            Map.entry(WRONG_SPREADSHEET_CONFIG_ORDER, "studyConfig.wrongSpreadsheetConfigOrder"),
            Map.entry(FAIL_TO_READ_CONFIG, "studyConfig.failToReadConfig"),
            Map.entry(PANEL_IS_NOT_NAD_PANEL, "studyConfig.panelIsNoTNadPanel"),
            Map.entry(UNKNOWN_DIAGRAM_LAYOUT, "studyConfig.unknownDiagramLayout")
    ));

    private static final Map<StudyConfigBusinessErrorCode, HttpStatus> EXPECTED_STATUSES = new EnumMap<>(Map.ofEntries(
            Map.entry(NETWORK_VISUALIZATION_PARAM_NOT_FOUND, HttpStatus.NOT_FOUND),
            Map.entry(PANEL_NOT_FOUND, HttpStatus.NOT_FOUND),
            Map.entry(SPREADSHEET_CONFIG_COLLECTION_NOT_FOUND, HttpStatus.NOT_FOUND),
            Map.entry(SPREADSHEET_CONFIG_NOT_FOUND, HttpStatus.NOT_FOUND),
            Map.entry(SPREADSHEET_CONFIG_NOT_FOUND_IN_COLLECTION, HttpStatus.NOT_FOUND),
            Map.entry(SPREADSHEET_COLUMN_NOT_FOUND, HttpStatus.NOT_FOUND),
            Map.entry(WORKSPACES_CONFIG_NOT_FOUND, HttpStatus.NOT_FOUND),
            Map.entry(WORKSPACES_NOT_FOUND, HttpStatus.NOT_FOUND),
            Map.entry(WRONG_SPREADSHEET_CONFIG_ORDER, HttpStatus.INTERNAL_SERVER_ERROR),
            Map.entry(FAIL_TO_READ_CONFIG, HttpStatus.INTERNAL_SERVER_ERROR),
            Map.entry(PANEL_IS_NOT_NAD_PANEL, HttpStatus.BAD_REQUEST),
            Map.entry(UNKNOWN_DIAGRAM_LAYOUT, HttpStatus.INTERNAL_SERVER_ERROR)
    ));

    @Test
    void mapsEveryConstantToItsBusinessCode() {
        assertThat(EXPECTED_CODES).containsOnlyKeys(StudyConfigBusinessErrorCode.values());
        Arrays.stream(StudyConfigBusinessErrorCode.values())
                .forEach(code -> assertThat(code.value()).as(code.name()).isEqualTo(EXPECTED_CODES.get(code)));
    }

    @Test
    void businessCodesAreUnique() {
        assertThat(Arrays.stream(StudyConfigBusinessErrorCode.values()).map(StudyConfigBusinessErrorCode::value))
                .doesNotHaveDuplicates();
    }

    @Test
    void mapsEveryConstantToItsHttpStatus() {
        assertThat(EXPECTED_STATUSES).containsOnlyKeys(StudyConfigBusinessErrorCode.values());
        Arrays.stream(StudyConfigBusinessErrorCode.values())
                .forEach(code -> assertThat(handler.mapStatus(code)).as(code.name()).isEqualTo(EXPECTED_STATUSES.get(code)));
    }

    @Test
    void buildsProblemDetailWithBusinessCodeAndValues() {
        UUID columnId = UUID.randomUUID();
        Map<String, Object> errorValues = Map.of("columnId", columnId);
        StudyConfigServerException exception = new StudyConfigServerException(SPREADSHEET_COLUMN_NOT_FOUND,
                "The spreadsheet column with ID " + columnId + " was not found.", errorValues);

        var response = handler.handleStudyConfigServerException(exception, new MockHttpServletRequest("GET", "/test"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        PowsyblWsProblemDetail problemDetail = response.getBody();
        assertThat(problemDetail).isNotNull();
        assertThat(problemDetail.getBusinessErrorCode()).isEqualTo("studyConfig.spreadsheetColumn.notFound");
        assertThat(problemDetail.getDetail()).isEqualTo("The spreadsheet column with ID " + columnId + " was not found.");
        assertThat(problemDetail.getBusinessErrorValues()).containsExactlyEntriesOf(errorValues);
    }

    @Test
    void buildsProblemDetailWithoutValues() {
        StudyConfigServerException exception = new StudyConfigServerException(SPREADSHEET_CONFIG_NOT_FOUND_IN_COLLECTION,
                "The spreadsheet configuration was not found in the collection.");

        var response = handler.handleStudyConfigServerException(exception, new MockHttpServletRequest("DELETE", "/test"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        PowsyblWsProblemDetail problemDetail = response.getBody();
        assertThat(problemDetail).isNotNull();
        assertThat(problemDetail.getBusinessErrorCode()).isEqualTo("studyConfig.spreadsheetConfig.notFoundInCollection");
        assertThat(problemDetail.getBusinessErrorValues()).isNullOrEmpty();
    }
}
