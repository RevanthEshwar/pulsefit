
package com.pulsefit.member.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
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
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import com.pulsefit.member.entity.Member;
import com.pulsefit.member.exception.MemberNotFoundException;
import com.pulsefit.member.repository.MemberRepository;

@ExtendWith(MockitoExtension.class)
class MemberServiceTest {

    @Mock
    private MemberRepository memberRepository;

    @Mock
    private Authentication authentication;

    @Mock
    private SecurityContext securityContext;

    @InjectMocks
    private MemberService memberService;

    private Member member;

    @BeforeEach
    void setUp() {

        member = new Member(
                "revanth",
                "Revanth",
                "revanth@gmail.com",
                "9876543210",
                "Vijayawada",
                LocalDateTime.now()
        );
    }


private void setAuthentication(String username, String role) {

    SecurityContextHolder.setContext(securityContext);

    when(securityContext.getAuthentication())
            .thenReturn(authentication);

    when(authentication.getName())
            .thenReturn(username);

    when(authentication.getAuthorities())
            .thenAnswer(invocation ->
                    Collections.singletonList(
                            new SimpleGrantedAuthority(role)
                    )
            );
}


    @Test
    void testCreateMemberSuccess() {

        when(memberRepository.existsByEmail("revanth@gmail.com"))
                .thenReturn(false);

        when(memberRepository.save(any(Member.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Member result = memberService.createMember(member);

        assertNotNull(result);
        assertEquals("revanth", result.getUsername());
        assertEquals("Revanth", result.getName());
        assertEquals("revanth@gmail.com", result.getEmail());
        assertNotNull(result.getCreatedAt());

        verify(memberRepository).save(member);
    }

    @Test
    void testCreateMemberDuplicateEmail() {

        when(memberRepository.existsByEmail("revanth@gmail.com"))
                .thenReturn(true);

        assertThrows(
                RuntimeException.class,
                () -> memberService.createMember(member)
        );

        verify(memberRepository, never()).save(any(Member.class));
    }

    @Test
    void testGetAllMembers() {

        when(memberRepository.findAll())
                .thenReturn(List.of(member));

        List<Member> result = memberService.getAllMembers();

        assertEquals(1, result.size());
        assertEquals("Revanth", result.get(0).getName());

        verify(memberRepository).findAll();
    }

    @Test
    void testGetMemberByIdSuccess() {

        setAuthentication("revanth", "ROLE_USER");

        when(memberRepository.findById(1L))
                .thenReturn(Optional.of(member));

        Member result = memberService.getMemberById(1L);

        assertEquals("Revanth", result.getName());
        assertEquals("revanth", result.getUsername());

        verify(memberRepository).findById(1L);
    }

    @Test
    void testGetMemberByIdNotFound() {

        when(memberRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(
                MemberNotFoundException.class,
                () -> memberService.getMemberById(1L)
        );
    }

    @Test
    void testGetMemberByIdAccessDenied() {

        setAuthentication("anotheruser", "ROLE_USER");

        when(memberRepository.findById(1L))
                .thenReturn(Optional.of(member));

        assertThrows(
                AccessDeniedException.class,
                () -> memberService.getMemberById(1L)
        );
    }

    @Test
    void testGetMemberByIdAdminAccess() {

        setAuthentication("admin", "ROLE_ADMIN");

        when(memberRepository.findById(1L))
                .thenReturn(Optional.of(member));

        Member result = memberService.getMemberById(1L);

        assertEquals("Revanth", result.getName());
    }

    @Test
    void testGetMemberByUsername() {

        when(memberRepository.findByUsername("revanth"))
                .thenReturn(Optional.of(member));

        Member result = memberService.getMemberByUsername("revanth");

        assertEquals("Revanth", result.getName());
        verify(memberRepository).findByUsername("revanth");
    }

    @Test
    void testGetMemberByUsernameNotFound() {

        when(memberRepository.findByUsername("unknown"))
                .thenReturn(Optional.empty());

        assertThrows(
                MemberNotFoundException.class,
                () -> memberService.getMemberByUsername("unknown")
        );
    }

    @Test
    void testGetMemberByEmail() {

        when(memberRepository.findByEmail("revanth@gmail.com"))
                .thenReturn(Optional.of(member));

        Member result = memberService.getMemberByEmail("revanth@gmail.com");

        assertEquals("Revanth", result.getName());
        verify(memberRepository).findByEmail("revanth@gmail.com");
    }

    @Test
    void testUpdateMemberSuccess() {

        setAuthentication("revanth", "ROLE_USER");

        when(memberRepository.findById(1L))
                .thenReturn(Optional.of(member));

        Member updatedMember = new Member(
                "revanth",
                "Revanth Updated",
                "updated@gmail.com",
                "9999999999",
                "Hyderabad",
                LocalDateTime.now()
        );

        when(memberRepository.save(any(Member.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Member result = memberService.updateMember(1L, updatedMember);

        assertEquals("Revanth Updated", result.getName());
        assertEquals("updated@gmail.com", result.getEmail());
        assertEquals("9999999999", result.getContact());
        assertEquals("Hyderabad", result.getAddress());

        verify(memberRepository).save(member);
    }

    @Test
    void testUpdateMemberNotFound() {

        when(memberRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(
                MemberNotFoundException.class,
                () -> memberService.updateMember(1L, member)
        );
    }

    @Test
    void testUpdateMemberAccessDenied() {

        setAuthentication("anotheruser", "ROLE_USER");

        when(memberRepository.findById(1L))
                .thenReturn(Optional.of(member));

        assertThrows(
                AccessDeniedException.class,
                () -> memberService.updateMember(1L, member)
        );

        verify(memberRepository, never()).save(any(Member.class));
    }

    @Test
    void testDeleteMemberSuccess() {

        setAuthentication("admin", "ROLE_ADMIN");

        when(memberRepository.findById(1L))
                .thenReturn(Optional.of(member));

        memberService.deleteMember(1L);

        verify(memberRepository).delete(member);
    }
    
    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }
}
