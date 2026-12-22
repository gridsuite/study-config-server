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
 * @author Slimane Amar <slimane.amar at rte-france.com>
 */
@Slf4j
public class StudyConfigServerException extends AbstractBusinessException {

    private final StudyConfigBusinessErrorCode errorCode;
    private final transient Map<String, Object> businessErrorValues;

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
