
package com.pulsefit.subscription.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.pulsefit.subscription.entity.Subscription;
import com.pulsefit.subscription.entity.MembershipPlan;

import com.pulsefit.subscription.repository.SubscriptionRepository;
import com.pulsefit.subscription.repository.MembershipPlanRepository;

import com.pulsefit.subscription.client.MemberClient;
import com.pulsefit.subscription.client.NotificationClient;

import com.pulsefit.subscription.dto.MemberResponse;
import com.pulsefit.subscription.dto.NotificationRequest;

@ExtendWith(MockitoExtension.class)
class SubscriptionServiceTest {

    @Mock
    private MemberClient memberClient;

    @Mock
    private NotificationClient notificationClient;

    @Mock
    private SubscriptionRepository subscriptionRepository;

    @Mock
    private MembershipPlanRepository membershipPlanRepository;

    @InjectMocks
    private SubscriptionService subscriptionService;

    private MembershipPlan createPlan() {

        MembershipPlan plan = new MembershipPlan();

        plan.setPlanId(1L);
        plan.setDurationMonths(6);

        return plan;
    }

    private Subscription createSubscription() {

        Subscription subscription = new Subscription();

        subscription.setMemberId(1L);
        subscription.setPlanId(1L);

        return subscription;
    }

    @Test
    void createSubscription_shouldSetDefaultValues() {

        Subscription subscription = createSubscription();

        when(memberClient.getMemberById(1L))
                .thenReturn(new MemberResponse());

        when(membershipPlanRepository.findById(1L))
                .thenReturn(Optional.of(createPlan()));

        when(subscriptionRepository.save(any(Subscription.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Subscription result =
                subscriptionService.createSubscription(subscription);

        assertNotNull(result);
        assertNotNull(result.getStartDate());
        assertNotNull(result.getEndDate());

        assertEquals(
                result.getStartDate().plusMonths(6),
                result.getEndDate()
        );

        assertEquals("ACTIVE", result.getStatus());
        assertEquals("PENDING", result.getPaymentStatus());

        verify(memberClient).getMemberById(1L);
        verify(membershipPlanRepository).findById(1L);
        verify(subscriptionRepository).save(subscription);

        verify(notificationClient)
                .createNotification(any(NotificationRequest.class));
    }

    @Test
    void createSubscription_shouldThrowExceptionWhenPlanNotFound() {

        Subscription subscription = createSubscription();
        subscription.setPlanId(999L);

        when(memberClient.getMemberById(1L))
                .thenReturn(new MemberResponse());

        when(membershipPlanRepository.findById(999L))
                .thenReturn(Optional.empty());

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> subscriptionService.createSubscription(subscription)
                );

        assertEquals(
                "Membership plan not found: 999",
                exception.getMessage()
        );

        verify(subscriptionRepository, never())
                .save(any(Subscription.class));
    }

    @Test
    void createSubscription_shouldNotSaveWhenMemberValidationFails() {

        Subscription subscription = createSubscription();

        when(memberClient.getMemberById(1L))
                .thenThrow(new RuntimeException("Member not found"));

        assertThrows(
                RuntimeException.class,
                () -> subscriptionService.createSubscription(subscription)
        );

        verify(membershipPlanRepository, never())
                .findById(anyLong());

        verify(subscriptionRepository, never())
                .save(any(Subscription.class));
    }

    @Test
    void getAllSubscriptions_shouldReturnAllSubscriptions() {

        Subscription subscription1 = createSubscription();

        Subscription subscription2 = new Subscription();
        subscription2.setMemberId(2L);
        subscription2.setPlanId(1L);

        when(subscriptionRepository.findAll())
                .thenReturn(List.of(subscription1, subscription2));

        List<Subscription> result =
                subscriptionService.getAllSubscriptions();

        assertEquals(2, result.size());
        assertEquals(1L, result.get(0).getMemberId());
        assertEquals(2L, result.get(1).getMemberId());

        verify(subscriptionRepository).findAll();
    }

    @Test
    void getSubscriptionById_shouldReturnSubscription() {

        Subscription subscription = createSubscription();

        when(subscriptionRepository.findById(1L))
                .thenReturn(Optional.of(subscription));

        Subscription result =
                subscriptionService.getSubscriptionById(1L);

        assertNotNull(result);
        assertEquals(1L, result.getMemberId());
        assertEquals(1L, result.getPlanId());

        verify(subscriptionRepository).findById(1L);
    }

    @Test
    void getSubscriptionById_shouldThrowExceptionWhenNotFound() {

        when(subscriptionRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                RuntimeException.class,
                () -> subscriptionService.getSubscriptionById(99L)
        );

        verify(subscriptionRepository).findById(99L);
    }

    @Test
    void getSubscriptionsByMember_shouldReturnSubscriptions() {

        Subscription subscription = createSubscription();

        when(subscriptionRepository.findByMemberId(1L))
                .thenReturn(List.of(subscription));

        List<Subscription> result =
                subscriptionService.getSubscriptionsByMember(1L);

        assertEquals(1, result.size());
        assertEquals(1L, result.get(0).getMemberId());

        verify(subscriptionRepository).findByMemberId(1L);
    }

    @Test
    void getSubscriptionsByPlan_shouldReturnSubscriptions() {

        Subscription subscription = createSubscription();

        when(subscriptionRepository.findByPlanId(1L))
                .thenReturn(List.of(subscription));

        List<Subscription> result =
                subscriptionService.getSubscriptionsByPlan(1L);

        assertEquals(1, result.size());
        assertEquals(1L, result.get(0).getPlanId());

        verify(subscriptionRepository).findByPlanId(1L);
    }

    @Test
    void getSubscriptionsByStatus_shouldReturnSubscriptions() {

        Subscription subscription = createSubscription();
        subscription.setStatus("ACTIVE");

        when(subscriptionRepository.findByStatus("ACTIVE"))
                .thenReturn(List.of(subscription));

        List<Subscription> result =
                subscriptionService.getSubscriptionsByStatus("ACTIVE");

        assertEquals(1, result.size());
        assertEquals("ACTIVE", result.get(0).getStatus());

        verify(subscriptionRepository).findByStatus("ACTIVE");
    }

    @Test
    void updateSubscription_shouldUpdateAllFields() {

        Subscription existing = createSubscription();

        existing.setPersonalTrainer(false);

        Subscription updated = new Subscription();

        updated.setMemberId(1L);
        updated.setPlanId(1L);
        updated.setStartDate(LocalDate.of(2026, 9, 17));
        updated.setEndDate(LocalDate.of(2027, 3, 17));
        updated.setStatus("ACTIVE");
        updated.setPersonalTrainer(true);
        updated.setPaymentStatus("PAID");

        when(subscriptionRepository.findById(1L))
                .thenReturn(Optional.of(existing));

        when(subscriptionRepository.save(any(Subscription.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Subscription result =
                subscriptionService.updateSubscription(1L, updated);

        assertEquals(1L, result.getMemberId());
        assertEquals(1L, result.getPlanId());

        assertEquals(
                LocalDate.of(2026, 9, 17),
                result.getStartDate()
        );

        assertEquals(
                LocalDate.of(2027, 3, 17),
                result.getEndDate()
        );

        assertEquals("ACTIVE", result.getStatus());
        assertTrue(result.getPersonalTrainer());
        assertEquals("PAID", result.getPaymentStatus());

        verify(subscriptionRepository).save(existing);
    }

    @Test
    void updateSubscription_shouldThrowExceptionWhenNotFound() {

        when(subscriptionRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                RuntimeException.class,
                () -> subscriptionService.updateSubscription(
                        99L, createSubscription()
                )
        );

        verify(subscriptionRepository, never())
                .save(any(Subscription.class));
    }

    @Test
    void deleteSubscription_shouldDeleteSubscription() {

        Subscription subscription = createSubscription();

        when(subscriptionRepository.findById(1L))
                .thenReturn(Optional.of(subscription));

        subscriptionService.deleteSubscription(1L);

        verify(subscriptionRepository).delete(subscription);
    }

    @Test
    void deleteSubscription_shouldThrowExceptionWhenNotFound() {

        when(subscriptionRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                RuntimeException.class,
                () -> subscriptionService.deleteSubscription(99L)
        );

        verify(subscriptionRepository, never())
                .delete(any(Subscription.class));
    }
}
