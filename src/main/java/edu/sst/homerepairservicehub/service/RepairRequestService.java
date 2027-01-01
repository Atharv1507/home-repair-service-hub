package edu.sst.homerepairservicehub.service;

import edu.sst.homerepairservicehub.dto.RepairRequestCreateRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestPageResponse;
import edu.sst.homerepairservicehub.dto.RepairRequestPatchRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestReplaceRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestResponse;
import edu.sst.homerepairservicehub.entity.CustomerProfile;
import edu.sst.homerepairservicehub.entity.RepairRequest;
import edu.sst.homerepairservicehub.exception.CustomerProfileNotFoundException;
import edu.sst.homerepairservicehub.exception.InvalidRequestException;
import edu.sst.homerepairservicehub.exception.RepairRequestNotFoundException;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import edu.sst.homerepairservicehub.repository.RepairRequestRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class RepairRequestService {

    private final RepairRequestRepository repairRequestRepository;
    private final CustomerProfileRepository customerProfileRepository;

    public RepairRequestService(RepairRequestRepository repairRequestRepository,
                                CustomerProfileRepository customerProfileRepository) {
        this.repairRequestRepository = repairRequestRepository;
        this.customerProfileRepository = customerProfileRepository;
    }

    @Transactional
    public RepairRequestResponse create(RepairRequestCreateRequest request) {
        RepairRequest repairRequest = new RepairRequest();
        repairRequest.setOwner(getOwner(request.getOwnerId()));
        repairRequest.setTitle(request.getTitle());
        repairRequest.setDescription(request.getDescription());
        repairRequest.setTags(new ArrayList<>(request.getTags()));
        return toResponse(saveRepairRequest(repairRequest));
    }

    @Transactional(readOnly = true)
    public RepairRequestPageResponse findAll(int page, int size) {
        return toPageResponse(repairRequestRepository.findAll(toPageable(page, size)));
    }

    @Transactional(readOnly = true)
    public RepairRequestResponse findById(Long id) {
        return toResponse(getRepairRequest(id));
    }

    // PUT: every editable field is replaced
    @Transactional
    public RepairRequestResponse replace(Long id, RepairRequestReplaceRequest request) {
        RepairRequest repairRequest = getRepairRequest(id);
        repairRequest.setOwner(getOwner(request.getOwnerId()));
        repairRequest.setTitle(request.getTitle());
        repairRequest.setDescription(request.getDescription());
        repairRequest.setTags(new ArrayList<>(request.getTags()));
        return toResponse(saveRepairRequest(repairRequest));
    }

    // PATCH: only the fields that were sent are changed
    @Transactional
    public RepairRequestResponse patch(Long id, RepairRequestPatchRequest request) {
        RepairRequest repairRequest = getRepairRequest(id);

        if (request.getOwnerId() != null) {
            repairRequest.setOwner(getOwner(request.getOwnerId()));
        }
        if (request.getTitle() != null) {
            repairRequest.setTitle(request.getTitle());
        }
        if (request.getDescription() != null) {
            repairRequest.setDescription(request.getDescription());
        }
        if (request.getTags() != null) {
            repairRequest.setTags(new ArrayList<>(request.getTags()));
        }
        return toResponse(saveRepairRequest(repairRequest));
    }

    @Transactional(readOnly = true)
    public RepairRequestPageResponse searchByTag(String tag, int page, int size) {
        return toPageResponse(repairRequestRepository.findDistinctByTag(tag, toPageable(page, size)));
    }

    // An unknown owner is a 404, an owner without listings is an empty page
    @Transactional(readOnly = true)
    public RepairRequestPageResponse findByOwnerId(Long ownerId, int page, int size) {
        getOwner(ownerId);
        return toPageResponse(repairRequestRepository.findByOwner_Id(ownerId, toPageable(page, size)));
    }

    private RepairRequest getRepairRequest(Long id) {
        return repairRequestRepository.findById(id)
                .orElseThrow(() -> new RepairRequestNotFoundException("Repair request not found with id " + id));
    }

    private CustomerProfile getOwner(Long ownerId) {
        return customerProfileRepository.findById(ownerId)
                .orElseThrow(() -> new CustomerProfileNotFoundException("Customer profile not found with id " + ownerId));
    }

    private RepairRequest saveRepairRequest(RepairRequest repairRequest) {
        try {
            return repairRequestRepository.saveAndFlush(repairRequest);
        } catch (DataIntegrityViolationException exception) {
            throw new InvalidRequestException("Repair request contains invalid data");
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
    private RepairRequestResponse toResponse(RepairRequest repairRequest) {
        RepairRequestResponse response = new RepairRequestResponse();
        response.setId(repairRequest.getId());
        response.setTitle(repairRequest.getTitle());
        response.setDescription(repairRequest.getDescription());
        response.setTags(new ArrayList<>(repairRequest.getTags()));
        response.setOwnerId(repairRequest.getOwner().getId());
        return response;
    }

    // Page of entities -> page response DTO
    private RepairRequestPageResponse toPageResponse(Page<RepairRequest> result) {
        List<RepairRequestResponse> content = new ArrayList<>();
        for (RepairRequest repairRequest : result.getContent()) {
            content.add(toResponse(repairRequest));
        }

        RepairRequestPageResponse response = new RepairRequestPageResponse();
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
