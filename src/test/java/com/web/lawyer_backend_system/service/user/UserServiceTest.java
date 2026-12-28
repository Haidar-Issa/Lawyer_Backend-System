package com.web.lawyer_backend_system.service.user;

import com.web.lawyer_backend_system.dto.user.UserRequestDto;
import com.web.lawyer_backend_system.dto.user.UserResponseDto;
import com.web.lawyer_backend_system.entity.User;
import com.web.lawyer_backend_system.exception.BadRequestException;
import com.web.lawyer_backend_system.exception.ResourceNotFoundException;
import com.web.lawyer_backend_system.mapper.user.UserMapper;
import com.web.lawyer_backend_system.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private UserMapper userMapper;
    @Mock
    private BCryptPasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    @Test
    void delete_throwsWhenUserMissing() {
        when(userRepository.findByUserId("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.delete("missing"))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(userRepository, never()).deleteByUserId(any());
    }

    @Test
    void delete_deletesWhenUserExists() {
        User existing = User.builder().userId("u-1").email("a@example.com").build();
        when(userRepository.findByUserId("u-1")).thenReturn(Optional.of(existing));

        userService.delete("u-1");

        verify(userRepository).deleteByUserId("u-1");
    }

    @Test
    void create_rejectsDuplicateEmail() {
        UserRequestDto dto = new UserRequestDto();
        dto.setEmail("dup@example.com");
        when(userRepository.existsByEmail("dup@example.com")).thenReturn(true);

        assertThatThrownBy(() -> userService.create(dto))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void update_encodesPasswordWhenProvided() {
        User existing = User.builder()
                .userId("u-1")
                .email("old@example.com")
                .password("old-hash")
                .build();
        UserRequestDto dto = new UserRequestDto();
        dto.setEmail("old@example.com");
        dto.setPassword("NewPass@123");

        UserResponseDto responseDto = new UserResponseDto();
        responseDto.setUserId("u-1");

        when(userRepository.findByUserId("u-1")).thenReturn(Optional.of(existing));
        when(passwordEncoder.encode("NewPass@123")).thenReturn("new-hash");
        when(userRepository.save(existing)).thenReturn(existing);
        when(userMapper.toUserResponseDto(existing)).thenReturn(responseDto);

        UserResponseDto result = userService.update("u-1", dto);

        assertThat(result.getUserId()).isEqualTo("u-1");
        assertThat(existing.getPassword()).isEqualTo("new-hash");
        verify(passwordEncoder).encode("NewPass@123");
    }
}
