package ms.foro.config;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ms.foro.model.Categoria;
import ms.foro.repository.CategoriaRepository;

@ExtendWith(MockitoExtension.class)
class CargaCategoriasTest {

    @Mock
    private CategoriaRepository categoriaRepository;

    @InjectMocks
    private CargaCategorias cargaCategorias;

    @Test
    void run_creaSoloLasCategoriasQueNoExisten() {
        when(categoriaRepository.existsByNombre(anyString())).thenReturn(false);
        when(categoriaRepository.existsByNombre("Tecnología")).thenReturn(true);

        cargaCategorias.run();

        // 5 categorías definidas, 1 ya existía
        verify(categoriaRepository, times(4)).save(any(Categoria.class));
    }
}
