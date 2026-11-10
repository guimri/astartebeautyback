package com.astarte.beauty.config;

import com.astarte.beauty.model.Customer;
import com.astarte.beauty.model.Fornecedor;
import com.astarte.beauty.model.GrupoPrecificacao;
import com.astarte.beauty.model.Telefone;
import com.astarte.beauty.model.enums.Perfil;
import com.astarte.beauty.repository.CustomerRepository;
import com.astarte.beauty.repository.FornecedorRepository;
import com.astarte.beauty.repository.GrupoPrecificacaoRepository;
import com.astarte.beauty.service.SystemParamsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/* RNF0013 - script de implantação que insere os registros das tabelas de
   domínio (grupos de precificação e fornecedores, os mesmos de
   models/DomainData.ts no frontend) e os usuários internos iniciais.
   Idempotente: só insere o que ainda não existe, então pode rodar a cada
   subida da aplicação. Marca, categoria e tipo de produto são listas fixas
   de texto no próprio cadastro do produto, como no frontend. */
@Slf4j
@Component
@RequiredArgsConstructor
public class DomainDataLoader implements CommandLineRunner {

    private record GrupoInicial(String nome, double margem) {
    }

    private record UsuarioInterno(String codigo, Perfil perfil, String nome, String cpf, String email, String senha) {
    }

    private static final List<GrupoInicial> GRUPOS = List.of(
            new GrupoInicial("Linha Essencial", 60),
            new GrupoInicial("Linha Premium", 110),
            new GrupoInicial("Linha Perfumaria", 140),
            new GrupoInicial("Linha Promocional", 30)
    );

    private static final List<String> FORNECEDORES = List.of(
            "Distribuidora Aurora",
            "Cosmetic Supply BR",
            "Verdant Naturais",
            "Importadora Nocturne"
    );

    private static final List<UsuarioInterno> USUARIOS = List.of(
            new UsuarioInterno("ADM-00001", Perfil.ADMINISTRADOR, "Administrador Astarte", "000.000.000-01",
                    "admin@astarte.com", "Admin@2026"),
            new UsuarioInterno("GER-00001", Perfil.GERENTE, "Gerente de Vendas Astarte", "000.000.000-02",
                    "gerente@astarte.com", "Gerente@2026")
    );

    private final GrupoPrecificacaoRepository grupoRepository;
    private final FornecedorRepository fornecedorRepository;
    private final CustomerRepository customerRepository;
    private final PasswordEncoder passwordEncoder;
    private final SystemParamsService systemParamsService;
    private final JdbcTemplate jdbcTemplate;

    @Override
    @Transactional
    public void run(String... args) {
        List<String> gruposExistentes = grupoRepository.findAll().stream().map(GrupoPrecificacao::getNome).toList();
        GRUPOS.stream()
                .filter(g -> !gruposExistentes.contains(g.nome()))
                .forEach(g -> grupoRepository.save(new GrupoPrecificacao(null, g.nome(), g.margem())));

        List<String> fornecedoresExistentes = fornecedorRepository.findAll().stream().map(Fornecedor::getNome).toList();
        FORNECEDORES.stream()
                .filter(nome -> !fornecedoresExistentes.contains(nome))
                .forEach(nome -> fornecedorRepository.save(new Fornecedor(null, nome)));

        USUARIOS.stream()
                .filter(u -> !customerRepository.existsByEmail(u.email()))
                .forEach(this::criarUsuarioInterno);

        systemParamsService.atual(); // cria a linha de parâmetros com os valores iniciais, se ainda não existir

        /* bases criadas antes da reentrada por troca (RF0054) têm o fornecedor
           obrigatório na entrada em estoque; a reentrada não tem fornecedor.
           O ddl-auto=update não remove NOT NULL, então o ajuste é feito aqui
           (comando idempotente no PostgreSQL). */
        jdbcTemplate.execute("ALTER TABLE stock_entries ALTER COLUMN fornecedor_id DROP NOT NULL");

        /* RNF0011 - índices usados pela agregação da análise de vendas (RF0055) */
        jdbcTemplate.execute("CREATE INDEX IF NOT EXISTS idx_orders_status_data ON orders (status, data_criacao)");
        jdbcTemplate.execute("CREATE INDEX IF NOT EXISTS idx_order_items_order ON order_items (order_id)");
        jdbcTemplate.execute("CREATE INDEX IF NOT EXISTS idx_order_item_categorias_item ON order_item_categorias (order_item_id)");

        log.info("Carga de domínio concluída (RNF0013).");
    }

    private void criarUsuarioInterno(UsuarioInterno usuario) {
        Customer customer = new Customer();
        customer.setCodigo(usuario.codigo());
        customer.setPerfil(usuario.perfil());
        customer.setNome(usuario.nome());
        customer.setGenero("Prefiro não informar");
        customer.setDataNascimento(LocalDate.of(1990, 1, 1));
        customer.setCpf(usuario.cpf());
        customer.setTelefone(new Telefone("Comercial", "11", "40028922"));
        customer.setEmail(usuario.email());
        customer.setSenhaHash(passwordEncoder.encode(usuario.senha())); // RNF0033
        customer.setAtivo(true);
        customerRepository.save(customer);
    }
}
