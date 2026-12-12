package com.andres.course.claude.springboot.springapi.app.security;

import com.andres.course.claude.springboot.springapi.app.models.Permission;
import com.andres.course.claude.springboot.springapi.app.models.Role;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;

import static com.andres.course.claude.springboot.springapi.app.security.TestRequests.accessCookie;
import static com.andres.course.claude.springboot.springapi.app.security.TestRequests.withCsrf;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Qué puede hacer cada permiso, sin los controllers reales: solo importan las reglas de SecurityConfig. */
@WebMvcTest(AccessRulesTest.AnyController.class)
@Import({SecurityTestConfig.class, AccessRulesTest.AnyController.class})
@ActiveProfiles("test")
class AccessRulesTest {

    @RestController
    static class AnyController {
        @RequestMapping("/api/{*path}")
        void ok() {
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    private Cookie with(Permission... permissions) {
        return accessCookie(jwtService, "soporte@ejemplo.com", "SOPORTE", Set.of(permissions));
    }

    private void expect(int status, HttpMethod method, String path, Cookie cookie) throws Exception {
        mockMvc.perform(withCsrf(request(method, path), cookie)).andExpect(status().is(status));
    }

    @Test
    void leerClientesNoPermiteEscribirlosNiVerFacturas() throws Exception {
        Cookie cookie = with(Permission.CUSTOMERS_READ);

        expect(200, GET, "/api/customers", cookie);
        expect(200, GET, "/api/customers/1", cookie);
        expect(403, POST, "/api/customers", cookie);
        expect(403, PUT, "/api/customers/1", cookie);
        expect(403, DELETE, "/api/customers/1", cookie);
        expect(403, GET, "/api/invoices", cookie);
    }

    @Test
    void cadaPermisoSoloAbreSuRecurso() throws Exception {
        Cookie cookie = with(Permission.INVOICES_READ, Permission.INVOICES_WRITE);

        expect(200, GET, "/api/invoices/stats", cookie);
        expect(200, POST, "/api/invoices", cookie);
        expect(403, GET, "/api/customers", cookie);
        expect(403, POST, "/api/customers", cookie);
    }

    @Test
    void ningunPermisoAbreUsuariosNiRoles() throws Exception {
        Cookie cookie = with(Permission.values());

        expect(403, GET, "/api/users", cookie);
        expect(403, GET, "/api/roles", cookie);
        expect(403, POST, "/api/roles", cookie);
    }

    @Test
    void adminAccedeATodo() throws Exception {
        Cookie cookie = accessCookie(jwtService, "admin@ejemplo.com", Role.ADMIN);

        expect(200, DELETE, "/api/customers/1", cookie);
        expect(200, DELETE, "/api/invoices/1", cookie);
        expect(200, GET, "/api/users", cookie);
        expect(200, POST, "/api/roles", cookie);
    }
}
