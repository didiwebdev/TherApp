package com.therapp.spring;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Date;
import java.util.HashSet;
import java.util.HashSet;
import java.util.Set;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.therapp.spring.modelo.CategoriaVideos;
import com.therapp.spring.modelo.ComentarioPublicacion;
import com.therapp.spring.modelo.ContenidoPublicacion;
import com.therapp.spring.modelo.Mensaje;
import com.therapp.spring.modelo.Publicacion;
import com.therapp.spring.modelo.Rol;
import com.therapp.spring.modelo.RolPublicacion;
import com.therapp.spring.modelo.Terapeuta;
import com.therapp.spring.modelo.Usuario;
import com.therapp.spring.modelo.Video;
import com.therapp.spring.servicios.CategoriaService;
import com.therapp.spring.servicios.ComentarioPublicacionService;
import com.therapp.spring.servicios.LikeComentarioService;
import com.therapp.spring.servicios.LikePublicacionService;
import com.therapp.spring.servicios.MensajeService;
import com.therapp.spring.servicios.PublicacionService;
import com.therapp.spring.servicios.SeguidorService;
import com.therapp.spring.servicios.TerapeutaService;
import com.therapp.spring.servicios.UsuarioService;
import com.therapp.spring.servicios.VideoService;

import jakarta.transaction.Transactional;

@SpringBootApplication
public class TherAppApplication {

    public static void main(String[] args) {
        SpringApplication.run(TherAppApplication.class, args);
    }

    @Bean
    @Transactional
    CommandLineRunner initData(UsuarioService usuarioService, VideoService videoService, CategoriaService categoriaService, PublicacionService publicacionService, LikePublicacionService likePublicacionService, ComentarioPublicacionService comentarioPublicacionService, LikeComentarioService likeComentarioService, SeguidorService seguidorService, TerapeutaService terapeutaService, MensajeService mensajeService, PasswordEncoder passwordEncoder) {
        return args -> {
         

            if (!usuarioService.existsByEmail("ia@therapp.com")) {
                Usuario ia = new Usuario();
                ia.setNombre("Asistente IA");
                ia.setUsername("therapp.ia");
                ia.setEmail("ia@therapp.com");
                ia.setClave(passwordEncoder.encode("claveIA123"));
                ia.setFotoPerfil("ia-avatar.png");
                ia.setRol(Set.of(Rol.USER));
                ia.setFechaNacimiento(LocalDate.of(2000, 1, 1));
                ia.setTelefono("000000000");
                ia.setUbicacion("Internet");
                usuarioService.save(ia);
            }

                // USUARIO PARA PRUEBAS
            if (!usuarioService.existsByEmail("usuario@therapp.com")) {
                Usuario usuario = new Usuario();
                usuario.setNombre("Usuario Demo");
                usuario.setUsername("usuario.demo");
                usuario.setEmail("usuario@therapp.com");
                usuario.setClave(passwordEncoder.encode("usuario123"));
                usuario.setFotoPerfil("default.png");
                usuario.setRol(Set.of(Rol.USER));
                usuario.setFechaNacimiento(LocalDate.of(2000, 1, 1));
                usuario.setTelefono("600000001");
                usuario.setUbicacion("España");
                usuario.setConfirmado(true);
                usuarioService.save(usuario);
            }

            // TERAPEUTA PARA PRUEBAS
            if (!usuarioService.existsByEmail("terapeuta@therapp.com")) {
                Usuario terapeutaUsuario = new Usuario();
                terapeutaUsuario.setNombre("Terapeuta Demo");
                terapeutaUsuario.setUsername("terapeuta.demo");
                terapeutaUsuario.setEmail("terapeuta@therapp.com");
                terapeutaUsuario.setClave(passwordEncoder.encode("terapeuta123"));
                terapeutaUsuario.setFotoPerfil("default.png");
                terapeutaUsuario.setRol(Set.of(Rol.USER)); // O Set.of(Rol.USER, Rol.TERAPEUTA) si tienes ese rol
                terapeutaUsuario.setFechaNacimiento(LocalDate.of(1990, 1, 1));
                terapeutaUsuario.setTelefono("600000002");
                terapeutaUsuario.setUbicacion("España");
                terapeutaUsuario.setConfirmado(true);
                usuarioService.save(terapeutaUsuario);

            
                Terapeuta terapeuta = new Terapeuta();
                terapeuta.setUsuario(terapeutaUsuario);
                terapeuta.setApellidos("Demo Apellido");
                terapeuta.setEspecialidad("Psicología");
                terapeuta.setExperiencia("5 años");
                terapeuta.setNColegiado("T-12345");
                terapeuta.setPrecio(50);
                terapeuta.setPremium(false);
                terapeutaService.save(terapeuta);
            }

            System.out.println("Datos de prueba insertados correctamente.");
        };
    }
}
