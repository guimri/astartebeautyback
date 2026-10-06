package com.astarte.beauty.service;

import com.astarte.beauty.dto.product.DimensoesDTO;
import com.astarte.beauty.dto.product.ProductRequest;
import com.astarte.beauty.dto.product.ProductResponse;
import com.astarte.beauty.exception.DuplicateResourceException;
import com.astarte.beauty.exception.ResourceNotFoundException;
import com.astarte.beauty.model.Dimensoes;
import com.astarte.beauty.model.GrupoPrecificacao;
import com.astarte.beauty.model.Product;
import com.astarte.beauty.model.enums.OperacaoLog;
import com.astarte.beauty.repository.GrupoPrecificacaoRepository;
import com.astarte.beauty.repository.ProductRepository;
import com.astarte.beauty.repository.ProductSpecifications;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final GrupoPrecificacaoRepository grupoRepository;
    private final LogService logService;

    /* RF0011 - cadastro único de produto */
    @Transactional
    public ProductResponse cadastrar(ProductRequest request) {
        if (productRepository.existsByCodigoBarras(request.codigoBarras())) {
            throw new DuplicateResourceException("Já existe um produto cadastrado com este código de barras.");
        }

        GrupoPrecificacao grupo = buscarGrupo(request.grupoPrecificacaoId());

        Product product = new Product();
        product.setCodigo(CodigoSequencial.proximo("PRD", productRepository.findMaxCodigo())); // RNF0021
        product.setNome(request.nome());
        product.setMarca(request.marca());
        product.setCategorias(new ArrayList<>(request.categorias()));
        product.setTipoProduto(request.tipoProduto());
        product.setFabricante(request.fabricante());
        product.setDescricao(request.descricao());
        product.setVolume(request.volume());
        product.setIndicacaoUso(request.indicacaoUso());
        product.setDimensoes(new Dimensoes(
                request.dimensoes().altura(),
                request.dimensoes().largura(),
                request.dimensoes().profundidade(),
                request.dimensoes().peso()
        ));
        product.setGrupoPrecificacao(grupo);
        product.setCodigoBarras(request.codigoBarras());
        product.setCusto(request.custo());
        product.setPreco(calcularPrecoVenda(request.custo(), grupo));
        product.setEstoque(0); // só aumenta por entrada em estoque (RF0051)
        product.setReservado(0);
        product.setAtivo(true);
        product.setImagem(request.imagem());

        Product salvo = productRepository.save(product);
        logService.registrar("Product", OperacaoLog.INSERCAO, "Cadastro do produto " + salvo.getCodigo(),
                Map.of("id", salvo.getId(), "nome", salvo.getNome(), "custo", salvo.getCusto(), "preco", salvo.getPreco()));

        return toResponse(salvo);
    }

    /* RF0015 - consulta por filtro combinado ou isolado */
    @Transactional(readOnly = true)
    public List<ProductResponse> buscar(String nome, String codigo, String categoria, String marca, String tipoProduto,
                                        String indicacaoUso, BigDecimal precoMin, BigDecimal precoMax, Boolean ativo) {
        Specification<Product> filtro = Specification.allOf(
                ProductSpecifications.nomeContem(nome),
                ProductSpecifications.codigoIgual(codigo),
                ProductSpecifications.categoriaIgual(categoria),
                ProductSpecifications.marcaIgual(marca),
                ProductSpecifications.tipoProdutoIgual(tipoProduto),
                ProductSpecifications.indicacaoUsoIgual(indicacaoUso),
                ProductSpecifications.precoMinimo(precoMin),
                ProductSpecifications.precoMaximo(precoMax),
                ProductSpecifications.ativoIgual(ativo)
        );

        return productRepository.findAll(filtro, Sort.by("codigo")).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public ProductResponse buscarPorId(UUID id) {
        return toResponse(buscarEntidade(id));
    }

    Product buscarEntidade(UUID id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Produto não encontrado."));
    }

    /* RF0052/RN0013 - valor de venda = valor de custo + percentual de margem do grupo */
    static BigDecimal calcularPrecoVenda(BigDecimal custo, GrupoPrecificacao grupo) {
        BigDecimal fator = BigDecimal.ONE.add(BigDecimal.valueOf(grupo.getMargem()).divide(BigDecimal.valueOf(100)));
        return custo.multiply(fator).setScale(2, RoundingMode.HALF_UP);
    }

    private GrupoPrecificacao buscarGrupo(UUID id) {
        return grupoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Grupo de precificação não encontrado."));
    }

    ProductResponse toResponse(Product product) {
        Dimensoes d = product.getDimensoes();
        GrupoPrecificacao grupo = product.getGrupoPrecificacao();
        return new ProductResponse(
                product.getId(),
                product.getCodigo(),
                product.getNome(),
                product.getMarca(),
                List.copyOf(product.getCategorias()),
                product.getTipoProduto(),
                product.getFabricante(),
                product.getDescricao(),
                product.getVolume(),
                product.getIndicacaoUso(),
                d == null ? null : new DimensoesDTO(d.getAltura(), d.getLargura(), d.getProfundidade(), d.getPeso()),
                grupo.getId(),
                grupo.getNome(),
                product.getCodigoBarras(),
                product.getPreco(),
                product.getEstoque(),
                Math.max(0, product.getEstoque() - product.getReservado()),
                product.isAtivo(),
                product.getImagem()
        );
    }
}
