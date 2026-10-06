package com.astarte.beauty.service;

import com.astarte.beauty.dto.cart.CartResponse;
import com.astarte.beauty.dto.shipping.ShippingQuoteResponse;
import com.astarte.beauty.exception.BusinessException;
import com.astarte.beauty.exception.ResourceNotFoundException;
import com.astarte.beauty.model.Address;
import com.astarte.beauty.model.enums.TipoEndereco;
import com.astarte.beauty.repository.AddressRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;

/* RF0034 - cálculo de frete com base nos itens selecionados e no endereço do
   cliente. Critério adotado (o DRS não define fórmula):
     - a região de destino é identificada pelo 1º dígito do CEP, que no Brasil
       corresponde à região postal (0 = Grande SP ... 9 = RS);
     - cada região tem um valor base e um valor por kg;
     - o peso é a soma do peso de cada item x quantidade, com mínimo de 0,3 kg
       (peso cobrado da embalagem mais leve);
     - frete = base + peso(kg) x valor por kg, arredondado em centavos. */
@Service
@RequiredArgsConstructor
public class ShippingService {

    private static final double PESO_MINIMO_KG = 0.3;

    private record FaixaRegiao(String prefixo, String regiao, BigDecimal base, BigDecimal porKg, int prazoDias) {
    }

    private static final List<FaixaRegiao> REGIOES = List.of(
            new FaixaRegiao("0", "Sudeste (SP)", bd(12.9), bd(2.5), 2),
            new FaixaRegiao("1", "Sudeste (SP interior)", bd(15.9), bd(3.0), 3),
            new FaixaRegiao("2", "Sudeste (RJ/ES)", bd(18.9), bd(3.4), 4),
            new FaixaRegiao("3", "Sudeste (MG)", bd(19.9), bd(3.6), 4),
            new FaixaRegiao("4", "Nordeste (BA/SE)", bd(27.9), bd(4.8), 7),
            new FaixaRegiao("5", "Nordeste (PE/AL/PB/RN)", bd(29.9), bd(5.2), 8),
            new FaixaRegiao("6", "Norte/Nordeste (CE/PI/MA/PA/AM)", bd(33.9), bd(5.8), 10),
            new FaixaRegiao("7", "Centro-Oeste e DF", bd(24.9), bd(4.2), 6),
            new FaixaRegiao("8", "Sul (PR/SC)", bd(21.9), bd(3.8), 5),
            new FaixaRegiao("9", "Sul (RS)", bd(23.9), bd(4.0), 6)
    );

    private static BigDecimal bd(double valor) {
        return BigDecimal.valueOf(valor);
    }

    private final AddressRepository addressRepository;
    private final CartService cartService;

    /* frete para um endereço de entrega já cadastrado no perfil */
    @Transactional(readOnly = true)
    public ShippingQuoteResponse calcular(UUID clienteId, UUID enderecoId) {
        Address endereco = addressRepository.findById(enderecoId)
                .orElseThrow(() -> new ResourceNotFoundException("Endereço não encontrado."));

        if (!endereco.getCustomer().getId().equals(clienteId)) {
            throw new ResourceNotFoundException("Endereço não encontrado para este cliente.");
        }
        if (!endereco.getTipos().contains(TipoEndereco.ENTREGA)) {
            throw new BusinessException("O endereço selecionado não está marcado como endereço de entrega.");
        }

        return calcularPorCep(clienteId, endereco.getCep());
    }

    /* frete para qualquer CEP - usado para o novo endereço informado durante a compra (RF0035) */
    @Transactional(readOnly = true)
    public ShippingQuoteResponse calcularPorCep(UUID clienteId, String cep) {
        String cepLimpo = cep == null ? "" : cep.replaceAll("\\D", "");
        if (cepLimpo.length() != 8) {
            throw new BusinessException("CEP inválido para cálculo de frete.");
        }

        CartResponse carrinho = cartService.listar(clienteId);
        if (carrinho.itens().isEmpty()) {
            throw new BusinessException("O carrinho está vazio.");
        }

        String primeiroDigito = cepLimpo.substring(0, 1);
        FaixaRegiao faixa = REGIOES.stream()
                .filter(r -> r.prefixo().equals(primeiroDigito))
                .findFirst()
                .orElseThrow();

        double pesoKg = Math.max(PESO_MINIMO_KG, carrinho.pesoTotalGramas() / 1000);
        BigDecimal valor = faixa.base()
                .add(BigDecimal.valueOf(pesoKg).multiply(faixa.porKg()))
                .setScale(2, RoundingMode.HALF_UP);

        return new ShippingQuoteResponse(valor, faixa.regiao(), faixa.prazoDias(), pesoKg);
    }
}
