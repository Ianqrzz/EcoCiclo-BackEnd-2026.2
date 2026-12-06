package br.com.ifba.ecociclo.modulos.usuario.service;

import br.com.ifba.ecociclo.infraestructure.exception.RegraNegocioException;
import br.com.ifba.ecociclo.infraestructure.validation.TelefoneValidator;
import br.com.ifba.ecociclo.modulos.administrador.model.Administrador;
import br.com.ifba.ecociclo.modulos.administrador.repository.AdministradorRepository;
import br.com.ifba.ecociclo.modulos.agendamento.enums.StatusAgendamento;
import br.com.ifba.ecociclo.modulos.agendamento.repository.AgendamentoRepository;
import br.com.ifba.ecociclo.modulos.associacao.dto.response.AssociacaoResumoDTO;
import br.com.ifba.ecociclo.modulos.avaliacao.repository.AvaliacaoRepository;
import br.com.ifba.ecociclo.modulos.coletor.model.Coletor;
import br.com.ifba.ecociclo.modulos.coletor.repository.ColetorRepository;
import br.com.ifba.ecociclo.modulos.doador.model.Doador;
import br.com.ifba.ecociclo.modulos.doador.repository.DoadorRepository;
import br.com.ifba.ecociclo.infraestructure.exception.RecursoNaoEncontradoException;
import br.com.ifba.ecociclo.modulos.resgate.repository.ResgateRepository;
import br.com.ifba.ecociclo.modulos.usuario.dto.request.CadastroRequestDTO;
import br.com.ifba.ecociclo.modulos.usuario.dto.request.UsuarioUpdateRequestDTO;
import br.com.ifba.ecociclo.modulos.usuario.dto.response.UsuarioResponseDTO;
import br.com.ifba.ecociclo.modulos.usuario.model.Usuario;
import br.com.ifba.ecociclo.modulos.usuario.repository.UsuarioRepository;
import br.com.ifba.ecociclo.infraestructure.security.SecurityActor;
import br.com.ifba.ecociclo.modulos.endereco.dto.request.EnderecoRequestDTO;
import br.com.ifba.ecociclo.modulos.endereco.dto.response.EnderecoResponseDTO;
import br.com.ifba.ecociclo.modulos.endereco.model.Endereco;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final DoadorRepository doadorRepository;
    private final ColetorRepository coletorRepository;
    private final AdministradorRepository administradorRepository;
    private final UsuarioRepository usuarioRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final AgendamentoRepository agendamentoRepository;
    private final ResgateRepository resgateRepository;
    private final AvaliacaoRepository avaliacaoRepository;

    private static final List<StatusAgendamento> STATUS_EM_ABERTO =
            List.of(StatusAgendamento.PENDENTE, StatusAgendamento.CONFIRMADO);

    @Transactional
    public UsuarioResponseDTO salvar(CadastroRequestDTO dto) {
        // O cadastro público não pode criar uma conta de administrador.
        if (dto.perfil() == br.com.ifba.ecociclo.modulos.usuario.enums.TipoPerfil.ADMINISTRADOR) {
            SecurityActor.requireAdmin();
        }
        String telefone = TelefoneValidator.normalizar(dto.telefone());
        if (telefone != null && usuarioRepository.existsByTelefone(telefone)) {
            throw telefoneDuplicado();
        }
        String senhaCriptografada = passwordEncoder.encode(dto.senha());
        Usuario usuarioSalvo;

        switch (dto.perfil()) {
            case DOADOR:
                Doador doador = Doador.builder()
                        .nome(dto.nome())
                        .cpf(dto.cpf())
                        .telefone(telefone)
                        .email(dto.email())
                        .senha(senhaCriptografada)
                        .perfil(dto.perfil())
                        .pontuacao(0.0)
                        .build();
                vincularEndereco(doador, dto.endereco());
                usuarioSalvo = doadorRepository.save(doador);
                break;

            case COLETOR:
                Coletor coletor = Coletor.builder()
                        .nome(dto.nome())
                        .cpf(dto.cpf())
                        .telefone(telefone)
                        .email(dto.email())
                        .senha(senhaCriptografada)
                        .perfil(dto.perfil())
                        .build();
                vincularEndereco(coletor, dto.endereco());
                usuarioSalvo = coletorRepository.save(coletor);
                break;

            case ADMINISTRADOR:
                Administrador admin = Administrador.builder()
                        .nome(dto.nome())
                        .cpf(dto.cpf())
                        .telefone(telefone)
                        .email(dto.email())
                        .senha(senhaCriptografada)
                        .perfil(dto.perfil())
                        .build();
                vincularEndereco(admin, dto.endereco());
                usuarioSalvo = administradorRepository.save(admin);
                break;

            default:
                throw new IllegalArgumentException("Perfil inválido para cadastro: " + dto.perfil());
        }

        return converterParaResponse(usuarioSalvo);
    }

    private void vincularEndereco(Usuario usuario, EnderecoRequestDTO enderecoDto) {
        if (enderecoDto != null) {
            Endereco endereco = new Endereco();
            endereco.setLogradouro(enderecoDto.logradouro());
            endereco.setBairro(enderecoDto.bairro());
            endereco.setCidade(enderecoDto.cidade());
            endereco.setEstado(enderecoDto.estado());
            endereco.setCep(enderecoDto.cep());
            usuario.adicionarEndereco(endereco);
        }
    }

    @Transactional
    public UsuarioResponseDTO adicionarEndereco(UUID usuarioId, EnderecoRequestDTO enderecoDto) {
        SecurityActor.requireSelfOrAdmin(usuarioId);
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado."));

        if (enderecoDto == null) {
            throw new IllegalArgumentException("Os dados do endereço são obrigatórios.");
        }

        Endereco endereco = new Endereco();
        endereco.setLogradouro(enderecoDto.logradouro());
        endereco.setBairro(enderecoDto.bairro());
        endereco.setCidade(enderecoDto.cidade());
        endereco.setEstado(enderecoDto.estado());
        endereco.setCep(enderecoDto.cep());
        usuario.adicionarEndereco(endereco);

        usuarioRepository.save(usuario);
        return converterParaResponse(usuario);
    }

    @Transactional(readOnly = true)
    public List<UsuarioResponseDTO> listarTodos() {
        SecurityActor.requireAdmin();
        return usuarioRepository.findAll().stream()
                .filter(usuario -> !usuario.isExcluido())
                .map(this::converterParaResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public UsuarioResponseDTO buscarPorId(UUID id) {
        SecurityActor.requireSelfOrAdmin(id);
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado."));
        return converterParaResponse(usuario);
    }

    /** Dados do usuário logado; para coletor, inclui as estatísticas do perfil. */
    @Transactional(readOnly = true)
    public UsuarioResponseDTO buscarPerfil(UUID id) {
        UsuarioResponseDTO dto = buscarPorId(id);
        if (dto.getPerfil() == br.com.ifba.ecociclo.modulos.usuario.enums.TipoPerfil.COLETOR) {
            dto.setAvaliacaoMedia(avaliacaoRepository.mediaNotasDoColetor(id));
            dto.setTotalAvaliacoes(avaliacaoRepository.countByAgendamento_Coletor_Id(id));
            dto.setTotalColetasConcluidas(
                    agendamentoRepository.countByColetor_IdAndStatus(id, StatusAgendamento.CONCLUIDO));
        }
        return dto;
    }

    @Transactional
    public UsuarioResponseDTO atualizar(UUID id, UsuarioUpdateRequestDTO dto) {
        SecurityActor.requireSelfOrAdmin(id);
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado."));

        if (dto.nome() != null && !dto.nome().isBlank()) {
            usuario.setNome(dto.nome().trim());
        }
        String telefone = TelefoneValidator.normalizar(dto.telefone());
        if (telefone != null) {
            if (usuarioRepository.existsByTelefoneAndIdNot(telefone, id)) {
                throw telefoneDuplicado();
            }
            usuario.setTelefone(telefone);
        }

        return converterParaResponse(usuarioRepository.save(usuario));
    }

    /**
     * Bloqueia a exclusão se houver coletas em aberto. Com histórico, anonimiza a conta
     * para manter as referências; sem vínculos, remove o registro.
     */
    @Transactional
    public void deletar(UUID id) {
        SecurityActor.requireSelfOrAdmin(id);
        Usuario usuario = usuarioRepository.findById(id)
                .filter(u -> !u.isExcluido())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado."));

        if (agendamentoRepository.existeVinculoComStatus(id, STATUS_EM_ABERTO)) {
            throw RegraNegocioException.conflito("COLETAS_PENDENTES",
                    "Não é possível excluir esta conta, pois existem coletas agendadas vinculadas a este perfil.");
        }

        boolean possuiHistorico = agendamentoRepository.existeVinculo(id) || resgateRepository.existsByDoador_Id(id);
        if (!possuiHistorico) {
            usuarioRepository.delete(usuario);
            return;
        }

        anonimizar(usuario);
        usuarioRepository.save(usuario);
    }

    private void anonimizar(Usuario usuario) {
        String marcador = "excluido-" + usuario.getId();
        usuario.setNome("Usuário excluído");
        usuario.setCpf(marcador);
        usuario.setEmail(marcador + "@ecociclo.invalid");
        usuario.setTelefone(null);
        usuario.setSenha(passwordEncoder.encode(UUID.randomUUID().toString()));
        usuario.setDataExclusao(Instant.now());
        if (usuario instanceof Coletor coletor) {
            coletor.setAssociacao(null);
        }
        // Endereços usados em agendamentos ficam, pois o histórico aponta para eles.
        new ArrayList<>(usuario.getEnderecos()).stream()
                .filter(endereco -> !agendamentoRepository.existsByEndereco_Id(endereco.getId()))
                .forEach(usuario::removerEndereco);
    }

    private RegraNegocioException telefoneDuplicado() {
        return RegraNegocioException.conflito("TELEFONE_DUPLICADO", "Este telefone já está em uso por outra conta.");
    }

    public UsuarioResponseDTO converterParaResponse(Usuario usuario) {
        EnderecoResponseDTO enderecoDto = null;
        List<EnderecoResponseDTO> enderecosDto = null;
        if (usuario.getEnderecos() != null && !usuario.getEnderecos().isEmpty()) {
            enderecosDto = usuario.getEnderecos().stream()
                    .map(e -> new EnderecoResponseDTO(
                            e.getId(),
                            e.getLogradouro(),
                            e.getBairro(),
                            e.getCidade(),
                            e.getEstado(),
                            e.getCep(),
                            e.getUsuario() != null ? e.getUsuario().getId() : null
                    ))
                    .toList();

            Endereco e = usuario.getEnderecos().get(0);
            enderecoDto = new EnderecoResponseDTO(
                    e.getId(),
                    e.getLogradouro(),
                    e.getBairro(),
                    e.getCidade(),
                    e.getEstado(),
                    e.getCep(),
                    e.getUsuario() != null ? e.getUsuario().getId() : null
            );
        }
        Double pontuacao = usuario instanceof Doador doador ? doador.getPontuacao() : null;
        AssociacaoResumoDTO associacaoDto = null;
        if (usuario instanceof Coletor coletor && coletor.getAssociacao() != null) {
            var associacao = coletor.getAssociacao();
            associacaoDto = new AssociacaoResumoDTO(
                    associacao.getId(),
                    associacao.getNome(),
                    associacao.getCnpj()
            );
        }

        return UsuarioResponseDTO.builder()
                .id(usuario.getId())
                .nome(usuario.getNome())
                .cpf(usuario.getCpf())
                .telefone(usuario.getTelefone())
                .email(usuario.getEmail())
                .perfil(usuario.getPerfil())
                .pontuacao(pontuacao)
                .endereco(enderecoDto)
                .enderecos(enderecosDto)
                .associacao(associacaoDto)
                .dataCriacao(usuario.getDataCriacao())
                .build();
    }
}
