package br.com.ifba.ecociclo.infraestructure.security;

import br.com.ifba.ecociclo.infraestructure.exception.GlobalExceptionHandler;
import br.com.ifba.ecociclo.modulos.associacao.controller.AssociacaoController;
import br.com.ifba.ecociclo.modulos.associacao.service.AssociacaoService;
import br.com.ifba.ecociclo.modulos.avaliacao.controller.AvaliacaoController;
import br.com.ifba.ecociclo.modulos.avaliacao.service.AvaliacaoService;
import br.com.ifba.ecociclo.modulos.doacao.controller.DoacaoController;
import br.com.ifba.ecociclo.modulos.doacao.service.DoacaoService;
import br.com.ifba.ecociclo.modulos.recompensa.controller.RecompensaController;
import br.com.ifba.ecociclo.modulos.recompensa.service.RecompensaService;
import br.com.ifba.ecociclo.modulos.resgate.controller.ResgateController;
import br.com.ifba.ecociclo.modulos.resgate.service.ResgateService;
import br.com.ifba.ecociclo.modulos.usuario.model.Usuario;
import br.com.ifba.ecociclo.modulos.usuario.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.oneOf;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Confere, rota a rota, o que cada perfil pode alcançar (issue #9). */
@WebMvcTest(controllers = {
        AssociacaoController.class, AvaliacaoController.class, RecompensaController.class,
        DoacaoController.class, ResgateController.class})
@Import({SecurityConfig.class, SecurityFilter.class, ErroSegurancaHandler.class, GlobalExceptionHandler.class})
class RotasPorPerfilTest {

    private static final String TOKEN_DOADOR = "token-doador";
    private static final String TOKEN_COLETOR = "token-coletor";
    private static final String TOKEN_ADMIN = "token-admin";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private AssociacaoService associacaoService;
    @MockitoBean
    private AvaliacaoService avaliacaoService;
    @MockitoBean
    private RecompensaService recompensaService;
    @MockitoBean
    private DoacaoService doacaoService;
    @MockitoBean
    private ResgateService resgateService;
    @MockitoBean
    private TokenService tokenService;
    @MockitoBean
    private UsuarioRepository repository;

    @BeforeEach
    void cadastrarUsuarios() {
        registrar(TOKEN_DOADOR, "doador@teste.com", "ROLE_DOADOR");
        registrar(TOKEN_COLETOR, "coletor@teste.com", "ROLE_COLETOR");
        registrar(TOKEN_ADMIN, "admin@teste.com", "ROLE_ADMINISTRADOR");
    }

    private void registrar(String token, String email, String role) {
        Usuario usuario = mock(Usuario.class);
        doReturn(List.of(new SimpleGrantedAuthority(role))).when(usuario).getAuthorities();
        when(tokenService.getSubject(token)).thenReturn(email);
        when(repository.findByEmail(email)).thenReturn(usuario);
    }

    private org.springframework.test.web.servlet.ResultActions chamar(String metodo, String url, String token)
            throws Exception {
        var requisicao = request(HttpMethod.valueOf(metodo), url)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}");
        if (token != null) {
            requisicao.header("Authorization", "Bearer " + token);
        }
        return mvc.perform(requisicao);
    }

    private static final String ROTAS_DO_ADMINISTRADOR = """
            POST,/api/associacoes
            PUT,/api/associacoes/00000000-0000-0000-0000-000000000001
            DELETE,/api/associacoes/00000000-0000-0000-0000-000000000001
            GET,/api/associacoes/coletores
            PUT,/api/associacoes/00000000-0000-0000-0000-000000000001/coletores/00000000-0000-0000-0000-000000000002
            GET,/api/associacoes/00000000-0000-0000-0000-000000000001/membros
            GET,/api/avaliacoes
            POST,/api/recompensas
            PUT,/api/recompensas/00000000-0000-0000-0000-000000000001
            DELETE,/api/recompensas/00000000-0000-0000-0000-000000000001
            PATCH,/api/recompensas/resgates/00000000-0000-0000-0000-000000000001/confirmar-retirada
            POST,/api/doacoes
            GET,/api/doacoes
            GET,/api/resgates/pendentes
            """;

    @ParameterizedTest(name = "doador recebe 403 em {0} {1}")
    @CsvSource(textBlock = ROTAS_DO_ADMINISTRADOR)
    void doadorNaoAcessaRotasDoAdministrador(String metodo, String url) throws Exception {
        chamar(metodo, url, TOKEN_DOADOR).andExpect(status().isForbidden());
    }

    @ParameterizedTest(name = "coletor recebe 403 em {0} {1}")
    @CsvSource(textBlock = ROTAS_DO_ADMINISTRADOR)
    void coletorNaoAcessaRotasDoAdministrador(String metodo, String url) throws Exception {
        chamar(metodo, url, TOKEN_COLETOR).andExpect(status().isForbidden());
    }

    @ParameterizedTest(name = "sem token recebe 401 em {0} {1}")
    @CsvSource(textBlock = ROTAS_DO_ADMINISTRADOR)
    void semTokenNaoAcessaRotasDoAdministrador(String metodo, String url) throws Exception {
        chamar(metodo, url, null).andExpect(status().isUnauthorized());
    }

    @ParameterizedTest(name = "administrador passa pela segurança em {0} {1}")
    @CsvSource(textBlock = ROTAS_DO_ADMINISTRADOR)
    void administradorAcessaRotasDoAdministrador(String metodo, String url) throws Exception {
        chamar(metodo, url, TOKEN_ADMIN).andExpect(status().is(not(oneOf(401, 403))));
    }

    @ParameterizedTest(name = "doador passa pela segurança em {0} {1}")
    @CsvSource(textBlock = """
            GET,/api/associacoes
            GET,/api/associacoes/00000000-0000-0000-0000-000000000001
            POST,/api/avaliacoes
            GET,/api/avaliacoes/00000000-0000-0000-0000-000000000001
            PUT,/api/avaliacoes/00000000-0000-0000-0000-000000000001
            DELETE,/api/avaliacoes/00000000-0000-0000-0000-000000000001
            GET,/api/recompensas
            POST,/api/recompensas/00000000-0000-0000-0000-000000000001/resgatar
            """)
    void doadorAcessaRotasLiberadasParaPerfisComuns(String metodo, String url) throws Exception {
        chamar(metodo, url, TOKEN_DOADOR).andExpect(status().is(not(oneOf(401, 403))));
    }
}
