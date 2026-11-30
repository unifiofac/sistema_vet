package br.edu.vet.vetbackend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.edu.vet.vetbackend.entidades.Cliente;
import br.edu.vet.vetbackend.entidades.Recepcionista;
import br.edu.vet.vetbackend.entidades.Veterinario;
import br.edu.vet.vetbackend.repositorios.ClienteRepository;
import br.edu.vet.vetbackend.repositorios.RecepcionistaRepository;
import br.edu.vet.vetbackend.repositorios.VeterinarioRepository;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ApiSegurancaTests {

    private static final String SENHA = "senha-de-teste-123";

    @Value("${local.server.port}") int porta;
    @Autowired VeterinarioRepository veterinarios;
    @Autowired RecepcionistaRepository recepcionistas;
    @Autowired ClienteRepository clientes;
    @Autowired PasswordEncoder encoder;

    final HttpClient http = HttpClient.newHttpClient();
    String tokenVet;
    String tokenRecep;
    String tokenCliente;

    @BeforeAll
    void criarUsuarios() throws Exception {
        Veterinario v = new Veterinario();
        v.setNome("Vet Api");
        v.setEmail("vet.api@teste.com");
        v.setCrmv("CRMV-API");
        v.setSenha(encoder.encode(SENHA));
        veterinarios.save(v);

        Recepcionista r = new Recepcionista();
        r.setNome("Recep Api");
        r.setEmail("recep.api@teste.com");
        r.setSenha(encoder.encode(SENHA));
        recepcionistas.save(r);

        Cliente c = new Cliente();
        c.setNome("Cliente Api");
        c.setEmail("cliente.api@teste.com");
        c.setSenha(encoder.encode(SENHA));
        clientes.save(c);

        tokenVet = entrar("vet.api@teste.com");
        tokenRecep = entrar("recep.api@teste.com");
        tokenCliente = entrar("cliente.api@teste.com");
    }

    @Test
    void semTokenNaoAcessaNada() throws Exception {
        assertEquals(401, enviar("GET", "/api/clientes", null, null).statusCode());
        assertEquals(401, enviar("GET", "/api/agendamentos", null, null).statusCode());
        assertEquals(401, enviar("GET", "/api/auditoria", null, null).statusCode());
    }

    @Test
    void healthEPublico() throws Exception {
        assertEquals(200, enviar("GET", "/api/health", null, null).statusCode());
    }

    @Test
    void loginComSenhaErradaDevolve401() throws Exception {
        String corpo = "{\"email\":\"vet.api@teste.com\",\"senha\":\"errada-123\"}";
        assertEquals(401, enviar("POST", "/api/auth/login", null, corpo).statusCode());
    }

    @Test
    void clienteNaoAcessaAreaDaClinica() throws Exception {
        assertEquals(403, enviar("GET", "/api/clientes", tokenCliente, null).statusCode());
        assertEquals(403, enviar("GET", "/api/agendamentos", tokenCliente, null).statusCode());
        assertEquals(403, enviar("GET", "/api/auditoria", tokenCliente, null).statusCode());
        assertEquals(200, enviar("GET", "/api/pacientes/meus", tokenCliente, null).statusCode());
        assertEquals(200, enviar("GET", "/api/agendamentos/meus", tokenCliente, null).statusCode());
    }

    @Test
    void somenteClienteUsaAsRotasMeus() throws Exception {
        assertEquals(403, enviar("GET", "/api/agendamentos/meus", tokenVet, null).statusCode());
        assertEquals(403, enviar("GET", "/api/pacientes/meus", tokenRecep, null).statusCode());
    }

    @Test
    void recepcionistaNaoExcluiNemVeAuditoria() throws Exception {
        assertEquals(403, enviar("DELETE", "/api/clientes/1", tokenRecep, null).statusCode());
        assertEquals(403, enviar("GET", "/api/auditoria", tokenRecep, null).statusCode());
        assertEquals(403, enviar("POST", "/api/bloqueios", tokenRecep, "{}").statusCode());
        assertEquals(200, enviar("GET", "/api/bloqueios", tokenRecep, null).statusCode());
        assertEquals(403, enviar("PUT", "/api/agendamentos/1/atendimento", tokenRecep, "{\"diagnostico\":\"x\"}").statusCode());
    }

    @Test
    void veterinarioVeAuditoriaEBloqueios() throws Exception {
        assertEquals(200, enviar("GET", "/api/auditoria", tokenVet, null).statusCode());
        assertEquals(200, enviar("GET", "/api/bloqueios", tokenVet, null).statusCode());
    }

    @Test
    void cpfInvalidoERejeitadoEValidoEAceito() throws Exception {
        String invalido = "{\"nome\":\"Fulano\",\"email\":\"cpf.ruim@teste.com\",\"cpf\":\"111.222.333-44\",\"senha\":\"senha123\"}";
        HttpResponse<String> ruim = enviar("POST", "/api/clientes", tokenRecep, invalido);
        assertEquals(400, ruim.statusCode());
        assertTrue(ruim.body().contains("CPF inválido"));

        String valido = "{\"nome\":\"Fulano\",\"email\":\"cpf.bom@teste.com\",\"cpf\":\"529.982.247-25\","
                + "\"telefone\":\"(11) 91234-5678\",\"senha\":\"senha123\"}";
        assertEquals(201, enviar("POST", "/api/clientes", tokenRecep, valido).statusCode());
    }

    @Test
    void alterarSenhaExigeSenhaAtualCorreta() throws Exception {
        String errada = "{\"senhaAtual\":\"nao-e-essa\",\"novaSenha\":\"outra-senha-1\"}";
        assertEquals(409, enviar("POST", "/api/auth/senha", tokenCliente, errada).statusCode());
        assertEquals(401, enviar("POST", "/api/auth/senha", null, errada).statusCode());
    }

    @Test
    void acoesDeEscritaFicamNaAuditoria() throws Exception {
        String corpo = "{\"nome\":\"Auditado\",\"email\":\"auditado@teste.com\",\"senha\":\"senha123\"}";
        assertEquals(201, enviar("POST", "/api/clientes", tokenRecep, corpo).statusCode());
        HttpResponse<String> lista = enviar("GET", "/api/auditoria", tokenVet, null);
        assertTrue(lista.body().contains("/api/clientes"));
        assertTrue(lista.body().contains("recepcionista"));
    }

    private String entrar(String email) throws Exception {
        String corpo = "{\"email\":\"" + email + "\",\"senha\":\"" + SENHA + "\"}";
        HttpResponse<String> r = enviar("POST", "/api/auth/login", null, corpo);
        assertEquals(200, r.statusCode());
        Matcher m = Pattern.compile("\"token\"\\s*:\\s*\"([^\"]+)\"").matcher(r.body());
        assertTrue(m.find());
        String token = m.group(1);
        assertNotNull(token);
        return token;
    }

    private HttpResponse<String> enviar(String metodo, String caminho, String token, String corpo) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create("http://localhost:" + porta + caminho))
                .header("Content-Type", "application/json");
        if (token != null) b.header("Authorization", "Bearer " + token);
        HttpRequest.BodyPublisher dados = corpo == null
                ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(corpo);
        b.method(metodo, dados);
        return http.send(b.build(), HttpResponse.BodyHandlers.ofString());
    }
}
