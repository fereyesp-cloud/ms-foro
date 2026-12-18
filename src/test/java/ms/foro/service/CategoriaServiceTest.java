package ms.foro.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ms.foro.model.Categoria;
import ms.foro.repository.CategoriaRepository;

@ExtendWith(MockitoExtension.class)
class CategoriaServiceTest {

    @Mock
    private CategoriaRepository categoriaRepository;

    @InjectMocks
    private CategoriaService categoriaService;

    @Test
    void listar_retornaCategoriasDelRepositorio() {
        Categoria categoria = new Categoria();
        categoria.setId(6L);
        categoria.setNombre("Tecnología");
        when(categoriaRepository.findAll()).thenReturn(List.of(categoria));

        assertThat(categoriaService.listar()).extracting(Categoria::getNombre).containsExactly("Tecnología");
    }
}
