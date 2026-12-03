package com.project.postllmservice.domain.user;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.project.postllmservice.global.exception.BusinessException;
import com.project.postllmservice.global.exception.ErrorCode;
import com.project.postllmservice.domain.auth.dto.AuthRequest;
import com.project.postllmservice.domain.user.dto.UserRequest;
import com.project.postllmservice.domain.auth.dto.AuthResponse;
import com.project.postllmservice.domain.user.dto.UserResponse;
import com.project.postllmservice.domain.user.User;
import com.project.postllmservice.domain.user.UserJpaRepository;
import com.project.postllmservice.global.security.jwt.JwtTokenProvider;

import lombok.RequiredArgsConstructor;

@Service 
@RequiredArgsConstructor 
@Transactional(readOnly = true)
public class UserService {
    private final UserJpaRepository userJpaRepository;
    private final PasswordEncoder passwordEncoder; //SecurityConfig에서 등록한 

    private User findUserOrThrow(Long id) {
        return userJpaRepository.findById(id).orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
    }

    public UserResponse.DetailDTO getUserById(Long id) {
        return new UserResponse.DetailDTO(findUserOrThrow(id));
    }

    @Transactional(rollbackFor = Exception.class)
    public UserResponse.DetailDTO updateUser(Long id, UserRequest.UpdateDTO requestDTO) {
        
        User user = findUserOrThrow(id);

        // 이메일 검사. 바꿀 계정의 id와 이메일이 등록된 id가 같으면 중복처리를 배제함.
        userJpaRepository.findByEmail(requestDTO.email()).ifPresent(u -> {
            if (!u.getId().equals(id)) {
                throw new BusinessException(ErrorCode.DUPLICATE_EMAIL);
            }
        });

        // passwordEncoder로 비밀번호 해싱처리
        String encodedPassword = passwordEncoder.encode(requestDTO.password());
        
        user.update(requestDTO.nickname(), 
                requestDTO.email(),
                encodedPassword,
                requestDTO.profile());

        return getUserById(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteUser(Long id) {
        User user = findUserOrThrow(id);

        userJpaRepository.delete(user);
    }

}
