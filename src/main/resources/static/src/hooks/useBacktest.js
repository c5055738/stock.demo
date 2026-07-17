import { useCallback, useEffect, useRef, useState } from "react";

export function useBacktest(dateBounds) {
  const [result, setResult] = useState(null);
  const [error, setError] = useState("");
  const [isLoading, setIsLoading] = useState(false);
  const requestControllerRef = useRef(null);

  const runBacktest = useCallback(
    async ({ symbol, shortPeriod, longPeriod, startDate, endDate }) => {
      setError("");

      if (shortPeriod >= longPeriod) {
        setError("Short MA Period must be smaller than Long MA Period.");
        return;
      }

      if (startDate && endDate && startDate > endDate) {
        setError("Start Date must be on or before End Date.");
        return;
      }

      if (
        dateBounds.min &&
        dateBounds.max &&
        ((startDate && startDate < dateBounds.min) || (endDate && endDate > dateBounds.max))
      ) {
        setError("Start Date and End Date must be within the available CSV date range.");
        return;
      }

      requestControllerRef.current?.abort();
      const controller = new AbortController();
      requestControllerRef.current = controller;
      setIsLoading(true);

      try {
        const params = new URLSearchParams({
          shortPeriod: String(shortPeriod),
          longPeriod: String(longPeriod),
        });

        if (startDate) {
          params.set("startDate", startDate);
        }

        if (endDate) {
          params.set("endDate", endDate);
        }

        const response = await fetch(`/api/backtest/${symbol}?${params}`, { signal: controller.signal });

        if (!response.ok) {
          const message = await response.text();
          throw new Error(message || "Backend returned an error. Please check your CSV file or parameters.");
        }

        setResult(await response.json());
      } catch (fetchError) {
        if (fetchError.name !== "AbortError") {
          setError(fetchError.message);
        }
      } finally {
        if (requestControllerRef.current === controller) {
          requestControllerRef.current = null;
          setIsLoading(false);
        }
      }
    },
    [dateBounds.max, dateBounds.min],
  );

  const resetBacktest = useCallback(() => {
    requestControllerRef.current?.abort();
    requestControllerRef.current = null;
    setResult(null);
    setError("");
    setIsLoading(false);
  }, []);

  useEffect(
    () => () => {
      requestControllerRef.current?.abort();
    },
    [],
  );

  return { result, error, isLoading, runBacktest, resetBacktest };
}
