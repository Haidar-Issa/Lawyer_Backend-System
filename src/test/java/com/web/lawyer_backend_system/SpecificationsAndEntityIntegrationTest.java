package com.web.lawyer_backend_system;

import com.web.lawyer_backend_system.dto.appointment.AppointmentFilterDto;
import com.web.lawyer_backend_system.dto.opposingParity.OpposingPartyFilterDto;
import com.web.lawyer_backend_system.dto.task.TaskFilterDto;
import com.web.lawyer_backend_system.dto.user.UserFilterDto;
import com.web.lawyer_backend_system.entity.*;
import com.web.lawyer_backend_system.enums.InvoiceStatus;
import com.web.lawyer_backend_system.enums.UserRole;
import com.web.lawyer_backend_system.repository.*;
import com.web.lawyer_backend_system.repository.specification.AppointmentSpecifications;
import com.web.lawyer_backend_system.repository.specification.OpposingPartySpecifications;
import com.web.lawyer_backend_system.repository.specification.TaskSpecifications;
import com.web.lawyer_backend_system.repository.specification.UserSpecification;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class SpecificationsAndEntityIntegrationTest {

    @Autowired private UserRepository userRepository;
    @Autowired private CaseRepository caseRepository;
    @Autowired private InvoiceRepository invoiceRepository;
    @Autowired private TaskRepository taskRepository;
    @Autowired private OpposingPartyRepository opposingPartyRepository;
    @Autowired private AppointmentRepository appointmentRepository;

    @Test
    void entitiesAndSpecificationsWorkOnH2() {
        User lawyer = userRepository.saveAndFlush(User.builder()
                .fullName("Ahmad Saleh")
                .email("ahmad.saleh@example.com")
                .password("$2a$10$abcdefghijklmnopqrstuvABCDEFGHIJKLMNOPQRSTUV123456")
                .role(UserRole.LAWYER)
                .active(true)
                .build());

        Case_ legalCase = caseRepository.saveAndFlush(Case_.builder()
                .title("Property Dispute")
                .description("Boundary dispute case")
                .courtName("Central Court")
                .creator(lawyer)
                .assignedLawyer(lawyer)
                .build());

        assertThat(legalCase.getCaseNumber()).startsWith("CASE-");

        Invoice invoice = invoiceRepository.saveAndFlush(Invoice.builder()
                .amount(new BigDecimal("1000.00"))
                .caseId(legalCase)
                .build());

        assertThat(invoice.getStatus()).isEqualTo(InvoiceStatus.UNPAID);
        assertThat(invoice.getInvoiceNumber()).startsWith("INV-");

        invoiceRepository.deleteByInvoiceId(invoice.getInvoiceId());
        invoiceRepository.flush();
        assertThat(invoiceRepository.findByInvoiceId(invoice.getInvoiceId())).isEmpty();

        Task task = taskRepository.saveAndFlush(Task.builder()
                .title("Prepare Contract")
                .dueDate(LocalDate.now().plusDays(3))
                .assignedLawyer(lawyer)
                .caseId(legalCase)
                .build());
        assertThat(task.getCompletedAt()).isNull();

        opposingPartyRepository.saveAndFlush(OpposingParity.builder()
                .fullName("Omar Hassan")
                .phoneNumber("+963912345678")
                .caseId(legalCase)
                .build());

        appointmentRepository.saveAndFlush(Appointment.builder()
                .title("Initial Hearing")
                .description("Preliminary court hearing")
                .location("Room 3B")
                .startDate(LocalDateTime.now().plusDays(1))
                .endDate(LocalDateTime.now().plusDays(1).plusHours(1))
                .caseId(legalCase)
                .lawyerId(lawyer)
                .build());

        UserFilterDto userFilter = new UserFilterDto();
        userFilter.setIsActive(true);
        userFilter.setRole(UserRole.LAWYER);
        Page<User> users = userRepository.findAll(UserSpecification.build(userFilter), PageRequest.of(0, 10));
        assertThat(users.getContent()).extracting(User::getEmail).contains("ahmad.saleh@example.com");

        TaskFilterDto taskFilter = new TaskFilterDto();
        taskFilter.setSearchTitle("contract");
        taskFilter.setCaseId(legalCase.getCaseId());
        taskFilter.setAssignedLawyerId(lawyer.getUserId());
        assertThat(taskRepository.findAll(TaskSpecifications.build(taskFilter), PageRequest.of(0, 10)).getTotalElements()).isEqualTo(1);

        OpposingPartyFilterDto partyFilter = new OpposingPartyFilterDto();
        partyFilter.setSearchName("omar");
        partyFilter.setCaseId(legalCase.getCaseId());
        assertThat(opposingPartyRepository.findAll(OpposingPartySpecifications.build(partyFilter), PageRequest.of(0, 10)).getTotalElements()).isEqualTo(1);

        AppointmentFilterDto apptFilter = new AppointmentFilterDto();
        apptFilter.setSearchTitle("hearing");
        apptFilter.setLawyerId(lawyer.getUserId());
        Page<Appointment> appts = appointmentRepository.findAll(
                AppointmentSpecifications.build(apptFilter),
                PageRequest.of(0, 10, Sort.by(Sort.Direction.ASC, "startDate")));
        assertThat(appts.getTotalElements()).isEqualTo(1);
    }
}
