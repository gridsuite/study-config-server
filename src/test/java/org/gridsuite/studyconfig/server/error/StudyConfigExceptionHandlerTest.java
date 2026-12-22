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
    void createsDescriptorsGenericallyAndForCommonStatuses() {
        StudyConfigBusinessErrorCode generic = StudyConfigBusinessErrorCodeFactory.create(
                "studyConfig.generic", HttpStatus.CONFLICT, "GENERIC_ERROR");
        StudyConfigBusinessErrorCode badRequest = StudyConfigBusinessErrorCodeFactory.badRequest(
                "studyConfig.badRequest", "BAD_REQUEST_ERROR");
        StudyConfigBusinessErrorCode internalServerError = StudyConfigBusinessErrorCodeFactory.internalServerError(
                "studyConfig.internalServerError", "INTERNAL_SERVER_ERROR");

        assertThat(generic.status()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(generic.defaultDetail()).isEqualTo("GENERIC_ERROR");
        assertThat(badRequest.status()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(badRequest.defaultDetail()).isEqualTo("BAD_REQUEST_ERROR");
        assertThat(internalServerError.status()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(internalServerError.defaultDetail()).isEqualTo("INTERNAL_SERVER_ERROR");
    }

    @Test
    void usesDescriptorDefaultDetailWhenExceptionMessageIsNotProvided() {
        StudyConfigBusinessErrorCode newError = new StudyConfigBusinessErrorCode(
                "studyConfig.newError", HttpStatus.CONFLICT, "NEW_ERROR");

        assertThat(new StudyConfigServerException(newError).getMessage()).isEqualTo("NEW_ERROR");
    }

    @Test
    void createsNotFoundDescriptorsForStableResourceIdentifiers() {
        StudyConfigBusinessErrorCode error = StudyConfigBusinessErrorCodeFactory.notFound("spreadsheetColumn");

        assertThat(error.value()).isEqualTo("studyConfig.spreadsheetColumn.notFound");
        assertThat(handler.mapStatus(error)).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void createsNotFoundExceptionWithElementId() {
        StudyConfigServerException exception = StudyConfigServerException.notFound(
                "spreadsheetColumn", "column-id", "SpreadsheetColumn not found with id: column-id");

        assertThat(exception.getBusinessErrorCode().value()).isEqualTo("studyConfig.spreadsheetColumn.notFound");
        assertThat(handler.mapStatus(exception.getBusinessErrorCode())).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(exception.getMessage()).isEqualTo("SpreadsheetColumn not found with id: column-id");
        assertThat(exception.getBusinessErrorValues()).containsExactlyEntriesOf(Map.of("elementId", "column-id"));
        assertThatThrownBy(() -> StudyConfigServerException.notFound("spreadsheetColumn", null, "detail"))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void rejectsUnstableNotFoundResourceIdentifiers() {
        assertThatThrownBy(() -> StudyConfigBusinessErrorCodeFactory.notFound("user provided value"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void preservesExistingSharedErrorCodeAndStatus() {
        StudyConfigBusinessErrorCode error = StudyConfigBusinessErrorCodeFactory.failToReadConfig();
        assertThat(error.value()).isEqualTo("studyConfig.failToReadConfig");
        assertThat(handler.mapStatus(error)).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(new StudyConfigServerException(error).getMessage()).isEqualTo("FAIL_TO_READ_CONFIG");
    }
}
