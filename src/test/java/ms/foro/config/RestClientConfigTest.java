package ms.foro.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

class RestClientConfigTest {

    @Test
    void usuariosRestClient_seCreaConLaUrlConfigurada() {
        RestClient client = new RestClientConfig().usuariosRestClient("http://ms-usuarios:8081");

        assertThat(client).isNotNull();
    }
}
