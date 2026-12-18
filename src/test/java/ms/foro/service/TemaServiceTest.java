package ms.foro.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import ms.foro.client.UsuarioClient;
import ms.foro.dto.ComentarioRequestDTO;
import ms.foro.dto.ComentarioResponseDTO;
import ms.foro.dto.TemaDetalleDTO;
import ms.foro.dto.TemaRequestDTO;
import ms.foro.dto.TemaResponseDTO;
import ms.foro.dto.UsuarioDTO;
import ms.foro.model.Categoria;
import ms.foro.model.Comentario;
import ms.foro.model.Tema;
import ms.foro.repository.CategoriaRepository;
import ms.foro.repository.ComentarioRepository;
import ms.foro.repository.TemaRepository;

@ExtendWith(MockitoExtension.class)
class TemaServiceTest {

    @Mock
    private TemaRepository temaRepository;

    @Mock
    private ComentarioRepository comentarioRepository;

    @Mock
    private CategoriaRepository categoriaRepository;

    @Mock
    private UsuarioClient usuarioClient;

    @InjectMocks
    private TemaService temaService;

    private Categoria categoria;
    private Tema tema;

    @BeforeEach
    void setUp() {
        categoria = new Categoria();
        categoria.setId(6L);
        categoria.setNombre("Tecnología");

        tema = new Tema();
        tema.setId(10L);
        tema.setTitulo("Angular 22");
        tema.setContenido("Novedades");
        tema.setAutorId(3L);
        tema.setCategoria(categoria);
    }

    private UsuarioDTO usuario(Long id, String rol, Boolean activo) {
        UsuarioDTO u = new UsuarioDTO();
        u.setId(id);
        u.setRol(rol);
        u.setActivo(activo);
        return u;
    }

    private void assertStatus(Runnable accion, HttpStatus esperado) {
        assertThatThrownBy(accion::run)
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode()).isEqualTo(esperado));
    }

    private TemaRequestDTO temaRequest() {
        TemaRequestDTO dto = new TemaRequestDTO();
        dto.setTitulo("Angular 22");
        dto.setContenido("Novedades");
        dto.setAutorId(3L);
        dto.setCategoriaId(6L);
        return dto;
    }

    private ComentarioRequestDTO comentarioRequest() {
        ComentarioRequestDTO dto = new ComentarioRequestDTO();
        dto.setContenido("Buen tema");
        dto.setAutorId(3L);
        return dto;
    }

    // ---------- crear ----------

    @Test
    void crear_autorActivoYCategoriaExistente_guardaTema() {
        when(usuarioClient.obtenerUsuario(3L)).thenReturn(usuario(3L, "USUARIO", true));
        when(categoriaRepository.findById(6L)).thenReturn(Optional.of(categoria));
        when(temaRepository.save(any(Tema.class))).thenReturn(tema);

        TemaResponseDTO resultado = temaService.crear(temaRequest());

        assertThat(resultado.getId()).isEqualTo(10L);
        assertThat(resultado.getCategoriaNombre()).isEqualTo("Tecnología");
    }

    @Test
    void crear_autorDesactivado_lanza403() {
        when(usuarioClient.obtenerUsuario(3L)).thenReturn(usuario(3L, "USUARIO", false));

        assertStatus(() -> temaService.crear(temaRequest()), HttpStatus.FORBIDDEN);
        verify(temaRepository, never()).save(any());
    }

    @Test
    void crear_categoriaInexistente_lanza404() {
        when(usuarioClient.obtenerUsuario(3L)).thenReturn(usuario(3L, "USUARIO", true));
        when(categoriaRepository.findById(6L)).thenReturn(Optional.empty());

        assertStatus(() -> temaService.crear(temaRequest()), HttpStatus.NOT_FOUND);
    }

    // ---------- buscar ----------

    @Test
    void buscar_porCategoria_usaFiltroDeCategoria() {
        when(temaRepository.findByCategoriaId(6L)).thenReturn(List.of(tema));

        assertThat(temaService.buscar(6L, "ignorado")).hasSize(1);
        verify(temaRepository, never()).findByTituloContainingIgnoreCase(any());
    }

    @Test
    void buscar_porTexto_usaFiltroDeTitulo() {
        when(temaRepository.findByTituloContainingIgnoreCase("angular")).thenReturn(List.of(tema));

        List<TemaResponseDTO> resultado = temaService.buscar(null, "angular");

        assertThat(resultado).extracting(TemaResponseDTO::getTitulo).containsExactly("Angular 22");
    }

    @Test
    void buscar_textoEnBlanco_retornaTodos() {
        when(temaRepository.findAll()).thenReturn(List.of(tema));

        assertThat(temaService.buscar(null, "   ")).hasSize(1);
        verify(temaRepository, never()).findByTituloContainingIgnoreCase(any());
    }

    @Test
    void buscar_sinFiltros_retornaTodos() {
        when(temaRepository.findAll()).thenReturn(List.of());

        assertThat(temaService.buscar(null, null)).isEmpty();
    }

    // ---------- obtenerDetalle ----------

    @Test
    void obtenerDetalle_existente_incluyeComentarios() {
        Comentario comentario = new Comentario();
        comentario.setId(1L);
        comentario.setContenido("Buen tema");
        comentario.setAutorId(5L);
        comentario.setTema(tema);
        when(temaRepository.findById(10L)).thenReturn(Optional.of(tema));
        when(comentarioRepository.findByTemaIdOrderByFechaCreacionAsc(10L)).thenReturn(List.of(comentario));

        TemaDetalleDTO detalle = temaService.obtenerDetalle(10L);

        assertThat(detalle.getTema().getTitulo()).isEqualTo("Angular 22");
        assertThat(detalle.getComentarios()).extracting(ComentarioResponseDTO::getContenido).containsExactly("Buen tema");
    }

    @Test
    void obtenerDetalle_inexistente_lanza404() {
        when(temaRepository.findById(99L)).thenReturn(Optional.empty());

        assertStatus(() -> temaService.obtenerDetalle(99L), HttpStatus.NOT_FOUND);
    }

    // ---------- comentar ----------

    @Test
    void comentar_temaYAutorValidos_guardaComentario() {
        Comentario guardado = new Comentario();
        guardado.setId(1L);
        guardado.setContenido("Buen tema");
        guardado.setAutorId(3L);
        when(temaRepository.findById(10L)).thenReturn(Optional.of(tema));
        when(usuarioClient.obtenerUsuario(3L)).thenReturn(usuario(3L, "USUARIO", true));
        when(comentarioRepository.save(any(Comentario.class))).thenReturn(guardado);

        ComentarioResponseDTO resultado = temaService.comentar(10L, comentarioRequest());

        assertThat(resultado.getId()).isEqualTo(1L);
        assertThat(resultado.getContenido()).isEqualTo("Buen tema");
    }

    @Test
    void comentar_temaInexistente_lanza404() {
        when(temaRepository.findById(99L)).thenReturn(Optional.empty());

        assertStatus(() -> temaService.comentar(99L, comentarioRequest()), HttpStatus.NOT_FOUND);
        verify(usuarioClient, never()).obtenerUsuario(any());
    }

    @Test
    void comentar_autorSinEstadoActivo_lanza403() {
        when(temaRepository.findById(10L)).thenReturn(Optional.of(tema));
        when(usuarioClient.obtenerUsuario(3L)).thenReturn(usuario(3L, "USUARIO", null));

        assertStatus(() -> temaService.comentar(10L, comentarioRequest()), HttpStatus.FORBIDDEN);
        verify(comentarioRepository, never()).save(any());
    }

    // ---------- eliminarTema ----------

    @Test
    void eliminarTema_autor_borraComentariosYTema() {
        when(temaRepository.findById(10L)).thenReturn(Optional.of(tema));
        when(usuarioClient.obtenerUsuario(3L)).thenReturn(usuario(3L, "USUARIO", true));

        temaService.eliminarTema(10L, 3L);

        verify(comentarioRepository).deleteByTemaId(10L);
        verify(temaRepository).delete(tema);
    }

    @Test
    void eliminarTema_admin_puedeBorrarTemaAjeno() {
        when(temaRepository.findById(10L)).thenReturn(Optional.of(tema));
        when(usuarioClient.obtenerUsuario(1L)).thenReturn(usuario(1L, "ADMIN", true));

        temaService.eliminarTema(10L, 1L);

        verify(temaRepository).delete(tema);
    }

    @Test
    void eliminarTema_moderador_puedeBorrarTemaAjeno() {
        when(temaRepository.findById(10L)).thenReturn(Optional.of(tema));
        when(usuarioClient.obtenerUsuario(2L)).thenReturn(usuario(2L, "MODERADOR", true));

        temaService.eliminarTema(10L, 2L);

        verify(temaRepository).delete(tema);
    }

    @Test
    void eliminarTema_usuarioSinPermiso_lanza403() {
        when(temaRepository.findById(10L)).thenReturn(Optional.of(tema));
        when(usuarioClient.obtenerUsuario(5L)).thenReturn(usuario(5L, "USUARIO", true));

        assertStatus(() -> temaService.eliminarTema(10L, 5L), HttpStatus.FORBIDDEN);
        verify(comentarioRepository, never()).deleteByTemaId(any());
        verify(temaRepository, never()).delete(any());
    }

    @Test
    void eliminarTema_inexistente_lanza404() {
        when(temaRepository.findById(99L)).thenReturn(Optional.empty());

        assertStatus(() -> temaService.eliminarTema(99L, 3L), HttpStatus.NOT_FOUND);
    }
}
