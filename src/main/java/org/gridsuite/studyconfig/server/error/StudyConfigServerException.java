/*
  Copyright (c) 2026, RTE (http://www.rte-france.com)
  This Source Code Form is subject to the terms of the Mozilla Public
  License, v. 2.0. If a copy of the MPL was not distributed with this
  file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package org.gridsuite.studyconfig.server.error;

import com.powsybl.ws.commons.error.AbstractBusinessException;
import jakarta.validation.constraints.NotNull;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;
import java.util.Objects;

/**
 * Domain exception carrying a business error descriptor, the detail message, and optional translation values.
 * Services and other application components throw it when a business operation fails; the exception handler turns it
 * into the shared HTTP problem response. Its {@link #notFound(String, Object, String)} factory creates standard 404
 * exceptions with the required {@code elementId}. An originating cause can be retained when wrapping another failure.
 *
 * @author Slimane Amar <slimane.amar at rte-france.com>
 */
@Slf4j
public class StudyConfigServerException extends AbstractBusinessException {

    private final StudyConfigBusinessErrorCode errorCode;
    private final transient Map<String, Object> businessErrorValues;

    /**
     * Creates a not-found exception for a stable application resource identifier and includes its translation value.
     * The {@code elementId} is required so a missing resource can be identified in the translated client message.
     *
     * @param resource stable resource identifier defined by the application
     * @param elementId identifier of the missing resource
     * @param detail exception detail to return to the client
     * @return the not-found business exception
     */
    public static StudyConfigServerException notFound(String resource, Object elementId, String detail) {
        Objects.requireNonNull(elementId, "elementId must not be null");
        return new StudyConfigServerException(StudyConfigBusinessErrorCodeFactory.notFound(resource), detail,
                Map.of("elementId", elementId));
    }

    public StudyConfigServerException(StudyConfigBusinessErrorCode errorCode) {
        super(Objects.requireNonNull(errorCode, "errorCode must not be null").defaultDetail());
        this.errorCode = errorCode;
        this.businessErrorValues = Map.of();
    }

    public StudyConfigServerException(StudyConfigBusinessErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
        this.businessErrorValues = Map.of();
    }

    public StudyConfigServerException(StudyConfigBusinessErrorCode errorCode, String message, Map<String, Object> businessErrorValues) {
        super(Objects.requireNonNull(message, "message must not be null"));
        this.errorCode = Objects.requireNonNull(errorCode, "errorCode must not be null");
        this.businessErrorValues = businessErrorValues != null ? Map.copyOf(businessErrorValues) : Map.of();
    }

    public StudyConfigServerException(StudyConfigBusinessErrorCode errorCode, String message, Map<String, Object> businessErrorValues, Throwable cause) {
        super(Objects.requireNonNull(message, "message must not be null"), Objects.requireNonNull(cause, "cause must not be null"));
        this.errorCode = Objects.requireNonNull(errorCode, "errorCode must not be null");
        this.businessErrorValues = businessErrorValues != null ? Map.copyOf(businessErrorValues) : Map.of();
    }

    @Override
    public @NonNull StudyConfigBusinessErrorCode getBusinessErrorCode() {
        return errorCode;
    }

    @NotNull
    @Override
    public Map<String, Object> getBusinessErrorValues() {
        return businessErrorValues;
    }
}
