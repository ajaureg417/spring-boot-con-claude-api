package com.andres.course.claude.springboot.springapi.app.services;

import com.andres.course.claude.springboot.springapi.app.dto.RoleDto;
import com.andres.course.claude.springboot.springapi.app.exceptions.DuplicateResourceException;
import com.andres.course.claude.springboot.springapi.app.exceptions.OperationNotAllowedException;
import com.andres.course.claude.springboot.springapi.app.mappers.RoleMapper;
import com.andres.course.claude.springboot.springapi.app.models.Permission;
import com.andres.course.claude.springboot.springapi.app.models.Role;
import com.andres.course.claude.springboot.springapi.app.repositories.RoleRepository;
import com.andres.course.claude.springboot.springapi.app.repositories.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** Reglas de RoleServiceImpl (roles del sistema, en uso y permisos), sin base de datos. */
@ExtendWith(MockitoExtension.class)
class RoleServiceImplTest {

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private RefreshTokenService refreshTokenService;

    private RoleServiceImpl roleService;

    @BeforeEach
    void setUp() {
        roleService = new RoleServiceImpl(roleRepository, userRepository, new RoleMapper(), refreshTokenService);
    }

    private void found(String name, boolean system, Permission... permissions) {
        Role role = new Role();
        role.setId(3L);
        role.setName(name);
        role.setSystemRole(system);
        role.setPermissions(Set.of(permissions));
        when(roleRepository.findById(3L)).thenReturn(Optional.of(role));
    }

    private static RoleDto dto(String name, String description, Permission... permissions) {
        return new RoleDto(null, name, description, Set.of(permissions), null, null, null, null);
    }

    @Test
    void escribirIncluyeLeer() {
        when(roleRepository.save(any(Role.class))).thenAnswer(invocation -> invocation.getArgument(0));

        RoleDto created = roleService.create(dto("SOPORTE", " ", Permission.CUSTOMERS_WRITE));

        assertThat(created.permissions())
                .containsExactlyInAnyOrder(Permission.CUSTOMERS_READ, Permission.CUSTOMERS_WRITE);
        assertThat(created.description()).isNull();
        assertThat(created.system()).isFalse();
        assertThat(created.userCount()).isZero();
    }

    @Test
    void noAceptaNombresRepetidos() {
        when(roleRepository.existsByName("SOPORTE")).thenReturn(true);

        assertThatThrownBy(() -> roleService.create(dto("SOPORTE", null, Permission.CUSTOMERS_READ)))
                .isInstanceOf(DuplicateResourceException.class);
        verify(roleRepository, never()).save(any(Role.class));
    }

    @Test
    void losRolesDelSistemaNoSeEditanNiSeEliminan() {
        found(Role.USER, true, Permission.CUSTOMERS_READ);

        assertThatThrownBy(() -> roleService.update(3L, dto(Role.USER, null, Permission.CUSTOMERS_WRITE)))
                .isInstanceOf(OperationNotAllowedException.class);
        assertThatThrownBy(() -> roleService.delete(3L)).isInstanceOf(OperationNotAllowedException.class);
        verify(roleRepository, never()).saveAndFlush(any(Role.class));
        verify(roleRepository, never()).delete(any(Role.class));
    }

    @Test
    void cambiarLosPermisosCierraLasSesionesDeSusUsuarios() {
        found("SOPORTE", false, Permission.CUSTOMERS_READ);

        RoleDto updated = roleService.update(3L, dto("SOPORTE", null, Permission.INVOICES_READ));

        assertThat(updated.permissions()).containsExactly(Permission.INVOICES_READ);
        assertThat(updated.updatedAt()).isNotNull();
        verify(refreshTokenService).revokeAllByRole("SOPORTE");
    }

    @Test
    void cambiarSoloLaDescripcionNoCierraSesiones() {
        found("SOPORTE", false, Permission.CUSTOMERS_READ);

        RoleDto updated = roleService.update(3L, dto("SOPORTE", "Consulta clientes", Permission.CUSTOMERS_READ));

        assertThat(updated.description()).isEqualTo("Consulta clientes");
        verifyNoInteractions(refreshTokenService);
    }

    @Test
    void elNombreNoSePuedeCambiar() {
        found("SOPORTE", false, Permission.CUSTOMERS_READ);

        assertThatThrownBy(() -> roleService.update(3L, dto("OTRO", null, Permission.CUSTOMERS_READ)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void unRolEnUsoNoSeEliminaEIndicaCuantosUsuariosLoTienen() {
        found("SOPORTE", false, Permission.CUSTOMERS_READ);
        when(userRepository.countByRole("SOPORTE")).thenReturn(2L);

        assertThatThrownBy(() -> roleService.delete(3L))
                .isInstanceOf(OperationNotAllowedException.class)
                .hasMessageContaining("2 usuarios");
        verify(roleRepository, never()).delete(any(Role.class));
    }

    @Test
    void unRolSinUsuariosSeElimina() {
        found("SOPORTE", false, Permission.CUSTOMERS_READ);

        roleService.delete(3L);

        verify(roleRepository).delete(any(Role.class));
    }

    @Test
    void adminTieneTodosLosPermisosAunqueFaltenEnLaBase() {
        found(Role.ADMIN, true);

        assertThat(roleService.findById(3L).permissions()).containsExactlyInAnyOrder(Permission.values());
    }
}
