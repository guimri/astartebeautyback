package com.astarte.beauty.service;

import com.astarte.beauty.dto.product.DimensoesDTO;
import com.astarte.beauty.dto.product.InativacaoAutomaticaResponse;
import com.astarte.beauty.dto.product.ProductAdminResponse;
import com.astarte.beauty.dto.product.ProductUpdateRequest;
import com.astarte.beauty.dto.product.StatusProdutoRequest;
import com.astarte.beauty.exception.BusinessException;
import com.astarte.beauty.dto.product.ProductRequest;
import com.astarte.beauty.dto.product.ProductResponse;
import com.astarte.beauty.exception.DuplicateResourceException;
import com.astarte.beauty.exception.ResourceNotFoundException;
import com.astarte.beauty.model.Dimensoes;
import com.astarte.beauty.model.GrupoPrecificacao;
import com.astarte.beauty.model.MotivoStatus;
import com.astarte.beauty.model.Product;
import com.astarte.beauty.model.enums.OperacaoLog;
import com.astarte.beauty.model.enums.OrderStatus;
import com.astarte.beauty.model.enums.StatusOperacaoMotivo;
import com.astarte.beauty.security.UsuarioAtual;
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
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Set;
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
    private final SystemParamsService systemParamsService;

    /* RN0015 / RN0016 / RN0017 - categorias de inativação e de ativação */
    public static final List<String> CATEGORIAS_INATIVACAO =
            List.of("FORA DE MERCADO", "FORA DE LINHA", "PRODUTO VENCIDO", "BAIXA DEMANDA", "PROBLEMA DE QUALIDADE");
    public static final String CATEGORIA_INATIVACAO_AUTOMATICA = "FORA DE MERCADO";
    public static final List<String> CATEGORIAS_ATIVACAO =
            List.of("REPOSIÇÃO DE ESTOQUE", "RETORNO DE LINHA", "NOVA CAMPANHA", "CORREÇÃO DE CADASTRO");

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

    /* RF0015 - consulta da administração: produtos ativos e inativos, com custo e motivo de status */
    @Transactional(readOnly = true)
    public List<ProductAdminResponse> buscarAdmin(String nome, String codigo, String categoria, String marca,
                                                  String tipoProduto, String indicacaoUso, BigDecimal precoMin,
                                                  BigDecimal precoMax, Boolean ativo) {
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
        return productRepository.findAll(filtro, Sort.by("codigo")).stream().map(this::toAdminResponse).toList();
    }

    /* RF0014 - alteração do cadastro. RN0014 - valor de venda abaixo da margem do
       grupo de precificação só com a autorização de um gerente de vendas (o próprio
       gerente logado confirma a autorização ao salvar). */
    @Transactional
    public ProductAdminResponse alterar(UUID id, ProductUpdateRequest request) {
        Product product = buscarEntidade(id);
        if (!product.getCodigoBarras().equals(request.codigoBarras())
                && productRepository.existsByCodigoBarras(request.codigoBarras())) {
            throw new DuplicateResourceException("Já existe um produto cadastrado com este código de barras.");
        }
        GrupoPrecificacao grupo = buscarGrupo(request.grupoPrecificacaoId());
        BigDecimal precoMinimo = calcularPrecoVenda(request.custo(), grupo);
        BigDecimal preco = request.preco().setScale(2, RoundingMode.HALF_UP);
        boolean abaixoDaMargem = preco.compareTo(precoMinimo) < 0;
        if (abaixoDaMargem && !(request.autorizadoPorGerente() && UsuarioAtual.temPerfil("GERENTE"))) {
            throw new BusinessException("Valor de venda abaixo da margem do grupo de precificação (mínimo R$ "
                    + precoMinimo.toPlainString().replace('.', ',')
                    + "). É necessária a autorização de um gerente de vendas.");
        }

        Map<String, Object> antes = dadosDoLog(product);
        product.setNome(request.nome());
        product.setMarca(request.marca());
        product.setCategorias(new ArrayList<>(request.categorias()));
        product.setTipoProduto(request.tipoProduto());
        product.setFabricante(request.fabricante());
        product.setDescricao(request.descricao());
        product.setVolume(request.volume());
        product.setIndicacaoUso(request.indicacaoUso());
        product.setDimensoes(new Dimensoes(request.dimensoes().altura(), request.dimensoes().largura(),
                request.dimensoes().profundidade(), request.dimensoes().peso()));
        product.setGrupoPrecificacao(grupo);
        product.setCodigoBarras(request.codigoBarras());
        product.setCusto(request.custo());
        product.setPreco(preco);
        if (request.imagem() != null) {
            product.setImagem(request.imagem());
        }
        Product salvo = productRepository.save(product);

        Map<String, Object> dados = new LinkedHashMap<>();
        dados.put("antes", antes);
        dados.put("depois", dadosDoLog(salvo));
        dados.put("autorizadoPorGerente", abaixoDaMargem);
        logService.registrar("Product", OperacaoLog.ALTERACAO, "Alteração do produto " + salvo.getCodigo()
                + (abaixoDaMargem ? " (valor abaixo da margem autorizado pelo gerente)" : ""), dados);
        return toAdminResponse(salvo);
    }

    /* RF0012 + RN0015 - inativação manual com categoria e justificativa */
    @Transactional
    public ProductAdminResponse inativar(UUID id, StatusProdutoRequest request) {
        Product product = buscarEntidade(id);
        if (!product.isAtivo()) {
            throw new BusinessException("O produto já está inativo.");
        }
        validarCategoria(request.categoria(), CATEGORIAS_INATIVACAO, "inativação");
        return mudarStatus(product, false, request.categoria(), request.justificativa().trim(), false);
    }

    /* RF0016 + RN0017 - ativação com categoria e justificativa */
    @Transactional
    public ProductAdminResponse ativar(UUID id, StatusProdutoRequest request) {
        Product product = buscarEntidade(id);
        if (product.isAtivo()) {
            throw new BusinessException("O produto já está ativo.");
        }
        validarCategoria(request.categoria(), CATEGORIAS_ATIVACAO, "ativação");
        return mudarStatus(product, true, request.categoria(), request.justificativa().trim(), false);
    }

    /* RF0013 + RN0016 - inativa os produtos ativos sem estoque, sem venda e com valor
       de venda inferior ao parâmetro do sistema; categoria FORA DE MERCADO */
    @Transactional
    public InativacaoAutomaticaResponse inativarAutomaticamente() {
        BigDecimal precoMinimo = systemParamsService.atual().getPrecoMinimoInativacao();
        Set<UUID> comVenda = new HashSet<>(productRepository.produtosComVenda(
                List.of(OrderStatus.EM_PROCESSAMENTO, OrderStatus.REPROVADA, OrderStatus.CANCELADA)));
        String justificativa = "Inativação automática: sem estoque, sem vendas e valor de venda abaixo de R$ "
                + precoMinimo.setScale(2, RoundingMode.HALF_UP).toPlainString().replace('.', ',')
                + " (parâmetro do sistema).";

        List<String> inativados = new ArrayList<>();
        productRepository.findAll(Sort.by("codigo")).stream()
                .filter(p -> p.isAtivo() && p.getEstoque() == 0 && !comVenda.contains(p.getId())
                        && p.getPreco().compareTo(precoMinimo) < 0)
                .forEach(p -> {
                    mudarStatus(p, false, CATEGORIA_INATIVACAO_AUTOMATICA, justificativa, true);
                    inativados.add(p.getCodigo() + " - " + p.getNome());
                });
        return new InativacaoAutomaticaResponse(precoMinimo, inativados);
    }

    private ProductAdminResponse mudarStatus(Product product, boolean ativo, String categoria, String justificativa,
                                             boolean automatico) {
        product.setAtivo(ativo);
        product.setMotivoStatus(new MotivoStatus(ativo ? StatusOperacaoMotivo.ATIVACAO : StatusOperacaoMotivo.INATIVACAO,
                categoria, justificativa, LocalDateTime.now(), automatico));
        Product salvo = productRepository.save(product);
        String acao = ativo ? "Ativação" : automatico ? "Inativação automática" : "Inativação";
        logService.registrar("Product", OperacaoLog.ALTERACAO, acao + " do produto " + salvo.getCodigo(),
                Map.of("id", salvo.getId(), "ativo", ativo, "categoria", categoria, "justificativa", justificativa,
                        "automatico", automatico));
        return toAdminResponse(salvo);
    }

    private static void validarCategoria(String categoria, List<String> validas, String operacao) {
        if (!validas.contains(categoria)) {
            throw new BusinessException("Categoria de " + operacao + " inválida: " + categoria + ".");
        }
    }

    private static Map<String, Object> dadosDoLog(Product p) {
        Map<String, Object> dados = new LinkedHashMap<>();
        dados.put("nome", p.getNome());
        dados.put("marca", p.getMarca());
        dados.put("categorias", List.copyOf(p.getCategorias()));
        dados.put("tipoProduto", p.getTipoProduto());
        dados.put("indicacaoUso", p.getIndicacaoUso());
        dados.put("grupoPrecificacao", p.getGrupoPrecificacao().getNome());
        dados.put("codigoBarras", p.getCodigoBarras());
        dados.put("custo", p.getCusto());
        dados.put("preco", p.getPreco());
        return dados;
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

    ProductAdminResponse toAdminResponse(Product product) {
        Dimensoes d = product.getDimensoes();
        GrupoPrecificacao grupo = product.getGrupoPrecificacao();
        MotivoStatus m = product.getMotivoStatus();
        return new ProductAdminResponse(
                product.getId(), product.getCodigo(), product.getNome(), product.getMarca(),
                List.copyOf(product.getCategorias()), product.getTipoProduto(), product.getFabricante(),
                product.getDescricao(), product.getVolume(), product.getIndicacaoUso(),
                d == null ? null : new DimensoesDTO(d.getAltura(), d.getLargura(), d.getProfundidade(), d.getPeso()),
                grupo.getId(), grupo.getNome(), grupo.getMargem(), product.getCodigoBarras(),
                product.getCusto(), product.getPreco(), calcularPrecoVenda(product.getCusto(), grupo),
                product.getEstoque(), product.getReservado(), Math.max(0, product.getEstoque() - product.getReservado()),
                product.isAtivo(), product.getImagem(),
                m == null || m.getOperacao() == null ? null : new ProductAdminResponse.MotivoStatusDTO(
                        m.getOperacao().name(), m.getCategoria(), m.getJustificativa(), m.getData(), m.isAutomatico()));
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
