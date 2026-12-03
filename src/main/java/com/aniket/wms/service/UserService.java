package com.aniket.wms.service;

import com.aniket.wms.domain.entity.User;
import com.aniket.wms.domain.exception.ResourceNotFoundException;
import com.aniket.wms.dto.request.UpdateUserRoleRequest;
import com.aniket.wms.dto.response.UserResponse;
import com.aniket.wms.mapper.UserMapper;
import com.aniket.wms.repository.UserRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UserService {

    private final UserRepository users;
    private final UserMapper userMapper;

    public UserService(UserRepository users, UserMapper userMapper) {
        this.users = users;
        this.userMapper = userMapper;
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getAll() {
        return users.findAll(Sort.by(Sort.Direction.ASC, "id"))
                .stream().map(userMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public UserResponse getById(Long id) {
        return userMapper.toResponse(loadUser(id));
    }

    @Transactional
    public UserResponse updateRole(Long id, UpdateUserRoleRequest request) {
        User user = loadUser(id);
        user.changeRole(request.role());
        return userMapper.toResponse(users.save(user));
    }

    @Transactional
    public UserResponse deactivate(Long id) {
        User user = loadUser(id);
        user.deactivate();
        return userMapper.toResponse(users.save(user));
    }

    private User loadUser(Long id) {
        return users.findById(id).orElseThrow(() -> new ResourceNotFoundException("User not found for id: " + id));
    }
}
