package com.therapp.spring.configuracion;

import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class NodeServerStarter {

    @PostConstruct
    public void startNodeServer() {
        try {
            String nodeScriptPath = "file-server.js";

            ProcessBuilder processBuilder = new ProcessBuilder("node", nodeScriptPath);

            processBuilder.directory(new java.io.File(System.getProperty("user.dir")));

            processBuilder.inheritIO();

            Process process = processBuilder.start();

            System.out.println("Servidor Node.js iniciado correctamente.");

        } catch (IOException e) {
            System.err.println("Error al iniciar el servidor Node.js: " + e.getMessage());
        }
    }
}