package com.maintenance.tenant.dto;

import com.maintenance.tenant.entity.Entrance;

import java.util.UUID;

public record EntranceResponse(UUID id, String name) {

    public static EntranceResponse from(Entrance entrance) {
        return new EntranceResponse(entrance.getId(), entrance.getName());
    }
}
