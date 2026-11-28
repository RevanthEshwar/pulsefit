
package com.pulsefit.auth.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.pulsefit.auth.dto.AuthResponse;
import com.pulsefit.auth.dto.LoginRequest;
import com.pulsefit.auth.dto.LoginResponse;
import com.pulsefit.auth.dto.RegisterRequest;

import com.pulsefit.auth.entity.User;
import com.pulsefit.auth.service.AuthService;

import com.pulsefit.auth.exception.UserAlreadyExistsException;
import com.pulsefit.auth.exception.InvalidCredentialsException;

import java.time.LocalDateTime;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private AuthService authService;

    @InjectMocks
    private AuthController authController;

    @Test
    void testRegisterSuccess() {

        RegisterRequest request = new RegisterRequest();

        request.setUsername("revanth");
        request.setEmail("revanth@gmail.com");
        request.setPassword("password123");

        User user = new User(
                "revanth",
                "revanth@gmail.com",
                "encodedPassword",
                "USER",
                LocalDateTime.now()
        );

        when(authService.register(
                "revanth",
                "revanth@gmail.com",
                "password123"
        )).thenReturn(user);

        ResponseEntity<AuthResponse> response =
                authController.register(request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(
                "User registered successfully",
                response.getBody().getMessage()
        );
        assertEquals(
                "revanth",
                response.getBody().getUsername()
        );
        assertEquals(
                "USER",
                response.getBody().getRole()
        );

        verify(authService).register(
                "revanth",
                "revanth@gmail.com",
                "password123"
        );
    }

    @Test
    void testLoginSuccess() {

        LoginRequest request = new LoginRequest();

        request.setUsername("revanth");
        request.setPassword("password123");

        User user = new User(
                "revanth",
                "revanth@gmail.com",
                "encodedPassword",
                "USER",
                LocalDateTime.now()
        );

        when(authService.login("revanth", "password123"))
                .thenReturn("mock-jwt-token");

        when(authService.getUserByUsername("revanth"))
                .thenReturn(user);

        ResponseEntity<LoginResponse> response =
                authController.login(request);

        assertEquals(HttpStatus.OK, response.getStatusCode());

        assertEquals(
                "Login successful",
                response.getBody().getMessage()
        );

        assertEquals(
                "mock-jwt-token",
                response.getBody().getToken()
        );

        assertEquals(
                "revanth",
                response.getBody().getUsername()
        );

        assertEquals(
                "USER",
                response.getBody().getRole()
        );

        verify(authService).login("revanth", "password123");
        verify(authService).getUserByUsername("revanth");
    }

    @Test
    void testAdminEndpoint() {

        ResponseEntity<String> response =
                authController.adminTest();

        assertEquals(HttpStatus.OK, response.getStatusCode());

        assertEquals(
                "ADMIN authorization is working",
                response.getBody()
        );
    }

    @Test
    void testJwtEndpoint() {

        ResponseEntity<String> response =
                authController.test();

        assertEquals(HttpStatus.OK, response.getStatusCode());

        assertEquals(
                "JWT authentication is working",
                response.getBody()
        );
    }

    @Test
    void testDuplicateUsernameException() {

        UserAlreadyExistsException exception =
                new UserAlreadyExistsException(
                        "Username already exists"
                );

        ResponseEntity<AuthResponse> response =
                authController.handleUserAlreadyExists(exception);

        assertEquals(
                HttpStatus.CONFLICT,
                response.getStatusCode()
        );

        assertEquals(
                "Username already exists",
                response.getBody().getMessage()
        );
    }

    @Test
    void testInvalidCredentialsException() {

        InvalidCredentialsException exception =
                new InvalidCredentialsException(
                        "Invalid username or password"
                );

        ResponseEntity<AuthResponse> response =
                authController.handleInvalidCredentials(exception);

        assertEquals(
                HttpStatus.UNAUTHORIZED,
                response.getStatusCode()
        );

        assertEquals(
                "Invalid username or password",
                response.getBody().getMessage()
        );
    }
}
