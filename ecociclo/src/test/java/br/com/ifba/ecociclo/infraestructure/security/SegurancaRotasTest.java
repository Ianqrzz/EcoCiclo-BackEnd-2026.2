package br.com.ifba.ecociclo.infraestructure.security;

import br.com.ifba.ecociclo.infraestructure.exception.GlobalExceptionHandler;
import br.com.ifba.ecociclo.modulos.usuario.controller.UsuarioController;
import br.com.ifba.ecociclo.modulos.usuario.model.Usuario;
import br.com.ifba.ecociclo.modulos.usuario.repository.UsuarioRepository;
import br.com.ifba.ecociclo.modulos.usuario.service.RecuperacaoSenhaService;
import br.com.ifba.ecociclo.modulos.usuario.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UsuarioController.class)
@Import({SecurityConfig.class, SecurityFilter.class, ErroSegurancaHandler.class, GlobalExceptionHandler.class})
class SegurancaRotasTest {

    private static final String TOKEN = "token-valido";
    private static final String EMAIL = "a@b.com";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private UsuarioService usuarioService;

    @MockitoBean
    private RecuperacaoSenhaService recuperacaoSenhaService;

    @MockitoBean
    private TokenService tokenService;

    @MockitoBean
    private UsuarioRepository repository;

    @Test
    void semTokenRetorna401EmJson() throws Exception {
        mvc.perform(get("/api/usuarios/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Não autenticado"));
    }

    @Test
    void tokenInvalidoRetorna401() throws Exception {
        when(tokenService.getSubject(anyString())).thenReturn("");

        mvc.perform(get("/api/usuarios/me").header("Authorization", "Bearer " + TOKEN))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenValidoAcessaRotaProtegidaRetorna200() throws Exception {
        UUID id = UUID.randomUUID();
        Usuario usuario = org.mockito.Mockito.mock(Usuario.class);
        when(usuario.getId()).thenReturn(id);
        when(tokenService.getSubject(TOKEN)).thenReturn(EMAIL);
        when(repository.findByEmail(EMAIL)).thenReturn(usuario);

        mvc.perform(get("/api/usuarios/me").header("Authorization", "Bearer " + TOKEN))
                .andExpect(status().isOk());
    }
}
