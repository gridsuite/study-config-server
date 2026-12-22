/**
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package org.gridsuite.studyconfig.server.error;

import com.powsybl.ws.commons.error.BusinessErrorCode;
import org.springframework.http.HttpStatus;

import java.util.Objects;

/**
 * @author Etienne Lesot <etienne.lesot at rte-france.com>
 */
public record StudyConfigBusinessErrorCode(String value, HttpStatus status, String defaultDetail) implements BusinessErrorCode {
    public StudyConfigBusinessErrorCode {
        Objects.requireNonNull(value, "value must not be null");
        if (value.isBlank()) {
            throw new IllegalArgumentException("value must not be blank");
        }
        Objects.requireNonNull(status, "status must not be null");
        if (!status.isError()) {
            throw new IllegalArgumentException("status must be an error status");
        }
        Objects.requireNonNull(defaultDetail, "defaultDetail must not be null");
    }
}
