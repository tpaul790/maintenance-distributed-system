package com.maintenance.tenant.service;

import com.maintenance.tenant.dto.ScaraRequest;
import com.maintenance.tenant.dto.ScaraResponse;
import com.maintenance.tenant.entity.Scara;
import com.maintenance.tenant.exception.ConflictException;
import com.maintenance.tenant.exception.ResourceNotFoundException;
import com.maintenance.tenant.repository.ApartmentRepository;
import com.maintenance.tenant.repository.ScaraApartmentCount;
import com.maintenance.tenant.repository.ScaraRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ScaraServiceTest {

    @Mock
    private ScaraRepository scaraRepository;

    @Mock
    private ApartmentRepository apartmentRepository;

    @InjectMocks
    private ScaraService scaraService;

    @Test
    void findAllReturnsScariWithApartmentCounts() {
        UUID idA = UUID.randomUUID();
        UUID idB = UUID.randomUUID();
        Scara scaraA = scara(idA, "Scara A");
        Scara scaraB = scara(idB, "Scara B");

        ScaraApartmentCount countA = mock(ScaraApartmentCount.class);
        when(countA.getScaraId()).thenReturn(idA);
        when(countA.getApartmentCount()).thenReturn(2L);

        when(scaraRepository.findAll(Sort.by("denumire"))).thenReturn(List.of(scaraA, scaraB));
        when(apartmentRepository.countGroupedByScaraId()).thenReturn(List.of(countA));

        List<ScaraResponse> result = scaraService.findAll();

        assertThat(result).containsExactly(
                new ScaraResponse(idA, "Scara A", 2L),
                new ScaraResponse(idB, "Scara B", 0L)
        );
    }

    @Test
    void createTrimsNameAndSaves() {
        UUID id = UUID.randomUUID();
        when(scaraRepository.existsByDenumireIgnoreCase("Scara C")).thenReturn(false);
        when(scaraRepository.save(any(Scara.class))).thenAnswer(inv -> {
            Scara saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", id);
            return saved;
        });

        ScaraResponse response = scaraService.create(new ScaraRequest("  Scara C  "));

        assertThat(response).isEqualTo(new ScaraResponse(id, "Scara C", 0L));
    }

    @Test
    void createThrowsConflictOnDuplicateName() {
        when(scaraRepository.existsByDenumireIgnoreCase("Scara A")).thenReturn(true);

        assertThatThrownBy(() -> scaraService.create(new ScaraRequest("Scara A")))
                .isInstanceOf(ConflictException.class);
        verify(scaraRepository, never()).save(any());
    }

    @Test
    void updateRenamesAndPreservesCount() {
        UUID id = UUID.randomUUID();
        Scara existing = scara(id, "Scara A");
        when(scaraRepository.findById(id)).thenReturn(Optional.of(existing));
        when(scaraRepository.existsByDenumireIgnoreCaseAndIdNot("Scara A1", id)).thenReturn(false);
        when(scaraRepository.save(existing)).thenReturn(existing);
        when(apartmentRepository.countByScaraId(id)).thenReturn(3L);

        ScaraResponse response = scaraService.update(id, new ScaraRequest(" Scara A1 "));

        assertThat(response).isEqualTo(new ScaraResponse(id, "Scara A1", 3L));
    }

    @Test
    void deleteThrowsConflictWhenApartmentsExist() {
        UUID id = UUID.randomUUID();
        when(scaraRepository.findById(id)).thenReturn(Optional.of(scara(id, "Scara A")));
        when(apartmentRepository.existsByScaraId(id)).thenReturn(true);

        assertThatThrownBy(() -> scaraService.delete(id))
                .isInstanceOf(ConflictException.class);
        verify(scaraRepository, never()).delete(any());
    }

    @Test
    void deleteRemovesEmptyScara() {
        UUID id = UUID.randomUUID();
        Scara existing = scara(id, "Scara Empty");
        when(scaraRepository.findById(id)).thenReturn(Optional.of(existing));
        when(apartmentRepository.existsByScaraId(id)).thenReturn(false);

        scaraService.delete(id);

        verify(scaraRepository).delete(existing);
        verify(scaraRepository).flush();
    }

    @Test
    void findByIdThrowsNotFoundWhenMissing() {
        UUID id = UUID.randomUUID();
        when(scaraRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> scaraService.findById(id))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    private static Scara scara(UUID id, String denumire) {
        Scara s = new Scara(denumire);
        ReflectionTestUtils.setField(s, "id", id);
        return s;
    }
}
