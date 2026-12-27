package com.web.lawyer_backend_system.service.client;

import com.web.lawyer_backend_system.dto.client.ClientFilterDto;
import com.web.lawyer_backend_system.dto.client.ClientRequestDto;
import com.web.lawyer_backend_system.dto.client.ClientResponseDto;
import com.web.lawyer_backend_system.entity.Client;
import com.web.lawyer_backend_system.entity.User;
import com.web.lawyer_backend_system.exception.ResourceNotFoundException;
import com.web.lawyer_backend_system.mapper.client.ClientMapper;
import com.web.lawyer_backend_system.repository.ClientRepository;
import com.web.lawyer_backend_system.repository.UserRepository;
import com.web.lawyer_backend_system.repository.specification.ClientSpecifications;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigInteger;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ClientService {

    private final ClientRepository clientRepository;
    private final ClientMapper clientMapper;
    private final UserRepository userRepository;

    @Transactional
    public ClientResponseDto createClient(ClientRequestDto clientRequestDto) {
        Client client = clientMapper.toClientEntity(clientRequestDto);
        if (StringUtils.hasText(clientRequestDto.getUserId())) {
            User lawyer = userRepository.findByUserId(clientRequestDto.getUserId())
                    .orElseThrow(() -> new ResourceNotFoundException("Lawyer not found with id: " + clientRequestDto.getUserId()));
            client.setLawyer(lawyer);
        }
        Client savedClient = clientRepository.save(client);
        return clientMapper.toClientResponseDto(savedClient);
    }

    @Transactional
    public void deleteClient(String clientId) {
        if(!clientRepository.existsById(clientId)) {
            throw new ResourceNotFoundException("client not found with id: " + clientId);
        }
        clientRepository.deleteByClientId(clientId);
    }

    @Transactional(readOnly = true)
    public ClientResponseDto getClientById(String clientId) {
        return clientRepository.findByClientId(clientId)
                .map(clientMapper::toClientResponseDto)
                .orElseThrow(() -> new ResourceNotFoundException("Client not found with id: " + clientId));
    }



    public Page<ClientResponseDto> filterClients(ClientFilterDto filterDto, Pageable pageable) {
        Specification<Client> spec = Specification
                .where(ClientSpecifications.hasClientId(filterDto.getClientId()))
                .and(ClientSpecifications.containsFullName(filterDto.getFullName()))
                .and(ClientSpecifications.hasEmail(filterDto.getEmail()))
                .and(ClientSpecifications.hasNationalNumber(filterDto.getNationalNumber()))
                .and(ClientSpecifications.hasPhoneNumber(filterDto.getPhoneNumber()))
                .and(ClientSpecifications.hasLawyerId(filterDto.getLawyerId()));

        return clientRepository.findAll(spec, pageable)
                .map(clientMapper::toClientResponseDto);
    }

}
