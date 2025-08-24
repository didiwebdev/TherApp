package com.therapp.spring.controladores;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.therapp.spring.dto.ContenidoPublicacionDTO;
import com.therapp.spring.dto.PublicacionDTO;
import com.therapp.spring.modelo.Publicacion;
import com.therapp.spring.modelo.RolPublicacion;
import com.therapp.spring.modelo.Usuario;
import com.therapp.spring.servicios.ContenidoPublicacionService;
import com.therapp.spring.servicios.PublicacionService;
import com.therapp.spring.servicios.UsuarioPublicacionService;
import com.therapp.spring.servicios.UsuarioService;
import com.therapp.spring.repositorios.ComentarioPublicacionRepository;
import com.therapp.spring.repositorios.LikePublicacionRepository;
import com.therapp.spring.dto.converter.PublicacionConverter;
import com.therapp.spring.repositorios.SeguidorRepository;


@RestController
@RequestMapping("/api/publicaciones")
public class PublicacionController {

    private final PublicacionService publicacionService;
    private final UsuarioService usuarioService;
    private final ContenidoPublicacionService contenidoPublicacionService;
    private final PublicacionConverter publicacionConverter;


    @Autowired
    private LikePublicacionRepository likePublicacionRepository;

    @Autowired
    private ComentarioPublicacionRepository comentarioPublicacionRepository;

    @Autowired
    private SeguidorRepository seguidorRepository;

    @Autowired
    public PublicacionController(PublicacionService publicacionService, UsuarioService usuarioService, ContenidoPublicacionService contenidoPublicacionService, PublicacionConverter publicacionConverter) {
        this.publicacionService = publicacionService;
        this.usuarioService = usuarioService;
        this.contenidoPublicacionService = contenidoPublicacionService;
        this.publicacionConverter = publicacionConverter;

    }
    
    @Autowired
    UsuarioPublicacionService usuarioPublicacionService;

    

    
    @GetMapping
    public List<Publicacion> getAllPublicaciones() {
        return publicacionService.findAll();
    }

    @GetMapping("/{id}")
    public PublicacionDTO getPublicacionById(@PathVariable Long id) {
        Publicacion publicacion = publicacionService.findById(id);
        return publicacionConverter.mapearADTO(publicacion);
    }

    @PostMapping
    public Publicacion crearPublicacion(@RequestParam Long usuarioId, @RequestParam("texto") String texto, @RequestParam(value = "archivos", required = false) List<MultipartFile> archivos) {
        Usuario usuario = usuarioService.findById(usuarioId).orElseThrow(() -> new RuntimeException("Usuario no encontrado"));
        Publicacion publicacion = new Publicacion();
        publicacion.setTexto(texto);
        Publicacion nuevaPublicacion = publicacionService.crearPublicacion(usuario, publicacion, List.of(), RolPublicacion.AUTOR);

        if (archivos != null) {
            for (MultipartFile archivo : archivos) {
                contenidoPublicacionService.saveFile(archivo, nuevaPublicacion.getId());
            }
        }

        return nuevaPublicacion;
    }

    @PutMapping("/{id}")
    public Publicacion actualizarPublicacion(@PathVariable Long id, @RequestBody Publicacion publicacion) {
        publicacion.setId(id);
        return publicacionService.update(publicacion);
    }

    @DeleteMapping("/{id}")
    public void borrarPublicacion(@PathVariable Long id) {
        publicacionService.deleteById(id);
    }

    @PostMapping("/{id}/colaboradores")
    public void agregarColaborador(@PathVariable Long id, @RequestParam Long usuarioId) {
        Publicacion publicacion = publicacionService.findById(id);
        Usuario usuario = usuarioService.findById(usuarioId).orElseThrow(() -> new RuntimeException("Usuario not found"));
        publicacionService.agregarColaborador(publicacion, usuario);
    }

    @DeleteMapping("/{id}/colaboradores")
    public void eliminarColaborador(@PathVariable Long id, @RequestParam Long usuarioId) {
        Publicacion publicacion = publicacionService.findById(id);
        Usuario usuario = usuarioService.findById(usuarioId).orElseThrow(() -> new RuntimeException("Usuario not found"));
        publicacionService.eliminarColaborador(publicacion, usuario);
    }

    @PostMapping("/{id}/contenidos")
    public void agregarContenido(@PathVariable Long id, @RequestParam("archivo") MultipartFile archivo) {
        Publicacion publicacion = publicacionService.findById(id);
        contenidoPublicacionService.saveFile(archivo, publicacion.getId());
    }

    @DeleteMapping("/{id}/contenidos/{contenidoId}")
    public void eliminarContenido(@PathVariable Long id, @PathVariable Long contenidoId) {
        Publicacion publicacion = publicacionService.findById(id);
        publicacionService.eliminarContenido(publicacion, contenidoId);
    }

    @GetMapping("/buscarpublicaciones/{id}")
    public List<Publicacion> buscarPublicacionesPorUsuario(@PathVariable("id") Long id){
     
        List<Long> listaid = usuarioPublicacionService.obtenerPublicacionIdsPorUsuario(id);
        System.out.println("ID recibido en el backend: " + id);
        List<Publicacion> lista = new ArrayList<>();
        
        for(int i = 0; i < listaid.size(); i++) {
        	lista.add(publicacionService.findById(listaid.get(i)));
        }
        
//        for (Long pubId : listaid) {
//            lista.add(publicacionService.findById(pubId));
//        }
        
        return lista;
    }
    
    @GetMapping("/usuario/{usuarioId}/publicaciones")
    public List<PublicacionDTO> obtenerPublicacionesPorUsuario(@PathVariable Long usuarioId) {
        Usuario usuario = usuarioService.findById(usuarioId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        List<Publicacion> publicaciones = publicacionService.buscarPublicacionesPorUsuario(usuario);

        return publicaciones.stream()
                .sorted((p1, p2) -> p2.getFechaPublicacion().compareTo(p1.getFechaPublicacion())) // Ordenar por fecha descendente
                .map(publicacionConverter::mapearADTO)
                .toList();
    }

    //OBTENER 1 ARCHIVO DE PUBLICACION
    @GetMapping("/files/{filename:.+}")
    public ResponseEntity<Resource> getFile(@PathVariable String filename) {
        Resource file = contenidoPublicacionService.loadFile(filename);
        String contentType;

        try {
            contentType = Files.probeContentType(Paths.get("uploads/" + filename));
            if (contentType == null) {
                contentType = "video/mp4";
            }
        } catch (IOException e) {
            contentType = "application/octet-stream";
        }

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .header(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:4200") 
                .header(HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS, "GET") 
                .header(HttpHeaders.ACCESS_CONTROL_ALLOW_HEADERS, "Authorization, Content-Type")
                .header(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS, "true")
                .body(file);
    }

    @GetMapping("/feed/{usuarioId}")
    public List<PublicacionDTO> obtenerFeed(@PathVariable Long usuarioId) {
        Usuario usuario = usuarioService.findById(usuarioId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        List<Usuario> seguidos = seguidorRepository.findSeguidosByUsuarioId(usuarioId);

        // FOTOS DEL PROPIO USUARIO
        seguidos.add(usuario);

        List<Publicacion> publicaciones = seguidos.stream()
                .flatMap(u -> publicacionService.buscarPublicacionesPorUsuario(u).stream())
                .toList();

        return publicaciones.stream()
                .sorted((p1, p2) -> p2.getFechaPublicacion().compareTo(p1.getFechaPublicacion()))
                .map(publicacionConverter::mapearADTO)
                .toList();
    }
}
