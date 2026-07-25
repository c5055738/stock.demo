package com.stock.demo.controller;

import com.stock.demo.model.ParameterRobustnessAnalysisPipelineResult;
import com.stock.demo.model.ParameterRobustnessAnalysisResponse;
import com.stock.demo.model.ParameterStabilityGrade;
import com.stock.demo.model.StockData;
import com.stock.demo.service.BacktestingService;
import com.stock.demo.service.ParameterRobustnessAnalysisPipelineService;
import com.stock.demo.service.ParameterRobustnessAnalysisResponseMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.lang.reflect.Method;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class ParameterRobustnessControllerTest {

    private static final LocalDate START_DATE = LocalDate.of(2021, 6, 23);
    private static final LocalDate END_DATE = LocalDate.of(2026, 6, 23);

    private BacktestingService backtestingService;
    private ParameterRobustnessAnalysisPipelineService pipelineService;
    private ParameterRobustnessAnalysisResponseMapper mapper;
    private ParameterRobustnessController controller;
    private MockMvc mockMvc;
    private List<StockData> selectedMarketData;
    private ParameterRobustnessAnalysisPipelineResult pipelineResult;
    private ParameterRobustnessAnalysisResponse mappedResponse;

    @BeforeEach
    void setUp() {
        backtestingService = mock(BacktestingService.class);
        pipelineService = mock(ParameterRobustnessAnalysisPipelineService.class);
        mapper = mock(ParameterRobustnessAnalysisResponseMapper.class);
        controller = new ParameterRobustnessController(backtestingService, pipelineService, mapper);
        mockMvc = standaloneSetup(controller).build();

        selectedMarketData = List.of(new StockData(
                START_DATE, 100, 101, 99, 100.5, 1_000));
        pipelineResult = mock(ParameterRobustnessAnalysisPipelineResult.class);
        mappedResponse = availableResponse(ParameterStabilityGrade.MORE_STABLE);
        when(backtestingService.loadSelectedMarketData("AAPL", START_DATE, END_DATE))
                .thenReturn(selectedMarketData);
        when(pipelineService.analyze(selectedMarketData)).thenReturn(pipelineResult);
        when(mapper.map(pipelineResult)).thenReturn(mappedResponse);
    }

    @Test
    void postEndpointReturnsHttp200AndJsonCompatibleCompactResponse() throws Exception {
        mockMvc.perform(validPost())
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.available").value(true))
                .andExpect(jsonPath("$.unavailableReason").doesNotExist())
                .andExpect(jsonPath("$.stabilityGrade").value("MORE_STABLE"))
                .andExpect(jsonPath("$.assessmentReason").value("reason"))
                .andExpect(jsonPath("$.testedCombinations").value(7_830))
                .andExpect(jsonPath("$.historicalReference.shortPeriod").value(20))
                .andExpect(jsonPath("$.historicalReference.longPeriod").value(50))
                .andExpect(jsonPath("$.historicalReference.inSampleGrossTotalReturn").value(12.345))
                .andExpect(jsonPath("$.historicalReference.outOfSampleGrossTotalReturn").value(8.765))
                .andExpect(jsonPath("$.historicalReference.grossTotalReturnChangePercentagePoints").value(-3.58))
                .andExpect(jsonPath("$.topCandidates").doesNotExist())
                .andExpect(jsonPath("$.neighborhood").doesNotExist())
                .andExpect(jsonPath("$.inSampleStartDate").doesNotExist())
                .andExpect(jsonPath("$.inSampleEndDate").doesNotExist())
                .andExpect(jsonPath("$.outOfSampleStartDate").doesNotExist())
                .andExpect(jsonPath("$.outOfSampleEndDate").doesNotExist())
                .andExpect(jsonPath("$.gridSearchResult").doesNotExist())
                .andExpect(jsonPath("$.candidates").doesNotExist());
    }

    @Test
    void passesSymbolUnchangedAndParsesIsoDates() throws Exception {
        String symbol = " aapl ";
        when(backtestingService.loadSelectedMarketData(symbol, START_DATE, END_DATE))
                .thenReturn(selectedMarketData);

        mockMvc.perform(post("/api/parameter-robustness")
                        .param("symbol", symbol)
                        .param("startDate", "2021-06-23")
                        .param("endDate", "2026-06-23"))
                .andExpect(status().isOk());

        verify(backtestingService).loadSelectedMarketData(symbol, START_DATE, END_DATE);
    }

    @Test
    void dependenciesAreCalledExactlyOnceInLoadPipelineMapOrderWithSameObjects() throws Exception {
        mockMvc.perform(validPost()).andExpect(status().isOk());

        InOrder order = inOrder(backtestingService, pipelineService, mapper);
        order.verify(backtestingService, times(1))
                .loadSelectedMarketData("AAPL", START_DATE, END_DATE);
        order.verify(pipelineService, times(1)).analyze(same(selectedMarketData));
        order.verify(mapper, times(1)).map(same(pipelineResult));
    }

    @Test
    void directEndpointReturnsExactMappedResponseObject() {
        assertSame(
                mappedResponse,
                controller.analyzeParameterRobustness("AAPL", START_DATE, END_DATE)
        );
    }

    @Test
    void availableFalseResponseStillReturnsHttp200() throws Exception {
        ParameterRobustnessAnalysisResponse unavailable = unavailableResponse("SOURCE_UNAVAILABLE");
        when(mapper.map(pipelineResult)).thenReturn(unavailable);

        mockMvc.perform(validPost())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false))
                .andExpect(jsonPath("$.unavailableReason").value("SOURCE_UNAVAILABLE"))
                .andExpect(jsonPath("$.stabilityGrade").doesNotExist());
    }

    @Test
    void insufficientGradeStillReturnsHttp200() throws Exception {
        when(mapper.map(pipelineResult)).thenReturn(
                availableResponse(ParameterStabilityGrade.INSUFFICIENT));

        mockMvc.perform(validPost())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(true))
                .andExpect(jsonPath("$.stabilityGrade").value("INSUFFICIENT"));
    }

    @Test
    void missingRequiredQueryParametersReturnHttp400() throws Exception {
        mockMvc.perform(post("/api/parameter-robustness")
                        .param("startDate", "2021-06-23")
                        .param("endDate", "2026-06-23"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/parameter-robustness")
                        .param("symbol", "AAPL")
                        .param("endDate", "2026-06-23"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/parameter-robustness")
                        .param("symbol", "AAPL")
                        .param("startDate", "2021-06-23"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void malformedDatesReturnHttp400() throws Exception {
        mockMvc.perform(post("/api/parameter-robustness")
                        .param("symbol", "AAPL")
                        .param("startDate", "23-06-2021")
                        .param("endDate", "2026-06-23"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/parameter-robustness")
                        .param("symbol", "AAPL")
                        .param("startDate", "2021-06-23")
                        .param("endDate", "not-a-date"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void loadingIllegalArgumentReturnsHttp400WithExactPlainTextMessage() throws Exception {
        when(backtestingService.loadSelectedMarketData("AAPL", START_DATE, END_DATE))
                .thenThrow(new IllegalArgumentException("EXACT_LOADING_VALIDATION"));

        mockMvc.perform(validPost())
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_PLAIN))
                .andExpect(content().string("EXACT_LOADING_VALIDATION"));

        verifyNoInteractions(pipelineService, mapper);
    }

    @Test
    void loadingRuntimeFailureReturnsHttp400AndIsNotRetried() throws Exception {
        when(backtestingService.loadSelectedMarketData("AAPL", START_DATE, END_DATE))
                .thenThrow(new RuntimeException("EXACT_LOADING_FAILURE"));

        mockMvc.perform(validPost())
                .andExpect(status().isBadRequest())
                .andExpect(content().string("EXACT_LOADING_FAILURE"));

        verify(backtestingService, times(1))
                .loadSelectedMarketData("AAPL", START_DATE, END_DATE);
        verifyNoInteractions(pipelineService, mapper);
    }

    @Test
    void pipelineRuntimeFailureReturnsHttp400PreventsMappingAndIsNotRetried() throws Exception {
        when(pipelineService.analyze(selectedMarketData))
                .thenThrow(new RuntimeException("EXACT_PIPELINE_FAILURE"));

        mockMvc.perform(validPost())
                .andExpect(status().isBadRequest())
                .andExpect(content().string("EXACT_PIPELINE_FAILURE"));

        verify(pipelineService, times(1)).analyze(selectedMarketData);
        verify(mapper, never()).map(pipelineResult);
    }

    @Test
    void mapperRuntimeFailureReturnsHttp400AndIsNotRetried() throws Exception {
        when(mapper.map(pipelineResult)).thenThrow(new RuntimeException("EXACT_MAPPER_FAILURE"));

        mockMvc.perform(validPost())
                .andExpect(status().isBadRequest())
                .andExpect(content().string("EXACT_MAPPER_FAILURE"));

        verify(mapper, times(1)).map(pipelineResult);
    }

    @Test
    void getOnSamePathIsNotAcceptedAsSuccessfulEndpoint() throws Exception {
        mockMvc.perform(get("/api/parameter-robustness")
                        .param("symbol", "AAPL")
                        .param("startDate", "2021-06-23")
                        .param("endDate", "2026-06-23"))
                .andExpect(status().isMethodNotAllowed());
    }

    @Test
    void constructorRejectsNullBacktestingServiceWithSpecificMessage() {
        NullPointerException exception = assertThrows(
                NullPointerException.class,
                () -> new ParameterRobustnessController(null, pipelineService, mapper)
        );
        assertEquals("Backtesting service must not be null.", exception.getMessage());
    }

    @Test
    void constructorRejectsNullPipelineServiceWithSpecificMessage() {
        NullPointerException exception = assertThrows(
                NullPointerException.class,
                () -> new ParameterRobustnessController(backtestingService, null, mapper)
        );
        assertEquals(
                "Parameter robustness analysis pipeline service must not be null.",
                exception.getMessage()
        );
    }

    @Test
    void constructorRejectsNullMapperWithSpecificMessage() {
        NullPointerException exception = assertThrows(
                NullPointerException.class,
                () -> new ParameterRobustnessController(backtestingService, pipelineService, null)
        );
        assertEquals(
                "Parameter robustness analysis response mapper must not be null.",
                exception.getMessage()
        );
    }

    @Test
    void controllerDeclaresOnlyRequiredEndpointAndLocalExceptionHandler() {
        Method[] methods = ParameterRobustnessController.class.getDeclaredMethods();
        assertEquals(2, methods.length);
        assertEquals(1, java.util.Arrays.stream(methods)
                .filter(method -> method.isAnnotationPresent(
                        org.springframework.web.bind.annotation.PostMapping.class))
                .count());
        assertEquals(1, java.util.Arrays.stream(methods)
                .filter(method -> method.isAnnotationPresent(
                        org.springframework.web.bind.annotation.ExceptionHandler.class))
                .count());
    }

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder validPost() {
        return post("/api/parameter-robustness")
                .param("symbol", "AAPL")
                .param("startDate", "2021-06-23")
                .param("endDate", "2026-06-23");
    }

    private ParameterRobustnessAnalysisResponse availableResponse(ParameterStabilityGrade grade) {
        return new ParameterRobustnessAnalysisResponse(
                true,
                null,
                7_830,
                grade,
                "reason",
                new ParameterRobustnessAnalysisResponse.HistoricalReference(
                        20, 50, 12.345, 8.765, -3.58
                )
        );
    }

    private ParameterRobustnessAnalysisResponse unavailableResponse(String reason) {
        return new ParameterRobustnessAnalysisResponse(
                false, reason, 0, null, null, null
        );
    }
}
