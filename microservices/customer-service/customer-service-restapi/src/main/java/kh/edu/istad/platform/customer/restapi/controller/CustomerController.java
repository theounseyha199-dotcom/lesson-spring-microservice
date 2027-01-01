package kh.edu.istad.platform.customer.restapi.controller;

import jakarta.validation.Valid;
import kh.edu.istad.common.domain.Exception.DomainException;
import kh.edu.istad.common.domain.valueobject.CustomerId;
import kh.edu.istad.platform.customer.domain.dto.InitiateCustomerResult;
import kh.edu.istad.platform.customer.domain.dto.UpdateCustomerCommand;
import kh.edu.istad.platform.customer.domain.dto.UpdateCustomerResult;
import kh.edu.istad.platform.customer.domain.entity.Customer;
import kh.edu.istad.platform.customer.domain.event.CustomerDeactivatedEvent;
import kh.edu.istad.platform.customer.domain.exception.CustomerDomainException;
import kh.edu.istad.platform.customer.domain.exception.CustomerNotFoundException;
import kh.edu.istad.platform.customer.domain.port.out.CustomerRepository;
import kh.edu.istad.platform.customer.domain.usecase.DeactivateCustomerUseCase;
import kh.edu.istad.platform.customer.domain.usecase.InitiateCustomerUseCase;
import kh.edu.istad.platform.customer.domain.usecase.UpdateCustomerUseCase;
import kh.edu.istad.platform.customer.restapi.dto.CustomerInitiateRequest;
import kh.edu.istad.platform.customer.restapi.dto.CustomerInitiateResponse;
import kh.edu.istad.platform.customer.restapi.dto.CustomerUpdateRequest;
import kh.edu.istad.platform.customer.restapi.dto.CustomerUpdateResponse;
import kh.edu.istad.platform.customer.restapi.mapper.CustomerWebMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/customers")
public class CustomerController {

    private final InitiateCustomerUseCase initiateCustomerUseCase;
    private final UpdateCustomerUseCase updateCustomerUseCase;
    private final DeactivateCustomerUseCase deactivateCustomerUseCase;
    private final CustomerWebMapper customerWebMapper;
    private final CustomerRepository repository;

    @GetMapping
    public List<CustomerSummary> list(@RequestParam(name = "email", required = false) String email) {
        return repository.findAll().stream()
                .filter(c -> email == null || email.isBlank()
                        || (c.getEmail() != null && email.trim().equalsIgnoreCase(c.getEmail().value())))
                .map(this::toSummary)
                .toList();
    }

    @GetMapping("/by-email")
    public CustomerSummary findByEmail(@RequestParam("email") String email) {
        return repository.findAll().stream()
                .filter(c -> c.getEmail() != null && email.trim().equalsIgnoreCase(c.getEmail().value()))
                .findFirst()
                .map(this::toSummary)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer not found"));
    }

    @GetMapping("/{customerId}")
    public CustomerSummary find(@PathVariable("customerId") UUID customerId) {
        var customer = repository.findById(new CustomerId(customerId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        return toSummary(customer);
    }

    public record CustomerSummary(UUID customerId, String username, String familyName,
                                  String givenName, String email, String phoneNumber,
                                  String customerStatus, String customerSegmentType) {}

    private CustomerSummary toSummary(Customer customer) {
        return new CustomerSummary(customer.getId().value(), customer.getUsername(),
                customer.getFamilyName(), customer.getGivenName(), customer.getEmail().value(),
                customer.getPhoneNumber().value(), customer.getStatus().name(), null);
    }

    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping
    public CustomerInitiateResponse initiateCustomer(
            @Valid @RequestBody CustomerInitiateRequest customerInitiateRequest
    ) {
        InitiateCustomerResult result = initiateCustomerUseCase.execute(
                customerWebMapper.toCommand(customerInitiateRequest)
        );
        return customerWebMapper.toResponse(result);
    }

    @PutMapping("/{customerId}")
    public CustomerUpdateResponse updateCustomer(
            @PathVariable("customerId") UUID customerId,
            @Valid @RequestBody CustomerUpdateRequest request
    ) {
        UpdateCustomerResult result = updateCustomerUseCase.execute(
                new UpdateCustomerCommand(customerId, request.familyName(), request.givenName())
        );
        return customerWebMapper.toResponse(result);
    }

    @ExceptionHandler(CustomerNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public void customerNotFound() {
    }

    @ExceptionHandler(CustomerDomainException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public void customerConflict() {
    }

    @PutMapping("/{customerId}/deactivate")
    public CustomerDeactivatedEvent deactivatedEvent(
            @PathVariable("customerId") UUID customerId
    ) {
        return deactivateCustomerUseCase.execute(customerId);
    }

    @GetMapping("/flux")
    public Flux<Customer> getAllCustomers() {
        throw new DomainException("An error occurred while retrieving customers.");
    }

}
