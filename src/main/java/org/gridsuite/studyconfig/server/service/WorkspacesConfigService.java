/**
 * Copyright (c) 2025, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package org.gridsuite.studyconfig.server.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.gridsuite.studyconfig.server.dto.workspace.*;
import org.gridsuite.studyconfig.server.entities.workspace.*;
import org.gridsuite.studyconfig.server.repositories.WorkspaceRepository;
import org.gridsuite.studyconfig.server.repositories.WorkspacesConfigRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.io.*;
import java.util.*;
import java.util.stream.IntStream;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class WorkspacesConfigService {

    private final WorkspacesConfigRepository workspacesConfigRepository;
    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceNADConfigService workspaceNADConfigService;
    private final ObjectMapper objectMapper;

    @Value("classpath:default-workspaces-config.json")
    private Resource defaultWorkspacesConfigResource;

    private static final String WORKSPACES_CONFIG_NOT_FOUND = "WorkspacesConfig not found with id: ";
    private static final String WORKSPACE_NOT_FOUND = "Workspace not found with id: ";
    private static final String WORKSPACE_NAME_PREFIX = "Workspace ";

    @Transactional
    public void deleteWorkspacesConfig(UUID id) {
        WorkspacesConfigEntity entity = findWorkspacesConfig(id);
        Stream<NADPanelEntity> nadPanels = entity.getWorkspaces().stream()
            .flatMap(workspace -> workspace.getNadPanels().stream());
        workspacesConfigRepository.delete(entity);
        workspaceNADConfigService.deleteNadConfigs(nadPanels);
    }

    @Transactional
    public UUID duplicateWorkspacesConfig(UUID id) {
        WorkspacesConfigEntity duplicated = findWorkspacesConfig(id).duplicate();
        duplicated.getWorkspaces().forEach(workspaceNADConfigService::duplicateNadConfigs);
        return workspacesConfigRepository.save(duplicated).getId();
    }

    @Transactional(readOnly = true)
    public List<WorkspaceMetadata> getWorkspacesMetadata(UUID configId) {
        WorkspacesConfigEntity entity = findWorkspacesConfig(configId);
        return entity.getWorkspaces().stream()
            .map(WorkspaceEntity::toMetadata)
            .toList();
    }

    @Transactional(readOnly = true)
    public WorkspaceInfos getWorkspace(UUID configId, UUID workspaceId) {
        return findWorkspace(configId, workspaceId).toDto();
    }

    @Transactional
    public void renameWorkspace(UUID configId, UUID workspaceId, String name) {
        WorkspaceEntity workspace = findWorkspace(configId, workspaceId);
        workspace.setName(name);
    }

    @Transactional(readOnly = true)
    public List<PanelInfos> getPanels(UUID configId, UUID workspaceId, Set<UUID> panelIds) {
        WorkspaceEntity workspace = findWorkspace(configId, workspaceId);
        return workspace.getPanels().stream()
            .filter(Objects::nonNull)
            .filter(p -> panelIds == null || panelIds.contains(p.getId()))
            .map(PanelEntity::toDto)
            .toList();
    }

    @Transactional
    public List<UUID> createOrUpdatePanels(UUID configId, UUID workspaceId, List<PanelInfos> panels) {
        WorkspaceEntity workspace = findWorkspace(configId, workspaceId);
        return panels.stream()
            .map(panelDto -> workspace.getPanel(panelDto.getId())
                .map(panel -> updatePanel(panel, panelDto))
                .orElseGet(() -> createPanel(workspace, panelDto)))
            .toList();
    }

    private UUID updatePanel(PanelEntity panel, PanelInfos panelDto) {
        panel.update(panelDto);
        if (panelDto instanceof NADPanelInfos nadPanelDto && nadPanelDto.getNadConfig() != null) {
            replaceNadConfig((NADPanelEntity) panel, nadPanelDto.getNadConfig());
        }
        return panel.getId();
    }

    private UUID createPanel(WorkspaceEntity workspace, PanelInfos panelDto) {
        if (panelDto instanceof NADPanelInfos nadPanelDto) {
            nadPanelDto.setCurrentNadConfigUuid(createNadConfig(nadPanelDto.getNadConfig()));
        }
        PanelEntity panel = PanelEntity.toEntity(panelDto);
        workspace.getPanels().add(panel);
        return panel.getId();
    }

    @Transactional
    public void deletePanels(UUID configId, UUID workspaceId, Set<UUID> panelIds) {
        WorkspaceEntity workspace = findWorkspace(configId, workspaceId);
        boolean deleteAll = panelIds == null || panelIds.isEmpty();

        Stream<NADPanelEntity> nadPanelsToDelete = workspace.getNadPanels().stream()
            .filter(nadPanel -> deleteAll || panelIds.contains(nadPanel.getId()));

        workspaceNADConfigService.deleteNadConfigs(nadPanelsToDelete);

        if (deleteAll) {
            workspace.getPanels().clear();
        } else {
            workspace.getPanels().removeIf(p -> p != null && panelIds.contains(p.getId()));
        }
    }

    @Transactional
    public UUID createWorkspacesConfigFromWorkspaces(List<UUID> workspaceIds) {
        if (workspaceIds == null || workspaceIds.isEmpty()) {
            return createDefaultWorkspacesConfig();
        }
        List<WorkspaceEntity> workspaces = IntStream.range(0, workspaceIds.size())
            .mapToObj(i -> createOrDuplicateWorkspace(workspaceIds.get(i), WORKSPACE_NAME_PREFIX + (i + 1)))
            .toList();
        WorkspacesConfigEntity config = new WorkspacesConfigEntity();
        config.setWorkspaces(workspaces);
        return workspacesConfigRepository.save(config).getId();
    }

    private void replaceNadConfig(NADPanelEntity nadPanel, Map<String, Object> nadConfig) {
        UUID replacedNadConfigUuid = nadPanel.getCurrentNadConfigUuid();
        nadPanel.setCurrentNadConfigUuid(createNadConfig(nadConfig));
        workspaceNADConfigService.deleteNadConfig(replacedNadConfigUuid);
    }

    private UUID createNadConfig(Map<String, Object> nadConfig) {
        Map<String, Object> newNadConfig = new HashMap<>(Objects.requireNonNullElse(nadConfig, Map.of()));
        newNadConfig.remove("id");
        return workspaceNADConfigService.createNadConfig(newNadConfig);
    }

    private WorkspacesConfigEntity findWorkspacesConfig(UUID configId) {
        return workspacesConfigRepository.findById(configId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, WORKSPACES_CONFIG_NOT_FOUND + configId));
    }

    private WorkspaceEntity findWorkspace(UUID configId, UUID workspaceId) {
        WorkspacesConfigEntity config = findWorkspacesConfig(configId);
        return config.getWorkspace(workspaceId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, WORKSPACE_NOT_FOUND + workspaceId));
    }

    private UUID createDefaultWorkspacesConfig() {
        try (InputStream inputStream = defaultWorkspacesConfigResource.getInputStream()) {
            WorkspacesConfigInfos defaultConfig = objectMapper.readValue(inputStream, WorkspacesConfigInfos.class);
            return workspacesConfigRepository.save(new WorkspacesConfigEntity(defaultConfig)).getId();
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to read default workspaces config", e);
        }
    }

    private WorkspaceEntity createEmptyWorkspace(String name) {
        WorkspaceEntity workspace = new WorkspaceEntity();
        workspace.setName(name);
        workspace.setPanels(new ArrayList<>());
        return workspace;
    }

    private WorkspaceEntity createOrDuplicateWorkspace(UUID workspaceId, String name) {
        if (workspaceId == null) {
            return createEmptyWorkspace(name);
        }
        return workspaceRepository.findById(workspaceId)
            .map(source -> duplicateWorkspaceWithName(source, name))
            .orElseGet(() -> createEmptyWorkspace(name));
    }

    private WorkspaceEntity duplicateWorkspaceWithName(WorkspaceEntity source, String name) {
        WorkspaceEntity duplicated = source.duplicate();
        duplicated.setName(name);
        workspaceNADConfigService.duplicateNadConfigs(duplicated);
        return duplicated;
    }
}
