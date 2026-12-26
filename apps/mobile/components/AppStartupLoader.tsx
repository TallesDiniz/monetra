import { useEffect, useRef, useState } from 'react';
import { ActivityIndicator, Animated, Easing, Platform, Text, View } from 'react-native';

export function AppStartupLoader() {
  const [elapsedSeconds, setElapsedSeconds] = useState(0);
  const pulseOpacity = useRef(new Animated.Value(0.65)).current;

  useEffect(() => {
    const interval = setInterval(() => {
      setElapsedSeconds((prev) => prev + 1);
    }, 1000);
    return () => clearInterval(interval);
  }, []);

  useEffect(() => {
    const loop = Animated.loop(
      Animated.sequence([
        Animated.timing(pulseOpacity, {
          toValue: 1,
          duration: 900,
          easing: Easing.inOut(Easing.ease),
          useNativeDriver: Platform.OS !== 'web',
        }),
        Animated.timing(pulseOpacity, {
          toValue: 0.65,
          duration: 900,
          easing: Easing.inOut(Easing.ease),
          useNativeDriver: Platform.OS !== 'web',
        }),
      ])
    );
    loop.start();
    return () => loop.stop();
  }, [pulseOpacity]);

  let statusText = 'Carregando...';
  let helperText: string | null = null;

  if (elapsedSeconds >= 10) {
    statusText = 'Acordando o servidor...';
    helperText =
      'No primeiro acesso após inatividade, o servidor pode levar alguns segundos para iniciar.';
  } else if (elapsedSeconds >= 3) {
    statusText = 'Conectando ao servidor...';
  }

  return (
    <View className="flex-1 items-center justify-center bg-brand-black px-8">
      <Animated.View style={{ opacity: pulseOpacity }} className="items-center mb-6">
        <Text className="font-poppins-bold text-white text-2xl tracking-tight">
          Finanças Pessoais
        </Text>
      </Animated.View>
      <ActivityIndicator size="large" color="#FFFFFF" />
      <Text className="font-poppins-medium text-neutral-300 text-sm mt-5 text-center">
        {statusText}
      </Text>
      {helperText ? (
        <Text className="font-poppins text-neutral-500 text-xs mt-2 text-center max-w-xs leading-5">
          {helperText}
        </Text>
      ) : null}
    </View>
  );
}
