package com.example.diariomusical;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.time.Duration;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.StringJoiner;

@Service
public class SpotifyService {

    @Value("${spotify.client-id}")
    private String clientId;

    @Value("${spotify.client-secret}")
    private String clientSecret;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();
    private final ObjectMapper objectMapper = new ObjectMapper();

    private String accessToken;
    private long tokenExpiraEn = 0;

    public List<CancionSpotify> buscarCanciones(String consulta)
            throws IOException, InterruptedException {

        String token = obtenerToken();
        String consultaCodificada =
                URLEncoder.encode(consulta, StandardCharsets.UTF_8);

        String url = "https://api.spotify.com/v1/search?q="
                + consultaCodificada
                + "&type=track&market=US&limit=10";

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Authorization", "Bearer " + token)
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(
                request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200) {
            throw new IOException(
                    "Spotify respondió con HTTP " + response.statusCode()
            );
        }

        JsonNode items = objectMapper.readTree(response.body())
                .path("tracks")
                .path("items");

        List<CancionSpotify> canciones = new ArrayList<>();

        for (JsonNode item : items) {
            StringJoiner artistas = new StringJoiner(", ");

            for (JsonNode artista : item.path("artists")) {
                artistas.add(artista.path("name").asText());
            }

            String imagen = "";
            JsonNode imagenes = item.path("album").path("images");
            if (imagenes.isArray() && !imagenes.isEmpty()) {
                imagen = imagenes.get(0).path("url").asText("");
            }

            canciones.add(new CancionSpotify(
                    item.path("id").asText(),
                    item.path("name").asText(),
                    artistas.toString(),
                    item.path("album").path("name").asText(),
                    imagen,
                    item.path("external_urls").path("spotify").asText()
            ));
        }

        return canciones;
    }

    private synchronized String obtenerToken()
            throws IOException, InterruptedException {

        if (accessToken != null && System.currentTimeMillis() < tokenExpiraEn) {
            return accessToken;
        }

        String credenciales = Base64.getEncoder().encodeToString(
                (clientId + ":" + clientSecret).getBytes(StandardCharsets.UTF_8)
        );

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("https://accounts.spotify.com/api/token"))
                .timeout(Duration.ofSeconds(20))
                .header("Authorization", "Basic " + credenciales)
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(
                        "grant_type=client_credentials"))
                .build();

        HttpResponse<String> response = httpClient.send(
                request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200) {
            throw new IOException(
                    "No se pudo obtener token de Spotify: HTTP "
                            + response.statusCode()
            );
        }

        JsonNode json = objectMapper.readTree(response.body());
        accessToken = json.path("access_token").asText();

        long segundos = json.path("expires_in").asLong(3600);
        tokenExpiraEn = System.currentTimeMillis() + (segundos - 60) * 1000;

        return accessToken;
    }

    public record CancionSpotify(
            String id,
            String titulo,
            String artista,
            String album,
            String imagen,
            String spotifyUrl
    ) {}
}