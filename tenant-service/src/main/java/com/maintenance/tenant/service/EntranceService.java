package com.maintenance.tenant.service;

import com.maintenance.tenant.entity.Entrance;
import com.maintenance.tenant.repository.EntranceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class EntranceService {

    private final EntranceRepository entranceRepository;

    public EntranceService(EntranceRepository entranceRepository) {
        this.entranceRepository = entranceRepository;
    }

    @Transactional(readOnly = true)
    public List<Entrance> listBuildingEntrances(UUID buildingId) {
        return entranceRepository.findByBuildingId(buildingId);
    }
}
