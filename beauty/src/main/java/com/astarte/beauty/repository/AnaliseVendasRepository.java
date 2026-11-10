package com.astarte.beauty.repository;

import com.astarte.beauty.model.enums.OrderStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/* Consultas de agregação da análise gerencial (RF0055). Feitas direto em SQL
   para que o banco some os valores e a resposta fique dentro de 1 s (RNF0011). */
@Repository
@RequiredArgsConstructor
public class AnaliseVendasRepository {

    private final NamedParameterJdbcTemplate jdbc;

    public record TotalMensal(String mes, String categoria, BigDecimal total) {
    }

    /* Soma preço × quantidade dos itens de cada categoria por mês da compra.
       Um item com mais de uma categoria (RN0012) soma em cada uma delas.
       O frete não entra: ele é da compra, não de uma categoria. */
    public List<TotalMensal> totaisPorMes(LocalDate inicio, LocalDate fim, List<String> categorias, OrderStatus status) {
        String sql = """
                select to_char(o.data_criacao, 'YYYY-MM') as mes,
                       c.categoria                         as categoria,
                       sum(i.preco_unitario * i.quantidade) as total
                  from orders o
                  join order_items i on i.order_id = o.id
                  join order_item_categorias c on c.order_item_id = i.id
                 where o.status = :status
                   and o.data_criacao >= :inicio
                   and o.data_criacao < :fimExclusivo
                   and c.categoria in (:categorias)
                 group by 1, 2
                """;
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("status", status.name())
                .addValue("inicio", inicio.atStartOfDay())
                .addValue("fimExclusivo", fim.plusDays(1).atStartOfDay())
                .addValue("categorias", categorias);
        return jdbc.query(sql, params, (rs, n) ->
                new TotalMensal(rs.getString("mes"), rs.getString("categoria"), rs.getBigDecimal("total")));
    }

    /* RF0057 - categorias que podem ser comparadas: as dos produtos cadastrados e
       as registradas nos itens vendidos (o item guarda as categorias da época da compra) */
    public List<String> categorias() {
        return jdbc.getJdbcTemplate().queryForList("""
                select categoria from product_categorias
                union
                select categoria from order_item_categorias
                order by 1
                """, String.class);
    }
}
