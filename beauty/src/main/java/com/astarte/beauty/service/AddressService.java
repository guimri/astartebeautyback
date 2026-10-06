package com.astarte.beauty.service;

import com.astarte.beauty.dto.address.AddressRequest;
import com.astarte.beauty.dto.address.AddressResponse;
import com.astarte.beauty.exception.BusinessException;
import com.astarte.beauty.exception.ResourceNotFoundException;
import com.astarte.beauty.model.Address;
import com.astarte.beauty.model.Customer;
import com.astarte.beauty.model.enums.TipoEndereco;
import com.astarte.beauty.repository.AddressRepository;
import com.astarte.beauty.repository.CustomerRepository;
import com.astarte.beauty.model.enums.OperacaoLog;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AddressService {

    private final AddressRepository addressRepository;
    private final CustomerRepository customerRepository;
    private final LogService logService;

    /* RF0026 */
    @Transactional(readOnly = true)
    public List<AddressResponse> listar(UUID clienteId) {
        buscarCustomer(clienteId);
        return addressRepository.findByCustomerId(clienteId).stream().map(this::toResponse).toList();
    }



    @Transactional
    public Address adicionarEntidade(UUID clienteId, AddressRequest request) {
        Customer customer = buscarCustomer(clienteId);

        Address address = new Address();
        aplicar(address, request);
        address.setCustomer(customer);

        Address salvo = addressRepository.save(address);
        logService.registrar("Endereco", OperacaoLog.INSERCAO, "Cadastro de endereço para o cliente " + clienteId,
                Map.of("id", salvo.getId(), "nomeEndereco", salvo.getNomeEndereco(), "tipos", salvo.getTipos()));
        return salvo;
    }

    @Transactional
    public AddressResponse adicionar(UUID clienteId, AddressRequest request) {
        return toResponse(adicionarEntidade(clienteId, request));
    }

    /* RF0022/RF0026 - alterar um endereço existente. Bloqueia a alteração se
       ela deixar o cliente sem nenhum endereço de cobrança ou de entrega
       (RN0021/RN0022), considerando os demais endereços do cliente. */
    @Transactional
    public AddressResponse alterar(UUID clienteId, UUID enderecoId, AddressRequest request) {
        Customer customer = buscarCustomer(clienteId);
        Address address = buscarEnderecoDoCliente(customer, enderecoId);

        validarComposicaoMinimaAposMudanca(customer, enderecoId, request.tipos());

        aplicar(address, request);
        Address salvo = addressRepository.save(address);
        logService.registrar("Endereco", OperacaoLog.ALTERACAO, "Alteração de endereço do cliente " + clienteId,
                Map.of("id", salvo.getId(), "nomeEndereco", salvo.getNomeEndereco(), "tipos", salvo.getTipos()));
        return toResponse(salvo);
    }

    @Transactional
    public void excluir(UUID clienteId, UUID enderecoId) {
        Customer customer = buscarCustomer(clienteId);
        Address address = buscarEnderecoDoCliente(customer, enderecoId);

        validarComposicaoMinimaAposMudanca(customer, enderecoId, List.of());

        addressRepository.delete(address);
        logService.registrar("Endereco", OperacaoLog.ALTERACAO, "Exclusão de endereço do cliente " + clienteId, enderecoId);
    }

    private void validarComposicaoMinimaAposMudanca(Customer customer, UUID enderecoId, List<TipoEndereco> novosTipos) {
        boolean sobraCobranca = customer.getEnderecos().stream()
                .anyMatch(e -> !e.getId().equals(enderecoId) && e.getTipos().contains(TipoEndereco.COBRANCA))
                || novosTipos.contains(TipoEndereco.COBRANCA);

        boolean sobraEntrega = customer.getEnderecos().stream()
                .anyMatch(e -> !e.getId().equals(enderecoId) && e.getTipos().contains(TipoEndereco.ENTREGA))
                || novosTipos.contains(TipoEndereco.ENTREGA);

        if (!sobraCobranca) {
            throw new BusinessException("O cliente precisa manter ao menos um endereço de cobrança.");
        }
        if (!sobraEntrega) {
            throw new BusinessException("O cliente precisa manter ao menos um endereço de entrega.");
        }
    }

    private void aplicar(Address address, AddressRequest request) {
        address.setNomeEndereco(request.nomeEndereco());
        address.setTipos(request.tipos());
        address.setTipoResidencia(request.tipoResidencia());
        address.setTipoLogradouro(request.tipoLogradouro());
        address.setLogradouro(request.logradouro());
        address.setNumero(request.numero());
        address.setBairro(request.bairro());
        address.setCep(request.cep());
        address.setCidade(request.cidade());
        address.setEstado(request.estado());
        address.setPais(request.pais());
        address.setObservacoes(request.observacoes());
    }

    private Address buscarEnderecoDoCliente(Customer customer, UUID enderecoId) {
        return customer.getEnderecos().stream()
                .filter(e -> e.getId().equals(enderecoId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Endereço não encontrado para este cliente."));
    }

    private Customer buscarCustomer(UUID clienteId) {
        return customerRepository.findById(clienteId)
                .orElseThrow(() -> new ResourceNotFoundException("Cliente não encontrado."));
    }

    private AddressResponse toResponse(Address address) {
        return new AddressResponse(
                address.getId(),
                address.getNomeEndereco(),
                address.getTipos(),
                address.getTipoResidencia(),
                address.getTipoLogradouro(),
                address.getLogradouro(),
                address.getNumero(),
                address.getBairro(),
                address.getCep(),
                address.getCidade(),
                address.getEstado(),
                address.getPais(),
                address.getObservacoes()
        );
    }
}