package com.example.diariomusical;

import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@CrossOrigin(origins = {
        "http://localhost:5173",
        "http://192.168.1.103:5173",
        "http://100.96.108.19:5173"
})

@RestController
public class HolaController {

    private final JdbcTemplate jdbcTemplate;

    public HolaController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping("/api/canciones")
    public List<Cancion> listarCanciones() {
        String sql = """
    SELECT id, titulo, artista, album, imagen, spotify_url
    FROM canciones
    ORDER BY id
    """;

        return jdbcTemplate.query(sql, (rs, fila) ->
                new Cancion(
                        rs.getLong("id"),
                        rs.getString("titulo"),
                        rs.getString("artista"),
                        rs.getString("album"),
                        rs.getString("imagen"),
                        rs.getString("spotify_url")
                )
        );
    }

    @PostMapping("/api/canciones")
    public ResponseEntity<Void> agregarCancion(
            @RequestBody NuevaCancion nuevaCancion) {

        if (nuevaCancion.titulo() == null || nuevaCancion.titulo().isBlank()
                || nuevaCancion.artista() == null || nuevaCancion.artista().isBlank()) {
            return ResponseEntity.badRequest().build();
        }

        String sql = """
    INSERT INTO canciones (titulo, artista, album, imagen, spotify_url)
    VALUES (?, ?, ?, ?, ?)
    """;

        jdbcTemplate.update(
                sql,
                nuevaCancion.titulo().trim(),
                nuevaCancion.artista().trim(),
                nuevaCancion.album(),
                nuevaCancion.imagen(),
                nuevaCancion.spotifyUrl()
        );

        return ResponseEntity.status(HttpStatus.CREATED).build();
    }
    ////
    @DeleteMapping("/api/canciones/{id}")
    public ResponseEntity<Void> eliminarCancion(@PathVariable Long id) {
        String sql = "DELETE FROM canciones WHERE id = ?";
        int filasEliminadas = jdbcTemplate.update(sql, id);

        if (filasEliminadas == 0) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.noContent().build();
    }

    @PutMapping("/api/canciones/{id}")
    public ResponseEntity<Void> editarCancion(
            @PathVariable Long id,
            @RequestBody NuevaCancion cancion) {

        if (cancion.titulo() == null || cancion.titulo().isBlank()
                || cancion.artista() == null || cancion.artista().isBlank()) {
            return ResponseEntity.badRequest().build();
        }

        String sql = "UPDATE canciones SET titulo = ?, artista = ? WHERE id = ?";
        int filasActualizadas = jdbcTemplate.update(
                sql,
                cancion.titulo().trim(),
                cancion.artista().trim(),
                id
        );

        if (filasActualizadas == 0) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/diario")
    public List<EntradaDiario> listarEntradas() {
        String sql = """
        SELECT e.id,
               e.cancion_id,
               c.titulo,
               c.artista,
               TO_CHAR(e.fecha_escucha, 'YYYY-MM-DD HH24:MI') AS fecha_escucha,
               e.estado_animo,
               e.nota,
               e.calificacion
        FROM entradas_diario e
        JOIN canciones c ON c.id = e.cancion_id
        ORDER BY e.fecha_escucha DESC
        """;

        return jdbcTemplate.query(sql, (rs, fila) ->
                new EntradaDiario(
                        rs.getLong("id"),
                        rs.getLong("cancion_id"),
                        rs.getString("titulo"),
                        rs.getString("artista"),
                        rs.getString("fecha_escucha"),
                        rs.getString("estado_animo"),
                        rs.getString("nota"),
                        rs.getInt("calificacion")
                )
        );
    }

    @PostMapping("/api/diario")
    public ResponseEntity<Void> agregarEntrada(
            @RequestBody NuevaEntrada entrada) {

        if (entrada.cancionId() == null
                || entrada.calificacion() == null
                || entrada.calificacion() < 1
                || entrada.calificacion() > 5
                || entrada.estadoAnimo() == null
                || entrada.estadoAnimo().isBlank()) {
            return ResponseEntity.badRequest().build();
        }

        String nota = entrada.nota() == null ? "" : entrada.nota().trim();

        if (entrada.fechaEscucha() == null || entrada.fechaEscucha().isBlank()) {
            String sql = """
            INSERT INTO entradas_diario
                (cancion_id, estado_animo, nota, calificacion)
            VALUES (?, ?, ?, ?)
            """;

            jdbcTemplate.update(
                    sql,
                    entrada.cancionId(),
                    entrada.estadoAnimo().trim(),
                    nota,
                    entrada.calificacion()
            );
        } else {
            String sql = """
            INSERT INTO entradas_diario
                (cancion_id, estado_animo, nota, calificacion, fecha_escucha)
            VALUES (?, ?, ?, ?, TO_TIMESTAMP(?, 'YYYY-MM-DD HH24:MI'))
            """;

            jdbcTemplate.update(
                    sql,
                    entrada.cancionId(),
                    entrada.estadoAnimo().trim(),
                    nota,
                    entrada.calificacion(),
                    entrada.fechaEscucha()
            );
        }

        return ResponseEntity.status(HttpStatus.CREATED).build();
    }



    @PutMapping("/api/diario/{id}")
    public ResponseEntity<Void> editarEntrada(
            @PathVariable Long id,
            @RequestBody NuevaEntrada entrada) {

        if (entrada.cancionId() == null
                || entrada.estadoAnimo() == null
                || entrada.estadoAnimo().isBlank()
                || entrada.calificacion() == null
                || entrada.calificacion() < 1
                || entrada.calificacion() > 5) {
            return ResponseEntity.badRequest().build();
        }

        String sql = """
        UPDATE entradas_diario
        SET cancion_id = ?, estado_animo = ?, nota = ?, calificacion = ?
        WHERE id = ?
        """;

        int filasActualizadas = jdbcTemplate.update(
                sql,
                entrada.cancionId(),
                entrada.estadoAnimo().trim(),
                entrada.nota() == null ? "" : entrada.nota().trim(),
                entrada.calificacion(),
                id
        );

        if (filasActualizadas == 0) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/api/diario/{id}")
    public ResponseEntity<Void> eliminarEntrada(@PathVariable Long id) {
        String sql = "DELETE FROM entradas_diario WHERE id = ?";
        int filasEliminadas = jdbcTemplate.update(sql, id);

        if (filasEliminadas == 0) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.noContent().build();
    }


/////
public record NuevaEntrada(
        Long cancionId,
        String estadoAnimo,
        String nota,
        Integer calificacion,
        String fechaEscucha
) {}

    public record EntradaDiario(
            Long id,
            Long cancionId,
            String titulo,
            String artista,
            String fechaEscucha,
            String estadoAnimo,
            String nota,
            Integer calificacion
    ) {}


    public record Cancion(
            Long id,
            String titulo,
            String artista,
            String album,
            String imagen,
            String spotifyUrl
    ) {}

    public record NuevaCancion(
            String titulo,
            String artista,
            String album,
            String imagen,
            String spotifyUrl
    ) {}
}
