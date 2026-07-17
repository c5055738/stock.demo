package com.stock.demo.controller;

import com.stock.demo.model.TransactionCostSettings;
import com.stock.demo.service.BacktestingService;
import com.stock.demo.service.CsvLoader;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class BacktestControllerCostParametersTest {

    private BacktestingService backtestingService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        backtestingService = mock(BacktestingService.class);
        BacktestController controller = new BacktestController(backtestingService, mock(CsvLoader.class));
        mockMvc = standaloneSetup(controller).build();
    }

    @Test
    void omittedCostParametersDefaultToZeroAndExistingUrlStillWorks() throws Exception {
        mockMvc.perform(get("/api/backtest/INTC"))
                .andExpect(status().isOk());

        ArgumentCaptor<TransactionCostSettings> settingsCaptor =
                ArgumentCaptor.forClass(TransactionCostSettings.class);
        verify(backtestingService).runBacktest(
                eq("INTC"),
                eq(20),
                eq(50),
                isNull(LocalDate.class),
                isNull(LocalDate.class),
                settingsCaptor.capture()
        );
        assertEquals(0, settingsCaptor.getValue().commissionBpsPerSide());
        assertEquals(0, settingsCaptor.getValue().slippageBpsPerSide());
    }

    @Test
    void explicitCostParametersArePassedAsPerSideBasisPoints() throws Exception {
        mockMvc.perform(get("/api/backtest/INTC")
                        .param("commissionBps", "10")
                        .param("slippageBps", "5"))
                .andExpect(status().isOk());

        ArgumentCaptor<TransactionCostSettings> settingsCaptor =
                ArgumentCaptor.forClass(TransactionCostSettings.class);
        verify(backtestingService).runBacktest(
                eq("INTC"),
                eq(20),
                eq(50),
                isNull(LocalDate.class),
                isNull(LocalDate.class),
                settingsCaptor.capture()
        );
        assertEquals(10, settingsCaptor.getValue().commissionBpsPerSide());
        assertEquals(5, settingsCaptor.getValue().slippageBpsPerSide());
    }

    @Test
    void negativeCommissionReturnsHttp400WithPlainTextMessage() throws Exception {
        mockMvc.perform(get("/api/backtest/INTC").param("commissionBps", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("commissionBps must be greater than or equal to 0."));

        verifyNoInteractions(backtestingService);
    }

    @Test
    void negativeSlippageReturnsHttp400WithPlainTextMessage() throws Exception {
        mockMvc.perform(get("/api/backtest/INTC").param("slippageBps", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("slippageBps must be greater than or equal to 0."));

        verifyNoInteractions(backtestingService);
    }

    @Test
    void combinedCostAtTenThousandBpsReturnsHttp400() throws Exception {
        mockMvc.perform(get("/api/backtest/INTC")
                        .param("commissionBps", "9999")
                        .param("slippageBps", "1"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("commissionBps plus slippageBps must be less than 10000."));

        verifyNoInteractions(backtestingService);
    }

    @Test
    void existingInsufficientDateRangeErrorRemainsHttp400() throws Exception {
        String message = "The selected date range is too short for the selected long moving average period.";
        when(backtestingService.runBacktest(
                anyString(),
                anyInt(),
                anyInt(),
                any(),
                any(),
                any(TransactionCostSettings.class)
        )).thenThrow(new RuntimeException(message));

        mockMvc.perform(get("/api/backtest/INTC"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(message));
    }
}
