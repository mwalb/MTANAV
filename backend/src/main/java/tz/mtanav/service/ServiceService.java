package tz.mtanav.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tz.mtanav.business.Business;
import tz.mtanav.business.BusinessRepository;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ServiceService {

    private final ServiceRepository serviceRepository;
    private final BusinessServiceRepository businessServiceRepository;
    private final BusinessRepository businessRepository;

    @Transactional(readOnly = true)
    public List<ServiceDto> getAllServices() {
        return serviceRepository.findAll().stream()
                .map(s -> ServiceDto.builder()
                        .id(s.getId())
                        .name(s.getName())
                        .icon(s.getIcon())
                        .description(s.getDescription())
                        .categoryId(s.getCategoryId())
                        .build())
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<ServiceDto> getQuickServices() {
        List<String> quickNames = List.of("Garage", "Car Wash", "Salon", "Phone Repair");
        return serviceRepository.findAll().stream()
                .filter(s -> quickNames.stream().anyMatch(qn -> qn.equalsIgnoreCase(s.getName())))
                .map(s -> ServiceDto.builder()
                        .id(s.getId())
                        .name(s.getName())
                        .icon(s.getIcon())
                        .description(s.getDescription())
                        .categoryId(s.getCategoryId())
                        .build())
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<BusinessServiceDto> getBusinessServices(Long businessId) {
        return businessServiceRepository.findByBusinessId(businessId).stream()
                .map(this::mapToBusinessServiceDto)
                .collect(Collectors.toList());
    }

    @Transactional
    public BusinessServiceDto createBusinessService(Long ownerId, Long businessId, UpsertBusinessServiceRequest request) {
        Business business = businessRepository.findById(businessId)
                .orElseThrow(() -> new IllegalArgumentException("Business not found: " + businessId));
        if (!business.getOwner().getId().equals(ownerId)) {
            throw new SecurityException("Unauthorized: You do not own this business");
        }

        String trimmedName = request.getName().trim();
        ServiceEntity service = serviceRepository.findByNameIgnoreCase(trimmedName)
                .orElseGet(() -> serviceRepository.save(ServiceEntity.builder()
                        .name(trimmedName)
                        .description(request.getDescription())
                        .build()));

        BusinessServiceEntity bs = businessServiceRepository.findByBusinessId(businessId).stream()
                .filter(x -> x.getService().getId().equals(service.getId()))
                .findFirst()
                .orElseGet(() -> BusinessServiceEntity.builder()
                        .business(business)
                        .service(service)
                        .durationMinutes(60)
                        .available(true)
                        .build());

        applyServiceRequest(bs, request);
        return mapToBusinessServiceDto(businessServiceRepository.save(bs));
    }

    @Transactional
    public BusinessServiceDto updateBusinessService(Long ownerId, Long businessId, Long businessServiceId, UpsertBusinessServiceRequest request) {
        BusinessServiceEntity bs = businessServiceRepository.findById(businessServiceId)
                .orElseThrow(() -> new IllegalArgumentException("Business service not found: " + businessServiceId));
        if (!bs.getBusiness().getId().equals(businessId) || !bs.getBusiness().getOwner().getId().equals(ownerId)) {
            throw new SecurityException("Unauthorized: You do not own this service");
        }
        if (request.getName() != null && !request.getName().isBlank()) {
            String trimmedName = request.getName().trim();
            if (!bs.getService().getName().equalsIgnoreCase(trimmedName)) {
                ServiceEntity service = serviceRepository.findByNameIgnoreCase(trimmedName)
                        .orElseGet(() -> serviceRepository.save(ServiceEntity.builder()
                                .name(trimmedName)
                                .description(request.getDescription())
                                .build()));
                bs.setService(service);
            }
        }
        applyServiceRequest(bs, request);
        return mapToBusinessServiceDto(businessServiceRepository.save(bs));
    }

    @Transactional
    public void deleteBusinessService(Long ownerId, Long businessId, Long businessServiceId) {
        BusinessServiceEntity bs = businessServiceRepository.findById(businessServiceId)
                .orElseThrow(() -> new IllegalArgumentException("Business service not found: " + businessServiceId));
        if (!bs.getBusiness().getId().equals(businessId) || !bs.getBusiness().getOwner().getId().equals(ownerId)) {
            throw new SecurityException("Unauthorized: You do not own this service");
        }
        businessServiceRepository.delete(bs);
    }

    private void applyServiceRequest(BusinessServiceEntity bs, UpsertBusinessServiceRequest request) {
        if (request.getPrice() != null) bs.setPrice(request.getPrice());
        bs.setNegotiable(request.isNegotiable());
        if (request.getCategory() != null) bs.setCategory(request.getCategory());
        if (request.getSubcategory() != null) bs.setSubcategory(request.getSubcategory());
        if (request.getDurationMinutes() != null) bs.setDurationMinutes(request.getDurationMinutes());
        if (request.getDescription() != null) bs.setDescription(request.getDescription());
        if (request.getImageUrl() != null && !request.getImageUrl().isBlank()) bs.setImageUrl(request.getImageUrl());
        if (request.getAvailable() != null) bs.setAvailable(request.getAvailable());
    }

    public BusinessServiceDto mapToBusinessServiceDto(BusinessServiceEntity bs) {
        String desc = (bs.getDescription() != null && !bs.getDescription().isBlank())
                ? bs.getDescription()
                : bs.getService().getDescription();
        return BusinessServiceDto.builder()
                .id(bs.getId())
                .businessId(bs.getBusiness().getId())
                .businessName(bs.getBusiness().getName())
                .serviceId(bs.getService().getId())
                .serviceName(bs.getService().getName())
                .serviceIcon(bs.getService().getIcon())
                .serviceDescription(desc)
                .price(bs.getPrice())
                .durationMinutes(bs.getDurationMinutes())
                .available(bs.isAvailable())
                .isNegotiable(bs.isNegotiable())
                .category(bs.getCategory())
                .subcategory(bs.getSubcategory())
                .imageUrl(bs.getImageUrl())
                .build();
    }
}
