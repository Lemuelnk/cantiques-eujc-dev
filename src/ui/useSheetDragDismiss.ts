import {
  useCallback,
  useEffect,
  useRef,
  useState,
  type CSSProperties,
  type PointerEvent as ReactPointerEvent,
  type RefObject,
} from 'react';

interface UseSheetDragDismissOptions {
  open: boolean;
  onClose: () => void;
  sheetRef: RefObject<HTMLDivElement | null>;
}

const DISMISS_DURATION_MS = 180;
const DISMISS_EASING = 'cubic-bezier(0.16, 1, 0.3, 1)';
const INTERACTIVE_SELECTOR = 'button, a, input, select, textarea, [role="button"]';

export function useSheetDragDismiss({
  open,
  onClose,
  sheetRef,
}: UseSheetDragDismissOptions) {
  const [offsetY, setOffsetY] = useState(0);
  const [isDragging, setIsDragging] = useState(false);
  const [isDismissing, setIsDismissing] = useState(false);

  const activePointerIdRef = useRef<number | null>(null);
  const startYRef = useRef(0);
  const lastYRef = useRef(0);
  const lastTimeRef = useRef(0);
  const velocityYRef = useRef(0);
  const offsetYRef = useRef(0);
  const dismissTimerRef = useRef<number | null>(null);

  const clearDismissTimer = useCallback(() => {
    if (dismissTimerRef.current !== null) {
      window.clearTimeout(dismissTimerRef.current);
      dismissTimerRef.current = null;
    }
  }, []);

  useEffect(() => {
    clearDismissTimer();
    activePointerIdRef.current = null;
    offsetYRef.current = 0;
    velocityYRef.current = 0;
    setOffsetY(0);
    setIsDragging(false);
    setIsDismissing(false);

    return () => {
      clearDismissTimer();
    };
  }, [open, clearDismissTimer]);

  const onPointerDown = useCallback(
    (e: ReactPointerEvent<HTMLElement>) => {
      if (isDismissing) return;
      if (e.pointerType === 'mouse') {
        if (e.button !== 0) return;
        const isMobileSheet =
          typeof window !== 'undefined' &&
          window.matchMedia?.('(max-width: 639px)').matches;
        if (!isMobileSheet) return;
      }

      const target = e.target as HTMLElement | null;
      if (target?.closest(INTERACTIVE_SELECTOR)) return;

      activePointerIdRef.current = e.pointerId;
      startYRef.current = e.clientY;
      lastYRef.current = e.clientY;
      lastTimeRef.current = performance.now();
      velocityYRef.current = 0;
      offsetYRef.current = 0;
      setIsDragging(true);

      try {
        e.currentTarget.setPointerCapture(e.pointerId);
      } catch {
        // Ignore if pointer capture is unavailable
      }
    },
    [isDismissing],
  );

  const onPointerMove = useCallback((e: ReactPointerEvent<HTMLElement>) => {
    if (activePointerIdRef.current !== e.pointerId) return;

    const now = performance.now();
    const dt = Math.max(1, now - lastTimeRef.current);
    const instantVelocity = (e.clientY - lastYRef.current) / dt;
    velocityYRef.current = velocityYRef.current * 0.4 + instantVelocity * 0.6;
    lastYRef.current = e.clientY;
    lastTimeRef.current = now;

    const nextOffset = Math.max(0, e.clientY - startYRef.current);
    offsetYRef.current = nextOffset;
    setOffsetY(nextOffset);
  }, []);

  const finishDrag = useCallback(
    (e: ReactPointerEvent<HTMLElement>, cancelled: boolean) => {
      if (activePointerIdRef.current !== e.pointerId) return;
      activePointerIdRef.current = null;

      try {
        if (e.currentTarget.hasPointerCapture(e.pointerId)) {
          e.currentTarget.releasePointerCapture(e.pointerId);
        }
      } catch {
        // Ignore if already released
      }

      const currentOffset = offsetYRef.current;
      const sheetHeight = sheetRef.current?.getBoundingClientRect().height || 360;
      const distanceThreshold = Math.min(115, sheetHeight * 0.28);
      const shouldDismiss =
        !cancelled &&
        (currentOffset >= distanceThreshold ||
          (velocityYRef.current >= 0.45 && currentOffset >= 24));

      setIsDragging(false);

      if (shouldDismiss) {
        const reducedMotion =
          typeof window !== 'undefined' &&
          window.matchMedia?.('(prefers-reduced-motion: reduce)').matches;

        if (reducedMotion) {
          onClose();
          return;
        }

        setIsDismissing(true);
        const exitOffset = Math.max(sheetHeight + 32, 320);
        offsetYRef.current = exitOffset;
        setOffsetY(exitOffset);

        clearDismissTimer();
        dismissTimerRef.current = window.setTimeout(() => {
          dismissTimerRef.current = null;
          onClose();
        }, DISMISS_DURATION_MS);
        return;
      }

      offsetYRef.current = 0;
      setOffsetY(0);
    },
    [clearDismissTimer, onClose, sheetRef],
  );

  const onPointerUp = useCallback(
    (e: ReactPointerEvent<HTMLElement>) => {
      finishDrag(e, false);
    },
    [finishDrag],
  );

  const onPointerCancel = useCallback(
    (e: ReactPointerEvent<HTMLElement>) => {
      finishDrag(e, true);
    },
    [finishDrag],
  );

  const sheetStyle: CSSProperties | undefined =
    isDragging || isDismissing || offsetY > 0
      ? {
          transform: `translate3d(0, ${offsetY}px, 0)`,
          transition: isDragging
            ? 'none'
            : `transform ${DISMISS_DURATION_MS}ms ${DISMISS_EASING}`,
        }
      : undefined;

  const backdropOpacity = isDismissing
    ? 0
    : offsetY > 0
      ? Math.max(0.25, 1 - offsetY / 360)
      : 1;

  const backdropStyle: CSSProperties | undefined =
    isDragging || isDismissing || offsetY > 0
      ? {
          opacity: backdropOpacity,
          transition: isDragging
            ? 'none'
            : `opacity ${DISMISS_DURATION_MS}ms ${DISMISS_EASING}`,
        }
      : undefined;

  return {
    isDragging,
    sheetStyle,
    backdropStyle,
    dragZoneProps: {
      onPointerDown,
      onPointerMove,
      onPointerUp,
      onPointerCancel,
    },
  };
}
