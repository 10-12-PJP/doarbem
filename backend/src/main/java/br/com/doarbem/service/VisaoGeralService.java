package br.com.doarbem.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import br.com.doarbem.dto.ReputacaoResponseDTO;
import br.com.doarbem.dto.VisaoGeralResponseDTO;
import br.com.doarbem.model.StatusDoacao;
import br.com.doarbem.model.StatusInteresse;
import br.com.doarbem.model.TipoPerfil;
import br.com.doarbem.model.UsuarioModel;
import br.com.doarbem.repository.DoacaoRepository;
import br.com.doarbem.repository.InteresseRepository;
import br.com.doarbem.repository.UsuarioRepository;

@Service
public class VisaoGeralService {

    private final UsuarioRepository usuarioRepository;
    private final DoacaoRepository doacaoRepository;
    private final InteresseRepository interesseRepository;
    private final AvaliacaoService avaliacaoService;

    public VisaoGeralService(
            UsuarioRepository usuarioRepository,
            DoacaoRepository doacaoRepository,
            InteresseRepository interesseRepository,
            AvaliacaoService avaliacaoService) {
        this.usuarioRepository = usuarioRepository;
        this.doacaoRepository = doacaoRepository;
        this.interesseRepository = interesseRepository;
        this.avaliacaoService = avaliacaoService;
    }

    @Transactional(readOnly = true)
    public VisaoGeralResponseDTO buscarResumo(Long usuarioId) {
        UsuarioModel usuario = usuarioRepository.findById(usuarioId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Usuário não encontrado."
            ));

        long totalDoacoesPublicadas = 0;
        long totalDoacoesFinalizadas = 0;
        long totalInteressesManifestados = 0;
        long totalInteressesSelecionados = 0;

        if (usuario.getTipoPerfil() == TipoPerfil.DOADOR) {
            totalDoacoesPublicadas =
                doacaoRepository.countByDoador_IdAndStatusIn(
                    usuarioId,
                    List.of(
                        StatusDoacao.DISPONIVEL,
                        StatusDoacao.EM_NEGOCIACAO,
                        StatusDoacao.FINALIZADA
                    )
                );
            totalDoacoesFinalizadas =
                doacaoRepository.countByDoador_IdAndStatus(
                    usuarioId,
                    StatusDoacao.FINALIZADA
                );
        } else if (usuario.getTipoPerfil() == TipoPerfil.INSTITUICAO) {
            totalInteressesManifestados =
                interesseRepository.countByInstituicao_Id(usuarioId);
            totalInteressesSelecionados =
                interesseRepository.countByInstituicao_IdAndStatus(
                    usuarioId,
                    StatusInteresse.SELECIONADO
                );
        } else {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Este perfil não possui visão geral disponível."
            );
        }

        ReputacaoResponseDTO reputacao =
            avaliacaoService.buscarReputacao(usuarioId);

        return new VisaoGeralResponseDTO(
            usuario.getTipoPerfil(),
            totalDoacoesPublicadas,
            totalDoacoesFinalizadas,
            totalInteressesManifestados,
            totalInteressesSelecionados,
            reputacao.media() == null ? 0.0 : reputacao.media(),
            reputacao.quantidadeAvaliacoes()
        );
    }
}
