import { useEffect, useRef, useState, type ReactNode } from 'react';
import {
  Animated,
  Easing,
  Platform,
  Text,
  View,
  type StyleProp,
  type TextProps,
  type ViewStyle,
} from 'react-native';
import { formatCurrency } from '@financas/shared';

const USE_NATIVE_DRIVER = Platform.OS !== 'web';

function useAnimatedNumber(target: number, durationMs: number, initialValue: number): number {
  const [displayValue, setDisplayValue] = useState(initialValue);
  const currentRef = useRef(initialValue);

  useEffect(() => {
    const startValue = currentRef.current;
    if (startValue === target) {
      setDisplayValue(target);
      return;
    }

    let frameId: number | null = null;
    const startTime = Date.now();

    function step() {
      const elapsed = Date.now() - startTime;
      const progress = Math.min(1, elapsed / durationMs);
      const eased = 1 - Math.pow(1 - progress, 3);
      const next = startValue + (target - startValue) * eased;
      currentRef.current = next;
      setDisplayValue(next);

      if (progress < 1) {
        frameId = requestAnimationFrame(step);
      } else {
        currentRef.current = target;
        setDisplayValue(target);
      }
    }

    frameId = requestAnimationFrame(step);
    return () => {
      if (frameId !== null) {
        cancelAnimationFrame(frameId);
      }
      currentRef.current = target;
    };
  }, [target, durationMs]);

  return displayValue;
}

interface AnimatedCurrencyTextProps extends Omit<TextProps, 'children'> {
  cents: number;
  durationMs?: number;
  prefix?: string;
  className?: string;
}

/**
 * Smoothly animates currency values (in integer cents) whenever the value changes.
 */
export function AnimatedCurrencyText({
  cents,
  durationMs = 420,
  prefix = '',
  className,
  ...textProps
}: AnimatedCurrencyTextProps) {
  const animated = useAnimatedNumber(cents, durationMs, cents);
  const displayCents = Math.round(animated);

  return (
    <Text {...textProps} className={className}>
      {prefix}
      {formatCurrency(displayCents)}
    </Text>
  );
}

interface AnimatedProgressBarProps {
  percent: number;
  durationMs?: number;
  trackHeight?: number;
  trackColor?: string;
  fillColor?: string;
  trackClassName?: string;
}

/**
 * Smoothly animates horizontal pill/progress bar width using plain View + inline styles
 * so it works reliably across NativeWind v4, iOS, Android, and Web.
 */
export function AnimatedProgressBar({
  percent,
  durationMs = 450,
  trackHeight = 12,
  trackColor = '#262626',
  fillColor = '#FFFFFF',
  trackClassName,
}: AnimatedProgressBarProps) {
  const clamped = Math.min(100, Math.max(0, percent));
  const animatedPercent = useAnimatedNumber(clamped, durationMs, 0);

  return (
    <View
      className={trackClassName}
      style={{
        height: trackHeight,
        width: '100%',
        borderRadius: 9999,
        backgroundColor: trackColor,
        overflow: 'hidden',
      }}
    >
      <View
        style={{
          width: `${Math.min(100, Math.max(0, animatedPercent))}%`,
          height: '100%',
          borderRadius: 9999,
          backgroundColor: fillColor,
        }}
      />
    </View>
  );
}

interface AnimatedVerticalBarProps {
  height: number;
  width: number;
  color: string;
  radius?: number;
  durationMs?: number;
}

/**
 * Smoothly animates vertical bar height for the monochrome balance chart
 * using plain View + inline styles for full Web/NativeWind compatibility.
 */
export function AnimatedVerticalBar({
  height,
  width,
  color,
  radius = 6,
  durationMs = 420,
}: AnimatedVerticalBarProps) {
  const animatedHeight = useAnimatedNumber(height, durationMs, 4);

  return (
    <View
      style={{
        height: Math.max(4, animatedHeight),
        width,
        backgroundColor: color,
        borderTopLeftRadius: radius,
        borderTopRightRadius: radius,
      }}
    />
  );
}

interface FadeInViewProps {
  children: ReactNode;
  delayMs?: number;
  durationMs?: number;
  offsetY?: number;
  className?: string;
  style?: StyleProp<ViewStyle>;
}

/**
 * Smooth fade + slide-up entrance animation for cards and sections.
 */
export function FadeInView({
  children,
  delayMs = 0,
  durationMs = 300,
  offsetY = 10,
  className,
  style,
}: FadeInViewProps) {
  const opacity = useRef(new Animated.Value(0)).current;
  const translateY = useRef(new Animated.Value(offsetY)).current;

  useEffect(() => {
    Animated.parallel([
      Animated.timing(opacity, {
        toValue: 1,
        duration: durationMs,
        delay: delayMs,
        easing: Easing.out(Easing.cubic),
        useNativeDriver: USE_NATIVE_DRIVER,
      }),
      Animated.timing(translateY, {
        toValue: 0,
        duration: durationMs,
        delay: delayMs,
        easing: Easing.out(Easing.cubic),
        useNativeDriver: USE_NATIVE_DRIVER,
      }),
    ]).start();
  }, [delayMs, durationMs, opacity, translateY]);

  return (
    <Animated.View
      style={[{ opacity, transform: [{ translateY }] }, style]}
      className={className}
    >
      {children}
    </Animated.View>
  );
}

interface SkeletonBlockProps {
  height?: number;
  borderRadius?: number;
  dark?: boolean;
}

/**
 * Monochrome pulsing placeholder used while data is loading.
 */
export function SkeletonBlock({
  height = 64,
  borderRadius = 16,
  dark = false,
}: SkeletonBlockProps) {
  const opacity = useRef(new Animated.Value(0.45)).current;

  useEffect(() => {
    const loop = Animated.loop(
      Animated.sequence([
        Animated.timing(opacity, {
          toValue: 0.9,
          duration: 750,
          easing: Easing.inOut(Easing.ease),
          useNativeDriver: USE_NATIVE_DRIVER,
        }),
        Animated.timing(opacity, {
          toValue: 0.45,
          duration: 750,
          easing: Easing.inOut(Easing.ease),
          useNativeDriver: USE_NATIVE_DRIVER,
        }),
      ])
    );
    loop.start();
    return () => loop.stop();
  }, [opacity]);

  return (
    <Animated.View
      style={{
        opacity,
        height,
        width: '100%',
        borderRadius,
        backgroundColor: dark ? '#262626' : '#E5E5E5',
      }}
    />
  );
}
