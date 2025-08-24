package com.therapp.spring.servicios;

import com.therapp.spring.modelo.CategoriaVideos;
import com.therapp.spring.modelo.Video;
import com.therapp.spring.repositorios.VideoRepository;
import org.jcodec.api.FrameGrab;
import org.jcodec.api.JCodecException;
import org.jcodec.common.io.NIOUtils;
import org.jcodec.common.model.Picture;
import org.jcodec.scale.AWTUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Optional;

@Service
public class VideoService {

    @Autowired
    private VideoRepository videoRepository;

    public List<Video> filtrarPorCategoria(CategoriaVideos cat) {
        return videoRepository.findByCategorias(cat);
    }

    public Optional<Video> buscarPorTitulo(String titulo) {
        return videoRepository.findByTitulo(titulo);
    }

    public void save(Video video) {
        videoRepository.save(video);
    }

    public List<Video> findVideos() {
        return videoRepository.findAll();
    }

    public BufferedImage generarThumbnail(String videoPath) throws IOException, JCodecException {
        try {
           
            File videoFile = new File(videoPath);

            FrameGrab grab = FrameGrab.createFrameGrab(NIOUtils.readableChannel(videoFile));

            Picture picture = grab.getNativeFrame();

            return AWTUtil.toBufferedImage(picture);
        } catch (IOException | JCodecException e) {
            e.printStackTrace();
            throw e;
        }
    }
}
