/**
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package org.gridsuite.studyconfig.server.error;

import org.springframework.http.HttpStatus;

import java.util.Map;
import java.util.Objects;

public final class StudyConfigBusinessErrors {

    public static final StudyConfigBusinessErrorCode FAIL_TO_READ_CONFIG = new StudyConfigBusinessErrorCode(
            "studyConfig.failToReadConfig", HttpStatus.INTERNAL_SERVER_ERROR, "FAIL_TO_READ_CONFIG");

    public static StudyConfigBusinessErrorCode notFound(String resource) {
        Objects.requireNonNull(resource, "resource must not be null");
        if (!resource.matches("[A-Za-z][A-Za-z0-9]*")) {
            throw new IllegalArgumentException("resource must be a stable code identifier");
        }
        return new StudyConfigBusinessErrorCode("studyConfig." + resource + ".notFound", HttpStatus.NOT_FOUND, resource + " not found");
    }

    public static StudyConfigServerException notFound(String resource, Object elementId, String detail) {
        Objects.requireNonNull(elementId, "elementId must not be null");
        return new StudyConfigServerException(notFound(resource), detail, Map.of("elementId", elementId));
    }

    private StudyConfigBusinessErrors() {
    }
}
