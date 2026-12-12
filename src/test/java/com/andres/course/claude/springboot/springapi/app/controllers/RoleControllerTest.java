package com.andres.course.claude.springboot.springapi.app.controllers;

import com.andres.course.claude.springboot.springapi.app.dto.RoleDto;
import com.andres.course.claude.springboot.springapi.app.exceptions.DuplicateResourceException;
import com.andres.course.claude.springboot.springapi.app.exceptions.OperationNotAllowedException;
import com.andres.course.claude.springboot.springapi.app.models.Permission;
import com.andres.course.claude.springboot.springapi.app.models.Role;
import com.andres.course.claude.springboot.springapi.app.security.JwtService;
import com.andres.course.claude.springboot.springapi.app.security.SecurityTestConfig;
import com.andres.course.claude.springboot.springapi.app.services.RoleService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Set;

import static com.andres.course.claude.springboot.springapi.app.security.TestRequests.accessCookie;
import static com.andres.course.claude.springboot.springapi.app.security.TestRequests.withCsrf;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RoleController.class)
@Import(SecurityTestConfig.class)
@ActiveProfiles("test")
class RoleControllerTest {

    private static final RoleDto SOPORTE = new RoleDto(3L, "SOPORTE", "Consulta clientes",
            Set.of(Permission.CUSTOMERS_READ), false, 2L, null, null);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private RoleService roleService;

    private Cookie admin() {
        return accessCookie(jwtService, "admin@ejemplo.com", Role.ADMIN);
    }

    @Test
    void soloAdminAdministraRoles() throws Exception {
        for (String role : List.of(Role.USER, "SOPORTE")) {
            mockMvc.perform(get("/api/roles").cookie(accessCookie(jwtService, "user@ejemplo.com", role)))
                    .andExpect(status().isForbidden());
        }
        verifyNoInteractions(roleService);
    }

    @Test
    void listaLosRoles() throws Exception {
        when(roleService.findAll()).thenReturn(List.of(SOPORTE));

        mockMvc.perform(get("/api/roles").cookie(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("SOPORTE"))
                .andExpect(jsonPath("$[0].permissions[0]").value("CUSTOMERS_READ"))
                .andExpect(jsonPath("$[0].system").value(false))
                .andExpect(jsonPath("$[0].userCount").value(2));
    }

    @Test
    void creaUnRolEIgnoraLosCamposDeSoloLectura() throws Exception {
        when(roleService.create(any())).thenReturn(SOPORTE);

        mockMvc.perform(withCsrf(post("/api/roles"), admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"id":99,"name":"SOPORTE","permissions":["CUSTOMERS_READ"],"system":true,"userCount":5}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/roles/3"));
        verify(roleService).create(new RoleDto(null, "SOPORTE", null, Set.of(Permission.CUSTOMERS_READ),
                null, null, null, null));
    }

    @Test
    void validaElNombreYLosPermisos() throws Exception {
        mockMvc.perform(withCsrf(post("/api/roles"), admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"soporte técnico","permissions":[]}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.permissions").value("Elige al menos un permiso"));
        verifyNoInteractions(roleService);
    }

    @Test
    void unNombreRepetidoResponde409() throws Exception {
        when(roleService.create(any())).thenThrow(new DuplicateResourceException("Role", "name", "SOPORTE"));

        mockMvc.perform(withCsrf(post("/api/roles"), admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"SOPORTE","permissions":["CUSTOMERS_READ"]}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Recurso duplicado"));
    }

    @Test
    void eliminarUnRolEnUsoResponde409() throws Exception {
        doThrow(new OperationNotAllowedException("El rol 'SOPORTE' está asignado a 2 usuarios"))
                .when(roleService).delete(3L);

        mockMvc.perform(withCsrf(delete("/api/roles/3"), admin()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Operación no permitida"));
    }
}
