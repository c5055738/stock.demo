import { useCallback, useEffect, useRef, useState } from "react";

export function useParameterRobustness() {
  const [result, setResult] = useState(null);
  const [error, setError] = useState("");
  const [isLoading, setIsLoading] = useState(false);
  const requestControllerRef = useRef(null);

  const analyseParameterRobustness = useCallback(async ({ symbol, startDate, endDate }) => {
    requestControllerRef.current?.abort();
    const controller = new AbortController();
    requestControllerRef.current = controller;
    setError("");
    setResult(null);
    setIsLoading(true);

    try {
      const params = new URLSearchParams({ symbol, startDate, endDate });
      const response = await fetch(`/api/parameter-robustness?${params.toString()}`, {
        method: "POST",
        signal: controller.signal,
      });

      if (!response.ok) {
        const message = await response.text();
        throw new Error(message.trim() ? message : "Parameter robustness analysis could not be completed.");
      }

      const responseResult = await response.json();
      if (requestControllerRef.current === controller) {
        setResult(responseResult);
      }
    } catch (requestError) {
      if (requestError.name !== "AbortError" && requestControllerRef.current === controller) {
        setError(requestError.message);
      }
    } finally {
      if (requestControllerRef.current === controller) {
        requestControllerRef.current = null;
        setIsLoading(false);
      }
    }
  }, []);

  const resetParameterRobustness = useCallback(() => {
    requestControllerRef.current?.abort();
    requestControllerRef.current = null;
    setResult(null);
    setError("");
    setIsLoading(false);
  }, []);

  useEffect(
    () => () => {
      const controller = requestControllerRef.current;
      requestControllerRef.current = null;
      controller?.abort();
    },
    [],
  );

  return {
    result,
    error,
    isLoading,
    analyseParameterRobustness,
    resetParameterRobustness,
  };
}
