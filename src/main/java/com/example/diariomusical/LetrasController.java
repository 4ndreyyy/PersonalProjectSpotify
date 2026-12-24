package com.example.diariomusical;


import org.springframework.web.bind.annotation.CrossOrigin;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import com.fasterxml.jackson.core.type.TypeReference;
import java.util.Map;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

@CrossOrigin(origins = {
        "http://localhost:5173",
        "http://192.168.1.103:5173",
        "http://100.96.108.19:5173"
})
@RestController
public class LetrasController {

    private final ObjectMapper objectMapper = new ObjectMapper();

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    @GetMapping("/api/letras")
    public Map<String, Object> obtenerLetras(
            @RequestParam String titulo,
            @RequestParam String artista,
            @RequestParam(required = false) String album,
            @RequestParam(required = false) Double duracion
    ) {
        StringBuilder url = new StringBuilder(
                "https://lrclib.net/api/get"
                        + "?track_name=" + codificar(titulo)
                        + "&artist_name=" + codificar(artista)
        );

        if (album != null && !album.isBlank()) {
            url.append("&album_name=").append(codificar(album));
        }

        if (duracion != null && duracion > 0) {
            url.append("&duration=").append(Math.round(duracion));
        }

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url.toString()))
                .timeout(Duration.ofSeconds(15))
                .header("Accept", "application/json")
                .header(
                        "User-Agent",
                        "DiarioMusical/1.0 (https://github.com/4ndreyyy/PersonalProjectSpotify)"
                )
                .GET()
                .build();

        try {
            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() == 404) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No se encontraron letras para esta canción"
                );
            }

            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "LRCLIB respondió con el estado " + response.statusCode()
                );
            }

            return objectMapper.readValue(
                    response.body(),
                    new TypeReference<Map<String, Object>>() {}
            );

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "La consulta de letras fue interrumpida"
            );
        } catch (IOException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "No se pudo consultar LRCLIB"
            );
        }
    }

    private String codificar(String texto) {
        return URLEncoder.encode(texto, StandardCharsets.UTF_8);
    }
}