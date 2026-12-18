package ms.foro.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import ms.foro.dto.ComentarioRequestDTO;
import ms.foro.dto.ComentarioResponseDTO;
import ms.foro.dto.TemaDetalleDTO;
import ms.foro.dto.TemaRequestDTO;
import ms.foro.dto.TemaResponseDTO;
import ms.foro.exception.GlobalExceptionHandler;
import ms.foro.service.TemaService;

@ExtendWith(MockitoExtension.class)
class TemaControllerTest {

    @Mock
    private TemaService temaService;

    @InjectMocks
    private TemaController temaController;

    private MockMvc mockMvc;
    private TemaResponseDTO tema;

    @BeforeEach
    void setUp() {
        // MockMvc sin levantar Spring ni la base de datos
        mockMvc = MockMvcBuilders.standaloneSetup(temaController)
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();

        tema = new TemaResponseDTO();
        tema.setId(10L);
        tema.setTitulo("Angular 22");
        tema.setAutorId(3L);
        tema.setCategoriaId(6L);
        tema.setCategoriaNombre("Tecnología");
    }

    @Test
    void buscar_conFiltros_retorna200() throws Exception {
        when(temaService.buscar(6L, "angular")).thenReturn(List.of(tema));

        mockMvc.perform(get("/api/temas").param("categoriaId", "6").param("texto", "angular"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].titulo").value("Angular 22"));
    }

    @Test
    void buscar_sinFiltros_retorna200() throws Exception {
        when(temaService.buscar(isNull(), isNull())).thenReturn(List.of());

        mockMvc.perform(get("/api/temas"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void obtenerDetalle_existente_retorna200() throws Exception {
        ComentarioResponseDTO comentario = new ComentarioResponseDTO();
        comentario.setId(1L);
        comentario.setContenido("Buen tema");
        when(temaService.obtenerDetalle(10L)).thenReturn(new TemaDetalleDTO(tema, List.of(comentario)));

        mockMvc.perform(get("/api/temas/10"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.tema.id").value(10))
            .andExpect(jsonPath("$.comentarios[0].contenido").value("Buen tema"));
    }

    @Test
    void obtenerDetalle_inexistente_retorna404() throws Exception {
        when(temaService.obtenerDetalle(99L))
            .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Tema no encontrado"));

        mockMvc.perform(get("/api/temas/99"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.mensaje").value("Tema no encontrado"));
    }

    @Test
    void crear_datosValidos_retorna201() throws Exception {
        when(temaService.crear(any(TemaRequestDTO.class))).thenReturn(tema);

        mockMvc.perform(post("/api/temas").contentType(MediaType.APPLICATION_JSON).content("""
                {"titulo":"Angular 22","contenido":"Novedades","autorId":3,"categoriaId":6}
                """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(10));
    }

    @Test
    void crear_datosInvalidos_retorna400() throws Exception {
        mockMvc.perform(post("/api/temas").contentType(MediaType.APPLICATION_JSON).content("{\"titulo\":\"\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errores.titulo").exists())
            .andExpect(jsonPath("$.errores.categoriaId").exists());

        verify(temaService, never()).crear(any());
    }

    @Test
    void comentar_datosValidos_retorna201() throws Exception {
        ComentarioResponseDTO comentario = new ComentarioResponseDTO();
        comentario.setId(1L);
        comentario.setContenido("Buen tema");
        when(temaService.comentar(eq(10L), any(ComentarioRequestDTO.class))).thenReturn(comentario);

        mockMvc.perform(post("/api/temas/10/comentarios").contentType(MediaType.APPLICATION_JSON)
                .content("{\"contenido\":\"Buen tema\",\"autorId\":3}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.contenido").value("Buen tema"));
    }

    @Test
    void eliminar_conPermiso_retorna200() throws Exception {
        mockMvc.perform(delete("/api/temas/10").header("X-Usuario-Id", "3"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.mensaje").value("Tema eliminado"));

        verify(temaService).eliminarTema(10L, 3L);
    }

    @Test
    void eliminar_sinPermiso_retorna403() throws Exception {
        doThrow(new ResponseStatusException(HttpStatus.FORBIDDEN, "No tienes permiso para eliminar este tema"))
            .when(temaService).eliminarTema(10L, 5L);

        mockMvc.perform(delete("/api/temas/10").header("X-Usuario-Id", "5"))
            .andExpect(status().isForbidden());
    }

    @Test
    void errorInesperado_retorna500SinDetalles() throws Exception {
        when(temaService.obtenerDetalle(10L)).thenThrow(new IllegalStateException("fallo interno"));

        mockMvc.perform(get("/api/temas/10"))
            .andExpect(status().isInternalServerError())
            .andExpect(jsonPath("$.mensaje").value("Error interno del servidor"));
    }
}
