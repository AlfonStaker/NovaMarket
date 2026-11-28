package backend.service;

import backend.model.Proveedor;
import backend.repository.ProveedorRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ProveedorService {

    private final ProveedorRepository proveedorRepository;

    public ProveedorService(ProveedorRepository proveedorRepository) {
        this.proveedorRepository = proveedorRepository;
    }

    public List<Proveedor> listarProveedores() {
        return proveedorRepository.findAll();
    }

    public Proveedor buscarPorId(int id) {
        return proveedorRepository.findById(id).orElse(null);
    }

    public Proveedor agregarProveedor(Proveedor proveedor) {
        proveedor.setId(null);
        return proveedorRepository.save(proveedor);
    }

    public Proveedor actualizarProveedor(int id, Proveedor datosActualizados) {
        Proveedor proveedor = buscarPorId(id);

        if (proveedor == null) {
            return null;
        }

        proveedor.setNombre(datosActualizados.getNombre());
        proveedor.setContacto(datosActualizados.getContacto());
        proveedor.setTelefono(datosActualizados.getTelefono());
        proveedor.setEmail(datosActualizados.getEmail());

        return proveedorRepository.save(proveedor);
    }

    public boolean eliminarProveedor(int id) {
        Proveedor proveedor = buscarPorId(id);

        if (proveedor == null) {
            return false;
        }

        proveedorRepository.delete(proveedor);
        return true;
    }
}
