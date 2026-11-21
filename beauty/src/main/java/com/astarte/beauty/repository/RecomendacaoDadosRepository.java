package com.astarte.beauty.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

/* RNF0044-IA item 3 - dados de treinamento do modelo de recomendação, lidos
   direto da base: vendas, avaliações das respostas do chatbot, preferências
   dos clientes e características dos produtos ativos. */
@Repository
@RequiredArgsConstructor
public class RecomendacaoDadosRepository {

    /* compras que contam como histórico: o pagamento foi aprovado (inclui as
       que seguiram para entrega e troca); REPROVADA e CANCELADA não contam */
    public static final List<String> STATUS_HISTORICO =
            List.of("APROVADA", "EM_TRANSPORTE", "ENTREGUE", "EM_TROCA", "TROCA_AUTORIZADA", "TROCADO");

    private final NamedParameterJdbcTemplate jdbc;

    public record Compra(UUID clienteId, UUID produtoId, int quantidade, int pedidos) {
    }

    public record Avaliacao(UUID clienteId, UUID produtoId, int uteis, int naoUteis) {
    }

    public record Preferencia(UUID clienteId, String preferencia) {
    }

    public record ProdutoAtivo(UUID id, String nome, String indicacaoUso, String categoria) {
    }

    /* quantidade comprada de cada produto ativo por cliente */
    public List<Compra> compras() {
        String sql = """
                select o.customer_id as cliente, i.product_id as produto,
                       sum(i.quantidade) as quantidade, count(distinct o.id) as pedidos
                  from orders o
                  join order_items i on i.order_id = o.id
                  join products p on p.id = i.product_id and p.ativo
                  join customers c on c.id = o.customer_id and c.perfil = 'CLIENTE'
                 where o.status in (:status)
                 group by 1, 2
                """;
        return jdbc.query(sql, new MapSqlParameterSource("status", STATUS_HISTORICO), (rs, n) -> new Compra(
                rs.getObject("cliente", UUID.class), rs.getObject("produto", UUID.class),
                rs.getInt("quantidade"), rs.getInt("pedidos")));
    }

    /* avaliações das respostas do chat, por cliente e produto sugerido na resposta */
    public List<Avaliacao> avaliacoes() {
        String sql = """
                select i.customer_id as cliente, p.product_id as produto,
                       count(*) filter (where i.util) as uteis,
                       count(*) filter (where not i.util) as nao_uteis
                  from chat_interacoes i
                  join chat_interacao_produtos p on p.interacao_id = i.id
                  join products pr on pr.id = p.product_id and pr.ativo
                 where i.util is not null
                 group by 1, 2
                """;
        return jdbc.query(sql, (rs, n) -> new Avaliacao(rs.getObject("cliente", UUID.class),
                rs.getObject("produto", UUID.class), rs.getInt("uteis"), rs.getInt("nao_uteis")));
    }

    public List<Preferencia> preferencias() {
        return jdbc.query("select customer_id, preferencia from customer_preferencias order by 1, 2",
                (rs, n) -> new Preferencia(rs.getObject(1, UUID.class), rs.getString(2)));
    }

    /* um registro por produto ativo e categoria (RN0012: pode ter mais de uma) */
    public List<ProdutoAtivo> produtosAtivos() {
        String sql = """
                select p.id, p.nome, p.indicacao_uso, c.categoria
                  from products p
                  left join product_categorias c on c.product_id = p.id
                 where p.ativo
                 order by p.id, c.categoria
                """;
        return jdbc.query(sql, (rs, n) -> new ProdutoAtivo(rs.getObject(1, UUID.class), rs.getString(2),
                rs.getString(3), rs.getString(4)));
    }

    /* resumo dos dados de treino: muda quando entra venda, avaliação,
       preferência ou produto ativo novo (o modelo é retreinado) */
    public String assinatura() {
        String sql = """
                select (select count(*) from orders where status in (:status)) || '|' ||
                       (select coalesce(sum(i.quantidade), 0) from orders o join order_items i on i.order_id = o.id
                         where o.status in (:status)) || '|' ||
                       (select count(*) from chat_interacoes where util is not null) || '|' ||
                       (select count(*) from chat_interacoes where util) || '|' ||
                       (select coalesce(sum(hashtext(customer_id::text || preferencia)), 0) from customer_preferencias) || '|' ||
                       (select coalesce(sum(hashtext(id::text)), 0) from products where ativo)
                """;
        return jdbc.queryForObject(sql, new MapSqlParameterSource("status", STATUS_HISTORICO), String.class);
    }

    /* histórico de compras do cliente, para o chatbot responder sobre ele */
    public record ItemComprado(String nome, int quantidade, String data) {
    }

    public List<ItemComprado> historicoDoCliente(UUID clienteId) {
        String sql = """
                select i.nome, sum(i.quantidade) as quantidade, to_char(max(o.data_criacao), 'DD/MM/YYYY') as data
                  from orders o
                  join order_items i on i.order_id = o.id
                 where o.customer_id = :cliente and o.status in (:status)
                 group by i.nome
                 order by max(o.data_criacao) desc
                 limit 20
                """;
        return jdbc.query(sql, new MapSqlParameterSource("cliente", clienteId).addValue("status", STATUS_HISTORICO),
                (rs, n) -> new ItemComprado(rs.getString(1), rs.getInt(2), rs.getString(3)));
    }
}
