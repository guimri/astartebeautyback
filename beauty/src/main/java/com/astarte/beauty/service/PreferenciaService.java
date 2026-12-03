package com.astarte.beauty.service;

import com.astarte.beauty.dto.chat.PreferenciasDTO;
import com.astarte.beauty.exception.BusinessException;
import com.astarte.beauty.exception.ResourceNotFoundException;
import com.astarte.beauty.model.Customer;
import com.astarte.beauty.model.PreferenciaCliente;
import com.astarte.beauty.model.enums.OperacaoLog;
import com.astarte.beauty.repository.CustomerRepository;
import com.astarte.beauty.repository.PreferenciaClienteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

/* RNF0044-IA - preferências do cliente usadas na recomendação.

   Decisão de projeto (o DRS não define como obtê-las): as preferências são as
   mesmas características usadas para descrever os produtos - categorias
   (RN0012) e indicações de uso - para que o modelo treinado consiga ligar o
   que o cliente declara ao que o produto oferece. O cliente marca as opções na
   aba "Preferências" da Minha Conta (origem PERFIL) e o chatbot registra as que
   o cliente menciona na conversa (origem CHAT). */
@Service
@RequiredArgsConstructor
public class PreferenciaService {

    public static final List<String> CATEGORIAS = List.of("Maquiagem", "Skincare", "Haircare", "Perfumes", "Corpo e Banho");
    public static final List<String> INDICACOES = List.of("Pele oleosa", "Pele seca", "Pele mista", "Pele sensível",
            "Cabelos lisos", "Cabelos cacheados", "Uso diário", "Uso noturno");

    private final PreferenciaClienteRepository repository;
    private final CustomerRepository customerRepository;
    private final LogService logService;

    public static List<String> opcoes() {
        List<String> todas = new ArrayList<>(CATEGORIAS);
        todas.addAll(INDICACOES);
        return todas;
    }

    @Transactional(readOnly = true)
    public List<String> listar(UUID clienteId) {
        return repository.findByCustomerIdOrderByPreferencia(clienteId).stream().map(PreferenciaCliente::getPreferencia).toList();
    }

    @Transactional(readOnly = true)
    public PreferenciasDTO consultar(UUID clienteId) {
        buscarCliente(clienteId);
        return new PreferenciasDTO(listar(clienteId), new PreferenciasDTO.Opcoes(CATEGORIAS, INDICACOES));
    }

    /* aba Preferências: substitui a lista do cliente */
    @Transactional
    public PreferenciasDTO alterar(UUID clienteId, List<String> novas) {
        Customer cliente = buscarCliente(clienteId);
        Set<String> desejadas = new TreeSet<>(novas);
        List<String> invalidas = desejadas.stream().filter(p -> !opcoes().contains(p)).toList();
        if (!invalidas.isEmpty()) {
            throw new BusinessException("Preferência inválida: " + String.join(", ", invalidas) + ".");
        }

        List<PreferenciaCliente> atuais = repository.findByCustomerIdOrderByPreferencia(clienteId);
        List<String> anteriores = atuais.stream().map(PreferenciaCliente::getPreferencia).toList();
        repository.deleteAll(atuais.stream().filter(p -> !desejadas.contains(p.getPreferencia())).toList());
        repository.flush();
        desejadas.stream().filter(p -> !anteriores.contains(p))
                .forEach(p -> repository.save(new PreferenciaCliente(null, cliente, p, "PERFIL", LocalDateTime.now())));

        logService.registrar("PreferenciaCliente", OperacaoLog.ALTERACAO,
                "Preferências do cliente " + cliente.getEmail() + " alteradas na Minha Conta",
                Map.of("antes", anteriores, "depois", List.copyOf(desejadas)));
        return consultar(clienteId);
    }

    /* chatbot: acrescenta as preferências citadas na conversa; devolve as novas */
    @Transactional
    public List<String> acrescentarPeloChat(Customer cliente, Collection<String> citadas) {
        List<String> atuais = listar(cliente.getId());
        List<String> novas = citadas.stream().distinct()
                .filter(p -> opcoes().contains(p) && !atuais.contains(p))
                .sorted().toList();
        novas.forEach(p -> repository.save(new PreferenciaCliente(null, cliente, p, "CHAT", LocalDateTime.now())));
        if (!novas.isEmpty()) {
            logService.registrar("PreferenciaCliente", OperacaoLog.INSERCAO,
                    "Preferências do cliente " + cliente.getEmail() + " registradas pelo chatbot",
                    Map.of("preferencias", novas));
        }
        return novas;
    }

    private Customer buscarCliente(UUID clienteId) {
        return customerRepository.findById(clienteId)
                .orElseThrow(() -> new ResourceNotFoundException("Cliente não encontrado."));
    }
}
