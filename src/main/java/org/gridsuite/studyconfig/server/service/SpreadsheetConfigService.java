/**
 * Copyright (c) 2024, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package org.gridsuite.studyconfig.server.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.tuple.Pair;
import org.gridsuite.studyconfig.server.constants.SortDirection;
import org.gridsuite.studyconfig.server.dto.*;
import org.gridsuite.studyconfig.server.entities.*;
import org.gridsuite.studyconfig.server.error.StudyConfigBusinessErrorCode;
import org.gridsuite.studyconfig.server.error.StudyConfigServerException;
import org.gridsuite.studyconfig.server.mapper.SpreadsheetConfigMapper;
import org.gridsuite.studyconfig.server.repositories.SpreadsheetConfigCollectionRepository;
import org.gridsuite.studyconfig.server.repositories.SpreadsheetConfigRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.util.*;
import java.util.stream.Collectors;

import static org.gridsuite.studyconfig.server.error.StudyConfigBusinessErrors.FAIL_TO_READ_CONFIG;
import static org.gridsuite.studyconfig.server.error.StudyConfigBusinessErrors.notFound;

/**
 * @author Achour BERRAHMA <achour.berrahma at rte-france.com>
 */
@Service
@RequiredArgsConstructor
public class SpreadsheetConfigService {

    private static final StudyConfigBusinessErrorCode WRONG_SPREADSHEET_CONFIG_ORDER = new StudyConfigBusinessErrorCode(
            "studyConfig.wrongSpreadsheetConfigOrder", HttpStatus.INTERNAL_SERVER_ERROR, "WRONG_SPREADSHEET_CONFIG_ORDER");
    private static final StudyConfigBusinessErrorCode SPREADSHEET_CONFIG_IN_COLLECTION_NOT_FOUND = notFound("spreadsheetConfigInCollection");

    private final SpreadsheetConfigRepository spreadsheetConfigRepository;
    private final SpreadsheetConfigCollectionRepository spreadsheetConfigCollectionRepository;
    private final ObjectMapper objectMapper;

    @Value("classpath:default-spreadsheet-config-collection.json")
    private Resource defaultSpreadsheetConfigCollectionResource;

    @Transactional
    public UUID createSpreadsheetConfig(SpreadsheetConfigInfos dto) {
        SpreadsheetConfigEntity entity = SpreadsheetConfigMapper.toEntity(dto);
        return spreadsheetConfigRepository.save(entity).getId();
    }

    @Transactional
    public UUID duplicateSpreadsheetConfig(UUID id) {
        SpreadsheetConfigEntity duplicate = duplicateSpreadsheetConfigEntity(id);
        return spreadsheetConfigRepository.save(duplicate).getId();
    }

    private SpreadsheetConfigEntity duplicateSpreadsheetConfigEntity(UUID id) {
        SpreadsheetConfigEntity entity = findEntityById(id);
        SpreadsheetConfigEntity duplicate = SpreadsheetConfigEntity.builder()
                .name(entity.getName())
                .sheetType(entity.getSheetType())
                .build();
        if (entity.getNodeAliases() != null) {
            duplicate.setNodeAliases(new ArrayList<>(entity.getNodeAliases()));
        }
        if (entity.getSortColumnId() != null && entity.getSortDirection() != null) {
            duplicate.setSortColumnId(entity.getSortColumnId());
            duplicate.setSortDirection(entity.getSortDirection());
        }
        duplicate.setColumns(entity.getColumns().stream()
                .map(SpreadsheetColumnEntity::copy)
                .toList());

        // Copy global filters if needed
        if (entity.getGlobalFilters() != null) {
            duplicate.setGlobalFilters(entity.getGlobalFilters().stream()
                    .map(GlobalFilterEntity::copy)
                    .toList());
        }
        return duplicate;
    }

    @Transactional(readOnly = true)
    public SpreadsheetConfigInfos getSpreadsheetConfig(UUID id) {
        return SpreadsheetConfigMapper.toDto(findEntityById(id));
    }

    @Transactional(readOnly = true)
    public List<SpreadsheetConfigInfos> getAllSpreadsheetConfigs() {
        return spreadsheetConfigRepository.findAll()
                .stream()
                .map(SpreadsheetConfigMapper::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<MetadataInfos> getSpreadsheetConfigsMetadata(List<UUID> ids) {
        Objects.requireNonNull(ids);
        return spreadsheetConfigRepository.findAllById(ids)
                .stream()
                .map(SpreadsheetConfigMapper::toMetadataDto)
                .toList();
    }

    @Transactional
    public void updateSpreadsheetConfig(UUID id, SpreadsheetConfigInfos dto) {
        SpreadsheetConfigEntity entity = findEntityById(id);

        entity.setSheetType(dto.sheetType());
        entity.setName(dto.name());
        if (dto.nodeAliases() != null) {
            entity.setNodeAliases(new ArrayList<>(dto.nodeAliases()));
        }
        entity.getColumns().clear();
        if (dto.columns() != null) {
            entity.getColumns().addAll(dto.columns().stream()
                    .map(SpreadsheetConfigMapper::toColumnEntity)
                    .toList());
        }
        entity.getGlobalFilters().clear();
        if (dto.globalFilters() != null) {
            entity.getGlobalFilters().addAll(dto.globalFilters().stream()
                    .map(SpreadsheetConfigMapper::toGlobalFilterEntity)
                    .toList());
        }
        if (dto.sortConfig() != null) {
            entity.setSortColumnId(dto.sortConfig().colId());
            entity.setSortDirection(SortDirection.valueOf(dto.sortConfig().sort().toUpperCase()));
        }
    }

    @Transactional
    public void updateSpreadsheetConfigSort(UUID id, SortConfig dto) {
        SpreadsheetConfigEntity entity = findEntityById(id);
        entity.setSortColumnId(dto.colId());
        entity.setSortDirection(SortDirection.valueOf(dto.sort().toUpperCase()));
    }

    @Transactional
    public void deleteSpreadsheetConfig(UUID id) {
        if (!spreadsheetConfigRepository.existsById(id)) {
            throw spreadsheetConfigNotFound(id);
        }
        spreadsheetConfigRepository.deleteById(id);
    }

    private SpreadsheetConfigEntity findEntityById(UUID id) {
        return spreadsheetConfigRepository.findById(id)
                .orElseThrow(() -> spreadsheetConfigNotFound(id));
    }

    public UUID createSpreadsheetConfigCollection(SpreadsheetConfigCollectionInfos dto) {
        SpreadsheetConfigCollectionEntity entity = new SpreadsheetConfigCollectionEntity();
        entity.setSpreadsheetConfigs(dto.spreadsheetConfigs().stream()
                .map(SpreadsheetConfigMapper::toEntity)
                .toList());
        entity.setNodeAliases(dto.nodeAliases());
        return spreadsheetConfigCollectionRepository.save(entity).getId();
    }

    @Transactional
    public UUID createSpreadsheetConfigCollectionFromConfigs(List<UUID> configUuids) {
        SpreadsheetConfigCollectionEntity entity = new SpreadsheetConfigCollectionEntity();
        Set<String> targetNames = new HashSet<>();
        entity.setSpreadsheetConfigs(configUuids.stream()
                .map(configId -> {
                    SpreadsheetConfigEntity clone = duplicateSpreadsheetConfigEntity(configId);
                    String newName = getUniqueName(clone.getName(), targetNames, Set.of());
                    clone.setName(newName);
                    targetNames.add(newName);
                    return clone;
                })
                .toList());
        List<String> allConfigsUniqueAliases = entity.getSpreadsheetConfigs().stream().map(SpreadsheetConfigEntity::getNodeAliases).flatMap(Collection::stream).collect(Collectors.toSet()).stream(
                ).toList();
        entity.setNodeAliases(new ArrayList<>(allConfigsUniqueAliases));
        return spreadsheetConfigCollectionRepository.save(entity).getId();
    }

    @Transactional(readOnly = true)
    public SpreadsheetConfigCollectionInfos getSpreadsheetConfigCollection(UUID id) {
        SpreadsheetConfigCollectionEntity entity = spreadsheetConfigCollectionRepository.findById(id)
                .orElseThrow(() -> spreadsheetConfigCollectionNotFound(id));
        return new SpreadsheetConfigCollectionInfos(entity.getId(), entity.getSpreadsheetConfigs().stream()
                .map(SpreadsheetConfigMapper::toDto)
                .toList(), entity.getNodeAliases());
    }

    @Transactional
    public void deleteSpreadsheetConfigCollection(UUID id) {
        if (!spreadsheetConfigCollectionRepository.existsById(id)) {
            throw spreadsheetConfigCollectionNotFound(id);
        }
        spreadsheetConfigCollectionRepository.deleteById(id);
    }

    @Transactional
    public void updateSpreadsheetConfigCollection(UUID id, SpreadsheetConfigCollectionInfos dto) {
        SpreadsheetConfigCollectionEntity entity = spreadsheetConfigCollectionRepository.findById(id)
                .orElseThrow(() -> spreadsheetConfigCollectionNotFound(id));

        entity.getSpreadsheetConfigs().clear();
        entity.getSpreadsheetConfigs().addAll(dto.spreadsheetConfigs().stream()
                .map(SpreadsheetConfigMapper::toEntity)
                .toList());
        entity.setNodeAliases(dto.nodeAliases());
    }

    @Transactional
    public void updateSpreadsheetConfigCollectionWithConfigs(UUID id, List<UUID> configUuids) {
        SpreadsheetConfigCollectionEntity entity = spreadsheetConfigCollectionRepository.findById(id)
                .orElseThrow(() -> spreadsheetConfigCollectionNotFound(id));

        entity.getSpreadsheetConfigs().clear();
        entity.getSpreadsheetConfigs().addAll(configUuids.stream()
                .map(this::duplicateSpreadsheetConfigEntity)
                .toList());
    }

    @Transactional
    public void appendSpreadsheetConfigCollection(UUID id, UUID sourceCollectionId) {
        SpreadsheetConfigCollectionEntity targetEntity = spreadsheetConfigCollectionRepository.findById(id)
                .orElseThrow(() -> spreadsheetConfigCollectionNotFound(id));
        SpreadsheetConfigCollectionEntity sourceEntity = spreadsheetConfigCollectionRepository.findById(sourceCollectionId)
                .orElseThrow(() -> spreadsheetConfigCollectionNotFound(sourceCollectionId));
        // Make sure names are unique in the merged collection
        Set<String> targetNames = targetEntity.getSpreadsheetConfigs().stream().map(SpreadsheetConfigEntity::getName).collect(Collectors.toSet());
        Set<String> sourceNames = sourceEntity.getSpreadsheetConfigs().stream().map(SpreadsheetConfigEntity::getName).collect(Collectors.toSet());
        targetEntity.getSpreadsheetConfigs().addAll(sourceEntity.getSpreadsheetConfigs().stream().map(SpreadsheetConfigEntity::getId)
                .map(configId -> {
                    SpreadsheetConfigEntity clone = duplicateSpreadsheetConfigEntity(configId);
                    clone.setName(getUniqueName(clone.getName(), targetNames, sourceNames));
                    return clone;
                })
                .toList());
        // keep only aliases of appended collection, they will be invalidated by the Front
        targetEntity.getNodeAliases().clear();
        targetEntity.getNodeAliases().addAll(sourceEntity.getNodeAliases());
    }

    private String getUniqueName(String name, Set<String> targetNames, Set<String> sourceNames) {
        if (!targetNames.contains(name)) {
            return name;
        }
        final String newNameFormat = name + " (%d)";
        String nextName;
        int x = 0;
        do {
            nextName = String.format(newNameFormat, ++x);
        } while (targetNames.contains(nextName) || sourceNames.contains(nextName));
        return nextName;
    }

    @Transactional
    public UUID duplicateSpreadsheetConfigCollection(UUID id) {
        SpreadsheetConfigCollectionEntity entity = spreadsheetConfigCollectionRepository.findById(id)
                .orElseThrow(() -> spreadsheetConfigCollectionNotFound(id));

        SpreadsheetConfigCollectionEntity duplicate = new SpreadsheetConfigCollectionEntity();
        duplicate.setSpreadsheetConfigs(entity.getSpreadsheetConfigs().stream()
                .map(config -> {
                    SpreadsheetConfigEntity configDuplicate = SpreadsheetConfigEntity.builder()
                            .name(config.getName())
                            .sheetType(config.getSheetType())
                            .sortColumnId(config.getSortColumnId())
                            .sortDirection(config.getSortDirection())
                            .build();
                    if (config.getNodeAliases() != null) {
                        configDuplicate.setNodeAliases(new ArrayList<>(config.getNodeAliases()));
                    }
                    configDuplicate.setColumns(config.getColumns().stream()
                            .map(SpreadsheetColumnEntity::copy)
                            .toList());
                    configDuplicate.setGlobalFilters(config.getGlobalFilters().stream()
                            .map(GlobalFilterEntity::copy)
                            .toList());
                    return configDuplicate;
                })
                .toList());
        duplicate.setNodeAliases(new ArrayList<>(entity.getNodeAliases()));
        return spreadsheetConfigCollectionRepository.save(duplicate).getId();
    }

    private StudyConfigServerException spreadSheetColumnNotFound(UUID columnId) {
        return notFound("spreadsheetColumn", columnId, String.format("SpreadsheetColumn not found with id: %s", columnId));
    }

    private StudyConfigServerException spreadsheetConfigNotFound(UUID spreadsheetConfigId) {
        return notFound("spreadsheetConfig", spreadsheetConfigId,
                String.format("SpreadsheetConfig not found with id: %s", spreadsheetConfigId));
    }

    private StudyConfigServerException spreadsheetConfigCollectionNotFound(UUID collectionId) {
        return notFound("spreadsheetConfigCollection", collectionId,
                String.format("SpreadsheetConfigCollection not found with id: %s", collectionId));
    }

    @Transactional(readOnly = true)
    public SpreadsheetColumnInfos getColumn(UUID id, UUID columnId) {
        SpreadsheetConfigEntity entity = findEntityById(id);
        return entity.getColumns().stream()
            .filter(column -> column.getUuid().equals(columnId))
            .findFirst()
            .map(SpreadsheetConfigMapper::toColumnDto)
            .orElseThrow(() -> spreadSheetColumnNotFound(columnId));
    }

    @Transactional
    public UUID createColumn(UUID id, SpreadsheetColumnInfos dto) {
        SpreadsheetConfigEntity entity = findEntityById(id);
        SpreadsheetColumnEntity columnEntity = SpreadsheetConfigMapper.toColumnEntity(dto);
        entity.getColumns().add(columnEntity);
        spreadsheetConfigRepository.flush();
        return columnEntity.getUuid();
    }

    @Transactional
    public void updateColumn(UUID id, UUID columnId, SpreadsheetColumnInfos dto) {
        SpreadsheetConfigEntity entity = findEntityById(id);
        SpreadsheetColumnEntity columnEntity = entity.getColumns().stream()
            .filter(column -> column.getUuid().equals(columnId))
            .findFirst()
            .orElseThrow(() -> spreadSheetColumnNotFound(columnId));

        columnEntity.setName(dto.name());
        columnEntity.setType(dto.type());
        columnEntity.setPrecision(dto.precision());
        columnEntity.setFormula(dto.formula());
        columnEntity.setDependencies(dto.dependencies());
        columnEntity.setId(dto.id());
        var infos = dto.columnFilterInfos();
        if (infos != null) {
            ColumnFilterEntity filter = columnEntity.getColumnFilter();
            if (filter == null) {
                filter = new ColumnFilterEntity();
                columnEntity.setColumnFilter(filter);
            }
            filter.setFilterDataType(infos.filterDataType());
            filter.setFilterType(infos.filterType());
            filter.setFilterValue(infos.filterValue());
            filter.setFilterTolerance(infos.filterTolerance());
        } else {
            columnEntity.setColumnFilter(null);
        }
        columnEntity.setVisible(dto.visible());
        columnEntity.setLocked(dto.locked());

        spreadsheetConfigRepository.save(entity);
    }

    @Transactional
    public void deleteColumn(UUID id, UUID columnId) {
        SpreadsheetConfigEntity entity = findEntityById(id);
        boolean removed = entity.getColumns().removeIf(column -> column.getUuid().equals(columnId));
        if (!removed) {
            throw spreadSheetColumnNotFound(columnId);
        }
        spreadsheetConfigRepository.save(entity);
    }

    @Transactional
    public void reorderColumns(UUID id, List<UUID> columnOrder) {
        SpreadsheetConfigEntity entity = findEntityById(id);
        List<SpreadsheetColumnEntity> columns = entity.getColumns();

        reorderColumns(columnOrder, columns);
    }

    private static void reorderColumns(List<UUID> columnOrder, List<SpreadsheetColumnEntity> columns) {
        columns.sort(Comparator.comparingInt(column -> columnOrder.indexOf(column.getUuid())));
    }

    private String newCandidate(String base, int n) {
        return base + '_' + n;
    }

    /**
     * Generates a unique value by appending a numeric suffix if the original value already exists.
     *
     * @param originalValue  the original value to make unique
     * @param existingValues set of existing values to avoid conflicts with
     * @return a unique value, either the original or with a numeric suffix
     */
    private String getUniqueValue(String originalValue, Set<String> existingValues) {
        if (!existingValues.contains(originalValue)) {
            return originalValue;
        }

        int i = 1;
        while (existingValues.contains(newCandidate(originalValue, i))) {
            ++i;
        }
        return newCandidate(originalValue, i);
    }

    private Pair<String, String> getDuplicateIdAndNameCandidate(SpreadsheetConfigEntity entity, String columnId, String columnName) {
        var existingColumnIds = entity.getColumns().stream().map(SpreadsheetColumnEntity::getId).collect(Collectors.toSet());
        var existingColumnNames = entity.getColumns().stream().map(SpreadsheetColumnEntity::getName).collect(Collectors.toSet());
        String newColumnId = getUniqueValue(columnId, existingColumnIds);
        String newColumnName = getUniqueValue(columnName, existingColumnNames);

        return Pair.of(newColumnId, newColumnName);
    }

    @Transactional
    public void duplicateColumn(UUID id, UUID columnId) {
        SpreadsheetConfigEntity entity = findEntityById(id);
        SpreadsheetColumnEntity columnEntity = entity.getColumns().stream().filter(col -> col.getUuid().equals(columnId))
                .findFirst().orElseThrow(() -> spreadSheetColumnNotFound(columnId));
        SpreadsheetColumnEntity columnCopy = columnEntity.toBuilder().build();
        columnCopy.setUuid(null);
        columnCopy.setColumnFilter(Optional.ofNullable(columnCopy.getColumnFilter()).map(ColumnFilterEntity::copy).orElse(null));
        Pair<String, String> idAndName = getDuplicateIdAndNameCandidate(entity, columnCopy.getId(), columnCopy.getName());
        columnCopy.setId(idAndName.getLeft());
        columnCopy.setName(idAndName.getRight());
        List<SpreadsheetColumnEntity> columns = entity.getColumns();
        columns.add(columns.indexOf(columnEntity) + 1, columnCopy);
        entity.setColumns(columns);
        spreadsheetConfigRepository.save(entity);
    }

    @Transactional
    public void updateColumnStates(UUID id, List<ColumnStateUpdateInfos> columnStates) {
        SpreadsheetConfigEntity entity = findEntityById(id);
        List<SpreadsheetColumnEntity> columns = entity.getColumns();

        Map<UUID, SpreadsheetColumnEntity> columnMap = columns.stream()
                .collect(Collectors.toMap(SpreadsheetColumnEntity::getUuid, column -> column));

        for (ColumnStateUpdateInfos state : columnStates) {
            SpreadsheetColumnEntity column = columnMap.get(state.columnId());
            if (column == null) {
                throw spreadSheetColumnNotFound(state.columnId());
            }
            column.setVisible(state.visible());
            column.setLocked(state.locked());
        }

        // Reorder columns based on the provided states
        List<UUID> orderedColumnIds = columnStates.stream()
                .sorted(Comparator.comparingInt(ColumnStateUpdateInfos::order))
                .map(ColumnStateUpdateInfos::columnId)
                .toList();
        reorderColumns(orderedColumnIds, columns);
    }

    private SpreadsheetConfigCollectionInfos readDefaultSpreadsheetConfigCollection() throws IOException {
        try (InputStream inputStream = defaultSpreadsheetConfigCollectionResource.getInputStream()) {
            return objectMapper.readValue(inputStream, SpreadsheetConfigCollectionInfos.class);
        }
    }

    @Transactional
    public void setGlobalFiltersForSpreadsheetConfig(UUID id, List<GlobalFilterInfos> globalFilters) {
        SpreadsheetConfigEntity entity = findEntityById(id);
        entity.getGlobalFilters().clear();
        entity.getGlobalFilters().addAll(globalFilters.stream()
                .map(SpreadsheetConfigMapper::toGlobalFilterEntity)
                .toList());
    }

    public UUID createDefaultSpreadsheetConfigCollection() {
        try {
            SpreadsheetConfigCollectionInfos defaultCollection = readDefaultSpreadsheetConfigCollection();
            return createSpreadsheetConfigCollection(defaultCollection);
        } catch (IOException e) {
            String message = Objects.toString(e.getMessage(), e.getClass().getSimpleName());
            throw new StudyConfigServerException(FAIL_TO_READ_CONFIG,
                    String.format("Failed to read default spreadsheet config collection with message %s", message),
                    Map.of("message", message, "type", "spreadsheet"), e);
        }
    }

    @Transactional
    public UUID addSpreadsheetConfigToCollection(UUID collectionId, SpreadsheetConfigInfos dto) {
        SpreadsheetConfigCollectionEntity collection = spreadsheetConfigCollectionRepository.findById(collectionId)
            .orElseThrow(() -> spreadsheetConfigCollectionNotFound(collectionId));

        SpreadsheetConfigEntity newConfig = SpreadsheetConfigMapper.toEntity(dto);
        collection.getSpreadsheetConfigs().add(newConfig);
        spreadsheetConfigCollectionRepository.flush();
        return newConfig.getId();
    }

    @Transactional
    public void removeSpreadsheetConfigFromCollection(UUID collectionId, UUID configId) {
        SpreadsheetConfigCollectionEntity collection = spreadsheetConfigCollectionRepository.findById(collectionId)
            .orElseThrow(() -> spreadsheetConfigCollectionNotFound(collectionId));

        boolean removed = collection.getSpreadsheetConfigs().removeIf(config -> config.getId().equals(configId));
        if (!removed) {
            throw new StudyConfigServerException(SPREADSHEET_CONFIG_IN_COLLECTION_NOT_FOUND,
                    String.format("Spreadsheet configuration %s not found in collection %s", configId, collectionId),
                    Map.of("elementId", configId, "collectionId", collectionId));
        }
        spreadsheetConfigCollectionRepository.save(collection);
    }

    @Transactional
    public void reorderSpreadsheetConfigs(UUID collectionId, List<UUID> newOrder) {
        SpreadsheetConfigCollectionEntity collection = spreadsheetConfigCollectionRepository.findById(collectionId)
                .orElseThrow(() -> spreadsheetConfigCollectionNotFound(collectionId));

        // Validate inputs
        Set<UUID> existingIds = collection.getSpreadsheetConfigs().stream()
                .map(SpreadsheetConfigEntity::getId)
                .collect(Collectors.toSet());

        if (existingIds.size() != newOrder.size() || !existingIds.containsAll(newOrder)) {
            throw new StudyConfigServerException(WRONG_SPREADSHEET_CONFIG_ORDER);
        }

        List<SpreadsheetConfigEntity> configs = collection.getSpreadsheetConfigs();
        configs.sort((c1, c2) -> {
            int idx1 = newOrder.indexOf(c1.getId());
            int idx2 = newOrder.indexOf(c2.getId());
            return Integer.compare(idx1, idx2);
        });
    }

    @Transactional
    public void renameSpreadsheetConfig(UUID id, String name) {
        SpreadsheetConfigEntity entity = findEntityById(id);
        entity.setName(name);
    }

    @Transactional
    public void resetSpreadsheetConfigFilters(UUID id) {
        findEntityById(id).resetFilters();
    }

}
