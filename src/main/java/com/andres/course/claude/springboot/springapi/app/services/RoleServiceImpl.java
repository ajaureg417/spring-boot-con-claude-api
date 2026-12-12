package com.andres.course.claude.springboot.springapi.app.services;

import com.andres.course.claude.springboot.springapi.app.dto.RoleDto;
import com.andres.course.claude.springboot.springapi.app.exceptions.DuplicateResourceException;
import com.andres.course.claude.springboot.springapi.app.exceptions.OperationNotAllowedException;
import com.andres.course.claude.springboot.springapi.app.exceptions.ResourceNotFoundException;
import com.andres.course.claude.springboot.springapi.app.mappers.RoleMapper;
import com.andres.course.claude.springboot.springapi.app.models.Permission;
import com.andres.course.claude.springboot.springapi.app.models.Role;
import com.andres.course.claude.springboot.springapi.app.repositories.RoleRepository;
import com.andres.course.claude.springboot.springapi.app.repositories.UserRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class RoleServiceImpl implements RoleService {

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final RoleMapper roleMapper;
    private final RefreshTokenService refreshTokenService;

    public RoleServiceImpl(RoleRepository roleRepository, UserRepository userRepository, RoleMapper roleMapper,
                           RefreshTokenService refreshTokenService) {
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.roleMapper = roleMapper;
        this.refreshTokenService = refreshTokenService;
    }

    @Override
    @Transactional(readOnly = true)
    public List<RoleDto> findAll() {
        Map<String, Long> userCounts = userRepository.countByRole().stream()
                .collect(Collectors.toMap(UserRepository.RoleCount::getRole, UserRepository.RoleCount::getTotal));
        return roleRepository.findAll(Sort.by("name")).stream()
                .map(role -> roleMapper.toDto(role, userCounts.getOrDefault(role.getName(), 0L)))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public RoleDto findById(Long id) {
        return toDto(getOrThrow(id));
    }

    @Override
    @Transactional
    public RoleDto create(RoleDto dto) {
        if (roleRepository.existsByName(dto.name())) {
            throw new DuplicateResourceException("Role", "name", dto.name());
        }
        return roleMapper.toDto(roleRepository.save(roleMapper.toEntity(dto)), 0);
    }

    @Override
    @Transactional
    public RoleDto update(Long id, RoleDto dto) {
        Role entity = getEditableOrThrow(id);
        if (!entity.getName().equals(dto.name())) {
            // Está en users.role y en los tokens vigentes.
            throw new IllegalArgumentException("El nombre de un rol no se puede cambiar");
        }
        Set<Permission> previous = entity.getGrantedPermissions();
        roleMapper.updateEntity(dto, entity);
        // A mano: si solo cambian los permisos, que están en otra tabla, @PreUpdate no se ejecuta.
        entity.setUpdatedAt(LocalDateTime.now());
        roleRepository.saveAndFlush(entity);

        // Los permisos viajan en el token: sin sesión que renovar, los nuevos aplican al volver a entrar
        // y los viejos duran, como máximo, lo que le quede al access token (15 min).
        if (!previous.equals(entity.getGrantedPermissions())) {
            refreshTokenService.revokeAllByRole(entity.getName());
        }
        return toDto(entity);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Role entity = getEditableOrThrow(id);
        long users = userRepository.countByRole(entity.getName());
        if (users > 0) {
            throw new OperationNotAllowedException("El rol '" + entity.getName() + "' está asignado a " + users
                    + (users == 1 ? " usuario" : " usuarios") + ": asígnale otro rol antes de eliminarlo");
        }
        roleRepository.delete(entity);
    }

    private RoleDto toDto(Role entity) {
        return roleMapper.toDto(entity, userRepository.countByRole(entity.getName()));
    }

    private Role getEditableOrThrow(Long id) {
        Role entity = getOrThrow(id);
        if (entity.isSystemRole()) {
            throw new OperationNotAllowedException("Los roles del sistema no se pueden modificar ni eliminar");
        }
        return entity;
    }

    private Role getOrThrow(Long id) {
        return roleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Role", id));
    }
}
