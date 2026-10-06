package com.astarte.beauty.service;

import com.astarte.beauty.dto.creditcard.CreditCardRequest;
import com.astarte.beauty.dto.creditcard.CreditCardResponse;
import com.astarte.beauty.exception.BusinessException;
import com.astarte.beauty.exception.ResourceNotFoundException;
import com.astarte.beauty.model.CreditCard;
import com.astarte.beauty.model.Customer;
import com.astarte.beauty.model.enums.Bandeira;
import com.astarte.beauty.repository.CreditCardRepository;
import com.astarte.beauty.repository.CustomerRepository;
import com.astarte.beauty.model.enums.OperacaoLog;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CreditCardService {

    private static final Set<String> BANDEIRAS_VALIDAS = Arrays.stream(Bandeira.values())
            .map(Enum::name)
            .collect(Collectors.toSet());

    private final CreditCardRepository creditCardRepository;
    private final CustomerRepository customerRepository;
    private final LogService logService;

    /* RF0027 */
    @Transactional(readOnly = true)
    public List<CreditCardResponse> listar(UUID clienteId) {
        buscarCustomer(clienteId);
        return creditCardRepository.findByCustomerId(clienteId).stream().map(this::toResponse).toList();
    }

    /* RF0027, RN0024, RN0025. RF0027 - deve haver um cartão preferencial:
       se for o primeiro cartão do cliente, ele vira preferencial automaticamente,
       independente do que foi enviado. */


    @Transactional
    public CreditCard adicionarEntidade(UUID clienteId, CreditCardRequest request) {
        Customer customer = buscarCustomer(clienteId);
        String bandeira = validarBandeira(request.bandeira());

        List<CreditCard> existentes = creditCardRepository.findByCustomerId(clienteId);
        boolean primeiroCartao = existentes.isEmpty();

        CreditCard card = new CreditCard();
        card.setCustomer(customer);
        card.setNumero(request.numero());
        card.setNomeTitular(request.nomeTitular());
        card.setBandeira(bandeira);
        card.setCvv(request.cvv());
        card.setValidade(request.validade());
        card.setPreferencial(primeiroCartao || Boolean.TRUE.equals(request.preferencial()));

        if (card.isPreferencial() && !primeiroCartao) {
            desmarcarPreferencialAtual(existentes);
        }

        CreditCard salvo = creditCardRepository.save(card);
        logService.registrar("CreditCard", OperacaoLog.INSERCAO, "Cadastro de cartão para o cliente " + clienteId,
                Map.of("id", salvo.getId(), "bandeira", salvo.getBandeira(), "preferencial", salvo.isPreferencial()));
        return salvo;
    }

    @Transactional
    public CreditCardResponse adicionar(UUID clienteId, CreditCardRequest request) {
        return toResponse(adicionarEntidade(clienteId, request));
    }

    /* RN0028-adjacent: ao excluir o cartão preferencial, promove outro
       automaticamente, se existir algum restante. */
    @Transactional
    public void excluir(UUID clienteId, UUID cartaoId) {
        Customer customer = buscarCustomer(clienteId);
        CreditCard card = buscarCartaoDoCliente(customer, cartaoId);
        boolean eraPreferencial = card.isPreferencial();

        creditCardRepository.delete(card);

        if (eraPreferencial) {
            creditCardRepository.findByCustomerId(clienteId).stream().findFirst().ifPresent(proximo -> {
                proximo.setPreferencial(true);
                creditCardRepository.save(proximo);
            });
        }

        logService.registrar("CreditCard", OperacaoLog.ALTERACAO, "Exclusão de cartão do cliente " + clienteId, cartaoId);
    }

    /* Define explicitamente qual cartão é o preferencial. */
    @Transactional
    public CreditCardResponse definirPreferencial(UUID clienteId, UUID cartaoId) {
        Customer customer = buscarCustomer(clienteId);
        CreditCard card = buscarCartaoDoCliente(customer, cartaoId);

        desmarcarPreferencialAtual(creditCardRepository.findByCustomerId(clienteId));
        card.setPreferencial(true);

        CreditCard salvo = creditCardRepository.save(card);
        logService.registrar("CreditCard", OperacaoLog.ALTERACAO, "Cartão preferencial alterado para o cliente " + clienteId, cartaoId);
        return toResponse(salvo);
    }

    private void desmarcarPreferencialAtual(List<CreditCard> cartoes) {
        cartoes.stream().filter(CreditCard::isPreferencial).forEach(c -> {
            c.setPreferencial(false);
            creditCardRepository.save(c);
        });
    }

    /* RN0025 - aceita o nome exibido no front ("American Express") e devolve o
       valor canônico do enum (AMERICAN_EXPRESS), que é o que fica gravado. */
    String validarBandeira(String bandeira) {
        String normalizada = bandeira.trim().toUpperCase().replace(' ', '_');
        if (!BANDEIRAS_VALIDAS.contains(normalizada)) {
            throw new BusinessException("Bandeira não registrada no sistema: " + bandeira);
        }
        return normalizada;
    }

    private CreditCard buscarCartaoDoCliente(Customer customer, UUID cartaoId) {
        return creditCardRepository.findByCustomerId(customer.getId()).stream()
                .filter(c -> c.getId().equals(cartaoId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Cartão não encontrado para este cliente."));
    }

    private Customer buscarCustomer(UUID clienteId) {
        return customerRepository.findById(clienteId)
                .orElseThrow(() -> new ResourceNotFoundException("Cliente não encontrado."));
    }

    private CreditCardResponse toResponse(CreditCard card) {
        String numero = card.getNumero();
        String ultimosDigitos = numero.length() >= 4 ? numero.substring(numero.length() - 4) : numero;

        return new CreditCardResponse(
                card.getId(),
                ultimosDigitos,
                card.getNomeTitular(),
                card.getBandeira(),
                card.getValidade(),
                card.isPreferencial()
        );
    }
}