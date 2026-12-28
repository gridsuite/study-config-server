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
    NETWORK_VISUALIZATION_PARAM_NOT_FOUND("studyConfig.networkVisualizationParam.notFound", "The network visualization parameter with ID %s was not found."),
    PANEL_NOT_FOUND("studyConfig.panel.notFound", "The panel with ID %s was not found."),
    SPREADSHEET_CONFIG_COLLECTION_NOT_FOUND("studyConfig.spreadsheetConfigCollection.notFound", "The spreadsheet configuration collection with ID %s was not found."),
    SPREADSHEET_CONFIG_NOT_FOUND("studyConfig.spreadsheetConfig.notFound", "The spreadsheet configuration with ID %s was not found."),
    SPREADSHEET_CONFIG_NOT_FOUND_IN_COLLECTION("studyConfig.spreadsheetConfig.notFoundInCollection", "The spreadsheet configuration was not found in the collection."),
    SPREADSHEET_COLUMN_NOT_FOUND("studyConfig.spreadsheetColumn.notFound", "The spreadsheet column with ID %s was not found."),
    WORKSPACES_CONFIG_NOT_FOUND("studyConfig.workspacesConfig.notFound", "The workspace configuration with ID %s was not found."),
    WORKSPACES_NOT_FOUND("studyConfig.workspaces.notFound", "The workspace with ID %s was not found."),

    //OTHERS
    WRONG_SPREADSHEET_CONFIG_ORDER("studyConfig.wrongSpreadsheetConfigOrder", "The new order must contain exactly the same spreadsheet configurations as the collection."),
    FAIL_TO_READ_CONFIG("studyConfig.failToReadConfig", "Failed to read the default %s configuration: %s"),
    PANEL_IS_NOT_NAD_PANEL("studyConfig.panelIsNoTNadPanel", "Panel with ID %s is not a NAD panel."),
    UNKNOWN_DIAGRAM_LAYOUT("studyConfig.unknownDiagramLayout", "The diagram layout type %s is not supported.");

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
