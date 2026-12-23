/**
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package org.gridsuite.studyconfig.server.error;

import com.powsybl.ws.commons.error.AbstractBusinessExceptionHandler;
import com.powsybl.ws.commons.error.PowsyblWsProblemDetail;
import com.powsybl.ws.commons.error.ServerNameProvider;
import jakarta.servlet.http.HttpServletRequest;
import lombok.NonNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

/**
 * @author Slimane Amar <slimane.amar at rte-france.com>
 */
@ControllerAdvice
public class StudyConfigExceptionHandler extends AbstractBusinessExceptionHandler<StudyConfigServerException, StudyConfigBusinessErrorCode> {

    protected StudyConfigExceptionHandler(ServerNameProvider serverNameProvider) {
        super(serverNameProvider);
    }

    @Override
    protected @NonNull StudyConfigBusinessErrorCode getBusinessCode(StudyConfigServerException e) {
        return e.getBusinessErrorCode();
    }

    @Override
    protected HttpStatus mapStatus(StudyConfigBusinessErrorCode modificationBusinessErrorCode) {
        return switch (modificationBusinessErrorCode) {
            case NETWORK_VISUALIZATION_PARAM_NOT_FOUND,
                 PANEL_NOT_FOUND,
                 SPREADSHEET_CONFIG_COLLECTION_NOT_FOUND,
                 SPREADSHEET_CONFIG_NOT_FOUND,
                 SPREADSHEET_CONFIG_NOT_FOUND_IN_COLLECTION,
                 SPREADSHEET_COLUMN_NOT_FOUND,
                 WORKSPACES_CONFIG_NOT_FOUND,
                 WORKSPACES_NOT_FOUND -> HttpStatus.NOT_FOUND;
            case PANEL_IS_NOT_NAD_PANEL -> HttpStatus.BAD_REQUEST;
            case FAIL_TO_READ_CONFIG, UNKNOWN_DIAGRAM_LAYOUT, WRONG_SPREADSHEET_CONFIG_ORDER -> HttpStatus.INTERNAL_SERVER_ERROR;
        };
    }

    @ExceptionHandler(StudyConfigServerException.class)
    protected ResponseEntity<PowsyblWsProblemDetail> handleStudyConfigServerException(
            StudyConfigServerException exception, HttpServletRequest request) {
        return super.handleDomainException(exception, request);
    }
}
