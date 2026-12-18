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
    ELEMENT_NOT_FOUND("studyConfig.element.notFound", "element %s not found with id: %s"),
    WRONG_SPREADSHEET_CONFIG_ORDER("studyConfig.wrongSpreadsheetConfigOrder", "New order must contain exactly the same configs as the collection"),
    FAIL_TO_READ_CONFIG("studyConfig.failToReadConfig", "fail to read config file of %s with error %s"),
    PANEL_IS_NOT_NAD_PANEL("studyConfig.panelIsNoTNadPanel", "Panel is not a NAD panel: %s"),
    UNKNOWN_DIAGRAM_LAYOUT_DTO("studyConfig.unknownDiagramLayoutDto", "Unknown diagram layout DTO type: %s"),
    UNKNOWN_DIAGRAM_LAYOUT_ENTITY("studyConfig.unknownDiagramLayoutEntity", "Unknown diagram layout entity type: %s");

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
