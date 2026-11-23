package com.astarte.beauty.service;

import com.astarte.beauty.dto.stock.StockEntryRequest;
import com.astarte.beauty.dto.stock.StockEntryResponse;
import com.astarte.beauty.exception.ResourceNotFoundException;
import com.astarte.beauty.model.Fornecedor;
import com.astarte.beauty.model.Product;
import com.astarte.beauty.model.StockEntry;
import com.astarte.beauty.model.enums.OperacaoLog;
import com.astarte.beauty.repository.FornecedorRepository;
import com.astarte.beauty.repository.ProductRepository;
import com.astarte.beauty.repository.StockEntryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
@RequiredArgsConstructor
public class StockService {

    private final StockEntryRepository stockEntryRepository;
    private final ProductRepository productRepository;
    private final FornecedorRepository fornecedorRepository;
    private final ProductService productService;
    private final LogService logService;

    @Transactional(readOnly = true)
    public java.util.List<StockEntryResponse> listar(java.util.UUID produtoId) {
        java.util.List<StockEntry> entradas = produtoId == null
                ? stockEntryRepository.findTop300ByOrderByDataEntradaDesc()
                : stockEntryRepository.findByProductIdOrderByDataEntradaDesc(produtoId);
        return entradas.stream().map(e -> new StockEntryResponse(
                e.getId(),
                e.getProduct().getId(),
                e.getQuantidade(),
                e.getValorCusto(),
                e.getFornecedor() == null ? null : e.getFornecedor().getId(),
                e.getFornecedor() == null ? null : e.getFornecedor().getNome(),
                e.getDataEntrada(),
                e.getOrigem(),
                e.getProduct().getEstoque(),
                e.getProduct().getPreco()
        )).toList();
    }

    /* RF0051, RN0050, RN0051, RN0061, RN0062, RNF0064 */
    @Transactional
    public StockEntryResponse registrarEntrada(StockEntryRequest request) {
        Product product = productService.buscarEntidade(request.produtoId());
        Fornecedor fornecedor = fornecedorRepository.findById(request.fornecedorId())
                .orElseThrow(() -> new ResourceNotFoundException("Fornecedor não encontrado."));

        StockEntry entrada = new StockEntry();
        entrada.setProduct(product);
        entrada.setQuantidade(request.quantidade());
        entrada.setValorCusto(request.valorCusto());
        entrada.setFornecedor(fornecedor);
        entrada.setDataEntrada(request.dataEntrada().atStartOfDay());
        entrada.setOrigem("COMPRA");
        StockEntry salva = stockEntryRepository.save(entrada);

        product.setEstoque(product.getEstoque() + request.quantidade());

        /* RN0051 - com custos diferentes, todos os itens têm o mesmo preço,
           calculado sobre o maior valor de custo */
        if (request.valorCusto().compareTo(product.getCusto()) > 0) {
            product.setCusto(request.valorCusto());
            product.setPreco(ProductService.calcularPrecoVenda(request.valorCusto(), product.getGrupoPrecificacao()));
        }
        productRepository.save(product);

        logService.registrar("StockEntry", OperacaoLog.INSERCAO, "Entrada em estoque do produto " + product.getCodigo(),
                Map.of("id", salva.getId(), "produtoId", product.getId(), "quantidade", salva.getQuantidade(),
                        "valorCusto", salva.getValorCusto(), "fornecedor", fornecedor.getNome()));

        return new StockEntryResponse(
                salva.getId(),
                product.getId(),
                salva.getQuantidade(),
                salva.getValorCusto(),
                fornecedor.getId(),
                fornecedor.getNome(),
                salva.getDataEntrada(),
                salva.getOrigem(),
                product.getEstoque(),
                product.getPreco()
        );
    }
}
