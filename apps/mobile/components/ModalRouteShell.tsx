import { useEffect, type ReactNode } from 'react';
import { Platform, SafeAreaView, View } from 'react-native';
import { useRouter } from 'expo-router';
import { StatusBar } from 'expo-status-bar';
import { useResponsiveLayout } from '../hooks/useResponsiveLayout';

export function useEscapeKey(onEscape: () => void, enabled = true): void {
  useEffect(() => {
    if (!enabled || Platform.OS !== 'web' || typeof window === 'undefined') {
      return;
    }
    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        event.preventDefault();
        onEscape();
      }
    };
    window.addEventListener('keydown', handleKeyDown);
    return () => {
      window.removeEventListener('keydown', handleKeyDown);
    };
  }, [onEscape, enabled]);
}

export interface ModalRouteShellProps {
  children: ReactNode;
  maxWidth?: number;
  onClose?: () => void;
  escapeEnabled?: boolean;
}

/**
 * Wraps Expo Router /modals/* screens so that:
 * - On Mobile (< 1024px): renders full-screen with SafeAreaView.
 * - On Desktop (>= 1024px): renders a centered dialog card (default maxWidth 560px)
 *   without stretching across 1440px, and closes on Escape key.
 */
export function ModalRouteShell({
  children,
  maxWidth = 560,
  onClose,
  escapeEnabled = true,
}: ModalRouteShellProps) {
  const router = useRouter();
  const { isDesktop } = useResponsiveLayout();

  const handleClose = () => {
    if (onClose) {
      onClose();
    } else {
      router.back();
    }
  };

  useEscapeKey(handleClose, escapeEnabled);

  if (Platform.OS === 'web' && isDesktop) {
    return (
      <View
        style={{ flex: 1, minHeight: 0, width: '100%' }}
        className="flex-1 min-h-0 bg-neutral-950 items-center justify-center p-6"
      >
        <StatusBar style="light" />
        <View
          style={{
            width: '100%',
            maxWidth,
            flex: 1,
            maxHeight: 820,
            minHeight: 0,
          }}
          className="bg-brand-black rounded-3xl overflow-hidden border border-neutral-800 shadow-2xl"
        >
          {children}
        </View>
      </View>
    );
  }

  return (
    <SafeAreaView
      style={{ flex: 1, minHeight: 0 }}
      className="flex-1 min-h-0 bg-brand-black"
    >
      <StatusBar style="light" />
      {children}
    </SafeAreaView>
  );
}
