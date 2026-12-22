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
 * Spring advice that converts {@link StudyConfigServerException} into the shared problem-detail HTTP response.
 * It obtains the status from the exception's business error descriptor and delegates response construction to
 * {@link AbstractBusinessExceptionHandler}.
 *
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
    protected HttpStatus mapStatus(StudyConfigBusinessErrorCode businessErrorCode) {
        return businessErrorCode.status();
    }

    @ExceptionHandler(StudyConfigServerException.class)
    protected ResponseEntity<PowsyblWsProblemDetail> handleStudyConfigServerException(
            StudyConfigServerException exception, HttpServletRequest request) {
        return super.handleDomainException(exception, request);
    }
}
