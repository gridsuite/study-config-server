/**
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package org.gridsuite.studyconfig.server.error;

import com.powsybl.ws.commons.error.BusinessErrorCode;

/**
 * @author Etienne Lesot <etienne.lesot at rte-france.com>
 */
public enum StudyConfigBusinessErrorCode implements BusinessErrorCode {
    //ELEMENTS NOT FOUND
    NETWORK_VISUALIZATION_PARAM_NOT_FOUND("studyConfig.networkVisualizationParam.notFound", "NetworkVisualizationParam not found with id: %s"),
    PANEL_NOT_FOUND("studyConfig.panel.notFound", "Panel not found with id: %s"),
    SPREADSHEET_CONFIG_COLLECTION_NOT_FOUND("studyConfig.spreadsheetConfigCollection.notFound", "SpreadsheetConfigCollection not found with id: %s"),
    SPREADSHEET_CONFIG_NOT_FOUND("studyConfig.spreadsheetConfig.notFound", "SpreadsheetConfig not found with id: %s"),
    SPREADSHEET_CONFIG_NOT_FOUND_IN_COLLECTION("studyConfig.spreadsheetConfig.notFoundInCollection", "Spreadsheet configuration not found in collection"),
    SPREADSHEET_COLUMN_NOT_FOUND("studyConfig.spreadsheetColumn.notFound", "SpreadsheetColumn not found with id: %s"),
    WORKSPACES_CONFIG_NOT_FOUND("studyConfig.workspacesConfig.notFound", "WorkspacesConfig not found with id: %s"),
    WORKSPACES_NOT_FOUND("studyConfig.workspaces.notFound", "Workspaces not found with id: %s"),

    //OTHERS
    WRONG_SPREADSHEET_CONFIG_ORDER("studyConfig.wrongSpreadsheetConfigOrder", "New order must contain exactly the same configs as the collection"),
    FAIL_TO_READ_CONFIG("studyConfig.failToReadConfig", "fail to read config file of %s with error %s"),
    PANEL_IS_NOT_NAD_PANEL("studyConfig.panelIsNoTNadPanel", "Panel is not a NAD panel: %s"),
    UNKNOWN_DIAGRAM_LAYOUT("studyConfig.unknownDiagramLayout", "Unknown diagram layout DTO type: %s");

    private final String value;

    private final String messageTemplate;

    StudyConfigBusinessErrorCode(String value, String message) {
        this.value = value;
        this.messageTemplate = message;
    }

    @Override
    public String value() {
        return value;
    }

}
