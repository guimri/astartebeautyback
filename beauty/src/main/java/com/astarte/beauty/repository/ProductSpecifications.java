package com.astarte.beauty.repository;

import com.astarte.beauty.model.Product;
import jakarta.persistence.criteria.Join;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;

/* RF0015 - todos os campos de identificação do produto podem ser usados como
   filtro, combinados ou isolados, incluindo faixa de preço. */
public class ProductSpecifications {

    private ProductSpecifications() {
    }

    public static Specification<Product> nomeContem(String nome) {
        return (root, query, cb) ->
                nome == null || nome.isBlank() ? null
                        : cb.like(cb.lower(root.get("nome")), "%" + nome.toLowerCase() + "%");
    }

    public static Specification<Product> codigoIgual(String codigo) {
        return (root, query, cb) -> codigo == null || codigo.isBlank() ? null : cb.equal(root.get("codigo"), codigo);
    }

    public static Specification<Product> marcaIgual(String marca) {
        return (root, query, cb) ->
                marca == null || marca.isBlank() ? null : cb.equal(cb.lower(root.get("marca")), marca.toLowerCase());
    }

    public static Specification<Product> tipoProdutoIgual(String tipoProduto) {
        return (root, query, cb) ->
                tipoProduto == null || tipoProduto.isBlank() ? null
                        : cb.equal(cb.lower(root.get("tipoProduto")), tipoProduto.toLowerCase());
    }

    public static Specification<Product> indicacaoUsoIgual(String indicacaoUso) {
        return (root, query, cb) ->
                indicacaoUso == null || indicacaoUso.isBlank() ? null
                        : cb.equal(cb.lower(root.get("indicacaoUso")), indicacaoUso.toLowerCase());
    }

    public static Specification<Product> categoriaIgual(String categoria) {
        return (root, query, cb) -> {
            if (categoria == null || categoria.isBlank()) {
                return null;
            }
            query.distinct(true);
            Join<Product, String> categorias = root.join("categorias");
            return cb.equal(cb.lower(categorias), categoria.toLowerCase());
        };
    }

    public static Specification<Product> precoMinimo(BigDecimal precoMin) {
        return (root, query, cb) -> precoMin == null ? null : cb.greaterThanOrEqualTo(root.get("preco"), precoMin);
    }

    public static Specification<Product> precoMaximo(BigDecimal precoMax) {
        return (root, query, cb) -> precoMax == null ? null : cb.lessThanOrEqualTo(root.get("preco"), precoMax);
    }

    public static Specification<Product> ativoIgual(Boolean ativo) {
        return (root, query, cb) -> ativo == null ? null : cb.equal(root.get("ativo"), ativo);
    }
}
