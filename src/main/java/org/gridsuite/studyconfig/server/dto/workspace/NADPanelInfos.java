/**
 * Copyright (c) 2025, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package org.gridsuite.studyconfig.server.dto.workspace;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "NADPanelDto", description = "NAD panel configuration")
@JsonInclude(JsonInclude.Include.NON_NULL)
public class NADPanelInfos extends PanelInfos {
    @Schema(description = "The panel's own NAD config, the whole NAD it draws", accessMode = Schema.AccessMode.READ_ONLY)
    private UUID currentNadConfigUuid;

    @Schema(description = "The NAD to show, in a new panel or in place of the one it shows", accessMode = Schema.AccessMode.WRITE_ONLY)
    private Map<String, Object> nadConfig;

    @Schema(description = "Navigation history")
    private List<String> navigationHistory;
}
