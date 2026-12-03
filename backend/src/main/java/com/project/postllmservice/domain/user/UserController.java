package com.project.postllmservice.domain.user;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.project.postllmservice.global.response.ApiResponse;
import com.project.postllmservice.domain.user.dto.UserRequest;
import com.project.postllmservice.domain.user.dto.UserResponse;
import com.project.postllmservice.domain.user.UserService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@RestController 
@RequiredArgsConstructor
@Slf4j 
public class UserController {

    private final UserService userService;

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<UserResponse.DetailDTO>> getUserById(@PathVariable Long id) {

        UserResponse.DetailDTO user = userService.getUserById(id);

        ApiResponse<UserResponse.DetailDTO> response = new ApiResponse<UserResponse.DetailDTO>(true, "조회 성공", user);

        return ResponseEntity.ok(response);
    }

    @PutMapping("/profile")
    public ResponseEntity<ApiResponse<UserResponse.DetailDTO>> updateUser(
        @RequestParam("id") Long id,
        @RequestBody @Valid UserRequest.UpdateDTO request
    ) {
        UserResponse.DetailDTO userResponseDTO = userService.updateUser(id, request);
        ApiResponse<UserResponse.DetailDTO> response = new ApiResponse<UserResponse.DetailDTO>(true, "프로필 조회 성공", userResponseDTO);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUser(
        @PathVariable Long id) {
            userService.deleteUser(id);

            return ResponseEntity.noContent().build();
    }
}
