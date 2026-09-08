package com.backend.receiptservice.receipt;

import com.backend.receiptservice.receipt.dto.ReceiptCreateDto;
import com.backend.receiptservice.receipt.dto.ReceiptItemDto;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
@Transactional
class ReceiptControllerIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired (required = false)
    private ObjectMapper objectMapper;

    @Test
    void createReceipt_ShouldReturnCreatedAndSavedReceipt() throws Exception {
        ReceiptItemDto itemDto = new ReceiptItemDto();
        itemDto.setName("Melk Tine 1L");
        itemDto.setQuantity(BigDecimal.ONE);
        itemDto.setPrice(new BigDecimal("24.90"));
        itemDto.setCategory("GROCERIES");

        ReceiptCreateDto createDto = new ReceiptCreateDto();
        createDto.setStoreName("Joker");
        createDto.setLocation("Løkka");
        createDto.setReceiptDate(LocalDate.now());
        createDto.setItems(List.of(itemDto));

        mockMvc.perform(post("/api/receipts")
                        .header("X-User-Id", "42")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.storeName", is("Joker")))
                .andExpect(jsonPath("$.location", is("Løkka")))
                .andExpect(jsonPath("$.totalAmount", is(24.90)))
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].name", is("Melk Tine 1L")));
    }

    @Test
    void getAllReceipts_ShouldReturnEmptyListWhenDatabaseIsEmpty() throws Exception {
        mockMvc.perform(get("/api/receipts")
                        .header("X-User-Id", "42")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void getReceiptById_ShouldReturnNotFoundWhenIdDoesNotExist() throws Exception {
        mockMvc.perform(get("/api/receipts/99999")
                        .header("X-User-Id", "42")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error", is("Not Found")));
    }
}
