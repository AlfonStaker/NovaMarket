package backend.service;

import backend.model.Categoria;
import backend.repository.CategoriaRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;

    public CategoriaService(CategoriaRepository categoriaRepository) {
        this.categoriaRepository = categoriaRepository;
    }

    // LISTAR TODAS
    public List<Categoria> listarCategorias() {
        return categoriaRepository.findAll(
                Sort.by(Sort.Direction.ASC, "id")
        );
    }

    // BUSCAR POR ID
    public Categoria buscarPorId(int id) {
        return categoriaRepository.findById(id).orElse(null);
    }

    // REGISTRAR
    public Categoria agregarCategoria(Categoria categoria) {
        categoria.setId(null);
        return categoriaRepository.save(categoria);
    }

    // ACTUALIZAR
    public Categoria actualizarCategoria(
            int id, Categoria categoriaActualizada) {

        Categoria categoria = buscarPorId(id);

        if (categoria == null) {
            return null;
        }

        categoria.setNombre(categoriaActualizada.getNombre());
        categoria.setDescripcion(categoriaActualizada.getDescripcion());

        return categoriaRepository.save(categoria);
    }

    // ELIMINAR
    public boolean eliminarCategoria(int id) {
        if (!categoriaRepository.existsById(id)) {
            return false;
        }

        categoriaRepository.deleteById(id);
        return true;
    }
}
