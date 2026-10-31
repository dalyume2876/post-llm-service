package com.project.postllmservice.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.project.postllmservice.common.exception.BusinessException;
import com.project.postllmservice.common.exception.ErrorCode;
import com.project.postllmservice.dto.request.LoginUserRequestDTO;
import com.project.postllmservice.dto.request.RegisterUserRequestDTO;
import com.project.postllmservice.dto.request.UpdateUserInfoRequestDTO;
import com.project.postllmservice.dto.response.LoginUserResponseDTO;
import com.project.postllmservice.dto.response.UserResponseDTO;
import com.project.postllmservice.entity.User;
import com.project.postllmservice.repository.UserJpaRepository;
import com.project.postllmservice.security.jwt.JwtTokenProvider;

import lombok.RequiredArgsConstructor;

@Service 
@RequiredArgsConstructor 
@Transactional(readOnly = true)
public class UserService {
    private final UserJpaRepository userJpaRepository;
    private final PasswordEncoder passwordEncoder; //SecurityConfig에서 등록한 PasswordEncoder 빈을 호출
    private final JwtTokenProvider jwtTokenProvider;

    private User findUserOrThrow(Long id) {
        return userJpaRepository.findById(id).orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
    }

    public UserResponseDTO getUserById(Long id) {
        return UserResponseDTO.from(findUserOrThrow(id));
    }

    @Transactional(rollbackFor = Exception.class)
    public void addUser(RegisterUserRequestDTO requestDTO) {
        
        String encodedPassword = passwordEncoder.encode(requestDTO.getPassword());

        // UserId 검사.
        userJpaRepository.findByUserId(requestDTO.getUserId()).ifPresent(u -> {
            throw new BusinessException(ErrorCode.DUPLICATE_USER_ID);
        });

        // 이메일 검사
        userJpaRepository.findByEmail(requestDTO.getEmail()).ifPresent(u -> {
            throw new BusinessException(ErrorCode.DUPLICATE_EMAIL);
        });      
        
        User user = requestDTO.toEntity(encodedPassword);

        userJpaRepository.save(user);
    }

    public LoginUserResponseDTO loginUser(LoginUserRequestDTO requestDTO) {
        // id검사
        User user = userJpaRepository.findByUserId(requestDTO.getUserId()).orElseThrow(() -> new BusinessException(ErrorCode.INVALID_CREDENTIALS));

        if (!passwordEncoder.matches(
            requestDTO.getPassword(), user.getPassword())) {
            throw new BusinessException(ErrorCode.INVALID_CREDENTIALS);
        }

        String token = jwtTokenProvider.createAccessToken(user.getId());

        return new LoginUserResponseDTO(token);
    }

    @Transactional(rollbackFor = Exception.class)
    public UserResponseDTO updateUser(Long id, UpdateUserInfoRequestDTO requestDTO) {
        // TODO 계정 업데이트때, passwordEncoder 적용하기
        
        User user = findUserOrThrow(id);

        // 이메일 검사. 바꿀 계정의 id와 이메일이 등록된 id가 같으면 중복처리를 배제함.
        userJpaRepository.findByEmail(requestDTO.getEmail()).ifPresent(u -> {
            if (!u.getId().equals(id)) {
                throw new BusinessException(ErrorCode.DUPLICATE_EMAIL);
            }
        });
        
        user.update(requestDTO.getNickname(), 
                requestDTO.getEmail(),
                requestDTO.getPassword(),
                requestDTO.getProfile());

        return getUserById(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteUser(Long id) {
        User user = findUserOrThrow(id);

        userJpaRepository.delete(user);
    }

}
