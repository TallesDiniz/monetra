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
  const [displayCents, setDisplayCents] = useState(cents);
  const fromCentsRef = useRef(cents);

  useEffect(() => {
    const startValue = fromCentsRef.current;
    const endValue = cents;
    if (startValue === endValue) {
      setDisplayCents(endValue);
      return;
    }

    let frameId: number | null = null;
    const startTime = Date.now();

    function step() {
      const elapsed = Date.now() - startTime;
      const progress = Math.min(1, elapsed / durationMs);
      // Ease-out cubic
      const eased = 1 - Math.pow(1 - progress, 3);
      const current = Math.round(startValue + (endValue - startValue) * eased);
      setDisplayCents(current);

      if (progress < 1) {
        frameId = requestAnimationFrame(step);
      } else {
        fromCentsRef.current = endValue;
      }
    }

    frameId = requestAnimationFrame(step);
    return () => {
      if (frameId !== null) {
        cancelAnimationFrame(frameId);
      }
      fromCentsRef.current = endValue;
    };
  }, [cents, durationMs]);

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
  trackClassName?: string;
  fillClassName?: string;
  fillColor?: string;
}

/**
 * Smoothly animates horizontal pill/progress bar width from 0% to target percent.
 */
export function AnimatedProgressBar({
  percent,
  durationMs = 450,
  trackClassName = 'h-3 w-full rounded-full bg-neutral-800 overflow-hidden',
  fillClassName = 'h-full rounded-full bg-white',
  fillColor,
}: AnimatedProgressBarProps) {
  const clamped = Math.min(100, Math.max(0, percent));
  const animatedPercent = useRef(new Animated.Value(0)).current;

  useEffect(() => {
    Animated.timing(animatedPercent, {
      toValue: clamped,
      duration: durationMs,
      easing: Easing.out(Easing.cubic),
      useNativeDriver: false,
    }).start();
  }, [animatedPercent, clamped, durationMs]);

  const widthInterpolated = animatedPercent.interpolate({
    inputRange: [0, 100],
    outputRange: ['0%', '100%'],
  });

  return (
    <View className={trackClassName}>
      <Animated.View
        style={[
          { width: widthInterpolated },
          fillColor ? { backgroundColor: fillColor } : undefined,
        ]}
        className={fillClassName}
      />
    </View>
  );
}

interface AnimatedVerticalBarProps {
  height: number;
  durationMs?: number;
  className?: string;
}

/**
 * Smoothly animates vertical bar height for the monochrome balance chart.
 */
export function AnimatedVerticalBar({
  height,
  durationMs = 420,
  className,
}: AnimatedVerticalBarProps) {
  const animatedHeight = useRef(new Animated.Value(4)).current;

  useEffect(() => {
    Animated.timing(animatedHeight, {
      toValue: height,
      duration: durationMs,
      easing: Easing.out(Easing.cubic),
      useNativeDriver: false,
    }).start();
  }, [animatedHeight, height, durationMs]);

  return <Animated.View style={{ height: animatedHeight }} className={className} />;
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
  durationMs = 320,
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
  className?: string;
  dark?: boolean;
}

/**
 * Monochrome pulsing placeholder used while data is loading.
 */
export function SkeletonBlock({ className = 'h-16 rounded-2xl', dark = false }: SkeletonBlockProps) {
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
      style={{ opacity }}
      className={`${dark ? 'bg-neutral-800' : 'bg-neutral-200'} ${className}`}
    />
  );
}
