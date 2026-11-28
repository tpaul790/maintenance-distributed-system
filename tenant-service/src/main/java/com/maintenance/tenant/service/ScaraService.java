package com.maintenance.tenant.service;

import com.maintenance.tenant.dto.ScaraRequest;
import com.maintenance.tenant.dto.ScaraResponse;
import com.maintenance.tenant.entity.Scara;
import com.maintenance.tenant.exception.ConflictException;
import com.maintenance.tenant.exception.ResourceNotFoundException;
import com.maintenance.tenant.repository.ApartmentRepository;
import com.maintenance.tenant.repository.ScaraApartmentCount;
import com.maintenance.tenant.repository.ScaraRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ScaraService {

    private final ScaraRepository scaraRepository;
    private final ApartmentRepository apartmentRepository;

    public ScaraService(ScaraRepository scaraRepository, ApartmentRepository apartmentRepository) {
        this.scaraRepository = scaraRepository;
        this.apartmentRepository = apartmentRepository;
    }

    @Transactional(readOnly = true)
    public List<ScaraResponse> findAll() {
        List<Scara> scari = scaraRepository.findAll(Sort.by("denumire"));
        Map<UUID, Long> counts = apartmentRepository.countGroupedByScaraId().stream()
                .collect(Collectors.toMap(ScaraApartmentCount::getScaraId, ScaraApartmentCount::getApartmentCount));
        return scari.stream()
                .map(s -> new ScaraResponse(s.getId(), s.getDenumire(), counts.getOrDefault(s.getId(), 0L)))
                .toList();
    }

    @Transactional(readOnly = true)
    public ScaraResponse findById(UUID id) {
        Scara scara = loadScara(id);
        return new ScaraResponse(scara.getId(), scara.getDenumire(), apartmentRepository.countByScaraId(id));
    }

    @Transactional
    public ScaraResponse create(ScaraRequest request) {
        String denumire = request.denumire().trim();
        if (scaraRepository.existsByDenumireIgnoreCase(denumire)) {
            throw new ConflictException("Scara already exists: " + denumire);
        }
        Scara saved = scaraRepository.save(new Scara(denumire));
        return new ScaraResponse(saved.getId(), saved.getDenumire(), 0L);
    }

    @Transactional
    public ScaraResponse update(UUID id, ScaraRequest request) {
        Scara scara = loadScara(id);
        String denumire = request.denumire().trim();
        if (scaraRepository.existsByDenumireIgnoreCaseAndIdNot(denumire, id)) {
            throw new ConflictException("Scara already exists: " + denumire);
        }
        scara.setDenumire(denumire);
        Scara saved = scaraRepository.save(scara);
        return new ScaraResponse(saved.getId(), saved.getDenumire(), apartmentRepository.countByScaraId(id));
    }

    @Transactional
    public void delete(UUID id) {
        Scara scara = loadScara(id);
        if (apartmentRepository.existsByScaraId(id)) {
            throw new ConflictException("Cannot delete staircase while it still has apartments");
        }
        scaraRepository.delete(scara);
        scaraRepository.flush();
    }

    private Scara loadScara(UUID id) {
        return scaraRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Scara not found: " + id));
    }
}
