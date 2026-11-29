import { useCallback, useEffect, useRef } from 'react';
import {
  generateIdempotencyKey,
  isRetryableTransportError,
} from '../utils/idempotencyKey';

export interface UseIdempotencyKeyResult {
  getKey: () => string;
  rotateKey: () => string;
  onFieldChange: () => void;
  handleSuccess: (expectedKey?: string) => void;
  handleError: (error: unknown, expectedKey?: string) => void;
}

export function useIdempotencyKey(
  isOpen: boolean,
  scope?: unknown
): UseIdempotencyKeyResult {
  const keyRef = useRef<string | null>(null);
  const sessionRef = useRef(0);
  const issuedSessionRef = useRef<number | null>(null);
  const isOpenRef = useRef(isOpen);
  isOpenRef.current = isOpen;
  const prevIsOpenRef = useRef(isOpen);
  const prevScopeRef = useRef(scope);

  useEffect(() => {
    if (!isOpen) {
      if (
        prevIsOpenRef.current ||
        keyRef.current !== null ||
        issuedSessionRef.current !== null
      ) {
        sessionRef.current += 1;
        keyRef.current = null;
        issuedSessionRef.current = null;
      }
    } else {
      const openedNow = !prevIsOpenRef.current;
      const scopeChangedWhileOpen = prevScopeRef.current !== scope;
      if (openedNow || scopeChangedWhileOpen || keyRef.current === null) {
        sessionRef.current += 1;
        keyRef.current = generateIdempotencyKey();
        issuedSessionRef.current = null;
      }
    }
    prevIsOpenRef.current = isOpen;
    prevScopeRef.current = scope;
  }, [isOpen, scope]);

  const getKey = useCallback((): string => {
    if (!isOpenRef.current) {
      return generateIdempotencyKey();
    }
    if (!keyRef.current) {
      keyRef.current = generateIdempotencyKey();
    }
    issuedSessionRef.current = sessionRef.current;
    return keyRef.current;
  }, []);

  const rotateKey = useCallback((): string => {
    const nextKey = generateIdempotencyKey();
    if (!isOpenRef.current) {
      keyRef.current = null;
      issuedSessionRef.current = null;
      return nextKey;
    }
    keyRef.current = nextKey;
    issuedSessionRef.current = null;
    return nextKey;
  }, []);

  const onFieldChange = useCallback((): void => {
    rotateKey();
  }, [rotateKey]);

  const isCallbackValidForSession = useCallback((expectedKey?: string): boolean => {
    if (!isOpenRef.current) {
      return false;
    }
    if (expectedKey !== undefined) {
      return expectedKey === keyRef.current;
    }
    return (
      issuedSessionRef.current !== null &&
      issuedSessionRef.current === sessionRef.current
    );
  }, []);

  const handleSuccess = useCallback(
    (expectedKey?: string): void => {
      if (!isCallbackValidForSession(expectedKey)) {
        return;
      }
      rotateKey();
    },
    [isCallbackValidForSession, rotateKey]
  );

  const handleError = useCallback(
    (error: unknown, expectedKey?: string): void => {
      if (!isCallbackValidForSession(expectedKey)) {
        return;
      }
      if (!isRetryableTransportError(error)) {
        rotateKey();
      }
    },
    [isCallbackValidForSession, rotateKey]
  );

  return {
    getKey,
    rotateKey,
    onFieldChange,
    handleSuccess,
    handleError,
  };
}
