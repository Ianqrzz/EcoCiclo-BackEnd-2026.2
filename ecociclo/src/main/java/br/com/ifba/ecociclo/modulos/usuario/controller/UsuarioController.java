package br.com.ifba.ecociclo.modulos.usuario.controller;

import br.com.ifba.ecociclo.infraestructure.security.TokenService;
import br.com.ifba.ecociclo.modulos.endereco.dto.request.EnderecoRequestDTO;
import br.com.ifba.ecociclo.modulos.usuario.dto.request.CadastroRequestDTO;
import br.com.ifba.ecociclo.modulos.usuario.dto.request.RecuperarSenhaRequestDTO;
import br.com.ifba.ecociclo.modulos.usuario.dto.request.RedefinirSenhaRequestDTO;
import br.com.ifba.ecociclo.modulos.usuario.dto.request.UsuarioUpdateRequestDTO;
import br.com.ifba.ecociclo.modulos.usuario.dto.request.ValidarCodigoRequestDTO;
import br.com.ifba.ecociclo.modulos.usuario.dto.response.UsuarioResponseDTO;
import br.com.ifba.ecociclo.modulos.usuario.model.Usuario;
import br.com.ifba.ecociclo.modulos.usuario.service.RecuperacaoSenhaService;
import br.com.ifba.ecociclo.modulos.usuario.service.UsuarioService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/usuarios")
@RequiredArgsConstructor
public class UsuarioController {

    private final UsuarioService usuarioService;
    private final AuthenticationManager manager;
    private final TokenService tokenService;
    private final RecuperacaoSenhaService recuperacaoSenhaService;

    // --- RECUPERAÇÃO DE SENHA (rotas públicas) ---

    /** Passo 1: envia o código por e-mail. Responde 204 exista o e-mail ou não. */
    @PostMapping("/recuperar-senha")
    public ResponseEntity<Void> solicitarRecuperacaoSenha(@Valid @RequestBody RecuperarSenhaRequestDTO dto) {
        recuperacaoSenhaService.solicitar(dto.email());
        return ResponseEntity.noContent().build();
    }

    /** Passo 2 (opcional): confere o código sem consumi-lo. */
    @PostMapping("/recuperar-senha/validar")
    public ResponseEntity<Void> validarCodigoRecuperacao(@Valid @RequestBody ValidarCodigoRequestDTO dto) {
        recuperacaoSenhaService.validar(dto.email(), dto.codigo());
        return ResponseEntity.noContent().build();
    }

    /** Passo 3: troca a senha e consome o código. */
    @PostMapping("/redefinir-senha")
    public ResponseEntity<Void> redefinirSenha(@Valid @RequestBody RedefinirSenhaRequestDTO dto) {
        recuperacaoSenhaService.redefinir(dto.email(), dto.codigo(), dto.novaSenha());
        return ResponseEntity.noContent().build();
    }

    // --- NOVO ENDPOINT DE LOGIN ---
    @PostMapping("/login")
    public ResponseEntity<?> efetuarLogin(@Valid @RequestBody AutenticacaoDTO dados) {
        try {
            var authenticationToken = new UsernamePasswordAuthenticationToken(dados.email(), dados.senha());
            var authentication = manager.authenticate(authenticationToken);

            var tokenJWT = tokenService.gerarToken((Usuario) authentication.getPrincipal());

            return ResponseEntity.ok(new TokenResponseDTO(tokenJWT));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Email ou senha incorretos");
        }
    }

    @PostMapping
    public ResponseEntity<UsuarioResponseDTO> criar(@Valid @RequestBody CadastroRequestDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(usuarioService.salvar(dto));
    }

    @PostMapping("/{id}/enderecos")
    public ResponseEntity<UsuarioResponseDTO> adicionarEndereco(@PathVariable UUID id,
                                                                @Valid @RequestBody EnderecoRequestDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(usuarioService.adicionarEndereco(id, dto));
    }

    @GetMapping
    public ResponseEntity<List<UsuarioResponseDTO>> listarTodos() {
        return ResponseEntity.ok(usuarioService.listarTodos());
    }

    @GetMapping("/{id}")
    public ResponseEntity<UsuarioResponseDTO> buscarPorId(@PathVariable UUID id) {
        return ResponseEntity.ok(usuarioService.buscarPorId(id));
    }



    @GetMapping("/me")
    public ResponseEntity<?> obterUsuarioLogado() {
        // Pega as informações do usuário que o Spring Security validou através do Token
        var authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication != null && authentication.getPrincipal() instanceof Usuario) {
            var usuarioLogado = (Usuario) authentication.getPrincipal();
            // Usa o serviço que você já tem para buscar o usuário pelo ID e retornar como DTO
            return ResponseEntity.ok(usuarioService.buscarPerfil(usuarioLogado.getId()));
        }

        // Retorna 401 em vez de estourar Erro 500 no servidor
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Sessão inválida ou não autenticada.");
    }

    @PutMapping("/{id}")
    public ResponseEntity<UsuarioResponseDTO> atualizar(@PathVariable UUID id, @Valid @RequestBody UsuarioUpdateRequestDTO dto) {
        return ResponseEntity.ok(usuarioService.atualizar(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletar(@PathVariable UUID id) {
        usuarioService.deletar(id);
        return ResponseEntity.noContent().build();
    }
}

// --- DTOs auxiliares para o Login ---
// Se preferir, você pode criar essas classes/records dentro do seu pacote 'dto' depois.
record AutenticacaoDTO(@Size(max = 180) String email, @Size(max = 100) String senha) {}
record TokenResponseDTO(String token) {}
