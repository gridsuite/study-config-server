/**
 * Copyright (c) 2025, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package org.gridsuite.studyconfig.server.entities.workspace;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.gridsuite.studyconfig.server.dto.workspace.NADPanelInfos;
import org.gridsuite.studyconfig.server.dto.workspace.PanelInfos;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Entity
@Table(name = "nad_panel")
@PrimaryKeyJoinColumn(name = "id", foreignKey = @ForeignKey(name = "fk_nad_panel_panel"))
public class NADPanelEntity extends PanelEntity {

    @Column(name = "current_nad_config_uuid", nullable = false)
    private UUID currentNadConfigUuid;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
        name = "nad_panel_navigation_history",
        joinColumns = @JoinColumn(name = "panel_id", foreignKey = @ForeignKey(name = "fk_nad_panel_navigation_history")),
        indexes = @Index(name = "idx_nad_panel_navigation_history_panel_id", columnList = "panel_id")
    )
    @Column(name = "voltage_level_id")
    @OrderColumn(name = "position")
    private List<String> navigationHistory = new ArrayList<>();

    public NADPanelEntity(NADPanelInfos dto) {
        super(dto);
        initEntity(dto);
        // Only set when the panel is created, an update cannot change it
        currentNadConfigUuid = dto.getCurrentNadConfigUuid();
    }

    @Override
    protected void initEntity(PanelInfos dto) {
        super.initEntity(dto);
        NADPanelInfos nadDto = (NADPanelInfos) dto;
        if (nadDto.getNavigationHistory() != null) {
            navigationHistory = new ArrayList<>(nadDto.getNavigationHistory());
        }
    }

    @Override
    public NADPanelInfos toDto() {
        NADPanelInfos dto = new NADPanelInfos();
        iniDto(dto);
        dto.setCurrentNadConfigUuid(getCurrentNadConfigUuid());
        dto.setNavigationHistory(getNavigationHistory().stream().toList());
        return dto;
    }

    @Override
    public boolean isNad() {
        return true;
    }
}
