package eventoitch.usuarios.service.impl;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.UUID;
import javax.imageio.ImageIO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import eventoitch.usuarios.entity.Usuario;
import eventoitch.usuarios.repository.UsuarioRepository;

@Service
public class FotoUsuarioService {
    private final Path directorio;
    private final UsuarioRepository usuarios;
    private static final long MAX_BYTES = 5 * 1024 * 1024;

    public FotoUsuarioService(UsuarioRepository usuarios,
            @Value("${usuarios.fotos.dir}") String ruta) throws IOException {
        this.usuarios = usuarios;
        Path configurado = Path.of(ruta).toAbsolutePath().normalize();
        Files.createDirectories(configurado);
        directorio = configurado.toRealPath();
        if (!Files.isWritable(directorio)) throw new IOException("Directorio de fotos sin permisos de escritura");
    }

    @Transactional
    public void guardar(Long id, MultipartFile foto) {
        Usuario usuario = buscar(id);
        if (!Boolean.TRUE.equals(usuario.getEstatus()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El usuario esta dado de baja");
        String extension = validar(foto);
        Path nuevo = directorio.resolve(UUID.randomUUID() + "." + extension);
        try (InputStream entrada = foto.getInputStream()) {
            Files.copy(entrada, nuevo);
        } catch (IOException e) {
            borrar(nuevo);
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "No fue posible guardar la foto", e);
        }
        Path anterior = rutaGestionada(usuario.getUrlFotografia());
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override public void afterCompletion(int estado) {
                if (estado == STATUS_COMMITTED) borrar(anterior);
                else borrar(nuevo);
            }
        });
        usuario.setUrlFotografia(nuevo.getFileName().toString());
        usuarios.saveAndFlush(usuario);
    }

    @Transactional(readOnly = true)
    public Resource cargar(Long id) {
        Usuario usuario = usuarios.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "El usuario no existe"));
        Path archivo = rutaGestionada(usuario.getUrlFotografia());
        if (!Boolean.TRUE.equals(usuario.getEstatus()) || archivo == null
                || !Files.isRegularFile(archivo, LinkOption.NOFOLLOW_LINKS) || !Files.isReadable(archivo))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "El usuario no tiene foto");
        return new FileSystemResource(archivo);
    }

    @Transactional
    public void eliminar(Long id) {
        Usuario usuario = buscar(id);
        Path anterior = rutaGestionada(usuario.getUrlFotografia());
        // Apartar el archivo permite restaurarlo si la transaccion de BD falla.
        if (anterior != null && Files.exists(anterior, LinkOption.NOFOLLOW_LINKS)) {
            Path respaldo = directorio.resolve(UUID.randomUUID() + ".deleted");
            try { Files.move(anterior, respaldo); }
            catch (IOException e) {
                throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "No fue posible eliminar la foto", e);
            }
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override public void afterCompletion(int estado) {
                    if (estado == STATUS_COMMITTED) borrar(respaldo);
                    else {
                        try { Files.move(respaldo, anterior); }
                        catch (IOException e) {
                            org.slf4j.LoggerFactory.getLogger(getClass()).error("No fue posible restaurar la foto {}", anterior, e);
                        }
                    }
                }
            });
        }
        usuario.setUrlFotografia(null);
        usuarios.saveAndFlush(usuario);
    }

    private Usuario buscar(Long id) {
        return usuarios.buscarParaFoto(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "El usuario no existe"));
    }

    private Path rutaGestionada(String referencia) {
        if (referencia == null || referencia.isBlank()) return null;
        // Solo nombres generados por este servicio: nunca rutas ni URLs aportadas por clientes.
        if (!referencia.matches("[a-f0-9-]{36}\\.(png|jpg|gif)")) return null;
        return directorio.resolve(referencia);
    }

    private String validar(MultipartFile foto) {
        if (foto == null || foto.isEmpty())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La foto es obligatoria");
        if (foto.getSize() > MAX_BYTES)
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "La foto no puede exceder 5 MB");
        try (InputStream contenido = foto.getInputStream();
                var entrada = new javax.imageio.stream.MemoryCacheImageInputStream(contenido)) {
            var lectores = ImageIO.getImageReaders(entrada);
            if (!lectores.hasNext()) throw new IOException("Imagen invalida");
            var lector = lectores.next();
            try {
                lector.setInput(entrada);
                String formato = lector.getFormatName().toLowerCase(java.util.Locale.ROOT);
                if (!java.util.Set.of("png", "jpeg", "gif").contains(formato)
                        || (long) lector.getWidth(0) * lector.getHeight(0) > 20_000_000L)
                    throw new IOException("Formato o dimensiones no permitidos");
                if (lector.read(0) == null) throw new IOException("Imagen invalida");
                return formato.equals("jpeg") ? "jpg" : formato;
            } finally { lector.dispose(); }
        } catch (IOException | IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Se requiere una imagen PNG, JPEG o GIF valida (maximo 20 megapixeles)", e);
        }
    }

    private void borrar(Path archivo) {
        if (archivo == null) return;
        try { Files.deleteIfExists(archivo); }
        catch (IOException e) {
            org.slf4j.LoggerFactory.getLogger(getClass()).error("No fue posible limpiar la foto {}", archivo, e);
        }
    }
}
