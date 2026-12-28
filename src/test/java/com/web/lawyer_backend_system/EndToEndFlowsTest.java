package com.web.lawyer_backend_system;

import com.web.lawyer_backend_system.dto.caseNote.CaseNoteFilterDto;
import com.web.lawyer_backend_system.dto.caseNote.CaseNoteRequestDto;
import com.web.lawyer_backend_system.dto.caseNote.CaseNoteResponseDto;
import com.web.lawyer_backend_system.dto.caseNote.CaseNoteUpdateDto;
import com.web.lawyer_backend_system.dto.caseNoteHistory.CaseNoteHistoryResponseDto;
import com.web.lawyer_backend_system.dto.client.ClientRequestDto;
import com.web.lawyer_backend_system.dto.client.ClientResponseDto;
import com.web.lawyer_backend_system.dto.invoice.InvoiceRequestDto;
import com.web.lawyer_backend_system.dto.invoice.InvoiceResponseDto;
import com.web.lawyer_backend_system.dto.payment.PaymentRequestDto;
import com.web.lawyer_backend_system.dto.payment.PaymentResponseDto;
import com.web.lawyer_backend_system.entity.Case_;
import com.web.lawyer_backend_system.entity.Client;
import com.web.lawyer_backend_system.entity.Invoice;
import com.web.lawyer_backend_system.entity.User;
import com.web.lawyer_backend_system.enums.InvoiceStatus;
import com.web.lawyer_backend_system.enums.UserRole;
import com.web.lawyer_backend_system.exception.ResourceNotFoundException;
import com.web.lawyer_backend_system.repository.CaseRepository;
import com.web.lawyer_backend_system.repository.ClientRepository;
import com.web.lawyer_backend_system.repository.InvoiceRepository;
import com.web.lawyer_backend_system.repository.UserRepository;
import com.web.lawyer_backend_system.security.SecurityUser;
import com.web.lawyer_backend_system.security.jwt.JwtService;
import com.web.lawyer_backend_system.service.caseNote.CaseNoteService;
import com.web.lawyer_backend_system.service.client.ClientService;
import com.web.lawyer_backend_system.service.invoice.InvoiceService;
import com.web.lawyer_backend_system.service.payment.PaymentService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
class EndToEndFlowsTest {

    @Autowired private WebApplicationContext context;
    @Autowired private UserRepository userRepository;
    @Autowired private ClientRepository clientRepository;
    @Autowired private CaseRepository caseRepository;
    @Autowired private InvoiceRepository invoiceRepository;
    @Autowired private ClientService clientService;
    @Autowired private InvoiceService invoiceService;
    @Autowired private PaymentService paymentService;
    @Autowired private CaseNoteService caseNoteService;
    @Autowired private JwtService jwtService;
    @Autowired private BCryptPasswordEncoder passwordEncoder;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    void authAndRbacEndpointsWorkEndToEnd() throws Exception {
        String registerJson = """
                {
                  "fullName": "Regular User",
                  "email": "regular.e2e@example.com",
                  "password": "Password@123",
                  "phoneNumber": 911111111,
                  "nationalNumber": 1111111111
                }
                """;

        MvcResult regResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Set-Cookie"))
                .andReturn();

        String regCookie = regResult.getResponse().getHeader("Set-Cookie");
        assertThat(regCookie).contains("Max-Age=86400").contains("HttpOnly");

        // Duplicate email rejected
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson))
                .andExpect(status().is4xxClientError());

        // Login with valid credentials
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"regular.e2e@example.com\",\"password\":\"Password@123\"}"))
                .andExpect(status().isOk())
                .andExpect(header().exists("Set-Cookie"));

        // Login with invalid password -> 401
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"regular.e2e@example.com\",\"password\":\"WrongPass@1\"}"))
                .andExpect(status().isUnauthorized());

        // Regular USER denied on /api/appointments/search and /api/users
        User regUser = userRepository.findByEmail("regular.e2e@example.com").orElseThrow();
        String userToken = jwtService.generateToken(new SecurityUser(regUser));
        mockMvc.perform(get("/api/appointments/search")
                        .cookie(new Cookie("lawyer_auth_token", userToken)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/users")
                        .cookie(new Cookie("lawyer_auth_token", userToken)))
                .andExpect(status().isForbidden());

        // LAWYER allowed on /api/appointments/search (verifies sort=startDate fix!)
        User lawyer = userRepository.saveAndFlush(User.builder()
                .fullName("E2E Lawyer")
                .email("lawyer.e2e@example.com")
                .password(passwordEncoder.encode("Password@123"))
                .role(UserRole.LAWYER)
                .active(true)
                .build());
        String lawyerToken = jwtService.generateToken(new SecurityUser(lawyer));
        mockMvc.perform(get("/api/appointments/search")
                        .cookie(new Cookie("lawyer_auth_token", lawyerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content").isArray());

        // ADMIN allowed on /api/users
        User admin = userRepository.saveAndFlush(User.builder()
                .fullName("E2E Admin")
                .email("admin.e2e@example.com")
                .password(passwordEncoder.encode("Password@123"))
                .role(UserRole.ADMIN)
                .active(true)
                .build());
        String adminToken = jwtService.generateToken(new SecurityUser(admin));
        mockMvc.perform(get("/api/users")
                        .cookie(new Cookie("lawyer_auth_token", adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content").isArray());
    }

    @Test
    void clientInvoicePaymentCaseNoteAndJpqlFlowsWork() {
        User lawyer = userRepository.saveAndFlush(User.builder()
                .fullName("Sami Al-Khatib")
                .email("sami.flow@example.com")
                .password(passwordEncoder.encode("Password@123"))
                .role(UserRole.LAWYER)
                .active(true)
                .build());

        // ClientService create / get / delete
        ClientRequestDto clientDto = new ClientRequestDto();
        clientDto.setFullName("Nadia Mansour");
        clientDto.setEmail("nadia.flow@example.com");
        clientDto.setAddress("Damascus");
        clientDto.setPhoneNumber(new BigInteger("922222222"));
        clientDto.setNationalNumber(new BigInteger("2222222222"));
        clientDto.setUserId(lawyer.getUserId());

        ClientResponseDto createdClient = clientService.createClient(clientDto);
        assertThat(createdClient.getClientId()).isNotBlank();
        assertThat(clientService.getClientById(createdClient.getClientId()).getEmail())
                .isEqualTo("nadia.flow@example.com");

        // Verify fixed JPQL query findLawyersWithClientsByName
        List<User> lawyers = userRepository.findLawyersWithClientsByName("sami");
        assertThat(lawyers).extracting(User::getEmail).contains("sami.flow@example.com");

        Client clientEntity = clientRepository.findByClientId(createdClient.getClientId()).orElseThrow();
        Case_ legalCase = caseRepository.saveAndFlush(Case_.builder()
                .title("Contract Review")
                .description("Commercial lease review")
                .courtName("Civil Court")
                .creator(lawyer)
                .assignedLawyer(lawyer)
                .client(clientEntity)
                .build());

        // InvoiceService create & update (must persist!)
        InvoiceRequestDto inv1Dto = new InvoiceRequestDto();
        inv1Dto.setAmount(new BigDecimal("1000.00"));
        inv1Dto.setCurrency("USD");
        inv1Dto.setIssueDate(LocalDate.now());
        inv1Dto.setDueDate(LocalDate.now().plusDays(30));
        inv1Dto.setNotes("Initial invoice");
        InvoiceResponseDto inv1 = invoiceService.create(inv1Dto);
        assertThat(inv1.getStatus()).isEqualTo("UNPAID");

        InvoiceRequestDto invUpdate = new InvoiceRequestDto();
        invUpdate.setNotes("Updated invoice note");
        invoiceService.update(inv1.getInvoiceId(), invUpdate);
        assertThat(invoiceRepository.findByInvoiceId(inv1.getInvoiceId()).orElseThrow().getNotes())
                .isEqualTo("Updated invoice note");

        // Second invoice for testing payment reassignment
        InvoiceRequestDto inv2Dto = new InvoiceRequestDto();
        inv2Dto.setAmount(new BigDecimal("500.00"));
        inv2Dto.setCurrency("USD");
        InvoiceResponseDto inv2 = invoiceService.create(inv2Dto);

        // PaymentService: record partial payment -> paidDate stays null, status PARTIALLY_PAID
        PaymentRequestDto pay1Dto = new PaymentRequestDto();
        pay1Dto.setInvoice(inv1.getInvoiceId());
        pay1Dto.setAmount(new BigDecimal("400.00"));
        pay1Dto.setPaymentMethod("CASH");
        pay1Dto.setPaymentDate(LocalDateTime.now());
        PaymentResponseDto pay1 = paymentService.recordPayment(pay1Dto);

        Invoice afterPay1 = invoiceRepository.findByInvoiceId(inv1.getInvoiceId()).orElseThrow();
        assertThat(afterPay1.getStatus()).isEqualTo(InvoiceStatus.PARTIALLY_PAID);
        assertThat(afterPay1.getPaidDate()).isNull();
        assertThat(afterPay1.getRemainingAmount()).isEqualByComparingTo("600.00");

        // Pay remainder -> PAID, paidDate set
        PaymentRequestDto pay2Dto = new PaymentRequestDto();
        pay2Dto.setInvoice(inv1.getInvoiceId());
        pay2Dto.setAmount(new BigDecimal("600.00"));
        pay2Dto.setPaymentMethod("BANK_TRANSFER");
        pay2Dto.setPaymentDate(LocalDateTime.now());
        paymentService.recordPayment(pay2Dto);

        Invoice afterPay2 = invoiceRepository.findByInvoiceId(inv1.getInvoiceId()).orElseThrow();
        assertThat(afterPay2.getStatus()).isEqualTo(InvoiceStatus.PAID);
        assertThat(afterPay2.getPaidDate()).isNotNull();

        // Reassign pay1 to inv2 -> inv1 drops back to PARTIALLY_PAID (paidDate cleared), inv2 becomes PARTIALLY_PAID
        PaymentRequestDto movePayDto = new PaymentRequestDto();
        movePayDto.setInvoice(inv2.getInvoiceId());
        movePayDto.setAmount(new BigDecimal("500.00"));
        movePayDto.setPaymentMethod("CASH");
        movePayDto.setPaymentDate(LocalDateTime.now());
        paymentService.updatePayment(pay1.getPaymentId(), movePayDto);

        Invoice inv1AfterMove = invoiceRepository.findByInvoiceId(inv1.getInvoiceId()).orElseThrow();
        Invoice inv2AfterMove = invoiceRepository.findByInvoiceId(inv2.getInvoiceId()).orElseThrow();
        assertThat(inv1AfterMove.getPaidAmount()).isEqualByComparingTo("600.00");
        assertThat(inv1AfterMove.getStatus()).isEqualTo(InvoiceStatus.PARTIALLY_PAID);
        assertThat(inv1AfterMove.getPaidDate()).isNull();
        assertThat(inv2AfterMove.getPaidAmount()).isEqualByComparingTo("500.00");
        assertThat(inv2AfterMove.getStatus()).isEqualTo(InvoiceStatus.PAID);
        assertThat(inv2AfterMove.getPaidDate()).isNotNull();

        // Cancel payment on inv2 -> UNPAID, paidDate cleared
        paymentService.cancelPayment(pay1.getPaymentId());
        Invoice inv2AfterCancel = invoiceRepository.findByInvoiceId(inv2.getInvoiceId()).orElseThrow();
        assertThat(inv2AfterCancel.getStatus()).isEqualTo(InvoiceStatus.UNPAID);
        assertThat(inv2AfterCancel.getPaidDate()).isNull();

        // CaseNoteService: create -> update (newText recorded!) -> empty filter returns empty Page
        CaseNoteRequestDto noteDto = new CaseNoteRequestDto();
        noteDto.setCaseId(legalCase.getCaseId());
        noteDto.setUserId(lawyer.getUserId());
        noteDto.setText("First draft note");
        CaseNoteResponseDto createdNote = caseNoteService.createNote(noteDto);

        CaseNoteUpdateDto noteUpdate = new CaseNoteUpdateDto();
        noteUpdate.setUserId(lawyer.getUserId());
        noteUpdate.setText("Revised draft note");
        caseNoteService.updateNote(createdNote.getCaseNoteId(), noteUpdate);

        List<CaseNoteHistoryResponseDto> history = caseNoteService.getNoteHistory(createdNote.getCaseNoteId());
        assertThat(history).hasSize(1);
        assertThat(history.get(0).getOldText()).isEqualTo("First draft note");
        assertThat(history.get(0).getNewText()).isEqualTo("Revised draft note");

        CaseNoteFilterDto emptyFilter = new CaseNoteFilterDto();
        emptyFilter.setCaseId("non-existent-case");
        assertThat(caseNoteService.filterNotes(emptyFilter, PageRequest.of(0, 10)).isEmpty()).isTrue();

        // ClientService delete (missing throws ResourceNotFoundException)
        assertThatThrownBy(() -> clientService.getClientById("missing-id"))
                .isInstanceOf(ResourceNotFoundException.class);
        clientService.deleteClient(createdClient.getClientId());
    }
}
