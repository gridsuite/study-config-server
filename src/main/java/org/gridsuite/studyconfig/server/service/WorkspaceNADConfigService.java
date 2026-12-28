/**
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package org.gridsuite.studyconfig.server.service;

import lombok.RequiredArgsConstructor;
import org.gridsuite.studyconfig.server.dto.workspace.NADPanelInfos;
import org.gridsuite.studyconfig.server.entities.workspace.NADPanelEntity;
import org.gridsuite.studyconfig.server.entities.workspace.WorkspaceEntity;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class WorkspaceNADConfigService {

    private final SingleLineDiagramService singleLineDiagramService;

    public void duplicateNadConfigs(WorkspaceEntity workspace) {
        workspace.getNadPanels().forEach(nadPanel ->
            nadPanel.setCurrentNadConfigUuid(singleLineDiagramService.duplicateNadConfig(nadPanel.getCurrentNadConfigUuid()))
        );
    }

    public void deleteNadConfigs(Stream<NADPanelEntity> nadPanels) {
        List<UUID> nadConfigUuids = nadPanels
            .map(NADPanelEntity::getCurrentNadConfigUuid)
            .toList();
        if (!nadConfigUuids.isEmpty()) {
            singleLineDiagramService.deleteNadConfigs(nadConfigUuids);
        }
    }

    /**
     * Sets in each NAD panel the content of its NAD config
     */
    public void loadNadConfigs(List<NADPanelInfos> nadPanels) {
        nadPanels.forEach(nadPanel -> nadPanel.setNadConfig(singleLineDiagramService.getNadConfig(nadPanel.getCurrentNadConfigUuid())));
    }

    /**
     * Gives each NAD panel its own new NAD config, created from the content it holds
     */
    public void createNadConfigs(List<NADPanelInfos> nadPanels) {
        nadPanels.forEach(nadPanel -> nadPanel.setCurrentNadConfigUuid(createNadConfig(nadPanel.getNadConfig())));
    }

    public UUID createNadConfig(Map<String, Object> nadConfigData) {
        Map<String, Object> newNadConfig = new HashMap<>(Objects.requireNonNullElse(nadConfigData, Map.of()));
        newNadConfig.remove("id");
        return singleLineDiagramService.createNadConfig(newNadConfig);
    }

    public void deleteNadConfig(UUID nadConfigUuid) {
        singleLineDiagramService.deleteNadConfig(nadConfigUuid);
    }
}
