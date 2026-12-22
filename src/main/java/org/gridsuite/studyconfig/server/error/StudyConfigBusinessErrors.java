/**
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package org.gridsuite.studyconfig.server.error;

import org.springframework.http.HttpStatus;

public final class StudyConfigBusinessErrors {

    public static final StudyConfigBusinessErrorCode ELEMENT_NOT_FOUND = new StudyConfigBusinessErrorCode(
            "studyConfig.element.notFound", HttpStatus.NOT_FOUND, "ELEMENT_NOT_FOUND");

    public static final StudyConfigBusinessErrorCode FAIL_TO_READ_CONFIG = new StudyConfigBusinessErrorCode(
            "studyConfig.failToReadConfig", HttpStatus.INTERNAL_SERVER_ERROR, "FAIL_TO_READ_CONFIG");

    private StudyConfigBusinessErrors() {
    }
}
