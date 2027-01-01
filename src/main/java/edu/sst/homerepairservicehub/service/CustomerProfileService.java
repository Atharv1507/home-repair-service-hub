package edu.sst.homerepairservicehub.service;

import edu.sst.homerepairservicehub.dto.CustomerProfileCreateRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfilePageResponse;
import edu.sst.homerepairservicehub.dto.CustomerProfilePatchRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfileReplaceRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfileResponse;
import edu.sst.homerepairservicehub.entity.CustomerProfile;
import edu.sst.homerepairservicehub.exception.CustomerProfileNotFoundException;
import edu.sst.homerepairservicehub.exception.DuplicateCustomerProfileEmailException;
import edu.sst.homerepairservicehub.exception.InvalidRequestException;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class CustomerProfileService {

    private final CustomerProfileRepository customerProfileRepository;

    public CustomerProfileService(CustomerProfileRepository customerProfileRepository) {
        this.customerProfileRepository = customerProfileRepository;
    }

    @Transactional
    public CustomerProfileResponse create(CustomerProfileCreateRequest request) {
        checkEmailIsFree(request.getEmail(), null);

        CustomerProfile profile = new CustomerProfile();
        profile.setName(request.getName());
        profile.setEmail(request.getEmail().toLowerCase());
        profile.setDescription(request.getDescription());
        profile.setTags(new ArrayList<>(request.getTags()));
        return toResponse(saveProfile(profile));
    }

    @Transactional(readOnly = true)
    public CustomerProfilePageResponse findAll(int page, int size) {
        return toPageResponse(customerProfileRepository.findAll(toPageable(page, size)));
    }

    @Transactional(readOnly = true)
    public CustomerProfileResponse findById(Long id) {
        return toResponse(getProfile(id));
    }

    // PUT: every editable field is replaced
    @Transactional
    public CustomerProfileResponse replace(Long id, CustomerProfileReplaceRequest request) {
        CustomerProfile profile = getProfile(id);
        checkEmailIsFree(request.getEmail(), id);

        profile.setName(request.getName());
        profile.setEmail(request.getEmail().toLowerCase());
        profile.setDescription(request.getDescription());
        profile.setTags(new ArrayList<>(request.getTags()));
        return toResponse(saveProfile(profile));
    }

    // PATCH: only the fields that were sent are changed
    @Transactional
    public CustomerProfileResponse patch(Long id, CustomerProfilePatchRequest request) {
        CustomerProfile profile = getProfile(id);

        if (request.getEmail() != null) {
            checkEmailIsFree(request.getEmail(), id);
            profile.setEmail(request.getEmail().toLowerCase());
        }
        if (request.getName() != null) {
            profile.setName(request.getName());
        }
        if (request.getDescription() != null) {
            profile.setDescription(request.getDescription());
        }
        if (request.getTags() != null) {
            profile.setTags(new ArrayList<>(request.getTags()));
        }
        return toResponse(saveProfile(profile));
    }

    @Transactional(readOnly = true)
    public CustomerProfilePageResponse searchByTag(String tag, int page, int size) {
        return toPageResponse(customerProfileRepository.findDistinctByTag(tag, toPageable(page, size)));
    }

    private CustomerProfile getProfile(Long id) {
        return customerProfileRepository.findById(id)
                .orElseThrow(() -> new CustomerProfileNotFoundException("Customer profile not found with id " + id));
    }

    // id is null on create. On update, a profile may keep its own email.
    private void checkEmailIsFree(String email, Long id) {
        Optional<CustomerProfile> existing = customerProfileRepository.findByEmailIgnoreCase(email);
        if (existing.isPresent() && !existing.get().getId().equals(id)) {
            throw new DuplicateCustomerProfileEmailException("Email is already used by another profile: " + email);
        }
    }

    // The unique constraint still protects us if two requests use the same email at the same moment
    private CustomerProfile saveProfile(CustomerProfile profile) {
        try {
            return customerProfileRepository.saveAndFlush(profile);
        } catch (DataIntegrityViolationException exception) {
            if (exception.getMessage().contains("uk_customer_profile_email")) {
                throw new DuplicateCustomerProfileEmailException("Email is already used by another profile");
            }
            throw new InvalidRequestException("Customer profile contains invalid data");
        }
    }

    // Turns page and size into a Pageable that always sorts by id ascending
    private Pageable toPageable(int page, int size) {
        if ((long) page * size > Integer.MAX_VALUE) {
            throw new InvalidRequestException("Page number is too large");
        }
        return PageRequest.of(page, size, Sort.by("id").ascending());
    }

    // Entity -> response DTO
    private CustomerProfileResponse toResponse(CustomerProfile profile) {
        CustomerProfileResponse response = new CustomerProfileResponse();
        response.setId(profile.getId());
        response.setName(profile.getName());
        response.setEmail(profile.getEmail());
        response.setDescription(profile.getDescription());
        response.setTags(new ArrayList<>(profile.getTags()));
        return response;
    }

    // Page of entities -> page response DTO
    private CustomerProfilePageResponse toPageResponse(Page<CustomerProfile> result) {
        List<CustomerProfileResponse> content = new ArrayList<>();
        for (CustomerProfile profile : result.getContent()) {
            content.add(toResponse(profile));
        }

        CustomerProfilePageResponse response = new CustomerProfilePageResponse();
        response.setContent(content);
        response.setPage(result.getNumber());
        response.setSize(result.getSize());
        response.setTotalElements(result.getTotalElements());
        response.setTotalPages(result.getTotalPages());
        // When nothing matches, first and last are both true
        response.setFirst(result.isFirst() || result.getTotalElements() == 0);
        response.setLast(result.isLast());
        return response;
    }
}
