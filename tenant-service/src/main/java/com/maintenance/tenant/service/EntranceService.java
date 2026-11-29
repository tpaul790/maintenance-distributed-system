package com.maintenance.tenant.service;

import com.maintenance.tenant.entity.Entrance;
import com.maintenance.tenant.exception.DuplicateEntranceException;
import com.maintenance.tenant.exception.EntranceNotEmptyException;
import com.maintenance.tenant.exception.EntranceNotFoundException;
import com.maintenance.tenant.repository.ApartmentRepository;
import com.maintenance.tenant.repository.EntranceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class EntranceService {

    private final EntranceRepository entranceRepository;
    private final ApartmentRepository apartmentRepository;

    public EntranceService(EntranceRepository entranceRepository, ApartmentRepository apartmentRepository) {
        this.entranceRepository = entranceRepository;
        this.apartmentRepository = apartmentRepository;
    }

    @Transactional(readOnly = true)
    public List<Entrance> listBuildingEntrances(UUID buildingId) {
        return entranceRepository.findByBuildingId(buildingId);
    }

    @Transactional(readOnly = true)
    public Entrance getBuildingEntrance(UUID entranceId, UUID buildingId) {
        return entranceRepository.findById(entranceId)
                .filter(entrance -> entrance.getBuildingId().equals(buildingId))
                .orElseThrow(EntranceNotFoundException::new);
    }

    @Transactional
    public Entrance create(UUID buildingId, String rawName) {
        String name = rawName.trim();
        if (entranceRepository.existsByBuildingIdAndNameIgnoreCase(buildingId, name)) {
            throw new DuplicateEntranceException(name);
        }
        return entranceRepository.save(new Entrance(buildingId, name));
    }

    @Transactional
    public Entrance rename(UUID entranceId, UUID buildingId, String rawName) {
        Entrance entrance = getBuildingEntrance(entranceId, buildingId);
        String name = rawName.trim();
        if (entranceRepository.existsByBuildingIdAndNameIgnoreCaseAndIdNot(buildingId, name, entranceId)) {
            throw new DuplicateEntranceException(name);
        }
        entrance.setName(name);
        return entrance;
    }

    @Transactional
    public void delete(UUID entranceId, UUID buildingId) {
        Entrance entrance = getBuildingEntrance(entranceId, buildingId);
        if (apartmentRepository.existsByEntranceId(entrance.getId())) {
            throw new EntranceNotEmptyException();
        }
        entranceRepository.delete(entrance);
    }
}
