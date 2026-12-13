import '../global.css';

import { useEffect } from 'react';
import { ActivityIndicator, Platform, View } from 'react-native';
import { Stack, useRouter, useSegments } from 'expo-router';
import * as SplashScreen from 'expo-splash-screen';
import {
  useFonts,
  Poppins_400Regular,
  Poppins_500Medium,
  Poppins_600SemiBold,
  Poppins_700Bold,
} from '@expo-google-fonts/poppins';
import { AuthProvider, useAuth } from '../contexts/AuthContext';

void SplashScreen.preventAutoHideAsync();

function RootNavigator() {
  const { isAuthenticated, isHydrating } = useAuth();
  const segments = useSegments();
  const router = useRouter();

  useEffect(() => {
    if (isHydrating) {
      return;
    }

    const firstSegment = segments[0];
    const inAuthGroup = firstSegment === '(auth)';

    if (!isAuthenticated && !inAuthGroup) {
      router.replace('/(auth)/login');
    } else if (isAuthenticated && (inAuthGroup || !firstSegment)) {
      router.replace('/(tabs)');
    }
  }, [isAuthenticated, isHydrating, segments, router]);

  if (isHydrating) {
    return (
      <View className="flex-1 items-center justify-center bg-brand-black">
        <ActivityIndicator size="large" color="#FFFFFF" />
      </View>
    );
  }

  return <Stack screenOptions={{ headerShown: false }} />;
}

export default function RootLayout() {
  const [fontsLoaded, fontError] = useFonts({
    Poppins_400Regular,
    Poppins_500Medium,
    Poppins_600SemiBold,
    Poppins_700Bold,
  });

  useEffect(() => {
    if (fontsLoaded || fontError) {
      void SplashScreen.hideAsync();
    }
  }, [fontsLoaded, fontError]);

  if (!fontsLoaded && !fontError) {
    return null;
  }

  return (
    <AuthProvider>
      {Platform.OS === 'web' ? (
        <View
          style={{ flex: 1, height: '100%', width: '100%', minHeight: 0 }}
          className="bg-neutral-950 items-center justify-center"
        >
          <View
            style={{ maxWidth: 520, width: '100%', flex: 1, height: '100%', minHeight: 0 }}
            className="bg-brand-black overflow-hidden border-x border-neutral-800"
          >
            <RootNavigator />
          </View>
        </View>
      ) : (
        <RootNavigator />
      )}
    </AuthProvider>
  );
}
