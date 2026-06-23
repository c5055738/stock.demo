package com.stock.demo.service;

import com.stock.demo.model.StockData;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class CsvLoader {

    public List<StockData> loadStockData(String filename) {
        List<StockData> stockDataList = new ArrayList<>();

        try {
            ClassPathResource resource = new ClassPathResource("data/" + filename);

            if (!resource.exists()) {
                throw new RuntimeException("CSV file not found: src/main/resources/data/" + filename);
            }

            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8))) {

                String headerLine = reader.readLine();

                if (headerLine == null) {
                    throw new RuntimeException("CSV file is empty: " + filename);
                }

                String[] headers = splitCsvLine(headerLine);

                int dateIndex = findRequiredIndex(headers, "Date");
                int openIndex = findRequiredIndex(headers, "Open");
                int highIndex = findRequiredIndex(headers, "High");
                int lowIndex = findRequiredIndex(headers, "Low");
                int closeIndex = findRequiredIndex(headers, "Close");
                int volumeIndex = findOptionalIndex(headers, "Volume");

                String line;

                while ((line = reader.readLine()) != null) {
                    if (line.trim().isEmpty()) {
                        continue;
                    }

                    String[] values = splitCsvLine(line);

                    try {
                        LocalDate date = LocalDate.parse(clean(values[dateIndex]));
                        double open = parseDouble(values[openIndex]);
                        double high = parseDouble(values[highIndex]);
                        double low = parseDouble(values[lowIndex]);
                        double close = parseDouble(values[closeIndex]);
                        long volume = volumeIndex >= 0 ? parseVolume(values[volumeIndex]) : 0L;

                        StockData stockData = new StockData(date, open, high, low, close, volume);
                        stockDataList.add(stockData);

                    } catch (Exception ignored) {
                        // Skip invalid rows, such as rows with "null" values.
                    }
                }
            }

        } catch (Exception e) {
            throw new RuntimeException("Error reading CSV file: " + filename, e);
        }

        stockDataList.sort(Comparator.comparing(StockData::getDate));

        return stockDataList;
    }

    private int findRequiredIndex(String[] headers, String columnName) {
        int index = findOptionalIndex(headers, columnName);

        if (index == -1) {
            throw new RuntimeException("Required column not found: " + columnName);
        }

        return index;
    }

    private int findOptionalIndex(String[] headers, String columnName) {
        for (int i = 0; i < headers.length; i++) {
            if (clean(headers[i]).equalsIgnoreCase(columnName)) {
                return i;
            }
        }

        return -1;
    }

    private String[] splitCsvLine(String line) {
        return line.split(",(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)", -1);
    }

    private String clean(String value) {
        if (value == null) {
            return "";
        }

        return value.trim().replace("\"", "");
    }

    private double parseDouble(String value) {
        String cleanedValue = clean(value);

        if (cleanedValue.isEmpty() || cleanedValue.equalsIgnoreCase("null")) {
            throw new IllegalArgumentException("Invalid number: " + value);
        }

        return Double.parseDouble(cleanedValue);
    }

    private long parseVolume(String value) {
        String cleanedValue = clean(value);

        if (cleanedValue.isEmpty() || cleanedValue.equalsIgnoreCase("null")) {
            return 0L;
        }

        return (long) Double.parseDouble(cleanedValue);
    }
}