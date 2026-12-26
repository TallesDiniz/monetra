import { useEffect, useState } from 'react';
import { ActivityIndicator, Text, View } from 'react-native';

export function AppStartupLoader() {
  const [elapsedSeconds, setElapsedSeconds] = useState(0);

  useEffect(() => {
    const interval = setInterval(() => {
      setElapsedSeconds((prev) => prev + 1);
    }, 1000);
    return () => clearInterval(interval);
  }, []);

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
      <Text className="font-poppins-bold text-white text-2xl tracking-tight mb-6">
        Finanças Pessoais
      </Text>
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
