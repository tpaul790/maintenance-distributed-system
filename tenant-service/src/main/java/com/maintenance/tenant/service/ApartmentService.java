package com.maintenance.tenant.service;

import com.maintenance.tenant.client.AuthClient;
import com.maintenance.tenant.dto.ApartmentOverviewResponse;
import com.maintenance.tenant.dto.AssignmentStatus;
import com.maintenance.tenant.dto.CreateApartmentRequest;
import com.maintenance.tenant.dto.UpdateApartmentRequest;
import com.maintenance.tenant.entity.Apartment;
import com.maintenance.tenant.entity.Building;
import com.maintenance.tenant.entity.Entrance;
import com.maintenance.tenant.exception.ApartmentNotFoundException;
import com.maintenance.tenant.exception.ApartmentOccupiedException;
import com.maintenance.tenant.exception.AuthServiceUnavailableException;
import com.maintenance.tenant.exception.DuplicateApartmentException;
import com.maintenance.tenant.repository.ApartmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class ApartmentService {

    private final ApartmentRepository apartmentRepository;
    private final BuildingService buildingService;
    private final EntranceService entranceService;
    private final AuthClient authClient;

    public ApartmentService(ApartmentRepository apartmentRepository,
                            BuildingService buildingService,
                            EntranceService entranceService,
                            AuthClient authClient) {
        this.apartmentRepository = apartmentRepository;
        this.buildingService = buildingService;
        this.entranceService = entranceService;
        this.authClient = authClient;
    }

    @Transactional(readOnly = true)
    public ApartmentOverviewResponse overview(UUID adminId, UUID apartmentId) {
        Building building = buildingService.getBuildingByAdminId(adminId);
        return toOverview(getBuildingApartment(apartmentId, building.getId()), building.getId());
    }

    @Transactional(readOnly = true)
    public List<Apartment> listByEntrance(UUID adminId, UUID entranceId, AssignmentStatus assignmentStatus) {
        Building building = buildingService.getBuildingByAdminId(adminId);
        Entrance entrance = entranceService.getBuildingEntrance(entranceId, building.getId());
        return apartmentRepository.findByEntranceId(
                entrance.getId(),
                assignmentStatus != AssignmentStatus.UNASSIGNED,
                assignmentStatus != AssignmentStatus.ASSIGNED);
    }

    @Transactional
    public Apartment create(UUID adminId, CreateApartmentRequest request) {
        Building building = buildingService.getBuildingByAdminId(adminId);
        Entrance entrance = entranceService.getBuildingEntrance(request.entranceId(), building.getId());

        String number = request.number().trim();
        if (apartmentRepository.existsByEntranceIdAndNumber(entrance.getId(), number)) {
            throw new DuplicateApartmentException(number);
        }

        return apartmentRepository.save(
                new Apartment(entrance.getId(), number, request.usableArea(), request.occupants()));
    }

    @Transactional
    public Apartment update(UUID adminId, UUID apartmentId, UpdateApartmentRequest request) {
        Building building = buildingService.getBuildingByAdminId(adminId);
        Apartment apartment = getBuildingApartment(apartmentId, building.getId());

        String number = request.number().trim();
        if (apartmentRepository.existsByEntranceIdAndNumberAndIdNot(apartment.getEntranceId(), number, apartmentId)) {
            throw new DuplicateApartmentException(number);
        }

        apartment.setNumber(number);
        apartment.setUsableArea(request.usableArea());
        apartment.setOccupants(request.occupants());
        return apartment;
    }

    @Transactional
    public void delete(UUID adminId, UUID apartmentId) {
        Building building = buildingService.getBuildingByAdminId(adminId);
        Apartment apartment = getBuildingApartment(apartmentId, building.getId());
        apartmentRepository.delete(apartment);
        apartmentRepository.flush();
    }

    @Transactional
    public Apartment assignTenant(UUID adminId, UUID apartmentId, String email) {
        Building building = buildingService.getBuildingByAdminId(adminId);
        Apartment apartment = getBuildingApartment(apartmentId, building.getId());
        if (apartment.getUser() != null) {
            throw new ApartmentOccupiedException();
        }
        UUID tenantId = authClient.findOrCreateTenant(email.trim());
        apartment.setUser(apartmentRepository.findUserById(tenantId)
                .orElseThrow(AuthServiceUnavailableException::new));
        return apartment;
    }

    @Transactional
    public Apartment evictTenant(UUID adminId, UUID apartmentId) {
        Building building = buildingService.getBuildingByAdminId(adminId);
        Apartment apartment = getBuildingApartment(apartmentId, building.getId());
        apartment.setUser(null);
        return apartment;
    }

    private Apartment getBuildingApartment(UUID apartmentId, UUID buildingId) {
        return apartmentRepository.findByIdAndBuildingId(apartmentId, buildingId)
                .orElseThrow(ApartmentNotFoundException::new);
    }

    private ApartmentOverviewResponse toOverview(Apartment apartment, UUID buildingId) {
        Entrance entrance = entranceService.getBuildingEntrance(apartment.getEntranceId(), buildingId);
        return ApartmentOverviewResponse.from(apartment, entrance);
    }
}
