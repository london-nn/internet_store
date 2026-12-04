package com.group.internet_store.service;

import com.group.internet_store.dto.UserLoginRequest;
import com.group.internet_store.dto.UserRegistrationRequest;
import com.group.internet_store.dto.UserResponse;
import com.group.internet_store.entity.User;
import com.group.internet_store.enums.Role;
import com.group.internet_store.exceptions.UsernameAlreadyExists;
import com.group.internet_store.mapper.UserMapper;
import com.group.internet_store.repository.UserRepository;
import com.group.internet_store.security.JwtUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private BCryptPasswordEncoder bCryptPasswordEncoder;

    @Mock
    private JwtUtils jwtUtils;

    @Mock
    private UserMapper userMapper;

    @Mock
    private AuthenticationManager authenticationManager;

    @InjectMocks
    private AuthService authService;

    private User user;
    private UserRegistrationRequest userRegistrationRequest;
    private UserLoginRequest userLoginRequest;
    private UserResponse userResponse;
    private String encryptedPassword;
    private String token;

    @BeforeEach
    void setUp() {
        this.user = User.builder()
                .id(1L)
                .username("username")
                .password("password")
                .email("email")
                .roles(new HashSet<>())
                .build();
        this.userRegistrationRequest = UserRegistrationRequest.builder()
                .username("username")
                .password("password")
                .email("email")
                .build();
        this.userLoginRequest = UserLoginRequest.builder()
                .username("username")
                .password("password")
                .build();
        this.userResponse = UserResponse.builder()
                .username("username")
                .email("email")
                .build();
        this.encryptedPassword = "encryptedPassword";
        this.token = "token";
        SecurityContextHolder.clearContext();
    }

    @Nested
    @DisplayName("Create User Tests")
    class CreateUserTests {
        @Test
        @DisplayName("Create User Success")
        void createUser_Success() {
            when(userRepository.existsUserByUsername(userRegistrationRequest.getUsername())).thenReturn(false);
            when(userMapper.userRegistrationRequestToUser(userRegistrationRequest)).thenReturn(user);
            when(bCryptPasswordEncoder.encode(user.getPassword())).thenReturn(encryptedPassword);
            when(userRepository.save(user)).thenReturn(user);
            when(jwtUtils.generateToken(user.getUsername(),user.getRoles())).thenReturn(token);
            when(userMapper.userToUserResponse(user,token)).thenReturn(userResponse);

            UserResponse result = authService.createUser(userRegistrationRequest);

            assertNotNull(result);
            assertEquals(userResponse,result);
            assertEquals(encryptedPassword, user.getPassword());
            assertTrue(user.getRoles().contains(Role.ROLE_USER));

            verify(userRepository).save(user);
        }
        @Test
        @DisplayName("Create User Already Exists")
        void createUser_AlreadyExists() {
            when(userRepository.existsUserByUsername(userRegistrationRequest.getUsername())).thenReturn(true);

            UsernameAlreadyExists exception = assertThrows(UsernameAlreadyExists.class, () -> authService.createUser(userRegistrationRequest));

            assertEquals("Username: " + userRegistrationRequest.getUsername() + " already exists", exception.getMessage());

            verifyNoMoreInteractions(userRepository);
            verifyNoInteractions(bCryptPasswordEncoder, jwtUtils, userMapper);
        }
    }
    @Nested
    @DisplayName("Login User Tests")
    class LoginUserTests {
        @Test
        @DisplayName("Login User Success")
        void loginUser_Success() {
            Authentication authentication = mock(Authentication.class);
            UserDetails userDetails = mock(UserDetails.class);
            UsernamePasswordAuthenticationToken expectedAuthToken =
                    new UsernamePasswordAuthenticationToken(userLoginRequest.getUsername(), userLoginRequest.getPassword());
            when(authenticationManager.authenticate(expectedAuthToken)).thenReturn(authentication);
            when(authentication.getPrincipal()).thenReturn(userDetails);
            when(jwtUtils.generateToken(userDetails)).thenReturn(token);

            String result = authService.loginUser(userLoginRequest);

            assertNotNull(result);
            assertEquals(token,result);
            assertEquals(authentication, SecurityContextHolder.getContext().getAuthentication());

            verify(authenticationManager).authenticate(expectedAuthToken);
            verify(jwtUtils).generateToken(userDetails);
        }
        @Test
        @DisplayName("Login User Bad Credentials")
        void loginUser_BadCredentials() {
            when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class))).thenThrow(new BadCredentialsException("Bad Credentials"));

            BadCredentialsException exception = assertThrows(BadCredentialsException.class, () -> authService.loginUser(userLoginRequest));

            assertNull(SecurityContextHolder.getContext().getAuthentication());
            assertEquals("Bad Credentials",exception.getMessage());
            verifyNoInteractions(jwtUtils);
        }
    }

}