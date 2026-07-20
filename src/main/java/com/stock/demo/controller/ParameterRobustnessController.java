package com.stock.demo.controller;

import com.stock.demo.model.ParameterRobustnessAnalysisPipelineResult;
import com.stock.demo.model.ParameterRobustnessAnalysisResponse;
import com.stock.demo.model.StockData;
import com.stock.demo.service.BacktestingService;
import com.stock.demo.service.ParameterRobustnessAnalysisPipelineService;
import com.stock.demo.service.ParameterRobustnessAnalysisResponseMapper;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

@RestController
public class ParameterRobustnessController {

    private final BacktestingService backtestingService;
    private final ParameterRobustnessAnalysisPipelineService parameterRobustnessAnalysisPipelineService;
    private final ParameterRobustnessAnalysisResponseMapper responseMapper;

    public ParameterRobustnessController(
            BacktestingService backtestingService,
            ParameterRobustnessAnalysisPipelineService parameterRobustnessAnalysisPipelineService,
            ParameterRobustnessAnalysisResponseMapper responseMapper
    ) {
        this.backtestingService = Objects.requireNonNull(
                backtestingService,
                "Backtesting service must not be null."
        );
        this.parameterRobustnessAnalysisPipelineService = Objects.requireNonNull(
                parameterRobustnessAnalysisPipelineService,
                "Parameter robustness analysis pipeline service must not be null."
        );
        this.responseMapper = Objects.requireNonNull(
                responseMapper,
                "Parameter robustness analysis response mapper must not be null."
        );
    }

    @PostMapping("/api/parameter-robustness")
    public ParameterRobustnessAnalysisResponse analyzeParameterRobustness(
            @RequestParam String symbol,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate startDate,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate endDate
    ) {
        List<StockData> selectedMarketData = backtestingService.loadSelectedMarketData(
                symbol,
                startDate,
                endDate
        );
        ParameterRobustnessAnalysisPipelineResult pipelineResult =
                parameterRobustnessAnalysisPipelineService.analyze(selectedMarketData);
        return responseMapper.map(pipelineResult);
    }

    @ExceptionHandler({IllegalArgumentException.class, RuntimeException.class})
    public ResponseEntity<String> handleParameterRobustnessError(RuntimeException exception) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(exception.getMessage());
    }
}
