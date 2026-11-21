package com.astarte.beauty.service;

import com.astarte.beauty.dto.customer.AddressDTO;
import com.astarte.beauty.dto.customer.CustomerCreateRequest;
import com.astarte.beauty.dto.customer.CustomerResponse;
import com.astarte.beauty.dto.customer.CustomerUpdateRequest;
import com.astarte.beauty.dto.customer.PasswordChangeRequest;
import com.astarte.beauty.exception.BusinessException;
import com.astarte.beauty.exception.DuplicateResourceException;
import com.astarte.beauty.exception.ResourceNotFoundException;
import com.astarte.beauty.mapper.CustomerMapper;
import com.astarte.beauty.model.Address;
import com.astarte.beauty.model.Customer;
import com.astarte.beauty.model.Telefone;
import com.astarte.beauty.model.enums.OperacaoLog;
import com.astarte.beauty.model.enums.Perfil;
import com.astarte.beauty.model.enums.TipoEndereco;
import com.astarte.beauty.repository.ChatInteracaoRepository;
import com.astarte.beauty.repository.CustomerRepository;
import com.astarte.beauty.repository.CustomerSpecifications;
import com.astarte.beauty.repository.OrderRepository;
import com.astarte.beauty.repository.PreferenciaClienteRepository;
import com.astarte.beauty.validation.PasswordPolicy;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final OrderRepository orderRepository;
    private final CustomerMapper mapper;
    private final PasswordEncoder passwordEncoder;
    private final PasswordPolicy passwordPolicy;
    private final LogService logService;
    private final PreferenciaClienteRepository preferenciaRepository;
    private final ChatInteracaoRepository chatInteracaoRepository;

    /* RF0021 - cadastrar cliente */
    @Transactional
    public CustomerResponse criar(CustomerCreateRequest request) {
        if (customerRepository.existsByEmail(request.email())) {
            throw new DuplicateResourceException("Já existe um cliente cadastrado com este e-mail.");
        }
        if (customerRepository.existsByCpf(request.cpf())) {
            throw new DuplicateResourceException("Já existe um cliente cadastrado com este CPF.");
        }

        validarEnderecosObrigatorios(request.enderecos());
        validarSenha(request.senha(), request.confirmacaoSenha());

        Customer customer = new Customer();
        customer.setCodigo(gerarCodigo());
        customer.setPerfil(Perfil.CLIENTE);
        customer.setGenero(request.genero());
        customer.setNome(request.nome());
        customer.setDataNascimento(request.dataNascimento());
        customer.setCpf(request.cpf());
        customer.setTelefone(new Telefone(request.telefone().tipo(), request.telefone().ddd(), request.telefone().numero()));
        customer.setEmail(request.email());
        customer.setSenhaHash(passwordEncoder.encode(request.senha())); // RNF0033
        customer.setAtivo(true);
        customer.setRanking(0);
        customer.setEnderecos(toAddressEntities(request.enderecos(), customer));

        Customer salvo = customerRepository.save(customer);
        logService.registrar("Customer", OperacaoLog.INSERCAO, "Cadastro de cliente " + salvo.getCodigo(), salvo.getId());

        return mapper.toResponse(salvo);
    }

    /* RF0024 - consulta de clientes por filtro combinado ou isolado */
    @Transactional(readOnly = true)
    public List<CustomerResponse> buscar(String nome, String email, String cpf, String codigo, Boolean ativo, Perfil perfil) {
        Specification<Customer> filtro = Specification.allOf(
                CustomerSpecifications.nomeContem(nome),
                CustomerSpecifications.emailContem(email),
                CustomerSpecifications.cpfIgual(cpf),
                CustomerSpecifications.codigoIgual(codigo),
                CustomerSpecifications.ativoIgual(ativo),
                CustomerSpecifications.perfilIgual(perfil)
        );

        return customerRepository.findAll(filtro).stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public CustomerResponse buscarPorId(UUID id) {
        return mapper.toResponse(buscarEntidade(id));
    }

    /* RF0022 - alterar cliente (dados cadastrais, exceto senha e CPF) */
    @Transactional
    public CustomerResponse alterar(UUID id, CustomerUpdateRequest request) {
        Customer customer = buscarEntidade(id);

        if (!customer.getEmail().equals(request.email()) && customerRepository.existsByEmail(request.email())) {
            throw new DuplicateResourceException("Já existe um cliente cadastrado com este e-mail.");
        }

        customer.setGenero(request.genero());
        customer.setNome(request.nome());
        customer.setDataNascimento(request.dataNascimento());
        customer.setTelefone(new Telefone(request.telefone().tipo(), request.telefone().ddd(), request.telefone().numero()));
        customer.setEmail(request.email());

        Customer salvo = customerRepository.save(customer);
        logService.registrar("Customer", OperacaoLog.ALTERACAO, "Alteração de cadastro do cliente " + salvo.getCodigo(), salvo.getId());

        return mapper.toResponse(salvo);
    }

    /* RF0028 - alteração apenas de senha, sem exigir os demais dados cadastrais */
    @Transactional
    public void alterarSenha(UUID id, PasswordChangeRequest request) {
        Customer customer = buscarEntidade(id);

        if (!passwordEncoder.matches(request.senhaAtual(), customer.getSenhaHash())) {
            throw new BusinessException("Senha atual incorreta.");
        }

        validarSenha(request.novaSenha(), request.confirmacaoNovaSenha());

        customer.setSenhaHash(passwordEncoder.encode(request.novaSenha()));
        Customer salvo = customerRepository.save(customer);
        logService.registrar("Customer", OperacaoLog.ALTERACAO, "Alteração de senha do cliente " + salvo.getCodigo(), salvo.getId());
    }

    /* RF0023 - inativar cadastro de cliente (soft delete, preserva histórico) */
    @Transactional
    public CustomerResponse inativar(UUID id) {
        Customer customer = buscarEntidade(id);
        customer.setAtivo(false);

        Customer salvo = customerRepository.save(customer);
        logService.registrar("Customer", OperacaoLog.ALTERACAO, "Inativação do cliente " + salvo.getCodigo(), salvo.getId());

        return mapper.toResponse(salvo);
    }

    /* Exclusão real. Só é permitida quando não há pedidos vinculados ao cliente,
       para não quebrar RF0025 (consulta de transações) nem RNF0012 (log de operações).
       Cliente com histórico de compra deve ser inativado (RF0023), nunca excluído. */
    @Transactional
    public void excluir(UUID id) {
        Customer customer = buscarEntidade(id);

        boolean possuiPedidos = !orderRepository.findByCustomerId(id).isEmpty();
        if (possuiPedidos) {
            throw new BusinessException(
                    "Cliente possui pedidos vinculados e não pode ser excluído. Utilize a inativação."
            );
        }

        String codigo = customer.getCodigo();
        // RNF0044-IA - preferências e conversas do chatbot pertencem ao cadastro excluído
        preferenciaRepository.deleteAll(preferenciaRepository.findByCustomerIdOrderByPreferencia(id));
        chatInteracaoRepository.deleteAll(chatInteracaoRepository.findByCustomerId(id));
        customerRepository.delete(customer);
        logService.registrar("Customer", OperacaoLog.ALTERACAO, "Exclusão do cliente " + codigo, id);
    }

    private Customer buscarEntidade(UUID id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cliente não encontrado."));
    }

    private void validarSenha(String senha, String confirmacao) {
        List<String> erros = passwordPolicy.validarForca(senha);
        if (!erros.isEmpty()) {
            throw new BusinessException(String.join(" ", erros));
        }
        if (!passwordPolicy.confirmacaoValida(senha, confirmacao)) {
            throw new BusinessException("A confirmação de senha não corresponde à senha informada.");
        }
    }

    /* RN0021/RN0022 - todo cliente precisa de ao menos um endereço de cobrança
       e um de entrega (podem ser o mesmo endereço com os dois tipos marcados). */
    private void validarEnderecosObrigatorios(List<AddressDTO> enderecos) {
        boolean temCobranca = enderecos.stream().anyMatch(e -> e.tipos().contains(TipoEndereco.COBRANCA));
        boolean temEntrega = enderecos.stream().anyMatch(e -> e.tipos().contains(TipoEndereco.ENTREGA));

        if (!temCobranca) {
            throw new BusinessException("É obrigatório informar ao menos um endereço de cobrança.");
        }
        if (!temEntrega) {
            throw new BusinessException("É obrigatório informar ao menos um endereço de entrega.");
        }
    }

    private List<Address> toAddressEntities(List<AddressDTO> dtos, Customer customer) {
        return dtos.stream().map(dto -> {
            Address address = new Address();
            address.setCustomer(customer);
            address.setNomeEndereco(dto.nomeEndereco());
            address.setTipos(dto.tipos());
            address.setTipoResidencia(dto.tipoResidencia());
            address.setTipoLogradouro(dto.tipoLogradouro());
            address.setLogradouro(dto.logradouro());
            address.setNumero(dto.numero());
            address.setBairro(dto.bairro());
            address.setCep(dto.cep());
            address.setCidade(dto.cidade());
            address.setEstado(dto.estado());
            address.setPais(dto.pais());
            address.setObservacoes(dto.observacoes());
            return address;
        }).toList();
    }

    /* RNF0035 - código único do cliente */
    private String gerarCodigo() {
        return CodigoSequencial.proximo("CLI", customerRepository.findMaxCodigo("CLI"));
    }
}