package backend.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import backend.model.Proveedor;
import backend.service.ProveedorService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Proveedores", description = "Proveedores de mercadería (solo ADMINISTRADOR)")
@RestController
@RequestMapping("/api/proveedores")
@CrossOrigin(origins = "http://localhost:4200")
public class ProveedorController {

    private final ProveedorService proveedorService;

    public ProveedorController(ProveedorService proveedorService) {
        this.proveedorService = proveedorService;
    }

    @Operation(summary = "Listar proveedores",
            description = "Solo ADMINISTRADOR.")
    @GetMapping
    public List<Proveedor> listarProveedores() {
        return proveedorService.listarProveedores();
    }

    @Operation(summary = "Buscar proveedor por id",
            description = "Solo ADMINISTRADOR.")
    @GetMapping("/{id}")
    public Proveedor buscarProveedor(@PathVariable int id) {
        return proveedorService.buscarPorId(id);
    }

    @Operation(summary = "Registrar proveedor",
            description = "Solo ADMINISTRADOR.")
    @PostMapping
    public Proveedor agregarProveedor(@RequestBody Proveedor proveedor) {
        return proveedorService.agregarProveedor(proveedor);
    }

    @Operation(summary = "Actualizar proveedor",
            description = "Solo ADMINISTRADOR.")
    @PutMapping("/{id}")
    public Proveedor actualizarProveedor(@PathVariable int id, @RequestBody Proveedor proveedor) {
        return proveedorService.actualizarProveedor(id, proveedor);
    }

    @Operation(summary = "Eliminar proveedor",
            description = "Solo ADMINISTRADOR.")
    @DeleteMapping("/{id}")
    public boolean eliminarProveedor(@PathVariable int id) {
        return proveedorService.eliminarProveedor(id);
    }
}