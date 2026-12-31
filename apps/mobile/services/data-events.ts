import { useEffect, useRef } from 'react';

type Listener = () => void;

const listeners = new Set<Listener>();

/**
 * Notifies mounted screens that financial data changed (transaction, invoice payment,
 * account, card, goal, or investment mutation) so tabs refresh immediately.
 */
export function emitDataChanged(): void {
  listeners.forEach((listener) => {
    try {
      listener();
    } catch {
      // Ignore individual listener errors so all subscribers are notified
    }
  });
}

/**
 * Subscribes a mounted screen to global financial data invalidation events.
 */
export function useDataRefresh(onRefresh: () => void): void {
  const callbackRef = useRef(onRefresh);
  callbackRef.current = onRefresh;

  useEffect(() => {
    const handler = () => {
      callbackRef.current();
    };
    listeners.add(handler);
    return () => {
      listeners.delete(handler);
    };
  }, []);
}
