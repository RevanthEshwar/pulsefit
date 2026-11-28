
package com.pulsefit.attendance.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import com.pulsefit.attendance.client.FacilityClient;
import com.pulsefit.attendance.client.MemberClient;

import com.pulsefit.attendance.dto.FacilityResponse;
import com.pulsefit.attendance.dto.MemberResponse;

import com.pulsefit.attendance.entity.Attendance;

import com.pulsefit.attendance.exception.AttendanceNotFoundException;
import com.pulsefit.attendance.exception.MemberNotFoundException;
import com.pulsefit.attendance.exception.FacilityNotFoundException;

import com.pulsefit.attendance.repository.AttendanceRepository;

import feign.FeignException;

@ExtendWith(MockitoExtension.class)
class AttendanceServiceTest {

    @Mock
    private AttendanceRepository attendanceRepository;

    @Mock
    private MemberClient memberClient;

    @Mock
    private FacilityClient facilityClient;

    @Mock
    private Authentication authentication;

    @InjectMocks
    private AttendanceService attendanceService;

    private Attendance createAttendance() {

        Attendance attendance = new Attendance();

        attendance.setMemberId(1L);
        attendance.setFacilityId(1L);

        attendance.setCheckInTime(
                LocalDateTime.of(2026, 9, 19, 10, 0)
        );

        return attendance;
    }

    private FeignException.NotFound createNotFoundException() {

        return new FeignException.NotFound(
                "Not found",
                feign.Request.create(
                        feign.Request.HttpMethod.GET,
                        "/test",
                        Collections.emptyMap(),
                        null,
                        null,
                        null
                ),
                null,
                Collections.emptyMap()
        );
    }

    @Test
    void checkIn_shouldSetCheckInTime() {

        Attendance attendance = new Attendance();

        attendance.setMemberId(1L);
        attendance.setFacilityId(1L);

        when(memberClient.getMemberById(1L))
                .thenReturn(new MemberResponse());

        when(facilityClient.getFacilityById(1L))
                .thenReturn(new FacilityResponse());

        when(attendanceRepository.save(any(Attendance.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Attendance result = attendanceService.checkIn(attendance);

        assertNotNull(result.getCheckInTime());
        assertEquals(1L, result.getMemberId());
        assertEquals(1L, result.getFacilityId());

        verify(memberClient).getMemberById(1L);
        verify(facilityClient).getFacilityById(1L);
        verify(attendanceRepository).save(attendance);
    }

    @Test
    void checkIn_shouldKeepExistingCheckInTime() {

        Attendance attendance = createAttendance();

        LocalDateTime time = attendance.getCheckInTime();

        when(memberClient.getMemberById(1L))
                .thenReturn(new MemberResponse());

        when(facilityClient.getFacilityById(1L))
                .thenReturn(new FacilityResponse());

        when(attendanceRepository.save(any(Attendance.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Attendance result = attendanceService.checkIn(attendance);

        assertEquals(time, result.getCheckInTime());

        verify(attendanceRepository).save(attendance);
    }

    @Test
    void checkIn_shouldThrowExceptionWhenMemberNotFound() {

        Attendance attendance = createAttendance();

        when(memberClient.getMemberById(1L))
                .thenThrow(createNotFoundException());

        assertThrows(
                MemberNotFoundException.class,
                () -> attendanceService.checkIn(attendance)
        );

        verify(facilityClient, never())
                .getFacilityById(any());

        verify(attendanceRepository, never())
                .save(any(Attendance.class));
    }

    @Test
    void checkIn_shouldThrowExceptionWhenFacilityNotFound() {

        Attendance attendance = createAttendance();

        when(memberClient.getMemberById(1L))
                .thenReturn(new MemberResponse());

        when(facilityClient.getFacilityById(1L))
                .thenThrow(createNotFoundException());

        assertThrows(
                FacilityNotFoundException.class,
                () -> attendanceService.checkIn(attendance)
        );

        verify(attendanceRepository, never())
                .save(any(Attendance.class));
    }

    @Test
    void checkOut_shouldSetCheckOutTime() {

        Attendance attendance = createAttendance();

        when(attendanceRepository.findById(1L))
                .thenReturn(Optional.of(attendance));

        when(attendanceRepository.save(any(Attendance.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Attendance result = attendanceService.checkOut(1L);

        assertNotNull(result.getCheckOutTime());

        verify(attendanceRepository).findById(1L);
        verify(attendanceRepository).save(attendance);
    }

    @Test
    void checkOut_shouldThrowExceptionWhenAlreadyCheckedOut() {

        Attendance attendance = createAttendance();

        attendance.setCheckOutTime(
                LocalDateTime.of(2026, 9, 19, 18, 0)
        );

        when(attendanceRepository.findById(1L))
                .thenReturn(Optional.of(attendance));

        IllegalStateException exception =
                assertThrows(
                        IllegalStateException.class,
                        () -> attendanceService.checkOut(1L)
                );

        assertEquals(
                "Attendance has already been checked out",
                exception.getMessage()
        );

        verify(attendanceRepository, never())
                .save(any(Attendance.class));
    }

    @Test
    void checkOut_shouldThrowExceptionWhenAttendanceNotFound() {

        when(attendanceRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                AttendanceNotFoundException.class,
                () -> attendanceService.checkOut(99L)
        );

        verify(attendanceRepository, never())
                .save(any(Attendance.class));
    }

    @Test
    void getAllAttendance_shouldReturnAllRecords() {

        Attendance attendance1 = createAttendance();

        Attendance attendance2 = new Attendance();
        attendance2.setMemberId(2L);
        attendance2.setFacilityId(1L);

        when(attendanceRepository.findAll())
                .thenReturn(List.of(attendance1, attendance2));

        List<Attendance> result =
                attendanceService.getAllAttendance();

        assertEquals(2, result.size());

        verify(attendanceRepository).findAll();
    }

    @Test
    void getAttendanceById_shouldReturnOwnAttendance() {

        Attendance attendance = createAttendance();

        when(attendanceRepository.findById(1L))
                .thenReturn(Optional.of(attendance));

        when(authentication.getAuthorities())
                .thenAnswer(invocation ->
                        Collections.singletonList(
                                new SimpleGrantedAuthority("ROLE_USER")
                        )
                );

        when(authentication.getName())
                .thenReturn("memberuser");

        MemberResponse memberResponse = new MemberResponse();
        memberResponse.setMemberId(1L);

        when(memberClient.getMemberByUsername("memberuser"))
                .thenReturn(memberResponse);

        Attendance result =
                attendanceService.getAttendanceById(1L, authentication);

        assertNotNull(result);
        assertEquals(1L, result.getMemberId());

        verify(memberClient).getMemberByUsername("memberuser");
    }

    @Test
    void getAttendanceById_shouldThrowExceptionWhenNotFound() {

        when(attendanceRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                AttendanceNotFoundException.class,
                () -> attendanceService.getAttendanceById(
                        99L, authentication
                )
        );
    }

    @Test
    void getAttendanceById_shouldDenyAccessToAnotherMember() {

        Attendance attendance = createAttendance();

        when(attendanceRepository.findById(1L))
                .thenReturn(Optional.of(attendance));

        when(authentication.getAuthorities())
                .thenAnswer(invocation ->
                        Collections.singletonList(
                                new SimpleGrantedAuthority("ROLE_USER")
                        )
                );

        when(authentication.getName())
                .thenReturn("anotheruser");

        MemberResponse memberResponse = new MemberResponse();
        memberResponse.setMemberId(2L);

        when(memberClient.getMemberByUsername("anotheruser"))
                .thenReturn(memberResponse);

        assertThrows(
                AccessDeniedException.class,
                () -> attendanceService.getAttendanceById(
                        1L, authentication
                )
        );
    }

    @Test
    void getAttendanceById_shouldAllowStaffAccess() {

        Attendance attendance = createAttendance();

        when(attendanceRepository.findById(1L))
                .thenReturn(Optional.of(attendance));

        when(authentication.getAuthorities())
                .thenAnswer(invocation ->
                        Collections.singletonList(
                                new SimpleGrantedAuthority("ROLE_STAFF")
                        )
                );

        Attendance result =
                attendanceService.getAttendanceById(1L, authentication);

        assertNotNull(result);

        verify(memberClient, never())
                .getMemberByUsername(any());
    }

    @Test
    void getAttendanceByMember_shouldReturnOwnRecords() {

        Attendance attendance = createAttendance();

        when(authentication.getAuthorities())
                .thenAnswer(invocation ->
                        Collections.singletonList(
                                new SimpleGrantedAuthority("ROLE_USER")
                        )
                );

        when(authentication.getName())
                .thenReturn("memberuser");

        MemberResponse memberResponse = new MemberResponse();
        memberResponse.setMemberId(1L);

        when(memberClient.getMemberByUsername("memberuser"))
                .thenReturn(memberResponse);

        when(attendanceRepository.findByMemberId(1L))
                .thenReturn(List.of(attendance));

        List<Attendance> result =
                attendanceService.getAttendanceByMember(
                        1L, authentication
                );

        assertEquals(1, result.size());

        verify(attendanceRepository).findByMemberId(1L);
    }

    @Test
    void getAttendanceByMember_shouldDenyAccessToAnotherMember() {

        when(authentication.getAuthorities())
                .thenAnswer(invocation ->
                        Collections.singletonList(
                                new SimpleGrantedAuthority("ROLE_USER")
                        )
                );

        when(authentication.getName())
                .thenReturn("anotheruser");

        MemberResponse memberResponse = new MemberResponse();
        memberResponse.setMemberId(2L);

        when(memberClient.getMemberByUsername("anotheruser"))
                .thenReturn(memberResponse);

        assertThrows(
                AccessDeniedException.class,
                () -> attendanceService.getAttendanceByMember(
                        1L, authentication
                )
        );

        verify(attendanceRepository, never())
                .findByMemberId(any());
    }

    @Test
    void getAttendanceByFacility_shouldReturnRecords() {

        Attendance attendance = createAttendance();

        when(attendanceRepository.findByFacilityId(1L))
                .thenReturn(List.of(attendance));

        List<Attendance> result =
                attendanceService.getAttendanceByFacility(1L);

        assertEquals(1, result.size());
        assertEquals(1L, result.get(0).getFacilityId());

        verify(attendanceRepository).findByFacilityId(1L);
    }

    @Test
    void deleteAttendance_shouldDeleteRecord() {

        Attendance attendance = createAttendance();

        when(attendanceRepository.findById(1L))
                .thenReturn(Optional.of(attendance));

        attendanceService.deleteAttendance(1L);

        verify(attendanceRepository).delete(attendance);
    }

    @Test
    void deleteAttendance_shouldThrowExceptionWhenNotFound() {

        when(attendanceRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                AttendanceNotFoundException.class,
                () -> attendanceService.deleteAttendance(99L)
        );

        verify(attendanceRepository, never())
                .delete(any(Attendance.class));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }
}
