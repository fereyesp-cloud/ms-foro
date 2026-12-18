package ms.foro.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withResourceNotFound;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.io.IOException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import ms.foro.dto.UsuarioDTO;

class UsuarioClientTest {

    private MockRestServiceServer servidor;
    private UsuarioClient usuarioClient;

    @BeforeEach
    void setUp() {
        // Simula ms-usuarios: no se hace ninguna llamada real por la red
        RestClient.Builder builder = RestClient.builder().baseUrl("http://ms-usuarios:8081");
        servidor = MockRestServiceServer.bindTo(builder).build();
        usuarioClient = new UsuarioClient(builder.build());
    }

    @Test
    void obtenerUsuario_existente_retornaUsuario() {
        servidor.expect(requestTo("http://ms-usuarios:8081/api/usuarios/3"))
            .andRespond(withSuccess("{\"id\":3,\"nombre\":\"Ana\",\"rol\":\"USUARIO\",\"activo\":true}",
                MediaType.APPLICATION_JSON));

        UsuarioDTO usuario = usuarioClient.obtenerUsuario(3L);

        assertThat(usuario.getNombre()).isEqualTo("Ana");
        assertThat(usuario.getActivo()).isTrue();
        servidor.verify();
    }

    @Test
    void obtenerUsuario_inexistente_lanza404() {
        servidor.expect(requestTo("http://ms-usuarios:8081/api/usuarios/99")).andRespond(withResourceNotFound());

        assertThatThrownBy(() -> usuarioClient.obtenerUsuario(99L))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void obtenerUsuario_servicioCaido_lanza503() {
        servidor.expect(requestTo("http://ms-usuarios:8081/api/usuarios/3"))
            .andRespond(request -> {
                throw new IOException("Conexión rechazada");
            });

        assertThatThrownBy(() -> usuarioClient.obtenerUsuario(3L))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                .isEqualTo(HttpStatus.SERVICE_UNAVAILABLE));
    }
}
