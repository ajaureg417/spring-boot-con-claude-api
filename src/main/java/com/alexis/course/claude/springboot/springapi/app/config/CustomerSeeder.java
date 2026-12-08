package com.alexis.course.claude.springboot.springapi.app.config;

import com.alexis.course.claude.springboot.springapi.app.dto.CustomerDto;
import com.alexis.course.claude.springboot.springapi.app.services.CustomerService;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Carga 20 clientes de ejemplo al arrancar, solo si la tabla customers está vacía.
 * Usa el servicio, así que pasa por las mismas reglas que la API (email único, auditoría).
 * Se desactiva con app.seed.enabled=false (variable SEED_ENABLED en el .env).
 */
@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
public class CustomerSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(CustomerSeeder.class);

    private static final List<CustomerDto> CUSTOMERS = List.of(
            customer("Ana", "Pérez", "ana.perez@example.com", "+56 9 1111 0001", "Av. Providencia 1234, Santiago"),
            customer("Carlos", "González", "carlos.gonzalez@example.com", "+56 9 1111 0002", "Calle Merced 456, Santiago"),
            customer("María", "Rodríguez", "maria.rodriguez@example.com", "+56 9 1111 0003", "Av. Libertad 789, Viña del Mar"),
            customer("Juan", "Martínez", "juan.martinez@example.com", "+56 9 1111 0004", "Calle Prat 321, Valparaíso"),
            customer("Lucía", "López", "lucia.lopez@example.com", "+56 9 1111 0005", "Av. O'Higgins 654, Concepción"),
            customer("Pedro", "Sánchez", "pedro.sanchez@example.com", "+56 9 1111 0006", "Calle Colón 987, Talcahuano"),
            customer("Sofía", "Ramírez", "sofia.ramirez@example.com", "+56 9 1111 0007", "Av. Alemania 147, Temuco"),
            customer("Diego", "Torres", "diego.torres@example.com", "+56 9 1111 0008", "Calle Picarte 258, Valdivia"),
            customer("Valentina", "Flores", "valentina.flores@example.com", "+56 9 1111 0009", "Av. Angamos 369, Antofagasta"),
            customer("Matías", "Rivera", "matias.rivera@example.com", "+56 9 1111 0010", "Calle Baquedano 741, Iquique"),
            customer("Camila", "Gómez", "camila.gomez@example.com", "+56 9 1111 0011", "Av. Balmaceda 852, La Serena"),
            customer("Sebastián", "Díaz", "sebastian.diaz@example.com", "+56 9 1111 0012", "Calle Cochrane 963, Coquimbo"),
            customer("Isabella", "Morales", "isabella.morales@example.com", "+56 9 1111 0013", "Av. Brasil 159, Rancagua"),
            customer("Benjamín", "Herrera", "benjamin.herrera@example.com", "+56 9 1111 0014", "Calle 1 Sur 753, Talca"),
            customer("Martina", "Castillo", "martina.castillo@example.com", "+56 9 1111 0015", "Av. Collín 486, Chillán"),
            customer("Tomás", "Vargas", "tomas.vargas@example.com", "+56 9 1111 0016", "Calle Ramírez 297, Osorno"),
            customer("Antonia", "Muñoz", "antonia.munoz@example.com", "+56 9 1111 0017", "Av. Diego Portales 618, Puerto Montt"),
            customer("Nicolás", "Rojas", "nicolas.rojas@example.com", "+56 9 1111 0018", "Calle Bories 529, Punta Arenas"),
            customer("Florencia", "Navarro", "florencia.navarro@example.com", "+56 9 1111 0019", "Av. 21 de Mayo 374, Arica"),
            customer("Joaquín", "Silva", "joaquin.silva@example.com", "+56 9 1111 0020", "Calle Chacabuco 185, Los Ángeles"));

    private final CustomerService service;

    public CustomerSeeder(CustomerService service) {
        this.service = service;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!service.findAll().isEmpty()) {
            log.info("Seed de clientes omitido: la tabla customers ya tiene datos");
            return;
        }
        CUSTOMERS.forEach(service::create);
        log.info("Seed de clientes: {} clientes de ejemplo creados", CUSTOMERS.size());
    }

    private static CustomerDto customer(String name, String lastName, String email, String phone, String address) {
        return new CustomerDto(null, name, lastName, email, phone, address);
    }
}
