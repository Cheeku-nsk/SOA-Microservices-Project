package com.klu.microservices.book.service;

import com.klu.microservices.book.entity.Customer;
import com.klu.microservices.book.repository.CustomerRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("CustomerService Unit Tests")
class CustomerServiceTest {

    @Mock
    private CustomerRepository customerRepository;

    @InjectMocks
    private CustomerService customerService;

    @Test
    @DisplayName("Creates new customer when not found by email")
    void createsCustomerWhenMissing() {
        when(customerRepository.findByEmail("new@example.com")).thenReturn(Optional.empty());
        when(customerRepository.save(any(Customer.class))).thenAnswer(inv -> {
            Customer c = inv.getArgument(0);
            c.setCustomerId(1L);
            return c;
        });

        Customer result = customerService.getOrCreateCustomer("new@example.com", null);

        assertThat(result.getCustomerId()).isEqualTo(1L);
        assertThat(result.getName()).isEqualTo("new");
    }

    @Test
    @DisplayName("Rejects blank email")
    void rejectsBlankEmail() {
        assertThatThrownBy(() -> customerService.getOrCreateCustomer(" ", "Name"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
