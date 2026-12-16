package com.example.empleados.service;

import com.example.empleados.dto.EmpleadoRequest;
import com.example.empleados.dto.EmpleadoResponse;
import com.example.empleados.dto.PageResponse;
import com.example.empleados.exception.EmailDuplicadoException;
import com.example.empleados.exception.ParametroInvalidoException;
import com.example.empleados.exception.RecursoNoEncontradoException;
import com.example.empleados.model.Empleado;
import com.example.empleados.repository.EmpleadoRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Service
public class EmpleadoService {

    private static final Logger log = LoggerFactory.getLogger(EmpleadoService.class);

    // Solo se permite ordenar por estas columnas
    private static final Set<String> CAMPOS_ORDEN =
            Set.of("id", "nombre", "apellido", "email", "departamento", "salario", "fechaIngreso");

    private final EmpleadoRepository repository;

    public EmpleadoService(EmpleadoRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public PageResponse<EmpleadoResponse> listar(String departamento, Pageable pageable) {
        Pageable seguro = validarOrden(pageable);
        Page<Empleado> pagina = (departamento == null || departamento.isBlank())
                ? repository.findAll(seguro)
                : repository.findByDepartamentoIgnoreCase(departamento.trim(), seguro);
        return PageResponse.from(pagina.map(EmpleadoResponse::from));
    }

    @Transactional(readOnly = true)
    public EmpleadoResponse obtener(Long id) {
        return EmpleadoResponse.from(buscar(id));
    }

    @Transactional
    public EmpleadoResponse crear(EmpleadoRequest request) {
        if (repository.existsByEmailIgnoreCase(request.email())) {
            throw new EmailDuplicadoException(request.email());
        }
        Empleado empleado = new Empleado();
        aplicar(empleado, request);
        Empleado guardado = repository.save(empleado);
        log.info("Empleado creado id={}", guardado.getId());
        return EmpleadoResponse.from(guardado);
    }

    @Transactional
    public EmpleadoResponse actualizar(Long id, EmpleadoRequest request) {
        Empleado empleado = buscar(id);
        if (repository.existsByEmailIgnoreCaseAndIdNot(request.email(), id)) {
            throw new EmailDuplicadoException(request.email());
        }
        aplicar(empleado, request);
        log.info("Empleado actualizado id={}", id);
        return EmpleadoResponse.from(repository.save(empleado));
    }

    @Transactional
    public void eliminar(Long id) {
        repository.delete(buscar(id));
        log.info("Empleado eliminado id={}", id);
    }

    private Empleado buscar(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Empleado", id));
    }

    private void aplicar(Empleado e, EmpleadoRequest r) {
        e.setNombre(r.nombre().trim());
        e.setApellido(r.apellido().trim());
        e.setEmail(r.email().trim().toLowerCase());
        e.setDepartamento(r.departamento().trim());
        e.setSalario(r.salario());
        e.setFechaIngreso(r.fechaIngreso());
    }

    private Pageable validarOrden(Pageable pageable) {
        for (Sort.Order o : pageable.getSort()) {
            if (!CAMPOS_ORDEN.contains(o.getProperty())) {
                throw new ParametroInvalidoException(
                        "Campo de orden no permitido: " + o.getProperty() + ". Permitidos: " + CAMPOS_ORDEN);
            }
        }
        Sort sort = pageable.getSort();
        // Desempate por id para que las paginas no repitan ni pierdan filas
        if (sort.getOrderFor("id") == null) {
            sort = sort.and(Sort.by("id"));
        }
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort);
    }
}
