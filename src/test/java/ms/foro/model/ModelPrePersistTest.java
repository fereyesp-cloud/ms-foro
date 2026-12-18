package ms.foro.model;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ModelPrePersistTest {

    @Test
    void tema_prePersist_asignaFechaDeCreacion() {
        Tema tema = new Tema();

        tema.prePersist();

        assertThat(tema.getFechaCreacion()).isNotNull();
    }

    @Test
    void comentario_prePersist_asignaFechaDeCreacion() {
        Comentario comentario = new Comentario();

        comentario.prePersist();

        assertThat(comentario.getFechaCreacion()).isNotNull();
    }
}
