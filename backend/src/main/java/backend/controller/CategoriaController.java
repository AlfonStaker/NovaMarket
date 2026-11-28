package backend.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import backend.model.Categoria;
import backend.service.CategoriaService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Categorías", description = "Clasificación de productos")
@RestController
@RequestMapping("/api/categorias")
@CrossOrigin(origins = "http://localhost:4200")
public class CategoriaController {

    private final CategoriaService categoriaService;

    public CategoriaController(CategoriaService categoriaService) {
        this.categoriaService = categoriaService;
    }

    // LISTAR TODOS
    @Operation(summary = "Listar categorías",
            description = "ADMINISTRADOR y EMPLEADO.")
    @GetMapping
    public List<Categoria> listarCategorias() {
        return categoriaService.listarCategorias();
    }

    // BUSCAR POR ID
    @Operation(summary = "Buscar categoría por id",
            description = "ADMINISTRADOR y EMPLEADO.")
    @GetMapping("/{id}")
    public Categoria buscarCategoria(@PathVariable int id) {
        return categoriaService.buscarPorId(id);
    }

    // REGISTRAR
    @Operation(summary = "Registrar categoría",
            description = "Solo ADMINISTRADOR.")
    @PostMapping
    public Categoria agregarCategoria(@RequestBody Categoria categoria) {
        return categoriaService.agregarCategoria(categoria);
    }

    // ACTUALIZAR
    @Operation(summary = "Actualizar categoría",
            description = "Solo ADMINISTRADOR.")
    @PutMapping("/{id}")
    public Categoria actualizarCategoria(
            @PathVariable int id,
            @RequestBody Categoria categoria) {

        return categoriaService.actualizarCategoria(id, categoria);
    }

    // ELIMINAR
    @Operation(summary = "Eliminar categoría",
            description = "Solo ADMINISTRADOR.")
    @DeleteMapping("/{id}")
    public boolean eliminarCategoria(@PathVariable int id) {
        return categoriaService.eliminarCategoria(id);
    }
}