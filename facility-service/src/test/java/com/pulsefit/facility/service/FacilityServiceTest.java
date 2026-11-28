
package com.pulsefit.facility.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.pulsefit.facility.entity.Facility;
import com.pulsefit.facility.exception.FacilityNotFoundException;
import com.pulsefit.facility.repository.FacilityRepository;

@ExtendWith(MockitoExtension.class)
class FacilityServiceTest {

    @Mock
    private FacilityRepository facilityRepository;

    @InjectMocks
    private FacilityService facilityService;

    private Facility createSampleFacility() {

        return new Facility(
                "PulseFit Hyderabad",
                "Hyderabad",
                "9876543210",
                "6 AM - 10 PM",
                100,
                "ACTIVE"
        );
    }

    @Test
    void testCreateFacility() {

        Facility facility = createSampleFacility();

        when(facilityRepository.save(facility))
                .thenReturn(facility);

        Facility result =
                facilityService.createFacility(facility);

        assertNotNull(result);
        assertEquals("PulseFit Hyderabad", result.getFacilityName());
        assertEquals("Hyderabad", result.getLocation());
        assertEquals("ACTIVE", result.getStatus());

        verify(facilityRepository).save(facility);
    }

    @Test
    void testGetAllFacilities() {

        Facility facility = createSampleFacility();

        when(facilityRepository.findAll())
                .thenReturn(Arrays.asList(facility));

        List<Facility> result =
                facilityService.getAllFacilities();

        assertEquals(1, result.size());
        assertEquals("PulseFit Hyderabad",
                result.get(0).getFacilityName());

        verify(facilityRepository).findAll();
    }

    @Test
    void testGetAllFacilitiesEmpty() {

        when(facilityRepository.findAll())
                .thenReturn(Collections.emptyList());

        List<Facility> result =
                facilityService.getAllFacilities();

        assertTrue(result.isEmpty());
    }

    @Test
    void testGetFacilityByIdSuccess() {

        Facility facility = createSampleFacility();

        when(facilityRepository.findById(1L))
                .thenReturn(Optional.of(facility));

        Facility result =
                facilityService.getFacilityById(1L);

        assertNotNull(result);
        assertEquals("PulseFit Hyderabad",
                result.getFacilityName());

        verify(facilityRepository).findById(1L);
    }

    @Test
    void testGetFacilityByIdNotFound() {

        when(facilityRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(
                FacilityNotFoundException.class,
                () -> facilityService.getFacilityById(1L)
        );

        verify(facilityRepository).findById(1L);
    }

    @Test
    void testSearchByLocation() {

        Facility facility = createSampleFacility();

        when(facilityRepository
                .findByLocationContainingIgnoreCase("Hyderabad"))
                .thenReturn(Arrays.asList(facility));

        List<Facility> result =
                facilityService.searchByLocation("Hyderabad");

        assertEquals(1, result.size());
        assertEquals("Hyderabad",
                result.get(0).getLocation());

        verify(facilityRepository)
                .findByLocationContainingIgnoreCase("Hyderabad");
    }

    @Test
    void testGetByStatus() {

        Facility facility = createSampleFacility();

        when(facilityRepository.findByStatus("ACTIVE"))
                .thenReturn(Arrays.asList(facility));

        List<Facility> result =
                facilityService.getByStatus("ACTIVE");

        assertEquals(1, result.size());
        assertEquals("ACTIVE", result.get(0).getStatus());

        verify(facilityRepository).findByStatus("ACTIVE");
    }

    @Test
    void testUpdateFacilitySuccess() {

        Facility existingFacility = createSampleFacility();

        Facility updatedFacility = new Facility(
                "PulseFit Updated",
                "Vijayawada",
                "9999999999",
                "5 AM - 11 PM",
                150,
                "ACTIVE"
        );

        when(facilityRepository.findById(1L))
                .thenReturn(Optional.of(existingFacility));

        when(facilityRepository.save(existingFacility))
                .thenReturn(existingFacility);

        Facility result =
                facilityService.updateFacility(1L, updatedFacility);

        assertEquals("PulseFit Updated",
                result.getFacilityName());

        assertEquals("Vijayawada", result.getLocation());
        assertEquals("9999999999", result.getContact());
        assertEquals("5 AM - 11 PM", result.getOperatingHours());
        assertEquals(150, result.getCapacity());
        assertEquals("ACTIVE", result.getStatus());

        verify(facilityRepository).save(existingFacility);
    }

    @Test
    void testUpdateFacilityNotFound() {

        when(facilityRepository.findById(1L))
                .thenReturn(Optional.empty());

        Facility updatedFacility = createSampleFacility();

        assertThrows(
                FacilityNotFoundException.class,
                () -> facilityService.updateFacility(
                        1L, updatedFacility
                )
        );

        verify(facilityRepository, never())
                .save(any(Facility.class));
    }

    @Test
    void testDeleteFacilitySuccess() {

        Facility facility = createSampleFacility();

        when(facilityRepository.findById(1L))
                .thenReturn(Optional.of(facility));

        facilityService.deleteFacility(1L);

        verify(facilityRepository).delete(facility);
    }

    @Test
    void testDeleteFacilityNotFound() {

        when(facilityRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(
                FacilityNotFoundException.class,
                () -> facilityService.deleteFacility(1L)
        );

        verify(facilityRepository, never())
                .delete(any(Facility.class));
    }
}
