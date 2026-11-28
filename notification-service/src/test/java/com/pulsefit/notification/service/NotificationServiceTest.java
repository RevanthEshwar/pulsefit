
package com.pulsefit.notification.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import com.pulsefit.notification.entity.Notification;
import com.pulsefit.notification.repository.NotificationRepository;
import com.pulsefit.notification.client.MemberClient;
import com.pulsefit.notification.dto.MemberResponse;

import com.pulsefit.notification.exception.MemberNotFoundException;
import com.pulsefit.notification.exception.NotificationNotFoundException;

import feign.FeignException;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private MemberClient memberClient;

    @Mock
    private Authentication authentication;

    @InjectMocks
    private NotificationService notificationService;

    private Notification notification;

    @BeforeEach
    void setUp() {

        notification = new Notification(
                1L,
                "EXPIRY",
                "Your membership will expire in 7 days.",
                "PENDING",
                LocalDateTime.now(),
                null
        );

        notification.setNotificationId(1L);
        notification.setMemberId(1L);
    }

    private void setRole(String role) {

        when(authentication.getAuthorities())
                .thenAnswer(invocation ->
                        Collections.singleton(
                                new SimpleGrantedAuthority(role)
                        )
                );
    }

    private FeignException.NotFound createNotFoundException() {

        return new FeignException.NotFound(
                "Member not found",
                feign.Request.create(
                        feign.Request.HttpMethod.GET,
                        "/api/members",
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
    void createNotificationTest() {

        when(memberClient.getMemberById(1L))
                .thenReturn(new MemberResponse());

        when(notificationRepository.save(notification))
                .thenReturn(notification);

        Notification result =
                notificationService.createNotification(notification);

        assertNotNull(result);
        assertEquals(1L, result.getNotificationId());
        assertEquals("EXPIRY", result.getType());
        assertEquals("PENDING", result.getStatus());

        verify(memberClient).getMemberById(1L);
        verify(notificationRepository).save(notification);
    }

    @Test
    void createNotificationShouldSetDefaultValues() {

        Notification newNotification = new Notification();

        newNotification.setMemberId(1L);
        newNotification.setType("WELCOME");
        newNotification.setMessage("Welcome to PulseFit");

        when(memberClient.getMemberById(1L))
                .thenReturn(new MemberResponse());

        when(notificationRepository.save(any(Notification.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Notification result =
                notificationService.createNotification(newNotification);

        assertNotNull(result.getCreatedAt());
        assertEquals("PENDING", result.getStatus());

        verify(notificationRepository).save(newNotification);
    }

    @Test
    void createNotificationShouldThrowWhenMemberNotFound() {

        when(memberClient.getMemberById(1L))
                .thenThrow(createNotFoundException());

        MemberNotFoundException exception =
                assertThrows(
                        MemberNotFoundException.class,
                        () -> notificationService.createNotification(notification)
                );

        assertEquals("Member not found: 1", exception.getMessage());

        verify(notificationRepository, never())
                .save(any(Notification.class));
    }

    @Test
    void getAllNotificationsTest() {

        when(notificationRepository.findAll())
                .thenReturn(Arrays.asList(notification));

        List<Notification> result =
                notificationService.getAllNotifications();

        assertEquals(1, result.size());
        assertEquals("EXPIRY", result.get(0).getType());

        verify(notificationRepository).findAll();
    }

    @Test
    void getNotificationByIdTest() {

        when(notificationRepository.findById(1L))
                .thenReturn(Optional.of(notification));

        setRole("ROLE_USER");

        when(authentication.getName())
                .thenReturn("memberuser");

        MemberResponse memberResponse = new MemberResponse();
        memberResponse.setMemberId(1L);

        when(memberClient.getMemberByUsername("memberuser"))
                .thenReturn(memberResponse);

        Notification result =
                notificationService.getNotificationById(
                        1L, authentication
                );

        assertNotNull(result);
        assertEquals(1L, result.getNotificationId());

        verify(memberClient).getMemberByUsername("memberuser");
    }

    @Test
    void getNotificationByIdShouldThrowWhenNotFound() {

        when(notificationRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                NotificationNotFoundException.class,
                () -> notificationService.getNotificationById(
                        999L, authentication
                )
        );

        verify(memberClient, never())
                .getMemberByUsername(any());
    }

    @Test
    void getNotificationByIdShouldAllowStaffAccess() {

        when(notificationRepository.findById(1L))
                .thenReturn(Optional.of(notification));

        setRole("ROLE_STAFF");

        Notification result =
                notificationService.getNotificationById(
                        1L, authentication
                );

        assertNotNull(result);

        verify(memberClient, never())
                .getMemberByUsername(any());
    }

    @Test
    void getNotificationByIdShouldDenyAccessToAnotherMember() {

        when(notificationRepository.findById(1L))
                .thenReturn(Optional.of(notification));

        setRole("ROLE_USER");

        when(authentication.getName())
                .thenReturn("anotheruser");

        MemberResponse memberResponse = new MemberResponse();
        memberResponse.setMemberId(2L);

        when(memberClient.getMemberByUsername("anotheruser"))
                .thenReturn(memberResponse);

        assertThrows(
                AccessDeniedException.class,
                () -> notificationService.getNotificationById(
                        1L, authentication
                )
        );
    }

    @Test
    void getNotificationByIdShouldDenyWhenMemberProfileNotFound() {

        when(notificationRepository.findById(1L))
                .thenReturn(Optional.of(notification));

        setRole("ROLE_USER");

        when(authentication.getName())
                .thenReturn("unknownuser");

        when(memberClient.getMemberByUsername("unknownuser"))
                .thenThrow(createNotFoundException());

        assertThrows(
                AccessDeniedException.class,
                () -> notificationService.getNotificationById(
                        1L, authentication
                )
        );
    }

    @Test
    void getNotificationsByMemberTest() {

        setRole("ROLE_USER");

        when(authentication.getName())
                .thenReturn("memberuser");

        MemberResponse memberResponse = new MemberResponse();
        memberResponse.setMemberId(1L);

        when(memberClient.getMemberByUsername("memberuser"))
                .thenReturn(memberResponse);

        when(notificationRepository.findByMemberId(1L))
                .thenReturn(Arrays.asList(notification));

        List<Notification> result =
                notificationService.getNotificationsByMember(
                        1L, authentication
                );

        assertEquals(1, result.size());
        assertEquals(1L, result.get(0).getMemberId());

        verify(notificationRepository).findByMemberId(1L);
    }

    @Test
    void getNotificationsByMemberShouldDenyAccessToAnotherMember() {

        setRole("ROLE_USER");

        when(authentication.getName())
                .thenReturn("anotheruser");

        MemberResponse memberResponse = new MemberResponse();
        memberResponse.setMemberId(2L);

        when(memberClient.getMemberByUsername("anotheruser"))
                .thenReturn(memberResponse);

        assertThrows(
                AccessDeniedException.class,
                () -> notificationService.getNotificationsByMember(
                        1L, authentication
                )
        );

        verify(notificationRepository, never())
                .findByMemberId(any());
    }

    @Test
    void getNotificationsByMemberShouldAllowAdminAccess() {

        setRole("ROLE_ADMIN");

        when(notificationRepository.findByMemberId(1L))
                .thenReturn(Arrays.asList(notification));

        List<Notification> result =
                notificationService.getNotificationsByMember(
                        1L, authentication
                );

        assertEquals(1, result.size());

        verify(memberClient, never())
                .getMemberByUsername(any());
    }

    @Test
    void getNotificationsByStatusTest() {

        when(notificationRepository.findByStatus("PENDING"))
                .thenReturn(Arrays.asList(notification));

        List<Notification> result =
                notificationService.getNotificationsByStatus("PENDING");

        assertEquals(1, result.size());
        assertEquals("PENDING", result.get(0).getStatus());

        verify(notificationRepository).findByStatus("PENDING");
    }

    @Test
    void getNotificationsByTypeTest() {

        when(notificationRepository.findByType("EXPIRY"))
                .thenReturn(Arrays.asList(notification));

        List<Notification> result =
                notificationService.getNotificationsByType("EXPIRY");

        assertEquals(1, result.size());
        assertEquals("EXPIRY", result.get(0).getType());

        verify(notificationRepository).findByType("EXPIRY");
    }

    @Test
    void markAsSentTest() {

        when(notificationRepository.findById(1L))
                .thenReturn(Optional.of(notification));

        when(notificationRepository.save(notification))
                .thenReturn(notification);

        Notification result =
                notificationService.markAsSent(1L);

        assertEquals("SENT", result.getStatus());
        assertNotNull(result.getSentAt());

        verify(notificationRepository).save(notification);
    }

    @Test
    void markAsSentShouldThrowWhenNotFound() {

        when(notificationRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                NotificationNotFoundException.class,
                () -> notificationService.markAsSent(999L)
        );

        verify(notificationRepository, never())
                .save(any(Notification.class));
    }

    @Test
    void deleteNotificationTest() {

        when(notificationRepository.findById(1L))
                .thenReturn(Optional.of(notification));

        notificationService.deleteNotification(1L);

        verify(notificationRepository).delete(notification);
    }

    @Test
    void deleteNotificationShouldThrowWhenNotFound() {

        when(notificationRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                NotificationNotFoundException.class,
                () -> notificationService.deleteNotification(999L)
        );

        verify(notificationRepository, never())
                .delete(any(Notification.class));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }
}
