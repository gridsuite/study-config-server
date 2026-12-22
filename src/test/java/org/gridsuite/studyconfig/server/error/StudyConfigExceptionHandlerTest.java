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

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StudyConfigExceptionHandlerTest {

    private final ServerNameProvider serverNameProvider = () -> "study-config-server";
    private final StudyConfigExceptionHandler handler = new StudyConfigExceptionHandler(serverNameProvider);

    @Test
    void mapsStatusFromNewBusinessErrorDescriptor() {
        StudyConfigBusinessErrorCode newError = new StudyConfigBusinessErrorCode(
                "studyConfig.newError", HttpStatus.CONFLICT, "NEW_ERROR");
        Map<String, Object> errorValues = Map.of("key", "value");
        StudyConfigServerException exception = new StudyConfigServerException(newError, "new error detail", errorValues);

        var response = handler.handleStudyConfigServerException(exception, new MockHttpServletRequest("POST", "/test"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        PowsyblWsProblemDetail problemDetail = response.getBody();
        assertThat(problemDetail).isNotNull();
        assertThat(problemDetail.getBusinessErrorCode()).isEqualTo("studyConfig.newError");
        assertThat(problemDetail.getDetail()).isEqualTo("new error detail");
        assertThat(problemDetail.getBusinessErrorValues()).containsExactlyEntriesOf(errorValues);
    }

    @Test
    void rejectsBlankBusinessErrorCodes() {
        assertThatThrownBy(() -> new StudyConfigBusinessErrorCode("", HttpStatus.BAD_REQUEST, "DETAIL"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new StudyConfigBusinessErrorCode(" \t", HttpStatus.BAD_REQUEST, "DETAIL"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsStatusesThatAreNotErrors() {
        List.of(HttpStatus.OK, HttpStatus.FOUND).forEach(status ->
                assertThatThrownBy(() -> new StudyConfigBusinessErrorCode("studyConfig.invalid", status, "DETAIL"))
                        .isInstanceOf(IllegalArgumentException.class));
    }

    @Test
    void usesDescriptorDefaultDetailWhenExceptionMessageIsNotProvided() {
        StudyConfigBusinessErrorCode newError = new StudyConfigBusinessErrorCode(
                "studyConfig.newError", HttpStatus.CONFLICT, "NEW_ERROR");

        assertThat(new StudyConfigServerException(newError).getMessage()).isEqualTo("NEW_ERROR");
    }

    @Test
    void preservesExistingSharedErrorCodesAndStatuses() {
        assertThat(StudyConfigBusinessErrors.ELEMENT_NOT_FOUND.value()).isEqualTo("studyConfig.element.notFound");
        assertThat(handler.mapStatus(StudyConfigBusinessErrors.ELEMENT_NOT_FOUND)).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(new StudyConfigServerException(StudyConfigBusinessErrors.ELEMENT_NOT_FOUND).getMessage()).isEqualTo("ELEMENT_NOT_FOUND");

        assertThat(StudyConfigBusinessErrors.FAIL_TO_READ_CONFIG.value()).isEqualTo("studyConfig.failToReadConfig");
        assertThat(handler.mapStatus(StudyConfigBusinessErrors.FAIL_TO_READ_CONFIG)).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(new StudyConfigServerException(StudyConfigBusinessErrors.FAIL_TO_READ_CONFIG).getMessage()).isEqualTo("FAIL_TO_READ_CONFIG");
    }
}
