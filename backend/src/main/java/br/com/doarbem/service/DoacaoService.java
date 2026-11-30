package br.com.doarbem.service;

import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import br.com.doarbem.dto.AtualizarDoacaoRequestDTO;
import br.com.doarbem.dto.CriarDoacaoRequestDTO;
import br.com.doarbem.dto.DoacaoProximaResponseDTO;
import br.com.doarbem.dto.HistoricoDoacaoResponseDTO;
import br.com.doarbem.dto.InstituicaoSelecionadaDTO;
import br.com.doarbem.model.StatusDoacao;
import br.com.doarbem.model.StatusInteresse;
import br.com.doarbem.model.DoacaoModel;
import br.com.doarbem.model.InteresseModel;
import br.com.doarbem.model.TipoPerfil;
import br.com.doarbem.model.UsuarioModel;
import br.com.doarbem.model.CategoriaDoacao;
import br.com.doarbem.repository.DoacaoRepository;
import br.com.doarbem.repository.UsuarioRepository;
import br.com.doarbem.repository.DoacaoSpecifications;
import br.com.doarbem.repository.InteresseRepository;


@Service
public class DoacaoService {

    private final DoacaoRepository doacaoRepository;
    private final UsuarioRepository usuarioRepository;
    private final InteresseRepository interesseRepository;
    private final AvaliacaoService avaliacaoService;

    public DoacaoService(
            DoacaoRepository doacaoRepository,
            UsuarioRepository usuarioRepository,
            InteresseRepository interesseRepository,
            AvaliacaoService avaliacaoService) {
        this.doacaoRepository = doacaoRepository;
        this.usuarioRepository = usuarioRepository;
        this.interesseRepository = interesseRepository;
        this.avaliacaoService = avaliacaoService;
    }

    @Transactional
    public DoacaoModel criar(CriarDoacaoRequestDTO request, Long doadorId) {
        UsuarioModel doador = usuarioRepository.findById(doadorId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Usuário não encontrado."
            ));

        if (doador.getTipoPerfil() != TipoPerfil.DOADOR) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Somente doadores podem cadastrar doações."
            );
        }

        DoacaoModel doacao = new DoacaoModel();
        doacao.setDoador(doador);
        doacao.setTitulo(request.titulo().trim());
        doacao.setCategoria(request.categoria());
        doacao.setDescricao(request.descricao().trim());
        doacao.setEstado(request.estado().trim().toUpperCase(Locale.ROOT));
        doacao.setCidade(request.cidade().trim());
        doacao.setBairro(request.bairro().trim());

        return doacaoRepository.save(doacao);
    }

    @Transactional(readOnly = true)
    public Page<DoacaoModel> listarDisponiveis(int pagina, int tamanho) {
        return listarDisponiveis(
                pagina, tamanho, null, null, null, null, null, Sort.Direction.DESC);
    }
    
    @Transactional(readOnly = true)
    public Page<DoacaoModel> listarDisponiveis(
            int pagina,
            int tamanho,
            CategoriaDoacao categoria,
            String estado,
            String cidade,
            String bairro,
            String termo,
            Sort.Direction ordenacao) {
            
        if (pagina < 0 || tamanho < 1) {
            throw new IllegalArgumentException(
                "A página deve ser zero ou maior e o tamanho deve ser positivo."
            );
        }
    
        int tamanhoPagina = Math.min(tamanho, 12);
        PageRequest paginacao = PageRequest.of(
            pagina,
            tamanhoPagina,
            Sort.by(ordenacao, DoacaoModel::getCriadoEm)
        );
    
        String estadoNormalizado = estado == null || estado.isBlank()
            ? null
            : estado.trim().toUpperCase(Locale.ROOT);
        String cidadeNormalizada = cidade == null || cidade.isBlank()
            ? null
            : cidade.trim();
        String bairroNormalizado = bairro == null || bairro.isBlank()
            ? null
            : bairro.trim();
        String termoNormalizado = termo == null || termo.isBlank()
            ? null
            : termo.trim();
    
        Specification<DoacaoModel> filtros =
            DoacaoSpecifications.comStatus(StatusDoacao.DISPONIVEL)
                .and(DoacaoSpecifications.comCategoria(categoria))
                .and(DoacaoSpecifications.comEstado(estadoNormalizado))
                .and(DoacaoSpecifications.comCidade(cidadeNormalizada))
                .and(DoacaoSpecifications.comBairro(bairroNormalizado))
                .and(DoacaoSpecifications.comTermo(termoNormalizado));
    
        return doacaoRepository.findAll(filtros, paginacao);
    }

    @Transactional(readOnly = true)
    public DoacaoModel buscarDisponivelPorId(Long id) {
        return doacaoRepository.findById(id)
            .filter(doacao -> doacao.getStatus() == StatusDoacao.DISPONIVEL)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Doação não encontrada."
            ));
    }

    @Transactional(readOnly = true)
    public List<DoacaoProximaResponseDTO> buscarProximas(Long doacaoId) {
        DoacaoModel doacaoAtual = buscarDisponivelPorId(doacaoId);

        return doacaoRepository.buscarProximas(
                doacaoAtual.getId(),
                StatusDoacao.DISPONIVEL,
                doacaoAtual.getEstado(),
                doacaoAtual.getCidade(),
                doacaoAtual.getBairro(),
                PageRequest.of(0, 3)
            )
            .stream()
            .map(doacao -> new DoacaoProximaResponseDTO(
                doacao.getId(),
                doacao.getTitulo(),
                doacao.getCategoria(),
                doacao.getCriadoEm(),
                doacao.getBairro(),
                doacao.getCidade(),
                doacao.getEstado(),
                doacao.getStatus()
            ))
            .toList();
    }

    @Transactional
    public DoacaoModel atualizar(
            Long doacaoId,
            Long doadorId,
            AtualizarDoacaoRequestDTO request) {

        if (request.titulo() == null
                && request.categoria() == null
                && request.descricao() == null
                && request.estado() == null
                && request.cidade() == null
                && request.bairro() == null) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Informe ao menos um campo para atualizar."
            );
        }

        DoacaoModel doacao = doacaoRepository.findById(doacaoId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Doação não encontrada."
            ));

        if (!doacao.getDoador().getId().equals(doadorId)) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Somente o doador proprietário pode editar a doação."
            );
        }

        if (doacao.getStatus() != StatusDoacao.DISPONIVEL) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Somente doações disponíveis podem ser editadas."
            );
        }

        if (request.titulo() != null) {
            String titulo = request.titulo().trim();
            if (titulo.length() < 5 || titulo.length() > 80) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "O título deve ter entre 5 e 80 caracteres."
                );
            }
            doacao.setTitulo(titulo);
        }

        if (request.categoria() != null) {
            doacao.setCategoria(request.categoria());
        }

        if (request.descricao() != null) {
            String descricao = request.descricao().trim();
            if (descricao.length() < 20 || descricao.length() > 600) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A descrição deve ter entre 20 e 600 caracteres."
                );
            }
            doacao.setDescricao(descricao);
        }

        if (request.estado() != null) {
            doacao.setEstado(request.estado().trim().toUpperCase(Locale.ROOT));
        }

        if (request.cidade() != null) {
            String cidade = request.cidade().trim();
            if (cidade.isEmpty()) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A cidade não pode ficar vazia."
                );
            }
            doacao.setCidade(cidade);
        }

        if (request.bairro() != null) {
            String bairro = request.bairro().trim();
            if (bairro.isEmpty()) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "O bairro não pode ficar vazio."
                );
            }
            doacao.setBairro(bairro);
        }

        return doacaoRepository.save(doacao);
    }

    @Transactional
    public DoacaoModel cancelar(Long doacaoId, Long doadorId) {
        DoacaoModel doacao = doacaoRepository.findById(doacaoId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Doação não encontrada."
            ));

        if (!doacao.getDoador().getId().equals(doadorId)) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Somente o doador proprietário pode cancelar a doação."
            );
        }

        if (doacao.getStatus() != StatusDoacao.DISPONIVEL
                && doacao.getStatus() != StatusDoacao.EM_NEGOCIACAO) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Somente doações disponíveis ou em negociação podem ser canceladas."
            );
        }

        List<InteresseModel> interessesAtivos =
            interesseRepository.findByDoacao_IdAndStatusInOrderByManifestadoEmAsc(
                doacaoId,
                List.of(StatusInteresse.PENDENTE, StatusInteresse.SELECIONADO)
            );

        interessesAtivos.forEach(interesse ->
            interesse.setStatus(StatusInteresse.CANCELADO)
        );

        interesseRepository.saveAll(interessesAtivos);

        doacao.setStatus(StatusDoacao.CANCELADA);
        return doacaoRepository.save(doacao);
    }

    @Transactional(readOnly = true)
    public Page<DoacaoModel> listarHistoricoDoDoador(
            Long doadorId,
            StatusDoacao status,
            int pagina,
            int tamanho,
            Sort.Direction ordenacao) {
            
        validarPaginacaoHistorico(pagina, tamanho, ordenacao);
            
        UsuarioModel doador = usuarioRepository.findById(doadorId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Usuário não encontrado."
            ));
        
        if (doador.getTipoPerfil() != TipoPerfil.DOADOR) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Somente doadores podem consultar este histórico."
            );
        }
    
        var filtros = DoacaoSpecifications.doDoador(doadorId)
            .and(DoacaoSpecifications.comStatus(status));
    
        var paginacao = PageRequest.of(
            pagina,
            tamanho,
            Sort.by(ordenacao, DoacaoModel::getCriadoEm)
                .and(Sort.by(ordenacao, DoacaoModel::getId))
        );
    
        return doacaoRepository.findAll(filtros, paginacao);
    }
    
    private void validarPaginacaoHistorico(
            int pagina,
            int tamanho,
            Sort.Direction ordenacao) {
            
        if (pagina < 0 || tamanho < 1 || tamanho > 12 || ordenacao == null) {
            throw new IllegalArgumentException(
                "Informe página válida, tamanho entre 1 e 12 e ordenação ASC ou DESC."
            );
        }
    }

    @Transactional(readOnly = true)
    public Page<HistoricoDoacaoResponseDTO> buscarHistoricoDoDoador(
            Long doadorId,
            StatusDoacao status,
            int pagina,
            int tamanho,
            Sort.Direction ordenacao) {

        Page<DoacaoModel> doacoes = listarHistoricoDoDoador(
            doadorId, status, pagina, tamanho, ordenacao
        );

        List<Long> doacaoIds = doacoes.getContent().stream()
            .map(DoacaoModel::getId)
            .toList();

        Map<Long, Long> quantidadesInteresses = new HashMap<>();
        Map<Long, Long> quantidadesInteressesSelecionados = new HashMap<>();
        Map<Long, InstituicaoSelecionadaDTO> instituicoesSelecionadas =
            new HashMap<>();
        Set<Long> doacoesJaAvaliadas = new HashSet<>();

        if (!doacaoIds.isEmpty()) {
            interesseRepository.contarInteressesPorDoacaoIds(
                doacaoIds,
                List.of(StatusInteresse.PENDENTE)
            ).forEach(item -> quantidadesInteresses.put(
                item.getDoacaoId(),
                item.getQuantidadeInteresses()
            ));

            interesseRepository.contarInteressesPorDoacaoIds(
                doacaoIds,
                List.of(StatusInteresse.SELECIONADO)
            ).forEach(item -> quantidadesInteressesSelecionados.put(
                item.getDoacaoId(),
                item.getQuantidadeInteresses()
            ));

            var selecionadas =
                interesseRepository.buscarInstituicoesSelecionadas(
                    doacaoIds,
                    StatusInteresse.SELECIONADO
                );

            var reputacoes = avaliacaoService.buscarReputacoes(
                selecionadas.stream()
                    .map(item -> item.getInstituicaoId())
                    .toList()
            );

            selecionadas.forEach(item -> instituicoesSelecionadas.put(
                item.getDoacaoId(),
                new InstituicaoSelecionadaDTO(
                    item.getInstituicaoId(),
                    item.getNome(),
                    reputacoes.get(item.getInstituicaoId())
                )
            ));

            List<Long> doacoesFinalizadas = doacoes.getContent().stream()
                .filter(doacao -> doacao.getStatus() == StatusDoacao.FINALIZADA)
                .map(DoacaoModel::getId)
                .toList();

            doacoesJaAvaliadas.addAll(
                avaliacaoService.buscarDoacaoIdsAvaliadas(
                    doadorId,
                    doacoesFinalizadas
                )
            );
        }

        return doacoes.map(doacao -> new HistoricoDoacaoResponseDTO(
            doacao.getId(),
            doacao.getTitulo(),
            doacao.getCategoria(),
            doacao.getEstado(),
            doacao.getCidade(),
            doacao.getBairro(),
            doacao.getStatus(),
            doacao.getCriadoEm(),
            doacao.getAtualizadoEm(),
            instituicoesSelecionadas.get(doacao.getId()),
            instituicoesSelecionadas.containsKey(doacao.getId())
                ? null
                : quantidadesInteresses.getOrDefault(doacao.getId(), 0L),
            doacao.getStatus() == StatusDoacao.FINALIZADA
                && quantidadesInteressesSelecionados.getOrDefault(
                    doacao.getId(), 0L
                ) == 1L
                && !doacoesJaAvaliadas.contains(doacao.getId())
        ));
    }
}
