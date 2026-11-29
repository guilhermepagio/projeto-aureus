import { useCallback, useEffect, useRef } from 'react';

export interface FormSubmissionGuard {
  isCurrentSession: () => boolean;
  finish: () => void;
}

export interface UseFormSubmissionSessionResult {
  canClose: (isPending: boolean) => boolean;
  beginSubmission: (isPending: boolean) => FormSubmissionGuard | null;
}

/**
 * Controla o ciclo de submissão do modal por sessão ativa, ignorando callbacks tardios após fechamento ou reabertura.
 */
export function useFormSubmissionSession(
  isOpen: boolean,
  scope?: unknown
): UseFormSubmissionSessionResult {
  const isSubmittingRef = useRef(false);
  const sessionRef = useRef(0);
  const isMountedRef = useRef(true);
  const isOpenRef = useRef(isOpen);
  isOpenRef.current = isOpen;

  useEffect(() => {
    isMountedRef.current = true;
    return () => {
      isMountedRef.current = false;
      isOpenRef.current = false;
      isSubmittingRef.current = false;
      sessionRef.current += 1;
    };
  }, []);

  useEffect(() => {
    isOpenRef.current = isOpen;
    isSubmittingRef.current = false;
    sessionRef.current += 1;
  }, [isOpen, scope]);

  const canClose = useCallback((isPending: boolean): boolean => {
    return !isPending && !isSubmittingRef.current;
  }, []);

  const beginSubmission = useCallback((isPending: boolean): FormSubmissionGuard | null => {
    if (isPending || isSubmittingRef.current || !isMountedRef.current || !isOpenRef.current) {
      return null;
    }
    isSubmittingRef.current = true;
    const activeSessionId = sessionRef.current;

    const isCurrentSession = (): boolean =>
      isMountedRef.current && isOpenRef.current && sessionRef.current === activeSessionId;

    const finish = (): void => {
      if (isCurrentSession()) {
        isSubmittingRef.current = false;
      }
    };

    return { isCurrentSession, finish };
  }, []);

  return { canClose, beginSubmission };
}
