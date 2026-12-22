/**
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package org.gridsuite.studyconfig.server.error;

import org.springframework.http.HttpStatus;

import java.util.Objects;

/**
 * Creates study-config business error descriptors without requiring a central catalogue of all business errors.
 * Resource identifiers passed to {@link #notFound(String)} must be stable identifiers defined by the application,
 * not values originating from user data. Exceptions are created separately by {@link StudyConfigServerException}.
 */
public final class StudyConfigBusinessErrorCodeFactory {

    public static StudyConfigBusinessErrorCode create(String value, HttpStatus status, String defaultDetail) {
        return new StudyConfigBusinessErrorCode(value, status, defaultDetail);
    }

    public static StudyConfigBusinessErrorCode badRequest(String value, String defaultDetail) {
        return create(value, HttpStatus.BAD_REQUEST, defaultDetail);
    }

    public static StudyConfigBusinessErrorCode internalServerError(String value, String defaultDetail) {
        return create(value, HttpStatus.INTERNAL_SERVER_ERROR, defaultDetail);
    }

    public static StudyConfigBusinessErrorCode notFound(String resource) {
        Objects.requireNonNull(resource, "resource must not be null");
        if (!resource.matches("[A-Za-z][A-Za-z0-9]*")) {
            throw new IllegalArgumentException("resource must be a stable code identifier");
        }
        return create("studyConfig." + resource + ".notFound", HttpStatus.NOT_FOUND, resource + " not found");
    }

    public static StudyConfigBusinessErrorCode failToReadConfig() {
        return internalServerError("studyConfig.failToReadConfig", "FAIL_TO_READ_CONFIG");
    }

    private StudyConfigBusinessErrorCodeFactory() {
    }
}
