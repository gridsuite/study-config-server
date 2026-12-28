/**
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package org.gridsuite.studyconfig.server.service;

import org.gridsuite.studyconfig.server.dto.workspace.NADPanelInfos;
import org.gridsuite.studyconfig.server.dto.workspace.WorkspaceInfos;
import org.gridsuite.studyconfig.server.entities.workspace.WorkspaceEntity;
import org.gridsuite.studyconfig.server.repositories.WorkspaceRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
public class WorkspaceService {

    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceNADConfigService workspaceNADConfigService;

    public WorkspaceService(WorkspaceNADConfigService workspaceNADConfigService,
                            WorkspaceRepository workspaceRepository) {
        this.workspaceNADConfigService = workspaceNADConfigService;
        this.workspaceRepository = workspaceRepository;
    }

    /**
     * @return the workspace with the content of its NAD configs, enough to create it again with {@link #createWorkspace}
     */
    @Transactional(readOnly = true)
    public WorkspaceInfos getWorkspace(UUID workspaceId) {
        WorkspaceInfos workspace = getWorkspaceEntity(workspaceId).toDto();
        workspaceNADConfigService.loadNadConfigs(getNadPanels(workspace));
        return workspace;
    }

    /**
     * Creates a workspace from its content. The panels and the NAD configs get new ids, since the given ones may still be used.
     */
    @Transactional
    public UUID createWorkspace(WorkspaceInfos workspace) {
        List<NADPanelInfos> nadPanels = getNadPanels(workspace);
        // Otherwise the NADs would silently be created empty
        if (nadPanels.stream().anyMatch(nadPanel -> nadPanel.getNadConfig() == null)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid workspace: the content of a NAD config is missing");
        }
        workspaceNADConfigService.createNadConfigs(nadPanels);
        // The duplication gives new ids to the panels, and updates the links from the SLD panels to their NAD panel
        return workspaceRepository.save(new WorkspaceEntity(workspace).duplicate()).getId();
    }

    private static List<NADPanelInfos> getNadPanels(WorkspaceInfos workspace) {
        return workspace.panels().stream()
            .filter(NADPanelInfos.class::isInstance)
            .map(NADPanelInfos.class::cast)
            .toList();
    }

    private WorkspaceEntity getWorkspaceEntity(UUID workspaceId) {
        return workspaceRepository.findById(workspaceId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Workspace not found: " + workspaceId));
    }

    @Transactional
    public UUID duplicateWorkspace(UUID sourceWorkspaceId) {
        WorkspaceEntity workspace = getWorkspaceEntity(sourceWorkspaceId).duplicate();
        workspaceNADConfigService.duplicateNadConfigs(workspace);

        return workspaceRepository.save(workspace).getId();
    }

    @Transactional
    public void replaceWorkspace(UUID workspaceId, UUID sourceWorkspaceId) {
        WorkspaceEntity existingWorkspace = getWorkspaceEntity(workspaceId);
        WorkspaceEntity sourceWorkspace = getWorkspaceEntity(sourceWorkspaceId);

        // Delete old NAD configs
        workspaceNADConfigService.deleteNadConfigs(existingWorkspace.getNadPanels().stream());

        // Duplicate source workspace
        WorkspaceEntity duplicated = sourceWorkspace.duplicate();
        workspaceNADConfigService.duplicateNadConfigs(duplicated);

        // Replace panels
        existingWorkspace.setName(duplicated.getName());
        existingWorkspace.getPanels().clear();
        existingWorkspace.getPanels().addAll(duplicated.getPanels());

        workspaceRepository.save(existingWorkspace);
    }

    @Transactional
    public void deleteWorkspace(UUID workspaceId) {
        workspaceNADConfigService.deleteNadConfigs(getWorkspaceEntity(workspaceId).getNadPanels().stream());
        workspaceRepository.deleteById(workspaceId);
    }
}
