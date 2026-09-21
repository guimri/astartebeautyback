package com.astarte.beauty.mapper;

import com.astarte.beauty.dto.customer.AddressDTO;
import com.astarte.beauty.dto.customer.CustomerResponse;
import com.astarte.beauty.dto.customer.TelefoneDTO;
import com.astarte.beauty.model.Address;
import com.astarte.beauty.model.Customer;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CustomerMapper {

    public CustomerResponse toResponse(Customer customer) {
        return new CustomerResponse(
                customer.getId(),
                customer.getCodigo(),
                customer.getPerfil(),
                customer.getNome(),
                customer.getGenero(),
                customer.getDataNascimento(),
                customer.getCpf(),
                new TelefoneDTO(
                        customer.getTelefone().getTipo(),
                        customer.getTelefone().getDdd(),
                        customer.getTelefone().getNumero()
                ),
                customer.getEmail(),
                customer.isAtivo(),
                customer.getRanking(),
                toAddressDTOs(customer.getEnderecos())
        );
    }

    public List<AddressDTO> toAddressDTOs(List<Address> enderecos) {
        return enderecos.stream().map(this::toAddressDTO).toList();
    }

    public AddressDTO toAddressDTO(Address address) {
        return new AddressDTO(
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