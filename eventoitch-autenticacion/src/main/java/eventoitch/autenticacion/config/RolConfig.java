package eventoitch.autenticacion.config;
import java.util.ArrayList;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import eventoitch.autenticacion.entity.Rol;
import eventoitch.autenticacion.repository.RolRepository;
import eventoitch.autenticacion.security.RolesUsuario;
@Configuration
public class RolConfig {
    @Bean CommandLineRunner crearCatalogoRoles(RolRepository repository){return args->{
        renombrar(repository,"ROLE_ADMIN","ROLE_ADMINISTRADOR");
        renombrar(repository,"ROLE_INVITADO","ROLE_GENERAL_INVITADO");
        for(String nombre:RolesUsuario.CATALOGO)if(repository.findByNombre(nombre).isEmpty())
            repository.save(new Rol(null,nombre,"Permisos sujetos a tipoUsuario y alcance",true,new ArrayList<>()));
        repository.findByNombre("ROLE_ORGANIZADOR").ifPresent(rol->{rol.setActivo(false);repository.save(rol);});
    };}
    private void renombrar(RolRepository repository,String viejo,String nuevo){
        repository.findByNombre(viejo).ifPresent(rol->{
            if(repository.findByNombre(nuevo).isEmpty()){rol.setNombre(nuevo);repository.save(rol);}
            else{rol.setActivo(false);repository.save(rol);}
        });
    }
}
