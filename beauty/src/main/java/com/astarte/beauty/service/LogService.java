package com.astarte.beauty.service;

import com.astarte.beauty.dto.log.LogEntryResponse;
import com.astarte.beauty.model.LogEntry;
import com.astarte.beauty.model.enums.OperacaoLog;
import com.astarte.beauty.repository.LogEntryRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/* RNF0012 - toda operação de escrita (inserção ou alteração) deve registrar
   data, hora, usuário responsável e os dados alterados.
   "usuário responsável" é o e-mail do token JWT enviado na requisição; sem
   token (ex.: cadastro público de cliente ou carga via API nos testes),
   resolve para "sistema".

   O ObjectMapper aqui é instanciado diretamente (não injetado pelo Spring)
   porque, a partir do Spring Boot 4 (Jackson 3), o bean auto-configurado é
   um JsonMapper de um pacote diferente (tools.jackson.*). Pra esse uso
   pontual - só serializar um Map pequeno em texto pro log - não compensa
   migrar pra Jackson 3 só por causa disso. */
@Service
@RequiredArgsConstructor
public class LogService {

    private final LogEntryRepository logEntryRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Transactional
    public void registrar(String entidade, OperacaoLog operacao, String descricao, Object dados) {
        LogEntry log = new LogEntry();
        log.setDataHora(LocalDateTime.now());
        log.setUsuario(usuarioAtual());
        log.setEntidade(entidade);
        log.setOperacao(operacao);
        log.setDescricao(descricao);
        log.setDados(serializar(dados));
        logEntryRepository.save(log);
    }

    @Transactional(readOnly = true)
    public List<LogEntryResponse> listar(String entidade, String usuario) {
        Specification<LogEntry> porEntidade = (root, query, cb) ->
                entidade == null || entidade.isBlank() ? null : cb.equal(root.get("entidade"), entidade);
        Specification<LogEntry> porUsuario = (root, query, cb) ->
                usuario == null || usuario.isBlank() ? null : cb.equal(root.get("usuario"), usuario);

        return logEntryRepository.findAll(Specification.allOf(porEntidade, porUsuario), Sort.by(Sort.Direction.DESC, "dataHora"))
                .stream()
                .map(l -> new LogEntryResponse(l.getId(), l.getDataHora(), l.getUsuario(), l.getEntidade(),
                        l.getOperacao(), l.getDescricao(), l.getDados()))
                .toList();
    }

    private String usuarioAtual() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal())) {
            return auth.getName();
        }
        return "sistema";
    }

    private String serializar(Object dados) {
        try {
            return objectMapper.writeValueAsString(dados);
        } catch (Exception e) {
            return String.valueOf(dados);
        }
    }
}